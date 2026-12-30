package dragonheroes;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** What is in the blood of every lineage: attributes here, the rest in {@link Blood}. */
public final class Traits {
    private static final Map<Race, List<Boost>> BOOSTS = new EnumMap<>(Race.class);

    static {
        put(Race.HUMAN);
        put(Race.ELF, Boost.add("max_health", -4), Boost.base("movement_speed", 0.05), Boost.add("entity_interaction_range", 0.25));
        put(Race.DWARF, Boost.base("block_break_speed", 0.2), Boost.add("armor", 2), Boost.base("burning_time", -0.3), Boost.base("movement_speed", -0.06), Boost.add("block_interaction_range", -0.4));
        put(Race.ORC, Boost.total("attack_damage", 0.12), Boost.add("max_health", 4), Boost.add("knockback_resistance", 0.1));
        spells(Race.ORC, -0.2);
        put(Race.DRAGONBORN, Boost.add("armor", 2), Boost.total("attack_damage", 0.05), Boost.base("burning_time", -0.5));
        put(Race.FELINE, Boost.add("max_health", -2), Boost.base("jump_strength", 0.2), Boost.add("safe_fall_distance", 3), Boost.base("fall_damage_multiplier", -0.6), Boost.base("sneaking_speed", 0.5),
                Boost.base("movement_speed", 0.04), Boost.base("neoforge:swim_speed", -0.35));
        put(Race.LYCAN, Boost.add("max_health", 2), Boost.base("movement_speed", 0.03));
        put(Race.TIEFLING, Boost.add("dragon_grimoires:max_mana", 20), Boost.base("burning_time", -0.7));
        spells(Race.TIEFLING, 0.1);
        put(Race.TRITON, Boost.base("neoforge:swim_speed", 0.7), Boost.add("submerged_mining_speed", 0.8), Boost.add("water_movement_efficiency", 0.6), Boost.add("oxygen_bonus", 100));
        put(Race.FAE, Boost.add("max_health", -6), Boost.add("dragon_grimoires:max_mana", 40), Boost.add("dragon_grimoires:mana_regen", 1.5), Boost.base("fall_damage_multiplier", -0.9), Boost.total("attack_damage", -0.1));
        put(Race.REVENANT, Boost.add("oxygen_bonus", 60), Boost.add("armor", 1));
        put(Race.STONEKIN, Boost.add("armor", 5), Boost.add("max_health", 4), Boost.add("knockback_resistance", 0.4), Boost.base("movement_speed", -0.1), Boost.base("attack_speed", -0.08), Boost.base("neoforge:swim_speed", -0.5),
                Boost.base("jump_strength", -0.04));
    }

    private Traits() {
    }

    private static void put(Race race, Boost... boosts) {
        List<Boost> all = new ArrayList<>(List.of(boosts));
        if (race.scale != 1) all.add(Boost.base("scale", race.scale - 1));
        BOOSTS.put(race, all);
    }

    private static void spells(Race race, double amount) {
        BOOSTS.get(race).addAll(List.of(Boost.spells(amount)));
    }

    public static List<Boost> of(Race race) {
        return BOOSTS.get(race);
    }

    /** The lineage of somebody, or null while it has not been chosen. */
    @Nullable
    public static Race race(Player player) {
        Hero hero = Hero.of(player);
        return hero.born() ? hero.look().race() : null;
    }

    @Nullable
    public static Vocation vocation(Player player) {
        Hero hero = Hero.of(player);
        return hero.born() ? Vocation.byId(hero.vocation()) : null;
    }
}
