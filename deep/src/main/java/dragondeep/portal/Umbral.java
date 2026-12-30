package dragondeep.portal;

import dragondeep.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The place on the other side of a door: a floor of stone and felt, lamps, a bell under which no noise counts, and the way back. It is put on firm ground, never over water and never into a building. */
public final class Umbral {
    public static final int WIDTH = 22, HEIGHT = 8;
    /** half of the floor, and how far it goes behind and in front of the frame */
    private static final int HALF = 14, BACK = 4, FRONT = 15;

    private Umbral() {
    }

    /** Looks for a place, builds it, and says where its frame is. Its front looks towards positive x or z. */
    static Frame build(ServerLevel level, BlockPos near, Direction.Axis wide) {
        BlockPos at = site(level, near);
        Frame frame = new Frame(wide == Direction.Axis.X ? at.offset(-WIDTH / 2, 0, 0) : at.offset(0, 0, -WIDTH / 2), wide, WIDTH, HEIGHT);
        ChunkPos.rangeClosed(ChunkPos.containing(at.offset(-20, 0, -20)), ChunkPos.containing(at.offset(20, 0, 20))).forEach(c -> level.getChunk(c.x(), c.z()));
        raise(level, at, wide);
        frame.fill(level);
        return frame;
    }

    private static int floor(NoiseColumn column, int sea) {
        int air = 0;
        for (int y = 150; y > sea; y--) {
            BlockState s = column.getBlockForIndex(y - column.minBlockY());
            if (s != NoiseColumn.SOLID && s.isAir()) air++;
            else if (air >= 24 && s == NoiseColumn.SOLID) return y;
            else air = 0;
        }
        return Integer.MIN_VALUE;
    }

    /** Whether something of the old people stands there or close by, with those who keep it. */
    private static boolean built(ServerLevel level, BlockPos at) {
        for (int a = -32; a <= 32; a += 32) for (int b = -32; b <= 32; b += 32) if (!level.structureManager().getAllStructuresAt(at.offset(a, 0, b)).isEmpty()) return true;
        return false;
    }

    /** Whether the land lies open before the yard: the front looks to where z grows. */
    private static boolean view(ServerLevel level, BlockPos at, int sea) {
        var generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        for (int far : new int[]{18, 25, 33}) for (int side : new int[]{-7, 0, 7}) {
            NoiseColumn column = generator.getBaseColumn(at.getX() + side, at.getZ() + far, level, random);
            for (int up = 3; up <= 12; up += 3) {
                BlockState s = column.getBlockForIndex(at.getY() + up - column.minBlockY());
                if (s == NoiseColumn.SOLID || !s.isAir()) return false;
            }
        }
        return true;
    }

    private static BlockPos site(ServerLevel level, BlockPos near) {
        var generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        int sea = generator.getSeaLevel();
        BlockPos some = null, blind = null;
        int tried = 0;
        for (int ring = 0; ring <= 20; ring++) for (int i = -ring; i <= ring; i++) for (int j = -ring; j <= ring; j++) {
            if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
            int x = near.getX() + i * 20, z = near.getZ() + j * 20, least = Integer.MAX_VALUE, most = Integer.MIN_VALUE, sum = 0;
            for (int k = 0; k < 9 && least != Integer.MIN_VALUE; k++) {
                int f = floor(generator.getBaseColumn(k == 8 ? x : x + (int) (Math.cos(k * Math.PI / 4) * 14), k == 8 ? z : z + (int) (Math.sin(k * Math.PI / 4) * 14), level, random), sea);
                least = Math.min(least, f);
                most = Math.max(most, f);
                sum += f;
            }
            if (least == Integer.MIN_VALUE || most - least > 7) continue;
            BlockPos at = new BlockPos(x, Math.round(sum / 9F) + 1, z);
            // the first look has to go into the depth: a yard before a wall is only taken when there is nothing better around
            if (tried < 40 && !view(level, at, sea)) {
                tried++;
                if (blind == null) blind = at;
                continue;
            }
            if (blind != null && tried >= 40) {
                at = blind;
                blind = null;
            }
            if (built(level, at)) {
                if (some == null) some = at;
                continue;
            }
            return at;
        }
        // nothing but water and cliffs: it stands on its own feet
        if (blind != null) return blind;
        return some != null ? some : new BlockPos(near.getX(), Math.max(sea + 6, 78), near.getZ());
    }

