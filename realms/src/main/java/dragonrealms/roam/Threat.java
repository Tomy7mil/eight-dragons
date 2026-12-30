package dragonrealms.roam;

import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonrealms.bond.Bonds;
import dragonrealms.bond.Soul;
import dragonrealms.saga.Sagas;
import net.minecraft.server.level.ServerPlayer;

/** Who would win: so that nobody attacks somebody who could not stand it, nor somebody who would eat them alive. All in levels of a person. */
final class Threat {
    private Threat() {
    }

    /** What a player is worth alone: with how they have grown, and what they wear. */
    static int of(ServerPlayer player) {
        return Math.clamp(2 + Stat.level(Hero.of(player)) / 3 + player.getArmorValue() / 3 + (int) (player.getMaxHealth() - 20) / 6, 2, 60);
    }

    /** With all who are there on the same side. */
    static float side(ServerPlayer player) {
        float sum = of(player);
        for (Soul soul : Bonds.of(player).band(player.getUUID())) if (soul.body != null && !soul.body.entity().isRemoved() && soul.body.entity().distanceToSqr(player) < 900) sum += 0.6F * Sagas.of(player.level().getServer()).of(soul.id, soul.guise).level();
        for (ServerPlayer other : player.level().players()) if (other != player && !other.isSpectator() && other.distanceToSqr(player) < 900) sum += of(other);
        return sum;
    }

    static int of(ServerPlayer seen, Soul soul) {
        return Sagas.of(seen.level().getServer()).of(soul.id, soul.guise).level();
    }

    /** Each one more counts a little less: they stand in each other's way. */
    static float of(ServerPlayer seen, Party party) {
        float sum = 0;
        int i = 0;
        for (Soul soul : party.folk) if (soul.down == 0) sum += of(seen, soul) * (i++ == 0 ? 1 : 0.7F);
        return Math.max(1, sum);
    }

}
