package dragonrealms.build;

import net.minecraft.util.Mth;

import java.util.ArrayDeque;
import java.util.Arrays;

/**
 * The ground of a place and what every column of it is for. At first it follows the hills, only softer; streets, squares and
 * houses then level what they need, and around them it goes back little by little to what the world had made.
 */
final class Land {
    /** height of the highest solid block, whatever water there is over it; world coordinates */
    @FunctionalInterface
    interface Ground {
        int at(int x, int z);

        /** many of them, n by n, x first */
        default int[] grid(int x0, int z0, int n, int step) {
            int[] out = new int[n * n];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) out[i * n + j] = this.at(x0 + i * step, z0 + j * step);
            return out;
        }

        /** the same, more or less, but at once; null if there is no such thing */
        default int[] guess(int x0, int z0, int n, int step) {
            return null;
        }
    }

    static final byte FREE = 0, STREET = 1, PLAZA = 2, HOUSE = 3, YARD = 4, PROP = 5, WALL = 6, KEEP = 7;
    /** how far around what is built the ground still gives way */
    final int blend;
    /** and how far no trees of the wild grow */
    static final int WILD = 8;
    private static final int GRID = 8, RIM = 10;

    final int radius, side, sea;
    /** what the world has and what we want, softly */
    final float[] raw, soft;
    /** what it comes to in the end */
    private final float[] ground;
    /** the height of the ground of those columns that are ours; only sure after {@link #settle} */
    final short[] level;
    final byte[] use;
    /** steps to what is built: 0 on it */
    final byte[] near;
    /** height of the floor of a house in the columns that belong to it */
    private final short[] pad;
    private int[] sum;
    /** the columns of streets and squares, in order, as of the last {@link #count} */
    int[] ways = new int[0];

    /** @param sea height of the sea from the centre */
    Land(int radius, int blend, int sea, Ground ground, int cx, int cy, int cz) {
        this.radius = radius;
        this.blend = blend;
        this.side = radius * 2 + 1;
        this.sea = sea;
        int n = this.side * this.side;
        this.raw = new float[n];
        this.ground = new float[n];
        this.level = new short[n];
        this.use = new byte[n];
        this.near = new byte[n];
        this.pad = new short[n];
        Arrays.fill(this.pad, Short.MIN_VALUE);
        int k = (this.side + GRID - 1) / GRID + 1;
        float[] knots = new float[k * k];
        int[] heights = ground.grid(cx - radius, cz - radius, k, GRID);
        for (int i = 0; i < k * k; i++) knots[i] = heights[i] - cy;
        for (int x = 0; x < this.side; x++) for (int z = 0; z < this.side; z++) {
            int i = x / GRID, j = z / GRID;
            float u = (x % GRID) / (float) GRID, v = (z % GRID) / (float) GRID;
            this.raw[x * this.side + z] = Mth.lerp(u, Mth.lerp(v, knots[i * k + j], knots[i * k + j + 1]), Mth.lerp(v, knots[(i + 1) * k + j], knots[(i + 1) * k + j + 1]));
        }
        this.soft = this.raw.clone();
    }

    int index(int x, int z) {
        return Math.abs(x) > this.radius || Math.abs(z) > this.radius ? -1 : (x + this.radius) * this.side + z + this.radius;
    }

    byte use(int x, int z) {
        int i = this.index(x, z);
        return i < 0 ? KEEP : this.use[i];
    }

    void use(int x, int z, byte what) {
        int i = this.index(x, z);
        if (i >= 0) this.use[i] = what;
    }

    float raw(int x, int z) {
        int i = this.index(x, z);
        return i < 0 ? 0 : this.raw[i];
    }

    float soft(int x, int z) {
        int i = this.index(x, z);
        return i < 0 ? 0 : this.soft[i];
    }

    boolean wet(int x, int z) {
        return this.raw(x, z) < this.sea;
    }

    /** Rounds the hills off; nothing stays under the water. */
    void smooth(int reach, int times) {
        for (int i = 0; i < this.soft.length; i++) this.soft[i] = Math.max(this.soft[i], this.sea + 1);
        for (int t = 0; t < times; t++) {
            this.blur(reach, 1, this.side);
            this.blur(reach, this.side, 1);
        }
    }

    private void blur(int reach, int step, int other) {
        float[] line = new float[this.side];
        for (int o = 0; o < this.side; o++) {
            double total = 0;
            int count = 0;
            for (int i = 0; i < this.side; i++) line[i] = this.soft[o * other + i * step];
            for (int i = 0; i < Math.min(reach, this.side); i++) {
                total += line[i];
                count++;
            }
            for (int i = 0; i < this.side; i++) {
                if (i + reach < this.side) {
                    total += line[i + reach];
                    count++;
                }
                if (i - reach - 1 >= 0) {
                    total -= line[i - reach - 1];
                    count--;
                }
                this.soft[o * other + i * step] = (float) (total / count);
            }
        }
    }

    /** From so far out on the ground goes back to what the world had made; streets go with it. */
    void homing(double from, double to, java.util.function.ToDoubleBiFunction<Integer, Integer> far) {
        for (int x = -this.radius; x <= this.radius; x++) for (int z = -this.radius; z <= this.radius; z++) {
            double w = Math.clamp((far.applyAsDouble(x, z) - from) / (to - from), 0, 1);
            int i = this.index(x, z);
            if (w > 0) this.soft[i] = (float) Mth.lerp(w * w * (3 - 2 * w), this.soft[i], Math.max(this.raw[i], this.sea + 1));
        }
    }

    float ground(int x, int z) {
        int i = this.index(x, z);
        return i < 0 ? 0 : this.ground[i];
    }

    /** Levels a round piece at a height, and gives way to the rest over some blocks more. */
    void flatten(double cx, double cz, double r, double height, double fade) {
        for (int x = Mth.floor(cx - r - fade); x <= cx + r + fade + 1; x++) for (int z = Mth.floor(cz - r - fade); z <= cz + r + fade + 1; z++) {
            int i = this.index(x, z);
            if (i < 0) continue;
            double d = Math.clamp((Math.hypot(x - cx, z - cz) - r) / fade, 0, 1);
            this.soft[i] = (float) Mth.lerp(d * d * (3 - 2 * d), height, this.soft[i]);
        }
    }

    /** Keeps everything within some blocks of the centre's height. */
    void squeeze(double most, double middle) {
        for (int i = 0; i < this.soft.length; i++) this.soft[i] = (float) (middle + most * Math.tanh((this.soft[i] - middle) / most));
    }

    /** The walk on the walls can be climbed: they rise no more than that at every step. */
    void ease(float most) {
        int n = this.side;
        for (int t = 0; t < 60; t++) {
            boolean moved = false;
            for (int turn = 0; turn < 2; turn++) for (int q = n; q < this.soft.length - n; q++) {
                int i = turn == 0 ? q : this.soft.length - 1 - q;
                if (this.use[i] != WALL || this.pad[i] != Short.MIN_VALUE) continue;
                for (int d : new int[]{1, -1, n, -n}) {
                    int j = i + d;
                    if (this.use[j] != WALL) continue;
                    float gap = this.soft[i] - (this.pad[j] != Short.MIN_VALUE ? this.pad[j] : this.soft[j]);
                    if (Math.abs(gap) <= most) continue;
                    float move = (Math.abs(gap) - most) * Math.signum(gap);
                    boolean fixed = this.pad[j] != Short.MIN_VALUE;
                    this.soft[i] -= fixed ? move : move / 2;
                    if (!fixed) this.soft[j] += move / 2;
                    moved = true;
                }
            }
            if (!moved) return;
        }
    }

    /** Streets never climb more than half a block at each step. */
    void grade() {
        int n = this.side;
        for (int t = 0; t < 40; t++) {
            boolean moved = false;
            for (int turn = 0; turn < 2; turn++) for (int q = 0; q < this.soft.length; q++) {
                int i = turn == 0 ? q : this.soft.length - 1 - q;
                if (this.use[i] != STREET || this.pad[i] != Short.MIN_VALUE) continue;
                int x = i / n, z = i % n;
                for (int d = 0; d < 4; d++) {
                    int px = x + (d == 0 ? 1 : d == 1 ? -1 : 0), pz = z + (d == 2 ? 1 : d == 3 ? -1 : 0);
                    if (px < 0 || pz < 0 || px >= n || pz >= n) continue;
                    int j = px * n + pz;
                    byte u = this.use[j];
                    if (u != STREET && u != PLAZA) continue;
                    float gap = this.soft[i] - this.soft[j], most = 0.44F;
                    if (Math.abs(gap) <= most) continue;
                    float move = (Math.abs(gap) - most) * Math.signum(gap);
                    boolean fixed = u == PLAZA || this.pad[j] != Short.MIN_VALUE;
                    this.soft[i] -= fixed ? move : move / 2;
                    if (!fixed) this.soft[j] += move / 2;
                    moved = true;
                }
            }
            if (!moved) break;
        }
    }

    /** the height of a street in half blocks */
    int halves(int x, int z) {
        return Math.round(this.soft(x, z) * 2);
    }

    void pad(int x, int z, int height, byte what) {
        int i = this.index(x, z);
        if (i < 0) return;
        this.pad[i] = (short) height;
        this.soft[i] = height;
        this.use[i] = what;
    }

    int pad(int x, int z) {
        int i = this.index(x, z);
        return i < 0 ? Short.MIN_VALUE : this.pad[i];
    }

    // ---- is there room?

    /** To be called after anything has been taken and before asking {@link #room} again. */
    void count() {
        int n = this.side + 1;
        if (this.sum == null) this.sum = new int[n * n];
        int k = 0;
        for (byte u : this.use) if (u == STREET || u == PLAZA) k++;
        if (this.ways.length != k) this.ways = new int[k];
        k = 0;
        for (int i = 0; i < this.use.length; i++) if (this.use[i] == STREET || this.use[i] == PLAZA) this.ways[k++] = i;
        for (int x = 1; x < n; x++) for (int z = 1; z < n; z++) this.sum[x * n + z] = this.sum[(x - 1) * n + z] + this.sum[x * n + z - 1] - this.sum[(x - 1) * n + z - 1] + (this.use[(x - 1) * this.side + z - 1] == FREE ? 0 : 1);
    }

    /** nothing is taken in this rectangle, corners included */
    boolean room(int x0, int z0, int x1, int z1) {
        if (x0 < -this.radius || z0 < -this.radius || x1 > this.radius || z1 > this.radius) return false;
        int n = this.side + 1, a = x0 + this.radius, b = z0 + this.radius, c = x1 + this.radius + 1, d = z1 + this.radius + 1;
        return this.sum[c * n + d] - this.sum[a * n + d] - this.sum[c * n + b] + this.sum[a * n + b] == 0;
    }

    // ---- the end

    /** Settles the height of every column and how far each is from what is built. */
    void settle() {
        int n = this.side;
        Arrays.fill(this.near, Byte.MAX_VALUE);
        ArrayDeque<Integer> open = new ArrayDeque<>();
        float[] most = new float[this.use.length], least = new float[this.use.length];
        Arrays.fill(most, 1e6F);
        Arrays.fill(least, -1e6F);
        for (int i = 0; i < this.use.length; i++) if (this.use[i] != FREE && this.use[i] != KEEP || this.pad[i] != Short.MIN_VALUE) {
            most[i] = least[i] = this.pad[i] != Short.MIN_VALUE ? this.pad[i] : this.soft[i];
            if (this.use[i] == FREE || this.use[i] == KEEP) continue;
            this.near[i] = 0;
            open.add(i);
        }
        this.spread(open, this.near);
        // around what is built it goes up and down like stairs at most, and at the rim it is as the world made it
        this.slopes(most, least, 1);
        for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) {
            int i = x * n + z;
            float h = this.soft[i];
            if (this.pad[i] != Short.MIN_VALUE) h = this.pad[i];
            else if (this.use[i] == FREE || this.use[i] == KEEP) {
                h = Mth.lerp((float) this.wild(x - this.radius, z - this.radius), h, this.raw[i]);
                h = Math.max(Math.min(h, most[i]), least[i]);
                int rim = Math.min(Math.min(x, z), n - 1 - Math.max(x, z));
                h = Math.clamp(h, this.raw[i] - rim * 1.2F, this.raw[i] + rim * 1.2F);
            }
            this.ground[i] = h;
            this.level[i] = (short) (this.use[i] == STREET ? Math.floorDiv(Math.round(h * 2), 2) : Math.round(h));
        }
    }

    /** 0 where the ground is all ours, 1 where it is as the world made it */
    double wild(int x, int z) {
        double a = Math.clamp((this.near(x, z) - 2) / (this.blend - 1.0), 0, 1), b = Math.clamp((Math.max(Math.abs(x), Math.abs(z)) - this.radius + RIM) / (double) RIM, 0, 1), w = Math.max(a, b);
        return w * w * (3 - 2 * w);
    }

    /** whether anything of the ground of a column changes */
    boolean ours(int x, int z) {
        int i = this.index(x, z);
        return i >= 0 && (this.near[i] <= this.blend || Math.abs(this.ground[i] - this.raw[i]) > 0.01);
    }

    /** From some columns, so much up and down for every block of the way. */
    private void slopes(float[] most, float[] least, float slope) {
        int n = this.side;
        float skew = slope * 1.414F;
        for (int turn = 0; turn < 2; turn++) for (int q = 0; q < most.length; q++) {
            int i = turn == 0 ? q : most.length - 1 - q, x = i / n, z = i % n, back = turn == 0 ? -1 : 1;
            for (int d = 0; d < 4; d++) {
                int px = x + (d == 0 ? 0 : back), pz = z + (d == 0 ? back : d - 2);
                if (px < 0 || pz < 0 || px >= n || pz >= n) continue;
                int j = px * n + pz;
                float by = d == 0 || d == 2 ? slope : skew;
                most[i] = Math.min(most[i], most[j] + by);
                least[i] = Math.max(least[i], least[j] - by);
            }
        }
    }

    private void spread(ArrayDeque<Integer> open, byte[] away) {
        int n = this.side;
        while (!open.isEmpty()) {
            int i = open.poll(), x = i / n, z = i % n;
            if (away[i] >= 40) continue;
            for (int d = 0; d < 4; d++) {
                int px = x + (d == 0 ? 1 : d == 1 ? -1 : 0), pz = z + (d == 2 ? 1 : d == 3 ? -1 : 0);
                if (px < 0 || pz < 0 || px >= n || pz >= n) continue;
                int j = px * n + pz;
                if (away[j] <= away[i] + 1) continue;
                away[j] = (byte) (away[i] + 1);
                open.add(j);
            }
        }
    }

    int level(int x, int z) {
        int i = this.index(x, z);
        return i < 0 ? 0 : this.level[i];
    }

    int near(int x, int z) {
        int i = this.index(x, z);
        return i < 0 ? 127 : this.near[i];
    }
}
