package dragonrealms.bond;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** The houses of players. */
final class Hearths {
    /** blocks around the hearth that count as home */
    static final int WIDE = 24;

    private Hearths() {
    }

    /** Whether that point is at the home of a player. */
    static boolean at(ServerPlayer player, BlockPos at) {
        GlobalPos home = Bonds.of(player).hearth(player.getUUID());
        return home != null && home.dimension().equals(player.level().dimension()) && home.pos().closerThan(at, WIDE);
    }

    /** Whether that point is at the home of the one whom they go with. */
    static boolean own(@Nullable Soul soul, ServerLevel level, BlockPos at) {
        if (soul == null || soul.owner == null) return false;
        if (soul.house != null && soul.house.dimension().equals(level.dimension()) && soul.house.pos().closerThan(at, WIDE)) return true;
        GlobalPos home = Bonds.of(level.getServer()).hearth(soul.owner);
        return home != null && home.dimension().equals(level.dimension()) && home.pos().closerThan(at, WIDE);
    }
}
