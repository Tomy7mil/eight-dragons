package dragonrealms.people;

import dragonheroes.Hero;
import dragonheroes.Race;
import dragonheroes.Stat;
import dragonheroes.Traits;
import dragonheroes.Vocation;
import dragonrealms.realm.Realms;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** How good a player is with words, with a hard look or with a joke, and against whom. All between 0 and 1. */
public final class Wit {
    private Wit() {
    }

    private static float worth(ServerPlayer player, Stat stat) {
        return stat.worth(Hero.of(player));
    }

    private static float limit(double chance) {
        return (float) Math.clamp(chance, 0.05, 0.95);
    }

    public static float persuade(ServerPlayer player, Citizen who) {
        double c = 0.38 + worth(player, Stat.INTELLIGENCE) * 0.008 + worth(player, Stat.FAITH) * 0.006 + Minds.liking(player, who) * 0.003 + Minds.mood(who) * 0.001;
        if (Hero.of(player).born() && Traits.race(player) == who.race()) c += 0.06;
        if (Minds.is(who, Trait.SUSPICIOUS)) c -= 0.14;
        if (Minds.is(who, Trait.KIND) || Minds.is(who, Trait.CURIOUS)) c += 0.08;
        return limit(c);
    }

    /** With the arms that show: a sword on the belt and good armour say half of it. */
    public static float scare(ServerPlayer player, Citizen who) {
        double c = 0.28 + worth(player, Stat.STRENGTH) * 0.01 + Math.min(0.2, player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.013) + Math.min(0.12, player.getArmorValue() * 0.006);
        if (who.realm() != null && Realms.of(player.level()).standing(who.realm(), player).regard() < -30) c += 0.1;
        Race race = Traits.race(player);
        if (race == Race.ORC || race == Race.DRAGONBORN || race == Race.REVENANT || race == Race.LYCAN) c += 0.07;
        if (Traits.vocation(player) == Vocation.WARRIOR) c += 0.06;
        if (Minds.is(who, Trait.BRAVE)) c -= 0.2;
        if (Minds.is(who, Trait.SHY)) c += 0.18;
        if (who.job().fights) c -= 0.25;
        return limit(c);
    }

    public static float amuse(ServerPlayer player, Citizen who) {
        double c = 0.42 + worth(player, Stat.ARCANE) * 0.007 + worth(player, Stat.DEXTERITY) * 0.004 + Minds.mood(who) * 0.002;
        if (Minds.is(who, Trait.CHEERFUL)) c += 0.22;
        if (Minds.is(who, Trait.GRUMPY)) c -= 0.2;
        return limit(c);
    }

    public static boolean roll(Citizen who, float chance) {
        return who.getRandom().nextFloat() < chance;
    }

    /** "60 %", to be written beside the option */
    public static Component odds(float chance) {
        return Component.translatable("talk.dragon_realms.odds", Math.round(chance * 100));
    }
}
