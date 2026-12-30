package dragondungeons.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.LegacyRandomSource;

import java.util.List;

/**
 * The drawing of a whole dungeon around its centre, made once from its seed and then copied chunk by chunk. The floor of the
 * entrance is at height 0 and its door looks to the south; the piece turns it. What nobody has drawn stays as the world made it.
 */
final class Plan {
    @FunctionalInterface
    interface Paint {
        BlockState at(int x, int y, int z);
    }

    static final BlockState AIR = Blocks.AIR.defaultBlockState();

    final int radius, down, up;
    final long seed;
    final RandomSource dice;
    private final int side, tall;
    private final BlockState[] cells;

    Plan(int radius, int down, int up, long seed) {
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

    BlockState get(int x, int y, int z) {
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

    boolean solid(int x, int y, int z) {
        BlockState s = this.get(x, y, z);
        return s != null && !s.isAir();
    }

    static Paint plain(BlockState state) {
        return (_, _, _) -> state;
    }

    static Paint plain(Block block) {
        return plain(block.defaultBlockState());
    }

    /** any of them, in patches */
    Paint mix(List<BlockState> states) {
        return (x, y, z) -> {
            double n = this.noise(x * 0.31, y * 0.31, z * 0.31) * 0.55 + Math.floorMod(this.hash(x, y, z), 1000) / 1000.0 * 0.45;
            return states.get(Math.clamp((int) ((n - 0.18) / 0.64 * states.size()), 0, states.size() - 1));
        };
    }

    // ---- noise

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

    /** rougher: from 0 to 1 too */
    double rough(double x, double y, double z) {
        return this.noise(x, y, z) * 0.62 + this.noise(x * 2.3 + 9, y * 2.3, z * 2.3) * 0.38;
    }

    // ---- shapes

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

    /** an ellipsoid; with some thickness it is hollow */
    void ball(double cx, double cy, double cz, double rx, double ry, double thick, int from, Paint paint) {
        for (int x = Mth.floor(cx - rx); x <= cx + rx + 1; x++) for (int z = Mth.floor(cz - rx); z <= cz + rx + 1; z++) for (int y = Math.max(from, Mth.floor(cy - ry)); y <= cy + ry + 1; y++) {
            double dx = x - cx, dy = y - cy, dz = z - cz;
            if (sq(dx / rx) + sq(dy / ry) + sq(dz / rx) > 1.02) continue;
            if (thick > 0 && sq(dx / (rx - thick)) + sq(dy / (ry - thick)) + sq(dz / (rx - thick)) < 1) continue;
            this.set(x, y, z, paint.at(x, y, z));
        }
    }

    static double sq(double v) {
        return v * v;
    }

    /** a line of blocks of some thickness, for ropes, ribs and branches */
    void line(double x0, double y0, double z0, double x1, double y1, double z1, double thick, Paint paint) {
        int n = (int) (Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0))) * 2) + 1;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, x = Mth.lerp(t, x0, x1), y = Mth.lerp(t, y0, y1), z = Mth.lerp(t, z0, z1);
            int w = Mth.ceil(thick);
            for (int a = -w; a <= w; a++) for (int b = -w; b <= w; b++) for (int c = -w; c <= w; c++) {
                int px = Mth.floor(x + a + 0.5), py = Mth.floor(y + b + 0.5), pz = Mth.floor(z + c + 0.5);
                if (sq(px - x) + sq(py - y) + sq(pz - z) <= sq(thick + 0.5)) this.set(px, py, pz, paint.at(px, py, pz));
            }
        }
    }

    void clear(double radius, int from, int to) {
        this.drum(0, 0, 0, radius, from, to, (_, _, _) -> AIR);
    }

    static BlockState slab(Block slab, boolean top) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState stairs(Block stairs, Direction up, boolean hanging) {
        return stairs.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, hanging ? Half.TOP : Half.BOTTOM);
    }

    BlockPos any(double from, double to) {
        double a = this.dice.nextDouble() * Math.PI * 2, r = from + (to - from) * Math.sqrt(this.dice.nextDouble());
        return new BlockPos((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r));
    }
}
