package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.levelgen.LegacyRandomSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The drawing of a whole place around its centre, made once from its seed and then copied chunk by chunk. What nobody has drawn
 * stays as the world made it. Coordinates count from the centre.
 */
final class Plan {
    private static final int TILE = 16;

    /** somebody who belongs here: where they work and where they sleep */
    record Spot(BlockPos at, Job job, Race race, BlockPos home) {
    }

    /** an animal of the farms */
    record Beast(BlockPos at, String type) {
    }

    final int radius, down, up;
    final long seed;
    final RandomSource dice;
    private final int side, tall, tiles, floors;
    private final short[][] cells;
    private final List<BlockState> palette = new ArrayList<>();
    private final Map<BlockState, Short> numbers = new IdentityHashMap<>();
    /** loot tables of containers */
    final Map<BlockPos, String> loot = new HashMap<>();
    final List<Spot> spots = new ArrayList<>();
    final List<Beast> beasts = new ArrayList<>();
    /** what lies on lecterns, by its name */
    final Map<BlockPos, String> books = new HashMap<>();
    /** what is written on signs, by lines */
    final Map<BlockPos, String> signs = new HashMap<>();

    Plan(int radius, int down, int up, long seed) {
        this.radius = radius;
        this.down = down;
        this.up = up;
        this.seed = seed;
        this.dice = new LegacyRandomSource(seed);
        this.side = radius * 2 + 1;
        this.tall = down + up + 1;
        this.tiles = (this.side + TILE - 1) / TILE;
        this.floors = (this.tall + TILE - 1) / TILE;
        this.cells = new short[this.tiles * this.tiles * this.floors][];
        this.palette.add(null);
    }

    boolean inside(int x, int y, int z) {
        return Math.abs(x) <= this.radius && Math.abs(z) <= this.radius && y >= -this.down && y <= this.up;
    }

    /** null where nothing has been drawn */
    BlockState get(int x, int y, int z) {
        if (!this.inside(x, y, z)) return null;
        int px = x + this.radius, py = y + this.down, pz = z + this.radius;
        short[] tile = this.cells[((px >> 4) * this.tiles + (pz >> 4)) * this.floors + (py >> 4)];
        return tile == null ? null : this.palette.get(tile[(px & 15) << 8 | (pz & 15) << 4 | py & 15]);
    }

    void set(int x, int y, int z, BlockState state) {
        if (!this.inside(x, y, z)) return;
        int px = x + this.radius, py = y + this.down, pz = z + this.radius, t = ((px >> 4) * this.tiles + (pz >> 4)) * this.floors + (py >> 4);
        short[] tile = this.cells[t];
        if (tile == null) {
            if (state == null) return;
            tile = this.cells[t] = new short[TILE * TILE * TILE];
        }
        Short number = state == null ? (Short) (short) 0 : this.numbers.get(state);
        if (number == null) {
            number = (short) this.palette.size();
            this.palette.add(state);
            this.numbers.put(state, number);
        }
        tile[(px & 15) << 8 | (pz & 15) << 4 | py & 15] = number;
    }

    boolean solid(int x, int y, int z) {
        BlockState s = this.get(x, y, z);
        return s != null && s.isSolidRender();
    }

    boolean free(int x, int y, int z) {
        BlockState s = this.get(x, y, z);
        return s == null || s.isAir();
    }

    // ---- noise

    long hash(int x, int y, int z) {
        long h = this.seed * 0x9E3779B97F4A7C15L ^ x * 0x2545F4914F6CDD1DL ^ y * 0x632BE59BD9B4E019L ^ z * 0xD6E8FEB86659FD93L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        return (h ^ h >>> 27) >>> 8;
    }

    /** one of n, always the same for the same block */
    int chance(int x, int y, int z, int n) {
        return (int) Math.floorMod(this.hash(x, y, z), (long) n);
    }

    private static double soft(double t) {
        return t * t * (3 - 2 * t);
    }

    /** soft, from 0 to 1 */
    double noise(double x, double y, double z) {
        int ix = Mth.floor(x), iy = Mth.floor(y), iz = Mth.floor(z);
        double fx = soft(x - ix), fy = soft(y - iy), fz = soft(z - iz), sum = 0;
        for (int i = 0; i < 8; i++) {
            int a = i & 1, b = i >> 1 & 1, c = i >> 2;
            double w = (a == 1 ? fx : 1 - fx) * (b == 1 ? fy : 1 - fy) * (c == 1 ? fz : 1 - fz);
            if (w > 0) sum += w * this.chance(ix + a, iy + b, iz + c, 1000) / 999.0;
        }
        return sum;
    }

