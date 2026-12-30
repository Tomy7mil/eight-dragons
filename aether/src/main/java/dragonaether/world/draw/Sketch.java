package dragonaether.world.draw;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The drawing of a building around a point, made once from its seed and then copied chunk by chunk. What nobody has drawn stays as the world made it. */
public final class Sketch implements Pen {
    @FunctionalInterface
    public interface Paint {
        String at(int x, int y, int z);
    }

    /** something that is more than a block: a chest with a loot table, a cage, somebody who lives there */
    public record Mark(int x, int y, int z, String what) {
    }

    public static final String AIR = "minecraft:air";

    public final int radius, down, up;
    public final long seed;
    public final Dice dice;
    public final List<Mark> marks = new ArrayList<>();
    private final int side, tall;
    private final short[] cells;
    private final List<String> names = new ArrayList<>(List.of(""));
    private final Map<String, Short> numbers = new HashMap<>();

    public Sketch(int radius, int down, int up, long seed) {
        this.radius = radius;
        this.down = down;
        this.up = up;
        this.seed = seed;
        this.dice = new Dice(seed);
        this.side = radius * 2 + 1;
        this.tall = down + up + 1;
        this.cells = new short[this.side * this.side * this.tall];
    }

    private int index(int x, int y, int z) {
        return Math.abs(x) > this.radius || Math.abs(z) > this.radius || y < -this.down || y > this.up ? -1 : ((x + this.radius) * this.side + z + this.radius) * this.tall + y + this.down;
    }

    /** @return the number of the block in {@link #names}, 0 for what nobody has drawn */
    public int number(int x, int y, int z) {
        int i = this.index(x, y, z);
        return i < 0 ? 0 : this.cells[i];
    }

    public List<String> names() {
        return this.names;
    }

    /** @return the name, or null */
    public String get(int x, int y, int z) {
        int n = this.number(x, y, z);
        return n == 0 ? null : this.names.get(n);
    }

    public boolean open(int x, int y, int z) {
        String s = this.get(x, y, z);
        return s == null || s.equals(AIR);
    }

    @Override
    public void set(int x, int y, int z, String block) {
        int i = this.index(x, y, z);
        if (i < 0 || block == null) return;
        this.cells[i] = this.numbers.computeIfAbsent(block, b -> {
            this.names.add(b);
            return (short) (this.names.size() - 1);
        });
    }

    @Override
    public void put(int x, int y, int z, String block) {
        if (this.open(x, y, z)) this.set(x, y, z, block);
    }

    /** forgets what was drawn */
    public void clear(int x, int y, int z) {
        int i = this.index(x, y, z);
        if (i >= 0) this.cells[i] = 0;
    }

    public void mark(int x, int y, int z, String what) {
        this.marks.add(new Mark(x, y, z, what));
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
    public double noise(double x, double y, double z) {
        int ix = Pen.floor(x), iy = Pen.floor(y), iz = Pen.floor(z);
        double fx = soft(x - ix), fy = soft(y - iy), fz = soft(z - iz), sum = 0;
        for (int i = 0; i < 8; i++) {
            int a = i & 1, b = i >> 1 & 1, c = i >> 2;
            sum += (a == 1 ? fx : 1 - fx) * (b == 1 ? fy : 1 - fy) * (c == 1 ? fz : 1 - fz) * Math.floorMod(this.hash(ix + a, iy + b, iz + c), 1000) / 999.0;
        }
        return sum;
    }

    /** any of them, in patches */
    public Paint mix(String... blocks) {
        return (x, y, z) -> {
            double n = this.noise(x * 0.31, y * 0.31, z * 0.31) * 0.5 + Math.floorMod(this.hash(x, y, z), 1000) / 1000.0 * 0.5;
            return blocks[Math.clamp((int) ((n - 0.18) / 0.64 * blocks.length), 0, blocks.length - 1)];
        };
    }

    public static Paint plain(String block) {
        return (_, _, _) -> block;
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, Paint paint) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) this.set(x, y, z, paint.at(x, y, z));
    }

    public void walls(int x0, int y0, int z0, int x1, int y1, int z1, Paint paint) {
        this.box(x0, y0, z0, x1, y1, z0, paint);
        this.box(x0, y0, z1, x1, y1, z1, paint);
        this.box(x0, y0, z0, x0, y1, z1, paint);
        this.box(x1, y0, z0, x1, y1, z1, paint);
    }

    /** a ring of masonry, or a disc when the inner radius is 0 */
    public void drum(double cx, double cz, double inner, double outer, int y0, int y1, Paint paint) {
        for (int x = Pen.floor(cx - outer); x <= cx + outer + 1; x++) for (int z = Pen.floor(cz - outer); z <= cz + outer + 1; z++) {
            double r = Math.hypot(x - cx, z - cz);
            if (r <= outer + 0.3 && (inner <= 0 || r > inner + 0.3)) for (int y = y0; y <= y1; y++) this.set(x, y, z, paint.at(x, y, z));
        }
    }

    /** an ellipsoid; with some thickness it is hollow, and what is inside becomes air */
    public void ball(double cx, double cy, double cz, double rx, double ry, double rz, double thick, Paint paint) {
        for (int x = Pen.floor(cx - rx); x <= cx + rx + 1; x++) for (int z = Pen.floor(cz - rz); z <= cz + rz + 1; z++) for (int y = Pen.floor(cy - ry); y <= cy + ry + 1; y++) {
            double dx = x - cx, dy = y - cy, dz = z - cz;
            if (Pen.sq(dx / rx) + Pen.sq(dy / ry) + Pen.sq(dz / rz) > 1.02) continue;
            boolean in = thick > 0 && Pen.sq(dx / (rx - thick)) + Pen.sq(dy / (ry - thick)) + Pen.sq(dz / (rz - thick)) < 1;
            this.set(x, y, z, in ? AIR : paint.at(x, y, z));
        }
    }
}
