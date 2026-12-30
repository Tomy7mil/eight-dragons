package dragonheroes;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** Names that deeds give, shown over the head. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public enum Title {
    NEWCOMER(0xB8B0A0, 0, Boost.add("luck", 0.5)),
    VETERAN(0xC0C8D4, 20, Boost.add("max_health", 2)), RUNE_LORD(0xF0C850, 50, Boost.total("attack_damage", 0.03)), RUNE_CHOSEN(0xFFF0B0, 100, Boost.add("max_health", 4)),
    VILLAGE_HERO(0x6AC86A, "minecraft:adventure/hero_of_the_village", Boost.add("armor", 1.5)), END_LIBERATOR(0xC86AE8, "minecraft:end/kill_dragon", Boost.base("jump_strength", 0.1), Boost.add("safe_fall_distance", 3)),
    DRAGON_SLAYER(0xF05A3A, "iceandfire:iceandfire/kill_if_dragon", Boost.total("attack_damage", 0.04)), EGG_KEEPER(0xF0B04A, "iceandfire:iceandfire/dragon_egg", Boost.base("burning_time", -0.3)),
    STONE_EYES(0x9AC870, "iceandfire:iceandfire/gorgon_head", Boost.add("armor_toughness", 1.5)),
    SEA_TERROR(0x3AA8E8, "iceandfire:iceandfire/kill_sea_serpent", Boost.base("neoforge:swim_speed", 0.25)), HYDRA_BANE(0x7AC84A, "iceandfire:iceandfire/kill_hydra", Boost.add("max_health", 3)),
    CLIMBER(0xD8D0C0, "dragon_dungeons:tenth_floor", Boost.add("safe_fall_distance", 4)), TOWER_LORD(0xF0C850, "dragon_dungeons:colossus_tower", Boost.add("armor", 2)),
    GRAVE_WALKER(0x6AE8C8, "dragon_dungeons:catacombs", Boost.add("knockback_resistance", 0.1)),
    VOID_VOICE(0xB85AF8, "dragon_dungeons:void_spire", Boost.spells(0.05)), FEARLESS(0xF05A3A, "dragon_dungeons:rank_three", Boost.total("attack_damage", 0.05)),
    CHALLENGER(0xE8B04A, "olympus_wrath:first", Boost.base("attack_speed", 0.04)), LABYRINTH_CHILD(0xC98A48, "olympus_wrath:minotaur", Boost.base("movement_speed", 0.04)),
    GOD_SLAYER(0xFFD23C, "olympus_wrath:zeus", Boost.total("attack_damage", 0.06)), TIME_BREAKER(0xE8C870, "olympus_wrath:kronos", Boost.base("attack_speed", 0.08)),
    OLYMPUS_LEGEND(0xFFF0B0, "olympus_wrath:all", Boost.add("max_health", 6)),
    MAP_READER(0xD8A84A, "dragon_dungeons:treasure", Boost.add("luck", 1)), RED_WITNESS(0xD83A3A, "dragon_dungeons:red_moon", Boost.total("attack_damage", 0.03)),
    LEGEND_BEARER(0xF0903A, "dragon_relics:legendary", Boost.add("luck", 1)), COLLECTOR(0xA88AF8, "dragon_relics:full_set", Boost.add("dragon_grimoires:max_mana", 30)),
    WEAPON_MASTER(0xD8DCE8, p -> weapons(p, Weapon.MOST) >= 1, Boost.total("attack_damage", 0.05)), ARMS_SCHOLAR(0xA9BCD8, p -> weapons(p, Weapon.FINAL) >= 3, Boost.base("attack_speed", 0.05)),
    AVENGER(0xE8504A, p -> p.getData(Content.FEUDS) >= 1, Boost.total("attack_damage", 0.03)), HEADHUNTER(0xC83A4A, p -> p.getData(Content.FEUDS) >= 5, Boost.add("max_health", 4)),
    QUEST_KNIGHT(0xE8C878, p -> p.getData(Content.GESTAS).done() >= 25, Boost.base("movement_speed", 0.04)), LIVING_SAGA(0xFFE9B0, p -> p.getData(Content.GESTAS).done() >= 100, Boost.add("luck", 2)),
    CHRONICLER(0xC8B088, p -> Chronicle.written(p) >= 50, Boost.base("movement_speed", 0.05)), LORE_KEEPER(0xB8A0F8, p -> Chronicle.written(p) >= 100, Boost.spells(0.06)),
    BEAST_SAGE(0xEC74B8, p -> Chronicle.chapters().stream().flatMap(c -> c.entries().stream()).filter(e -> Bestiary.tier(e, Chronicle.of(p).kills().getOrDefault(e.id(), 0)) >= 3).count() >= 5, Boost.add("armor", 2)),
    PATHWALKER(0x9A86FF, p -> Dealings.path(p) >= 60, Boost.add("max_health", 2)), PATHMASTER(0xFFD27A, p -> Dealings.path(p) >= 200, Boost.total("attack_damage", 0.05), Boost.base("attack_speed", 0.05)),
    ALL_EARS(0x7FE8E0, "dragon_deep:voices", Boost.add("sneaking_speed", 0.12)), SHE_SLEEPS(0x3CC8C0, "dragon_deep:hondura", Boost.add("max_health", 4)),
    SILVER_TONGUE(0xD4DCE8, "dragon_aether:barter", Boost.add("luck", 0.5)), MIDDAY(0xFFE27A, "dragon_aether:solstice", Boost.total("attack_damage", 0.04), Boost.add("max_health", 2)),
    BREAD_BEARER(0xA8C4D8, "olympus_wrath:garm", Boost.add("armor", 1.5)), SHAPE_READER(0xE08A4A, "olympus_wrath:loki", Boost.base("movement_speed", 0.05)), HAMMER_FRIEND(0xE8C060, "olympus_wrath:thor", Boost.add("knockback_resistance", 0.1), Boost.total("attack_damage", 0.03)),
    GUEST_OF_ODIN(0x9CB8DC, "olympus_wrath:odin", Boost.spells(0.06)), NORTH_SAGA(0xDCE8F4, "olympus_wrath:north_all", Boost.add("max_health", 6)),
    ELEVEN_PAST(0xFFE9A8, p -> dragonheroes.tale.Tale.of(p).done().contains("home"), Boost.add("max_health", 4), Boost.add("luck", 1)),
    DOOR_SHUT(0xE8EEFF, "dragon_void:end", Boost.total("attack_damage", 0.06), Boost.add("max_health", 6));

    public final int color;
    private final int level;
    @Nullable
    private final Identifier deed;
    @Nullable
    private final Predicate<ServerPlayer> test;
    /** what it gives while it is worn */
    public final List<Boost> boosts;

    Title(int color, int level, Boost... boosts) {
        this(color, level, null, null, boosts);
    }

    Title(int color, String deed, Boost... boosts) {
        this(color, 0, Identifier.parse(deed), null, boosts);
    }

    Title(int color, Predicate<ServerPlayer> test, Boost... boosts) {
        this(color, 0, null, test, boosts);
    }

    Title(int color, int level, @Nullable Identifier deed, @Nullable Predicate<ServerPlayer> test, Boost[] boosts) {
        this.color = color;
        this.level = level;
        this.deed = deed;
        this.test = test;
        this.boosts = List.of(boosts);
    }

    private static int weapons(ServerPlayer player, int level) {
        int n = 0;
        for (Weapon weapon : Weapon.values()) if (weapon.level(player) >= level) n++;
        return n;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Title byId(String id) {
        for (Title title : values()) if (title.id().equals(id)) return title;
        return null;
    }

    public MutableComponent title() {
        return Component.translatable("title." + DragonHeroes.ID + "." + this.id()).withColor(this.color);
    }

    /** how it is won */
    public Component hint() {
        return Component.translatable("title." + DragonHeroes.ID + "." + this.id() + ".hint");
    }

    private boolean earned(ServerPlayer player) {
        if (this.test != null) return this.test.test(player);
        if (this.deed == null) return Stat.level(Hero.of(player)) >= this.level;
        var advancement = player.level().getServer().getAdvancements().get(this.deed);
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    /** Some of them come with time, not with a deed. */
    @SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 200 == 170) look(player, false);
    }

    public static void look(ServerPlayer player, boolean quiet) {
        List<String> had = player.getData(Content.TITLES), now = new ArrayList<>(had);
        for (Title title : values()) {
            if (had.contains(title.id()) || !title.earned(player)) continue;
            now.add(title.id());
            // those of the Path come without a word, like its levels
            if (quiet || title == NEWCOMER || title == PATHWALKER || title == PATHMASTER) continue;
            Payloads.news(player, "title", title.title(), "minecraft:name_tag", Chimes.TRUST_UP);
            player.sendSystemMessage(Component.translatable("message." + DragonHeroes.ID + ".title", title.title()));
        }
        if (now.size() != had.size()) player.setData(Content.TITLES, List.copyOf(now));
    }

    static void wear(ServerPlayer player, String id) {
        if (id.isEmpty() || player.getData(Content.TITLES).contains(id)) player.setData(Content.HERO, Hero.of(player).withTitle(id));
    }

    @SubscribeEvent
    public static void onDeed(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) look(player, false);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) look(player, true);
    }
}
