package dragonheroes;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** What runes make better. Everybody has around ten of each; what is above counts for, and what is below against. */
public enum Stat {
    VIGOR(0xE8504A, Boost.add("max_health", 0.5)),
    MIND(0x5A9AF0, Boost.add("dragon_grimoires:max_mana", 4), Boost.add("dragon_grimoires:mana_regen", 0.08)),
    ENDURANCE(0x6AC86A, Boost.add("armor", 0.2), Boost.add("armor_toughness", 0.05), Boost.add("knockback_resistance", 0.01)),
    STRENGTH(0xE88A3A, Boost.total("attack_damage", 0.015), Boost.base("block_break_speed", 0.01)),
    DEXTERITY(0xF0D050, Boost.base("attack_speed", 0.01), Boost.base("movement_speed", 0.009)),
    INTELLIGENCE(0x8A7AF8, Boost.spells(0.015)),
    FAITH(0xF8E8A8),
    ARCANE(0xC86AE8, Boost.add("luck", 0.06));

    public static final int START = 10, MOST = 60, SOFT = 40;
    /** Resistance to magic, what heals and harm to the undead for each point of faith; less hunger for each of endurance; critical hits and runes for each of arcane; arrows for each of dexterity. */
    public static final float WARD = 0.008F, MENDING = 0.015F, HOLY = 0.01F, STAMINA = 0.015F, CRITICAL = 0.006F, FORTUNE = 0.015F, ARROWS = 0.015F;

    public final int color;
    public final List<Boost> boosts;

    Stat(int color, Boost... boosts) {
        this.color = color;
        this.boosts = Arrays.asList(boosts);
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("stat." + DragonHeroes.ID + "." + this.id());
    }

    public Component description() {
        return Component.translatable("stat." + DragonHeroes.ID + "." + this.id() + ".desc");
    }

    /** What each point gives, with its numbers. */
    public Component each() {
        return Component.translatable("stat." + DragonHeroes.ID + "." + this.id() + ".each");
    }

    public Identifier icon() {
        return DragonHeroes.id("textures/gui/stat/" + this.id() + ".png");
    }

    /** Points as shown: those of the vocation and those bought. */
    public int of(Hero hero) {
        return Math.min(MOST, base(hero.vocation(), this) + hero.bought(this.ordinal()));
    }

    public static int base(String vocation, Stat stat) {
        Vocation v = Vocation.byId(vocation);
        return v == null ? START : v.start[stat.ordinal()];
    }

    /** How far from ordinary, with half the effect after {@link #SOFT}. */
    public static float worth(int points) {
        return (points <= SOFT ? points : SOFT + (points - SOFT) / 2F) - START;
    }

    public float worth(Hero hero) {
        return hero.born() ? worth(this.of(hero)) : 0;
    }

    public static int level(Hero hero) {
        return 1 + hero.stats().stream().mapToInt(Integer::intValue).sum();
    }

    /** Runes from a level to the next. */
    public static int price(int level) {
        return Math.round(24 + 7 * level + 0.32F * level * level);
    }

    static Stream<Stat> all() {
        return Arrays.stream(values());
    }
}
