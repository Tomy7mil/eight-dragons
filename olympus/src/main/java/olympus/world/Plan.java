package olympus.world;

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
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import olympus.block.AmphoraBlock;
import olympus.block.ColumnBlock;
import olympus.block.Masonry;
import olympus.block.StatueBlock;
import olympus.mob.Guardian;

import java.util.ArrayList;
import java.util.List;

/**
 * The drawing of a whole building around its centre, made once from its seed and then copied chunk by chunk. The floor is at height 0
 * and the door looks to the south; the piece turns it. What nobody has drawn stays as the world made it.
 */
final class Plan {
    /** what a place is made of */
    @FunctionalInterface
    interface Paint {
        BlockState at(int x, int y, int z);
    }

    record Chest(BlockPos at, Direction facing) {
    }

    record Guard(BlockPos at, Guardian.Kind kind) {
    }

    static final BlockState AIR = Blocks.AIR.defaultBlockState();

    final int radius, down, up;
    final long seed;
    final RandomSource dice;
    final List<Chest> chests = new ArrayList<>();
    final List<Guard> guards = new ArrayList<>();
    BlockPos boss = new BlockPos(0, 1, 0);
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

    // ---- what it is made of

    static BlockState of(String name) {
        return Masonry.get(name).defaultBlockState();
    }

    static Paint plain(String name) {
        BlockState state = of(name);
        return (_, _, _) -> state;
    }

    static Paint plain(Block block) {
        BlockState state = block.defaultBlockState();
        return (_, _, _) -> state;
    }

    /** any of them, by chance; repeat one to see it more */
    Paint mix(BlockState... states) {
        return (x, y, z) -> states[(int) Math.floorMod(hash(x, y, z), states.length)];
    }

    Paint mix(Block... blocks) {
        BlockState[] states = new BlockState[blocks.length];
        for (int i = 0; i < blocks.length; i++) states[i] = blocks[i].defaultBlockState();
        return this.mix(states);
    }

    /** bricks of that stone; the older, the more broken and overgrown, in patches */
    Paint bricks(String stone, double age) {
        BlockState good = of(stone + "_bricks"), cracked = of("cracked_" + stone + "_bricks"), mossy = of("mossy_" + stone + "_bricks");
        return (x, y, z) -> {
            double n = this.noise(x * 0.24, y * 0.24, z * 0.24) + (Math.floorMod(this.hash(x, y, z), 100) - 50) * 0.003;
            return n > 1 - age * 0.5 ? mossy : n < age * 0.42 ? cracked : good;
        };
    }

