package dragonrealms.build;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Whose things are. */
public final class Property {
    private Property() {
    }

    /** A container that belongs to the people of a place: it was there when the world was made. */
    public static boolean owned(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockEntity box = level.getBlockEntity(pos);
        return box != null && box.getData(Builds.OWNED);
    }
}
