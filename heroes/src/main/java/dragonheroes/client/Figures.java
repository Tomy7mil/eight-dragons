package dragonheroes.client;

import dragonheroes.Blood;
import dragonheroes.Boost;
import dragonheroes.DragonHeroes;
import dragonheroes.Hero;
import dragonheroes.Race;
import dragonheroes.Stat;
import dragonheroes.Traits;
import dragonheroes.Vocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** The numbers of the sheet, now and with the points that are about to be bought. */
final class Figures {
    /** @param after same as now if nothing would change */
    record Line(String group, Component name, String now, String after) {
        boolean changes() {
            return !this.now.equals(this.after);
        }
    }

    private Figures() {
    }

    /** What an attribute would be with other stats: the server does the same sums. */
    static double value(Player player, String attribute, Hero hero) {
        var holder = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse(attribute));
        if (holder.isEmpty()) return 0;
        AttributeInstance instance = player.getAttribute(holder.get());
        if (instance == null) return 0;
        double value = instance.getBaseValue(), base = 1, total = 1;
        List<AttributeModifier> all = new ArrayList<>(instance.getModifiers());
        all.removeIf(m -> m.id().getNamespace().equals(DragonHeroes.ID) && m.id().getPath().startsWith("stat/"));
        for (Stat stat : Stat.values()) for (Boost boost : stat.boosts)
            if (boost.attribute().equals(Identifier.parse(attribute))) all.add(new AttributeModifier(DragonHeroes.id("stat/" + stat.id()), boost.amount() * stat.worth(hero), boost.operation()));
        for (AttributeModifier m : all) if (m.operation() == Operation.ADD_VALUE) value += m.amount();
        for (AttributeModifier m : all) {
            if (m.operation() == Operation.ADD_MULTIPLIED_BASE) base += m.amount();
            if (m.operation() == Operation.ADD_MULTIPLIED_TOTAL) total *= 1 + m.amount();
        }
        return holder.get().value().sanitizeValue(value * base * total);
    }

    static boolean exists(String attribute) {
        return BuiltInRegistries.ATTRIBUTE.get(Identifier.parse(attribute)).isPresent();
    }

    private static String number(double value, int digits) {
        String s = String.format(Locale.ROOT, "%." + digits + "f", value);
        return digits > 0 && s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
    }

    private static String percent(double share) {
        long p = Math.round(share * 100);
        return (p > 0 ? "+" : "") + p + " %";
    }

    static List<Line> of(Player player, Hero now, Hero then) {
        List<Line> all = new ArrayList<>();
        class Add {
            void line(String group, String name, Function<Hero, String> f) {
                all.add(new Line(group, Ui.text(name), f.apply(now), f.apply(then)));
            }
        }
        Add add = new Add();
        boolean magic = exists("dragon_grimoires:max_mana");
        Race race = now.look().race();
        Vocation vocation = Traits.vocation(player);
        add.line("body", "health", h -> number(value(player, "max_health", h), 1));
        if (magic) add.line("body", "mana", h -> number(value(player, "dragon_grimoires:max_mana", h), 0));
        if (magic) add.line("body", "mana_regen", h -> number(value(player, "dragon_grimoires:mana_regen", h), 1));
        add.line("body", "speed", h -> percent(value(player, "movement_speed", h) / 0.1 / (player.isSprinting() ? 1.3 : 1) - 1));
        add.line("body", "hunger", h -> percent((1 - Stat.ENDURANCE.worth(h) * Stat.STAMINA) * hungry(race) - 1));
        add.line("attack", "damage", h -> number(value(player, "attack_damage", h), 1));
        add.line("attack", "attack_speed", h -> number(value(player, "attack_speed", h), 2));
        add.line("attack", "arrows", h -> percent((1 + Stat.DEXTERITY.worth(h) * Stat.ARROWS) * (race == Race.ELF ? 1.12 : 1) * (vocation == Vocation.ARCHER ? 1.08 : 1) * (exists("dragon_arsenal:arrow_damage") ? value(player, "dragon_arsenal:arrow_damage", h) : 1) - 1));
        add.line("attack", "critical", h -> Math.round(Math.max(0, Stat.ARCANE.worth(h) * Stat.CRITICAL) * 100) + " %");
        if (magic) add.line("attack", "spells", h -> percent(value(player, "dragon_grimoires:arcane_power", h) - 1));
        add.line("defence", "armor", h -> number(value(player, "armor", h), 1));
        add.line("defence", "toughness", h -> number(value(player, "armor_toughness", h), 1));
        add.line("defence", "ward", h -> percent(Stat.FAITH.worth(h) * Stat.WARD));
        add.line("defence", "knockback", h -> percent(value(player, "knockback_resistance", h)));
        add.line("defence", "healing", h -> percent((1 + Stat.FAITH.worth(h) * Stat.MENDING) * (race == Race.TIEFLING ? 0.85 : race == Race.REVENANT ? 0.8 : 1) - 1));
        add.line("body", "mining", h -> percent(value(player, "block_break_speed", h) - 1));
        add.line("body", "luck", h -> number(value(player, "luck", h), 1));
        return all;
    }

    private static double hungry(Race race) {
        return race == Race.REVENANT ? 0.5 : race == Race.DRAGONBORN || race == Race.ORC ? 1.2 : 1;
    }
}
