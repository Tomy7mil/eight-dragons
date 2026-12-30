package dragonheroes;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** One of three may be chosen every ten levels. What is no attribute is in {@link Talents}. */
public enum Talent {
    GIANT_BLOOD(0xE8504A, Boost.add("max_health", 6)),
    FEATHER(0xBFE4F0, Boost.base("fall_damage_multiplier", -0.7), Boost.base("jump_strength", 0.1)),
    LONG_ROAD(0x9AC870, Boost.base("movement_speed", 0.07)),
    BERSERK(0xF0523E),
    GLASS(0x9AE8F8),
    BULWARK(0xA9BCD8),
    FEAST_OF_WAR(0xC83A4A),
    PHOENIX(0xFF9A30),
    TREASURE_NOSE(0xF0C850, Boost.add("luck", 1.5)),
    RUNE_EATER(0xFFCF50),
    KEEN_MIND(0x9A86FF),
    EAGLE(0xF0CC48),
    DUELIST(0xD8DCE8),
    CROWD_BREAKER(0xE88A3A),
    HEALER(0x8AE08A),
    SALAMANDER(0xF07030, Boost.base("burning_time", -0.6)),
    WINTER_BORN(0x8AC8F0),
    NIGHT_CHILD(0x6A6AD8),
    SUN_CHILD(0xFFE070),
    SEA_LEGS(0x3AB8C8, Boost.base("neoforge:swim_speed", 0.4), Boost.add("oxygen_bonus", 2), Boost.add("water_movement_efficiency", 0.3)),
    HUNTER_RUSH(0x6AC86A),
    MANA_FONT(0x5A9AF0, Boost.add("dragon_grimoires:max_mana", 40), Boost.add("dragon_grimoires:mana_regen", 1)),
    ARCANE_WORD(0xB85AF8, Boost.spells(0.1)),
    ROOTED(0x9A7A50, Boost.add("knockback_resistance", 0.3), Boost.add("armor", 2)),
    QUICK_WRIST(0xF0D050, Boost.base("attack_speed", 0.1)),
    LONG_ARM(0xD8A878, Boost.add("entity_interaction_range", 0.5), Boost.add("block_interaction_range", 1)),
    DRAGON_BANE(0xF05A3A),
    GRAVE_BANE(0x6AE8C8),
    CAMEL(0xD8B048),
    HOURGLASS(0xE8B04A),
    SOFT_STEP(0x8A8AA8),
    THORNS(0x5AAA4A);

    public final int color;
    final List<Boost> boosts;

    Talent(int color, Boost... boosts) {
        this.color = color;
        this.boosts = List.of(boosts);
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Talent byId(String id) {
        for (Talent talent : values()) if (talent.id().equals(id)) return talent;
        return null;
    }

    public MutableComponent title() {
        return Component.translatable("talent." + DragonHeroes.ID + "." + this.id());
    }

    public MutableComponent description() {
        return Component.translatable("talent." + DragonHeroes.ID + "." + this.id() + ".desc");
    }

    public Identifier icon() {
        return DragonHeroes.id("textures/gui/talent/" + this.id() + ".png");
    }
}
