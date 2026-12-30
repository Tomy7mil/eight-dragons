package dragonheroes;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Quests of the hero: three for each day and one for each week of the world. They are paid as soon as they are done. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Gestas {
    /** days of a week */
    private static final int WEEK = 7, DAILY = 3;
    static final int LEARNT = 20, LEARNT_WEEK = 90;

    /**
     * @param what what counts, like the kinds of what teaches, see {@link #did}
     * @param mod  that has to be there, or empty
     */
    public record Gesta(String id, String what, int need, boolean week, String icon, String mod) {
        public MutableComponent title() {
            return Component.translatable("gesta." + DragonHeroes.ID + "." + this.id);
        }

        public MutableComponent text() {
            return Component.translatable("gesta." + DragonHeroes.ID + "." + this.id + ".desc", this.need);
        }
    }

    public record Task(String id, int have) {
        static final Codec<Task> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("id").forGetter(Task::id), Codec.INT.fieldOf("have").forGetter(Task::have)).apply(i, Task::new));
        static final StreamCodec<ByteBuf, Task> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Task::id, ByteBufCodecs.VAR_INT, Task::have, Task::new);

        @Nullable
        public Gesta gesta() {
            return ALL.get(this.id);
        }

        public boolean done() {
            Gesta g = this.gesta();
            return g == null || this.have >= g.need;
        }
    }

    /** @param done how many in all */
    public record Log(long day, List<Task> daily, long week, List<Task> weekly, int done) {
        static final Log NONE = new Log(-1, List.of(), -1, List.of(), 0);
        static final MapCodec<Log> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.LONG.fieldOf("day").forGetter(Log::day), Task.CODEC.listOf().fieldOf("daily").forGetter(Log::daily), Codec.LONG.fieldOf("week").forGetter(Log::week),
                Task.CODEC.listOf().fieldOf("weekly").forGetter(Log::weekly), Codec.INT.optionalFieldOf("done", 0).forGetter(Log::done)).apply(i, Log::new));
        static final StreamCodec<ByteBuf, Log> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Log::day, Task.STREAM_CODEC.apply(ByteBufCodecs.list(16)), Log::daily, ByteBufCodecs.VAR_LONG, Log::week,
                Task.STREAM_CODEC.apply(ByteBufCodecs.list(16)), Log::weekly, ByteBufCodecs.VAR_INT, Log::done, Log::new);
    }

    private static final Map<String, Gesta> ALL = new LinkedHashMap<>();

    private static void day(String id, String what, int need, String icon, String... mod) {
        ALL.put(id, new Gesta(id, what, need, false, icon, mod.length > 0 ? mod[0] : ""));
    }

    private static void week(String id, String what, int need, String icon, String... mod) {
        ALL.put(id, new Gesta(id, what, need, true, icon, mod.length > 0 ? mod[0] : ""));
    }

    static {
        day("cull", "kill", 20, "minecraft:iron_sword");
        day("undead", "kill_undead", 12, "minecraft:rotten_flesh");
        day("vermin", "kill_arthropod", 7, "minecraft:spider_eye");
        day("night", "kill_night", 10, "minecraft:clock");
        day("ores", "mine", 15, "minecraft:raw_iron");
        day("harvest", "harvest", 40, "minecraft:wheat");
        day("stew", "cook", 12, "minecraft:cooked_beef");
        day("bellows", "smelt", 16, "minecraft:iron_ingot");
        day("nets", "fish", 5, "minecraft:cod");
        day("words", "cast", 25, "dragon_grimoires:novice_grimoire", "dragon_grimoires");
        day("market", "trade", 6, "minecraft:emerald");
        day("bench", "craft", 3, "minecraft:crafting_table");
        day("litter", "breed", 3, "minecraft:egg");
        day("herd", "tend", 6, "minecraft:shears");
        day("horizon", "explore", 1, "minecraft:compass");
        day("wall", "block", 8, "minecraft:shield");
        day("still", "brew", 6, "minecraft:potion");
        day("glyphs", "enchant", 2, "minecraft:enchanting_table");
        day("craft", "craft_use", 6, "dragon_heroes:golden_rune_1");
        day("combo", "final_blow", 8, "minecraft:golden_sword");
        day("shadow", "sneak", 5, "minecraft:ink_sac");
        day("dawn", "sleep", 1, "minecraft:red_bed");
        day("hush", "echo_silence", 1, "dragon_deep:hush_silk", "dragon_deep");
        day("nocturne", "kill_echo", 8, "dragon_deep:resonant_shard", "dragon_deep");
        day("silver", "aether_barter", 6, "dragon_aether:aether_brick", "dragon_aether");
        day("thaw", "kill_aether", 8, "dragon_aether:ice_blaze_rod", "dragon_aether");
        week("dragon", "kill_dragon", 1, "iceandfire:dragonbone");
        week("giant", "kill_big", 3, "minecraft:netherite_sword");
        week("host", "kill", 150, "minecraft:diamond_sword");
        week("vein", "mine", 90, "minecraft:diamond_pickaxe");
        week("caravan", "trade", 40, "minecraft:emerald_block");
        week("pilgrim", "explore", 6, "minecraft:filled_map");
        week("seals", "seal", 5, "dragon_dungeons:dungeon_key", "dragon_dungeons");
        week("abyss", "dungeon", 1, "dragon_dungeons:dungeon_seeker|minecraft:lodestone", "dragon_dungeons");
        week("bread", "errand", 4, "minecraft:paper", "dragon_realms");
        week("feud", "nemesis", 1, "dragon_heroes:nemesis_trophy");
        week("organ", "echo_organ", 1, "dragon_deep:tuning_fork", "dragon_deep");
        week("noon", "aether_solstice", 1, "dragon_aether:solstice_star", "dragon_aether");
    }

    private Gestas() {
    }

    public static long day(ServerPlayer player) {
        return player.level().getServer().overworld().getOverworldClockTime() / 24000;
    }

    /** What is paid for one. */
    public static int runes(Hero hero, boolean week) {
        return week ? 400 + 60 * Stat.level(hero) : 60 + 12 * Stat.level(hero);
    }

    private static List<Task> draw(ServerPlayer player, boolean week, long seed, int n, List<Task> before) {
        List<Gesta> fit = new ArrayList<>();
        for (Gesta g : ALL.values()) if (g.week == week && (g.mod.isEmpty() || ModList.get().isLoaded(g.mod)) && before.stream().noneMatch(t -> t.id.equals(g.id)) && can(player, g)) fit.add(g);
        Collections.shuffle(fit, new Random(seed * 0x9E3779B97F4A7C15L ^ player.getUUID().getMostSignificantBits() ^ (week ? 31 : 7)));
        return fit.stream().limit(n).map(g -> new Task(g.id, 0)).toList();
    }

    /** Nothing that this hero could not do. */
    private static boolean can(ServerPlayer player, Gesta g) {
        return switch (g.id) {
            case "shadow" -> Traits.vocation(player) == Vocation.ROGUE;
            case "combo" -> java.util.Arrays.stream(Weapon.values()).anyMatch(w -> w.level(player) >= Weapon.FINAL);
            case "feud" -> !Nemesis.all(player.level().getServer()).isEmpty();
            case "words" -> player.getData(Content.MASTERY).containsKey("staff") || Traits.vocation(player) == Vocation.MAGE;
            case "dragon", "abyss" -> Stat.level(Hero.of(player)) >= 25;
            case "hush", "nocturne", "organ" -> Chronicle.of(player).known().contains("echo");
            case "silver", "thaw" -> Chronicle.of(player).known().contains("aether");
            case "noon" -> Chronicle.of(player).known().contains("aether.solstice");
            default -> true;
        };
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 11 || !Hero.of(player).born()) return;
        Log log = player.getData(Content.GESTAS);
        long day = day(player), week = day / WEEK;
        if (log.day == day && log.week == week) return;
        boolean newWeek = log.week != week;
        player.setData(Content.GESTAS, new Log(day, log.day == day ? log.daily : draw(player, false, day, DAILY, log.daily), week, newWeek ? draw(player, true, week, 1, log.weekly) : log.weekly, log.done));
        if (log.day >= 0) player.sendOverlayMessage(Component.translatable("gui." + DragonHeroes.ID + (newWeek ? ".gestas.new.week" : ".gestas.new")).withColor(0xE8C878));
    }

    /** Something was done: the kinds are those of what teaches (see dragonskills.Lesson) and a few more. */
    public static void did(ServerPlayer player, String what, int count) {
        dragonheroes.tale.Tales.did(player, what, count);
        Log log = player.getData(Content.GESTAS);
        if (log.day < 0 || count <= 0 || player.isSpectator()) return;
        int space = what.indexOf(' ');
        String kind = space < 0 ? what : what.substring(0, space);
        List<Task> daily = more(log.daily, kind, count), weekly = more(log.weekly, kind, count);
        if (daily == log.daily && weekly == log.weekly) return;
        int done = finished(log.daily, daily) + finished(log.weekly, weekly);
        player.setData(Content.GESTAS, new Log(log.day, daily, log.week, weekly, log.done + done));
        for (int i = 0; i < daily.size(); i++) if (daily.get(i).done() && !log.daily.get(i).done()) pay(player, daily.get(i).gesta());
        for (int i = 0; i < weekly.size(); i++) if (weekly.get(i).done() && !log.weekly.get(i).done()) pay(player, weekly.get(i).gesta());
        // all three of a day
        if (finished(log.daily, daily) > 0 && daily.stream().allMatch(Task::done)) player.getInventory().placeItemBackInInventory(Growth.thing("dragon_heroes:golden_rune_2"), Prediction.SERVER_ONLY);
        if (done > 0) Title.look(player, false);
    }

    private static int finished(List<Task> before, List<Task> now) {
        int n = 0;
        for (int i = 0; i < now.size(); i++) if (now.get(i).done() && !before.get(i).done()) n++;
        return n;
    }

    private static List<Task> more(List<Task> tasks, String kind, int count) {
        List<Task> all = null;
        for (int i = 0; i < tasks.size(); i++) {
            Task t = tasks.get(i);
            Gesta g = t.gesta();
            if (g == null || t.done() || !g.what.equals(kind)) continue;
            if (all == null) all = new ArrayList<>(tasks);
            all.set(i, new Task(t.id, Math.min(g.need, t.have + count)));
        }
        return all == null ? tasks : List.copyOf(all);
    }

    private static void pay(ServerPlayer player, @Nullable Gesta g) {
        if (g == null) return;
        Runes.prize(player, Math.round(runes(Hero.of(player), g.week) * Dealings.wages(player)));
        Dealings.teach(player, "gesta", g.week ? LEARNT_WEEK : LEARNT);
        if (g.week) player.getInventory().placeItemBackInInventory(Growth.thing("dragon_heroes:golden_rune_3"), Prediction.SERVER_ONLY);
        Payloads.news(player, g.week ? "gesta.week" : "gesta", g.title(), g.icon, g.week ? Chimes.STEP : Chimes.ERRAND);
        Chronicle.learn(player, "gestas");
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || dead instanceof Player || !(dead instanceof Mob)) return;
        ServerPlayer player = event.getSource().getEntity() instanceof ServerPlayer p ? p : Allies.owner(event.getSource().getEntity());
        if (player == null) return;
        if (dead instanceof Enemy) did(player, "kill", 1);
        if (dead.is(EntityTypeTags.UNDEAD)) did(player, "kill_undead", 1);
        if (dead.is(EntityTypeTags.ARTHROPOD)) did(player, "kill_arthropod", 1);
        if (dead instanceof Enemy && level.isDarkOutside() && level.canSeeSky(dead.blockPosition())) did(player, "kill_night", 1);
        if (dead instanceof DragonBaseEntity) did(player, "kill_dragon", 1);
        if (dead instanceof Enemy && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).getNamespace().equals("dragon_deep")) did(player, "kill_echo", 1);
        if (dead instanceof Enemy && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).getNamespace().equals("dragon_aether")) did(player, "kill_aether", 1);
        if (dead.getMaxHealth() >= 150 || dead.is(Tags.EntityTypes.BOSSES)) did(player, "kill_big", 1);
    }
}