    private static void raise(ServerLevel level, BlockPos at, Direction.Axis wide) {
        BlockState bricks = Content.ECHO_BRICKS.get().defaultBlockState(), tiles = Content.ECHO_TILES.get().defaultBlockState(), felt = Content.FELT.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState(), stone = Content.ECHO_STONE.get().defaultBlockState();
        for (int a = -HALF; a <= HALF; a++) for (int d = -BACK; d <= FRONT; d++) {
            // round in front
            double r = d <= 4 ? 0 : Math.hypot(a / (double) HALF, (d - 4) / (double) (FRONT - 4));
            if (r > 1.02) continue;
            boolean edge = r > 0.88 || Math.abs(a) == HALF || d == -BACK;
            BlockPos p = put(at, wide, a, 0, d);
            boolean carpet = d > 0 && Math.abs(a) <= 3 || d > 2 && Math.abs(Math.hypot(a, d - 7) - 6) < 0.6;
            level.setBlock(p, edge ? bricks : carpet ? felt : tiles, Block.UPDATE_CLIENTS);
            for (int y = 1; y <= 13; y++) {
                BlockPos up = p.above(y);
                BlockState there = level.getBlockState(up);
                if (!there.isAir() && !Frame.stone(there)) level.setBlock(up, air, Block.UPDATE_CLIENTS);
            }
            for (int y = 1; y < 40; y++) {
                BlockPos down = p.below(y);
                BlockState there = level.getBlockState(down);
                if (there.isSolidRender() && there.getFluidState().isEmpty() && y > 1) break;
                level.setBlock(down, edge && y < 4 ? bricks : stone, Block.UPDATE_CLIENTS);
            }
        }
        BlockState pillar = Content.ECHO_PILLAR.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int side : new int[]{-1, 1}) for (int[] q : new int[][]{{12, 1, 9}, {11, 7, 7}, {7, 12, 5}}) {
            BlockPos foot = put(at, wide, side * q[0], 1, q[1]);
            for (int y = 0; y < q[2]; y++) level.setBlock(foot.above(y), y == 0 || y == q[2] - 1 ? Content.CHISELED_ECHO.get().defaultBlockState() : pillar, Block.UPDATE_CLIENTS);
            // here, and only here, the light is warm
            level.setBlock(foot.above(q[2]), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int side : new int[]{-1, 1}) for (int[] q : new int[][]{{6, 2}, {9, 11}}) level.setBlock(put(at, wide, side * q[0], 1, q[1]), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int side : new int[]{-1, 1}) for (int[] q : new int[][]{{4, 2, 3}, {5, 6, 4}, {4, 11, 2}, {9, 3, 3}})
            level.setBlock(put(at, wide, side * q[0], 1, q[1]), Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, q[2]).setValue(net.minecraft.world.level.block.CandleBlock.LIT, true), Block.UPDATE_CLIENTS);
        level.setBlock(put(at, wide, 8, 1, 7), Content.CALM_BELL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(put(at, wide, -8, 1, 7), Content.SHELL.get().defaultBlockState().setValue(dragondeep.block.ShellBlock.VOICE, 0), Block.UPDATE_ALL);
        steps(level, at, wide);
    }

    /** From the front down to the ground, or up to it. */
    private static void steps(ServerLevel level, BlockPos at, Direction.Axis wide) {
        Direction out = wide == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        for (int k = 1; k <= 24; k++) {
            boolean landed = true;
            for (int a = -2; a <= 2; a++) {
                BlockPos down = put(at, wide, a, 1 - k, FRONT + k), top = put(at, wide, a, 0, FRONT + k);
                int ground = -40;
                for (int y = 12; y > -40; y--) if (ground(level.getBlockState(top.above(y)))) {
                    ground = y;
                    break;
                }
                if (ground >= 1 - k) {
                    // the ground is higher: a cut through it
                    for (int y = Math.min(0, ground) + 1; y <= Math.max(5, ground); y++) if (ground > 0 && k < 14) level.setBlock(top.above(y + Math.min(k, ground) - 1), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (ground > 0 && k <= ground) {
                        level.setBlock(top.above(k), Content.ECHO_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, out), Block.UPDATE_CLIENTS);
                        landed = false;
                    }
                    continue;
                }
                landed = false;
                level.setBlock(down, Content.ECHO_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, out.getOpposite()), Block.UPDATE_CLIENTS);
                for (int y = 1; y <= 5; y++) level.setBlock(down.above(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int y = -k; y > ground && y > -40; y--) level.setBlock(top.above(y), Content.ECHO_BRICKS.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            if (landed) return;
        }
    }

    /** What grows there is no ground: no stairs lead up to a cap. */
    private static boolean ground(BlockState s) {
        return s.isSolidRender() && !s.is(Content.TEAL_CAP.get()) && !s.is(Content.ROSE_CAP.get()) && !s.is(Content.AMBER_CAP.get()) && !s.is(Content.LAMP_STEM.get()) && !s.is(Content.SKY_ROOT.get()) && !s.is(Content.HUSH_LEAVES.get()) && !s.is(Content.STAR.get());
    }

    private static BlockPos put(BlockPos at, Direction.Axis wide, int along, int up, int depth) {
        return wide == Direction.Axis.X ? at.offset(along, up, depth) : at.offset(depth, up, along);
    }
}
