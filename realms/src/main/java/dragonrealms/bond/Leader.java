package dragonrealms.bond;

import dragonheroes.Dealings;
import net.minecraft.server.level.ServerPlayer;

/** What the skill of leading people gives, if there is a skill tree: each rank makes the band stronger, and two of them make room for one more. */
final class Leader {
    private Leader() {
    }

    /** share of damage that they do on top */
    static float might(ServerPlayer player) {
        return Dealings.percent(player, "leader");
    }

    /** share of damage that they do not take */
    static float guard(ServerPlayer player) {
        return Math.min(0.4F, Dealings.rank(player, "leader") * 0.04F);
    }

    static int room(ServerPlayer player) {
        int rank = Dealings.rank(player, "leader");
        return BondConfig.BAND.get() + (rank >= 3 ? 1 : 0) + (rank >= 6 ? 1 : 0);
    }

    static void teach(ServerPlayer player, String kind, float much) {
        Dealings.teach(player, kind, much);
    }
}
