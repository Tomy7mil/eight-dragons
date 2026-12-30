package dragonaether.portal;

import dragonaether.DragonAether;
import dragonaether.block.Ground;
import dragonaether.block.Works;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Looks for firm ground for a new portal, with air above it, away from the liquid and from everything that somebody has built, and puts it there. Where there is none, it stands on a terrace of its own, with a rail around it. */
final class Landing {
    /** half of the ground that must be good: along the frame, and before and behind it */
    private static final int ALONG = 3, DEEP = 3, AIR = 6;

    private Landing() {
    }

    /** At once, whatever it takes. */
    static SnowFrame build(ServerLevel level, BlockPos to, Direction.Axis wide) {
        Search search = new Search(level, to, wide);
        search.go(Long.MAX_VALUE);
        return build(level, search);
    }

    /** Where a search has ended. */
    static SnowFrame build(ServerLevel level, Search search) {
        BlockPos to = search.to;
        // since it was found somebody may have built there
        if (search.best != null && score(level, search.best, to, search.wide, DragonAether.here(level)) < Double.MAX_VALUE) return raise(level, search.best, search.wide, false);
        int y = DragonAether.here(level) ? Math.clamp(to.getY(), level.getSeaLevel() + 9, 118) : Math.max(level.getSeaLevel() + 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING, to.getX(), to.getZ()) + 1);
        return raise(level, new BlockPos(to.getX(), y, to.getZ()), search.wide, true);
    }

    private static BlockPos put(BlockPos at, Direction.Axis wide, int along, int up, int deep) {
        return wide == Direction.Axis.X ? at.offset(along, up, deep) : at.offset(deep, up, along);
    }

    /** How bad a place is, or infinitely bad. The block is the first air over the floor. */
    static double score(ServerLevel level, BlockPos at, BlockPos to, Direction.Axis wide, boolean aether) {
        if (!level.getBlockState(at.below()).is(Ground.NATURAL) || !clear(level.getBlockState(at)) || !clear(level.getBlockState(at.above(3)))) return Double.MAX_VALUE;
        int rough = 0;
        for (int a = -ALONG; a <= ALONG; a++) for (int d = -DEEP; d <= DEEP; d++) {
            for (int y = 1; y < AIR; y++) if (!clear(level.getBlockState(put(at, wide, a, y, d)))) return Double.MAX_VALUE;
            BlockPos low = put(at, wide, a, 0, d);
            BlockState foot = level.getBlockState(low), floor = level.getBlockState(low.below());
            if (!foot.getFluidState().isEmpty() || !floor.getFluidState().isEmpty()) return Double.MAX_VALUE;
            if (!clear(foot)) {
                if (!foot.is(Ground.NATURAL)) return Double.MAX_VALUE;
                rough++;
            } else if (!floor.is(Ground.NATURAL)) {
                BlockState under = level.getBlockState(low.below(2));
                if (!clear(floor) || !under.is(Ground.NATURAL)) return Double.MAX_VALUE;
                rough++;
            }
        }
        if (rough > 16) return Double.MAX_VALUE;
        // no liquid around, and nobody's place
        for (int[] q : new int[][]{{-7, 0}, {7, 0}, {0, -7}, {0, 7}, {5, 5}, {-5, 5}, {5, -5}, {-5, -5}}) for (int y = 1; y >= -3; y--) {
            BlockPos p = at.offset(q[0], y, q[1]);
            if (level.isLoaded(p) && !level.getFluidState(p).isEmpty()) rough += 6;
        }
        if (aether && !level.structureManager().getAllStructuresAt(at).isEmpty()) return Double.MAX_VALUE;
        double dx = at.getX() - to.getX(), dz = at.getZ() - to.getZ();
        return Math.sqrt(dx * dx + dz * dz) + rough * 2 + (aether ? Math.abs(at.getY() - to.getY()) * 0.15 : 0);
    }

    private static boolean clear(BlockState state) {
        return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    /** at: the first air over the floor, in the middle of the lower border of the frame. */
    private static SnowFrame raise(ServerLevel level, BlockPos at, Direction.Axis wide, boolean terrace) {
        int along = terrace ? 5 : ALONG, deep = terrace ? 5 : DEEP;
        BlockState air = Blocks.AIR.defaultBlockState(), ground = (DragonAether.here(level) ? Ground.AETHERRACK.get() : Blocks.SNOW_BLOCK).defaultBlockState(), bricks = Ground.BRICKS.get().defaultBlockState();
        for (int a = -along; a <= along; a++) for (int d = -deep; d <= deep; d++) {
            BlockPos floor = put(at, wide, a, -1, d);
            BlockState there = level.getBlockState(floor);
            boolean rim = terrace && (Math.abs(a) == along || Math.abs(d) == deep), corner = Math.abs(a) == along && Math.abs(d) == deep;
            if (terrace || clear(there)) level.setBlock(floor, terrace ? bricks : ground, Block.UPDATE_ALL);
            for (int y = 0; y < AIR; y++) if (!level.getBlockState(floor.above(y + 1)).isAir()) level.setBlock(floor.above(y + 1), air, Block.UPDATE_CLIENTS);
            if (rim) level.setBlock(floor.above(), Ground.BRICK_WALL.get().defaultBlockState(), Block.UPDATE_ALL);
            if (terrace && corner) level.setBlock(floor.above(2), Works.LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, false), Block.UPDATE_ALL);
        }
        if (terrace) for (int a = -along; a <= along; a++) for (int d = -deep; d <= deep; d++) if (Math.abs(a) == along || Math.abs(d) == deep) {
            BlockPos p = put(at, wide, a, 0, d);
            level.setBlock(p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p), Block.UPDATE_ALL);
        }
        SnowFrame frame = new SnowFrame(put(at, wide, -1, 1, 0), wide, 2, 3);
        for (BlockPos p : frame.border(true)) level.setBlock(p, Works.ETERNAL_ICE.get().defaultBlockState(), Block.UPDATE_ALL);
        // a step up to the light on both sides, so that beasts get in too
        for (int side : new int[]{-1, 1}) for (int a = -1; a <= 0; a++) {
            BlockPos step = put(at, wide, a, 0, side);
            if (clear(level.getBlockState(step))) level.setBlock(step, terrace ? bricks : ground, Block.UPDATE_ALL);
        }
        frame.light(level);
        return frame;
    }
}
