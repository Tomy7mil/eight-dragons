package dragonaether.portal;

import dragonaether.DragonAether;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Looks through the columns around a place for the best ground for a door, as long as it is allowed to at a time: what is close by first, and only if there is nothing, what is farther away. */
final class Search {
    private static final int CLOSE = 16, FAR = 36;
    private final ServerLevel level;
    final BlockPos to;
    final Direction.Axis wide;
    private final List<BlockPos> columns = new ArrayList<>();
    private int at, close;
    private double least = Double.MAX_VALUE;
    @Nullable BlockPos best;

    Search(ServerLevel level, BlockPos to, Direction.Axis wide) {
        this.level = level;
        this.to = to;
        this.wide = wide;
        for (int x = -FAR; x <= FAR; x += 2) for (int z = -FAR; z <= FAR; z += 2) if (level.getWorldBorder().isWithinBounds(to.offset(x, 0, z))) this.columns.add(new BlockPos(to.getX() + x, 0, to.getZ() + z));
        this.columns.sort(Comparator.comparingInt(p -> Math.max(Math.abs(p.getX() - to.getX()), Math.abs(p.getZ() - to.getZ()))));
        while (this.close < this.columns.size() && Math.max(Math.abs(this.columns.get(this.close).getX() - to.getX()), Math.abs(this.columns.get(this.close).getZ() - to.getZ())) <= CLOSE) this.close++;
    }

    /** @param until when it has to stop for now, on the clock of nanoseconds @return whether it is done */
    boolean go(long until) {
        while (this.at < this.columns.size() && (this.at < this.close || this.best == null)) {
            this.look(this.columns.get(this.at++));
            if (System.nanoTime() > until) break;
        }
        return this.at >= this.columns.size() || this.at >= this.close && this.best != null;
    }

    private void look(BlockPos column) {
        boolean aether = DragonAether.here(this.level);
        if (aether) for (int y = 148; y > this.level.getSeaLevel(); y--) this.weigh(column.atY(y), true);
        else {
            this.level.getChunk(column.getX() >> 4, column.getZ() >> 4);
            this.weigh(column.atY(this.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ())), false);
        }
    }

    private void weigh(BlockPos at, boolean aether) {
        double s = Landing.score(this.level, at, this.to, this.wide, aether);
        if (s >= this.least) return;
        this.least = s;
        this.best = at;
    }
}