    /** any of them, in patches */
    Paint mix(List<BlockState> states) {
        if (states.size() == 1) {
            BlockState one = states.getFirst();
            return (_, _, _) -> one;
        }
        return (x, y, z) -> {
            double n = this.noise(x * 0.31, y * 0.31, z * 0.31) * 0.55 + this.chance(x, y, z, 1000) / 1000.0 * 0.45;
            return states.get(Math.clamp((int) ((n - 0.18) / 0.64 * states.size()), 0, states.size() - 1));
        };
    }

    Paint mix(String states) {
        return this.mix(Kit.list(states));
    }

    // ---- the last touch: fences, walls, panes and stairs look at what is next to them

    void join() {
        for (int t = 0; t < this.cells.length; t++) {
            short[] tile = this.cells[t];
            if (tile == null) continue;
            int column = t / this.floors, x0 = (column / this.tiles << 4) - this.radius, z0 = (column % this.tiles << 4) - this.radius, y0 = (t % this.floors << 4) - this.down;
            for (int i = 0; i < tile.length; i++) {
                if (tile[i] == 0) continue;
                BlockState s = this.palette.get(tile[i]);
                if (s.isAir() || !(s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof StairBlock)) continue;
                int x = x0 + (i >> 8), y = y0 + (i & 15), z = z0 + (i >> 4 & 15);
                this.set(x, y, z, this.joined(s, x, y, z));
            }
        }
    }

    private BlockState joined(BlockState s, int x, int y, int z) {
        if (s.getBlock() instanceof StairBlock) return s.setValue(StairBlock.SHAPE, this.bend(s, x, y, z));
        boolean n = this.holds(s, x, y, z - 1, Direction.NORTH), e = this.holds(s, x + 1, y, z, Direction.EAST), o = this.holds(s, x, y, z + 1, Direction.SOUTH), w = this.holds(s, x - 1, y, z, Direction.WEST);
        if (s.getBlock() instanceof CrossCollisionBlock) return s.setValue(CrossCollisionBlock.NORTH, n).setValue(CrossCollisionBlock.EAST, e).setValue(CrossCollisionBlock.SOUTH, o).setValue(CrossCollisionBlock.WEST, w);
        BlockState over = this.get(x, y + 1, z);
        boolean covered = over != null && !over.isAir() && (over.isSolidRender() || over.getBlock() instanceof WallBlock);
        boolean straight = n && o && !e && !w || e && w && !n && !o;
        WallSide on = covered && over.isSolidRender() ? WallSide.TALL : WallSide.LOW;
        return s.setValue(WallBlock.NORTH, n ? on : WallSide.NONE).setValue(WallBlock.EAST, e ? on : WallSide.NONE).setValue(WallBlock.SOUTH, o ? on : WallSide.NONE).setValue(WallBlock.WEST, w ? on : WallSide.NONE)
                .setValue(WallBlock.UP, !straight || over != null && !over.isAir());
    }

    private boolean holds(BlockState s, int x, int y, int z, Direction to) {
        BlockState other = this.get(x, y, z);
        if (other == null) return false;
        if (other.getBlock() instanceof FenceGateBlock) return !(s.getBlock() instanceof IronBarsBlock) && other.getValue(FenceGateBlock.FACING).getAxis() != to.getAxis();
        if (s.getBlock() instanceof FenceBlock) return other.getBlock() instanceof FenceBlock && (s.getBlock() == Blocks.NETHER_BRICK_FENCE) == (other.getBlock() == Blocks.NETHER_BRICK_FENCE) || other.isSolidRender();
        return other.getBlock() instanceof WallBlock || other.getBlock() instanceof IronBarsBlock || other.isSolidRender();
    }

    private StairsShape bend(BlockState s, int x, int y, int z) {
        Direction f = s.getValue(StairBlock.FACING);
        Half half = s.getValue(StairBlock.HALF);
        Direction b = this.stair(x + f.getStepX(), y, z + f.getStepZ(), half);
        if (b != null && b.getAxis() != f.getAxis() && this.alone(s, x + b.getOpposite().getStepX(), y, z + b.getOpposite().getStepZ())) return b == f.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        Direction a = this.stair(x - f.getStepX(), y, z - f.getStepZ(), half);
        if (a != null && a.getAxis() != f.getAxis() && this.alone(s, x + a.getStepX(), y, z + a.getStepZ())) return a == f.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
        return StairsShape.STRAIGHT;
    }

    private Direction stair(int x, int y, int z, Half half) {
        BlockState s = this.get(x, y, z);
        return s != null && s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == half ? s.getValue(StairBlock.FACING) : null;
    }

    private boolean alone(BlockState s, int x, int y, int z) {
        Direction d = this.stair(x, y, z, s.getValue(StairBlock.HALF));
        return d != s.getValue(StairBlock.FACING);
    }

    /** whether water should stay in it */
    static boolean wettable(BlockState s) {
        return s.hasProperty(BlockStateProperties.WATERLOGGED);
    }
}
