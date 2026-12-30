package dragonheroes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The book in which each player writes what they find: one story, and one guide, for all the mods of this world. Its entries come from
 * chronicle.json (made by tools/hero_art/chronicle.py). Other mods open entries with {@link #learn}.
 */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Chronicle {
    /**
     * @param icon   an item
     * @param entity what is shown moving, if anything
     * @param kills  creatures whose defeat opens it
     * @param open   known by everybody
     * @param runes  given the first time
     * @param tiers  how many have to fall for each step of knowing them well, see {@link Bestiary}
     */
    public record Entry(String id, String chapter, String icon, @Nullable String entity, List<String> kills, boolean open, int runes, List<String> links, List<Integer> tiers) {
        private String key() {
            return "chronicle." + DragonHeroes.ID + "." + this.id;
        }

        public MutableComponent title() {
            return this.entity == null ? Component.translatable(this.key()) : Component.translatable("entity." + this.entity.replace(':', '.'));
        }

        /** @param part text, where or tip */
        @Nullable
        public MutableComponent part(String part) {
            String key = this.key() + "." + part;
            return net.minecraft.locale.Language.getInstance().has(key) ? Component.translatable(key) : null;
        }

        public ItemStack stack() {
            return Growth.thing(this.icon);
        }
    }

    public record Chapter(String id, String icon, List<Entry> entries) {
        public MutableComponent title() {
            return Component.translatable("chronicle." + DragonHeroes.ID + ".chapter." + this.id);
        }
    }

    /** What a player has written. @param kills how many of each entry */
    public record Book(List<String> known, Map<String, Integer> kills) {
        static final Book EMPTY = new Book(List.of(), Map.of());
        static final MapCodec<Book> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.listOf().fieldOf("known").forGetter(Book::known), Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("kills").forGetter(Book::kills)).apply(i, Book::new));
        static final StreamCodec<ByteBuf, Book> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(1024)), Book::known,
                ByteBufCodecs.map(HashMap::new, ByteBufCodecs.stringUtf8(64), ByteBufCodecs.VAR_INT, 1024), Book::kills, Book::new);

        public boolean knows(Entry entry) {
            return entry.open() || this.known.contains(entry.id());
        }
    }

    /** the chapter of {@link dragonheroes.tale.Story} */
    public static final String STORY = "path";
    private static final int NEAR = 48;
    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
    private static final Map<String, Entry> BY_KILL = new HashMap<>();
    private static final List<Chapter> CHAPTERS = new ArrayList<>();

    static {
        try (var in = new InputStreamReader(Chronicle.class.getResourceAsStream("/assets/dragon_heroes/chronicle.json"), StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
            Map<String, List<Entry>> of = new HashMap<>();
            for (JsonElement e : all.getAsJsonArray("entries")) {
                JsonObject o = e.getAsJsonObject();
                // what belongs to a mod that is not here
                if (o.has("mod") && !ModList.get().isLoaded(o.get("mod").getAsString())) continue;
                Entry entry = new Entry(o.get("id").getAsString(), o.get("chapter").getAsString(), o.get("icon").getAsString(), o.has("entity") ? o.get("entity").getAsString() : null, strings(o, "kills"), o.has("open"), o.has("runes") ? o.get("runes").getAsInt() : 0,
                        strings(o, "links"), strings(o, "tiers").stream().map(Integer::valueOf).toList());
                ENTRIES.put(entry.id, entry);
                entry.kills.forEach(k -> BY_KILL.put(k, entry));
                of.computeIfAbsent(entry.chapter, _ -> new ArrayList<>()).add(entry);
            }
            for (JsonElement c : all.getAsJsonArray("chapters")) {
                String id = c.getAsJsonObject().get("id").getAsString();
                // the first one is the story, which has pages of its own
                if (of.containsKey(id) || id.equals(STORY)) CHAPTERS.add(new Chapter(id, c.getAsJsonObject().get("icon").getAsString(), List.copyOf(of.getOrDefault(id, List.of()))));
            }
        } catch (IOException e) {
            throw new IllegalStateException("No chronicle", e);
        }
    }

    private Chronicle() {
    }

    private static List<String> strings(JsonObject o, String key) {
        List<String> all = new ArrayList<>();
        if (o.has(key)) for (JsonElement e : (JsonArray) o.get(key)) all.add(e.getAsString());
        return List.copyOf(all);
    }

    public static List<Chapter> chapters() {
        return CHAPTERS;
    }

    @Nullable
    public static Entry entry(String id) {
        return ENTRIES.get(id);
    }

    /** What is written about a kind of creature, if there is anything. */
    @Nullable
    public static Entry about(net.minecraft.world.entity.EntityType<?> type) {
        return BY_KILL.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
    }

    public static Book of(Player player) {
        return player.getData(Content.CHRONICLE);
    }

    /** How much there is in the book of a player: what has been discovered, and what has been lived of the story. */
    static int written(Player player) {
        return of(player).known.size() + dragonheroes.tale.Tale.of(player).done().size();
    }

    // ---- writing

    /** Opens an entry, by its id. Nothing happens if it is open already or does not exist. */
    public static void learn(ServerPlayer player, String id) {
        Entry entry = ENTRIES.get(id);
        Book book = of(player);
        if (entry == null || entry.open || book.known.contains(id)) return;
        List<String> known = new ArrayList<>(book.known);
        known.add(id);
        player.setData(Content.CHRONICLE, new Book(List.copyOf(known), book.kills));
        if (entry.runes > 0) {
            Hero hero = Hero.of(player);
            player.setData(Content.HERO, hero.withRunes(hero.runes() + entry.runes));
        }
        Dealings.teach(player, "story", 8);
        PacketDistributor.sendToPlayer(player, new Payloads.Learned(id));
    }

    /** Everything written at once, without rewards. */
    static void all(ServerPlayer player) {
        player.setData(Content.CHRONICLE, new Book(List.copyOf(ENTRIES.keySet()), of(player).kills));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        Entry entry = BY_KILL.get(BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).toString());
        if (entry == null) return;
        ServerPlayer killer = event.getSource().getEntity() instanceof ServerPlayer p ? p : event.getSource().getEntity() instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer p ? p : dead.getKillCredit() instanceof ServerPlayer p ? p : null;
        if (killer == null) return;
        for (ServerPlayer player : level.players()) if (player == killer || player.isAlive() && player.distanceToSqr(dead) < NEAR * NEAR) {
            Book book = of(player);
            Map<String, Integer> kills = new HashMap<>(book.kills);
            kills.merge(entry.id, 1, Integer::sum);
            player.setData(Content.CHRONICLE, new Book(book.known, Map.copyOf(kills)));
            Bestiary.counted(player, entry, kills.get(entry.id));
            learn(player, entry.id);
        }
    }

    /** Whether a player carries or wears something. @param what an item, or # and a tag */
    public static boolean has(ServerPlayer player, String what) {
        return player.getInventory().hasAnyMatching(s -> what.startsWith("#") ? s.is(TagKey.create(Registries.ITEM, Identifier.parse(what.substring(1)))) : BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(what)) || Curio.wears(player, what);
    }

    /** What is worn in slots of its own. */
    private static final class Curio {
        static boolean wears(ServerPlayer player, String what) {
            return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).map(c -> c.findFirstCurio(s -> what.startsWith("#") ? s.is(TagKey.create(Registries.ITEM, Identifier.parse(what.substring(1)))) : BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(what)).isPresent()).orElse(false);
        }
    }
}
