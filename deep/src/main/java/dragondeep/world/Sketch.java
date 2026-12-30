package dragondeep.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The drawing of a building around a point, made once from its seed and then copied chunk by chunk. What nobody has drawn stays as the world made it. */
final class Sketch {
    @FunctionalInterface
    interface Paint {
        BlockState at(int x, int y, int z);
    }

    /** something that is more than a block: a chest with a loot table, a shell, somebody who lives there; "vine" and "chain" go on until they meet something */
    record Mark(BlockPos at, String what) {
    }

    static final BlockState AIR = Blocks.AIR.defaultBlockState();

    final int radius, down, up;
    final long seed;
    final RandomSource dice;
    final List<Mark> marks = new ArrayList<>();
    private final int side, tall;
    private final BlockState[] cells;

    Sketch(int radius, int down, int up, long seed) {
        this.radius = radius;
        this.down = down;
        this.up = up;
        this.seed = seed;
        this.dice = new LegacyRandomSource(seed);
        this.side = radius * 2 + 1;
        this.tall = down + up + 1;
        this.cells = new BlockState[this.side * this.side * this.tall];
    }

    private int index(int x, int y, int z) {
        return Math.abs(x) > this.radius || Math.abs(z) > this.radius || y < -this.down || y > this.up ? -1 : ((x + this.radius) * this.side + z + this.radius) * this.tall + y + this.down;
    }

    @Nullable BlockState get(int x, int y, int z) {
        int i = this.index(x, y, z);
        return i < 0 ? null : this.cells[i];
    }

    void set(int x, int y, int z, BlockState state) {
        int i = this.index(x, y, z);
        if (i >= 0) this.cells[i] = state;
    }

    void set(int x, int y, int z, Block block) {
        this.set(x, y, z, block.defaultBlockState());
    }

    /** only where nothing has been drawn, or air */
    void put(int x, int y, int z, BlockState state) {
        BlockState there = this.get(x, y, z);
        if (there == null || there.isAir()) this.set(x, y, z, state);
    }

    void mark(int x, int y, int z, String what) {
        this.marks.add(new Mark(new BlockPos(x, y, z), what));
    }

    double roll(double a, double b) {
        return a + this.dice.nextDouble() * (b - a);
    }

    private long hash(int x, int y, int z) {
        long h = this.seed * 0x9E3779B97F4A7C15L ^ x * 0x2545F4914F6CDD1DL ^ y * 0x632BE59BD9B4E019L ^ z * 0xD6E8FEB86659FD93L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        return (h ^ h >>> 27) >>> 8;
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
            sum += (a == 1 ? fx : 1 - fx) * (b == 1 ? fy : 1 - fy) * (c == 1 ? fz : 1 - fz) * Math.floorMod(this.hash(ix + a, iy + b, iz + c), 1000) / 999.0;
        }
        return sum;
    }

    /** any of them, in patches */
    Paint mix(Block... blocks) {
        return (x, y, z) -> {
            double n = this.noise(x * 0.31, y * 0.31, z * 0.31) * 0.5 + Math.floorMod(this.hash(x, y, z), 1000) / 1000.0 * 0.5;
            return blocks[Math.clamp((int) ((n - 0.18) / 0.64 * blocks.length), 0, blocks.length - 1)].defaultBlockState();
        };
    }

    static Paint plain(Block block) {
        BlockState state = block.defaultBlockState();
        return (_, _, _) -> state;
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, Paint paint) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) this.set(x, y, z, paint.at(x, y, z));
    }

    void walls(int x0, int y0, int z0, int x1, int y1, int z1, Paint paint) {
        this.box(x0, y0, z0, x1, y1, z0, paint);
        this.box(x0, y0, z1, x1, y1, z1, paint);
        this.box(x0, y0, z0, x0, y1, z1, paint);
        this.box(x1, y0, z0, x1, y1, z1, paint);
    }

    /** a ring of masonry, or a disc when the inner radius is 0 */
    void drum(double cx, double cz, double inner, double outer, int y0, int y1, Paint paint) {
        for (int x = Mth.floor(cx - outer); x <= cx + outer + 1; x++) for (int z = Mth.floor(cz - outer); z <= cz + outer + 1; z++) {
            double r = Math.hypot(x - cx, z - cz);
            if (r <= outer + 0.3 && (inner <= 0 || r > inner + 0.3)) for (int y = y0; y <= y1; y++) this.set(x, y, z, paint.at(x, y, z));
        }
    }

    static double sq(double v) {
        return v * v;
    }

    /** an ellipsoid; with some thickness it is hollow, and what is inside becomes air */
    void ball(double cx, double cy, double cz, double rx, double ry, double rz, double thick, Paint paint) {
        for (int x = Mth.floor(cx - rx); x <= cx + rx + 1; x++) for (int z = Mth.floor(cz - rz); z <= cz + rz + 1; z++) for (int y = Mth.floor(cy - ry); y <= cy + ry + 1; y++) {
            double dx = x - cx, dy = y - cy, dz = z - cz;
            if (sq(dx / rx) + sq(dy / ry) + sq(dz / rz) > 1.02) continue;
            boolean in = thick > 0 && sq(dx / (rx - thick)) + sq(dy / (ry - thick)) + sq(dz / (rz - thick)) < 1;
            this.set(x, y, z, in ? AIR : paint.at(x, y, z));
        }
    }

    /** a line of blocks of some thickness; pillars lie along it */
    void line(double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1, BlockState state) {
        double ax = Math.abs(x1 - x0), ay = Math.abs(y1 - y0), az = Math.abs(z1 - z0);
        BlockState s = state.hasProperty(RotatedPillarBlock.AXIS) ? state.setValue(RotatedPillarBlock.AXIS, ay >= ax && ay >= az ? Direction.Axis.Y : ax >= az ? Direction.Axis.X : Direction.Axis.Z) : state;
        int n = (int) (Math.max(ax, Math.max(ay, az)) * 1.6) + 1;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, x = Mth.lerp(t, x0, x1), y = Mth.lerp(t, y0, y1), z = Mth.lerp(t, z0, z1), r = Mth.lerp(t, r0, r1);
            int w = Mth.ceil(r);
            for (int a = -w; a <= w; a++) for (int b = -w; b <= w; b++) for (int c = -w; c <= w; c++) {
                int px = Mth.floor(x + a + 0.5), py = Mth.floor(y + b + 0.5), pz = Mth.floor(z + c + 0.5);
                if (sq(px - x) + sq(py - y) + sq(pz - z) <= sq(r + 0.4)) this.set(px, py, pz, s);
            }
        }
    }
}