    Paint blend(Paint a, Paint b, double size, double share) {
        return (x, y, z) -> this.noise(x * size + 40, y * size, z * size) < share ? b.at(x, y, z) : a.at(x, y, z);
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

    // ---- pieces of Greek building

    /** with its base and its capital, h blocks high in all */
    void column(int x, int y, int z, int h, String stone) {
        BlockState c = of(stone + "_column");
        for (int i = 0; i < h; i++) this.set(x, y + i, z, c.setValue(ColumnBlock.PART, i == 0 ? ColumnBlock.Part.BASE : i == h - 1 ? ColumnBlock.Part.CAPITAL : ColumnBlock.Part.SHAFT));
    }

    /** one that broke at some height */
    void broken(int x, int y, int z, int h, String stone) {
        BlockState c = of(stone + "_column");
        for (int i = 0; i < h; i++) this.set(x, y + i, z, c.setValue(ColumnBlock.PART, i == 0 ? ColumnBlock.Part.BASE : ColumnBlock.Part.SHAFT));
    }

    /** a pillar for giants: square foot and head, and a thick shaft with fluted sides */
    void pillar(int x, int y, int z, int h, String stone) {
        Paint p = plain("polished_" + stone);
        this.box(x - 1, y, z - 1, x + 1, y, z + 1, p);
        this.box(x - 1, y + h - 1, z - 1, x + 1, y + h - 1, z + 1, plain(stone + "_frieze"));
        for (int i = 1; i < h - 1; i++) this.set(x, y + i, z, p.at(x, y, z));
        for (Direction d : Direction.Plane.HORIZONTAL) this.column(x + d.getStepX(), y + 1, z + d.getStepZ(), h - 2, stone);
    }

    static BlockState stairs(String name, Direction up) {
        return of(name + "_stairs").setValue(StairBlock.FACING, up);
    }

    /** steps all around a platform whose upper blocks are at that height */
    void steps(int x0, int z0, int x1, int z1, int y, String name) {
        x0--;
        z0--;
        x1++;
        z1++;
        for (int x = x0; x <= x1; x++) {
            StairsShape a = x == x0 ? StairsShape.OUTER_LEFT : x == x1 ? StairsShape.OUTER_RIGHT : StairsShape.STRAIGHT, b = x == x0 ? StairsShape.OUTER_RIGHT : x == x1 ? StairsShape.OUTER_LEFT : StairsShape.STRAIGHT;
            this.set(x, y, z0, stairs(name, Direction.SOUTH).setValue(StairBlock.SHAPE, a));
            this.set(x, y, z1, stairs(name, Direction.NORTH).setValue(StairBlock.SHAPE, b));
        }
        for (int z = z0 + 1; z < z1; z++) {
            this.set(x0, y, z, stairs(name, Direction.EAST));
            this.set(x1, y, z, stairs(name, Direction.WEST));
        }
    }

    /** a low roof of tiles whose ridge runs from north to south, with a gable at both ends */
    void roof(int x0, int z0, int x1, int z1, int y, String stone) {
        int half = (x1 - x0) / 2;
        for (int i = 0; i <= half; i++) for (int side = 0; side < 2; side++) {
            int x = side == 0 ? x0 + i : x1 - i, h = y + i / 2;
            for (int z = z0; z <= z1; z++) {
                this.set(x, h, z, of("roof_tile_slab").setValue(SlabBlock.TYPE, i % 2 == 0 ? SlabType.BOTTOM : SlabType.DOUBLE));
                if ((z == z0 + 1 || z == z1 - 1) && i > 0) for (int q = y; q < h + (i % 2 == 0 ? 0 : 0); q++) this.set(x, q, z, of(q == y ? "polished_" + stone : stone + "_bricks"));
            }
        }
        for (int z : new int[]{z0, z1}) {   // the ornaments of the corners and of the top
            this.set(x0, y + 1, z, of("bronze_plate_slab"));
            this.set(x1, y + 1, z, of("bronze_plate_slab"));
            this.set((x0 + x1) / 2, y + half / 2 + 1, z, of("celestial_bronze_block"));
        }
    }

    /**
     * A temple with columns on all four sides: three steps, columns, beam, frieze and roof. The floor inside is at y + 2.
     *
     * @param every how many blocks from one column to the next
     */
    void temple(int x0, int z0, int x1, int z1, int y, int h, int every, String stone, boolean roof) {
        for (int i = 0; i < 3; i++) {
            this.box(x0 - 2 + i, y + i, z0 - 2 + i, x1 + 2 - i, y + i, z1 + 2 - i, i < 2 ? plain("polished_" + stone) : plain(stone + "_tiles"));
            this.steps(x0 - 2 + i, z0 - 2 + i, x1 + 2 - i, z1 + 2 - i, y + i, "polished_" + stone);
        }
        y += 3;
        this.box(x0, y, z0, x1, y + h + 1, z1, (_, _, _) -> AIR);
        for (int x = x0; x <= x1; x += every) {
            this.column(x, y, z0, h, stone);
            this.column(x, y, z1, h, stone);
        }
        for (int z = z0; z <= z1; z += every) {
            this.column(x0, y, z, h, stone);
            this.column(x1, y, z, h, stone);
        }
        this.walls(x0, y + h, z0, x1, y + h, z1, plain("polished_" + stone));
        this.walls(x0, y + h + 1, z0, x1, y + h + 1, z1, (x, _, z) -> of((x + z & 3) == 0 || !stone.equals("marble") ? stone + "_frieze" : "painted_frieze"));
        if (roof) this.roof(x0 - 2, z0 - 2, x1 + 2, z1 + 2, y + h + 2, stone);
    }

    /** time and thieves: takes away parts over that height, the more the higher; share is from 0 to 1 */
    void ruin(int from, double share) {
        for (int x = -this.radius; x <= this.radius; x++) for (int z = -this.radius; z <= this.radius; z++) for (int y = from; y <= this.up; y++) {
            if (!this.solid(x, y, z)) continue;
            double high = Math.min(1, (y - from) / 8.0);
            if (this.rough(x * 0.16, y * 0.07, z * 0.16) < share * (0.55 + 0.45 * high)) this.set(x, y, z, AIR);
        }
    }

    /** the first free place over the floor */
    private int above(int x, int y, int z) {
        while (y < this.up && this.solid(x, y, z)) y++;
        return y;
    }

    void amphora(int x, int y, int z) {
        y = this.above(x, y, z);
        this.set(x, y, z, Masonry.AMPHORA.get().defaultBlockState().setValue(AmphoraBlock.SHAPE, this.dice.nextInt(3)).setValue(AmphoraBlock.FULL, true));
    }

    /** the same of the North: two shapes of burnt clay with a lid of skin */
    void urns(int x, int y, int z, int n) {
        for (int i = 0; i < n; i++) {
            int px = x + this.dice.nextInt(4) - 1, pz = z + this.dice.nextInt(4) - 1;
            if (!this.solid(px, y, pz) && this.solid(px, y - 1, pz)) this.set(px, y, pz, Masonry.AMPHORA.get().defaultBlockState().setValue(AmphoraBlock.SHAPE, 3 + this.dice.nextInt(2)).setValue(AmphoraBlock.FULL, true));
        }
    }

    /** some amphorae together */
    void store(int x, int y, int z, int n) {
        for (int i = 0; i < n; i++) {
            int px = x + this.dice.nextInt(4) - 1, pz = z + this.dice.nextInt(4) - 1;
            if (!this.solid(px, y, pz) && this.solid(px, y - 1, pz)) this.amphora(px, y, pz);
        }
    }

    void brazier(int x, int y, int z, boolean souls) {
        this.set(x, y, z, (souls ? Masonry.SOUL_BRAZIER : Masonry.GREEK_BRAZIER).get());
    }

    void statue(int x, int y, int z, Guardian.Kind kind, int turn) {
        y = this.above(x, y, z);
        this.set(x, y, z, Masonry.STATUES.get(kind).get().defaultBlockState().setValue(StatueBlock.ROTATION, turn & 15));
    }

    void chest(int x, int y, int z, Direction facing) {
        this.set(x, y, z, AIR);
        this.chests.add(new Chest(new BlockPos(x, y, z), facing));
    }

    void guard(Guardian.Kind kind, int x, int y, int z) {
        this.guards.add(new Guard(new BlockPos(x, y, z), kind));
    }

    static BlockState half(String name, boolean top) {
        return of(name + "_slab").setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState hanging(String name, Direction up) {
        return stairs(name, up).setValue(StairBlock.HALF, Half.TOP);
    }
}
