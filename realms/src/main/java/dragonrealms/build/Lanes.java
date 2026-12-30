package dragonrealms.build;

import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The squares, streets and lanes of a village or a town without walls, in one of the ways of {@link Design.Family}, and how far
 * from its hearts every column is. The main square is always in the middle, at height 0.
 */
final class Lanes {
    /** a square; how much further out than the main one it counts */
    record Heart(int x, int z, double r, double rank) {
    }

    private final Site site;
    private final Land land;
    private final RandomSource dice;
    private final Design design;
    private final Kind kind;
    /** how far the houses reach, half of the breadth of the great streets, and of the lanes */
    final double r;
    private final double broad, thin;
    final List<Heart> hearts = new ArrayList<>();
    /** where something great stands or should stand, and the side that one comes from; null if there is no such thing */
    BlockPos crown;
    Direction crownFront = Direction.SOUTH;
    /** the ground of a fort, half of its breadth, or 0 */
    int fort;
    /** columns where a bank of stone, a canal or a quay goes once the ground is settled */
    final List<int[]> canal = new ArrayList<>(), brink = new ArrayList<>(), rim = new ArrayList<>();
    /** the street along the water, point after point */
    List<double[]> quay = List.of();
    /** where the grass of the common is */
    private final java.util.Set<Long> grass = new java.util.HashSet<>();
    private float[] core;

    Lanes(Site site) {
        this.site = site;
        this.land = site.land;
        this.dice = site.dice;
        this.design = site.design;
        this.kind = site.kind;
        this.r = switch (this.kind) {
            case INN -> 27;
            case HAMLET -> 41;
            case BIG_HAMLET -> 61;
            default -> 85;
        };
        this.broad = switch (this.kind) {
            case TOWN -> 2.1;
            case BIG_HAMLET, INN -> 1.7;
            default -> 1.4;
        };
        this.thin = this.kind == Kind.HAMLET ? 1.1 : 1.25;
    }

    private boolean town() {
        return this.kind == Kind.TOWN;
    }

    private boolean tiny() {
        return this.kind == Kind.HAMLET || this.kind == Kind.INN;
    }

    private double roll(double from, double to) {
        return from + (to - from) * this.dice.nextDouble();
    }

    /** what has to have its ground before there are any streets, and what still needs a street of its own */
    Runnable early = () -> {
    }, late = () -> {
    };

    // ---- the ground first

    void lay() {
        switch (this.kind) {
            case INN -> this.land.smooth(5, 2);
            case HAMLET -> this.land.smooth(4, 2);
            case BIG_HAMLET -> this.land.smooth(6, 2);
            default -> this.land.smooth(9, 3);
        }
        if (this.design.family() == Design.Family.TERRACE) this.steps();
        this.land.homing(this.r * 0.76, this.r * 1.13 + (this.kind == Kind.INN ? 9 : 0), Math::hypot);
        switch (this.design.family()) {
            case ROAD -> this.road();
            case GREEN -> this.green();
            case TERRACE -> this.terrace();
            case SHORE -> {
                if (!this.shore()) this.cross();
            }
            case GRID -> this.grid();
            case TWIN -> this.twin();
            case FORT, KNOLL -> this.hill();
            case HOLY -> this.holy();
            case CLEARINGS -> this.clearings();
            case HOLLOW -> this.hollow();
            case CANAL -> this.water();
            default -> this.cross();
        }
        // every place can be come to
        for (int i = 0; i < 24 && this.site.ends.isEmpty(); i++) {
            Heart h = this.hearts.get(i % this.hearts.size());
            double a = i * 2.4;
            this.away(h.x() + Math.cos(a) * h.r(), h.z() + Math.sin(a) * h.r(), a, this.thin, 1.5);
        }
        this.late.run();
        this.land.grade();
        this.measure();
    }

    private void square(double x, double z, double r, double bumps, int height, double rank) {
        this.site.plaza(x, z, r, bumps, height);
        this.hearts.add(new Heart((int) Math.round(x), (int) Math.round(z), r, rank));
        if (rank > 0) this.site.squares.add(new BlockPos((int) Math.round(x), height + 1, (int) Math.round(z)));
    }

    private double base() {
        return switch (this.kind) {
            case INN -> 8;
            case HAMLET -> this.roll(7.5, 10);
            case BIG_HAMLET -> this.roll(10, 13);
            default -> this.roll(12, 15.5);
        };
    }

    private int height(double x, double z) {
        return Math.round(this.land.soft((int) Math.round(x), (int) Math.round(z)));
    }

    private List<double[]> stroll(double x0, double z0, double x1, double z1, double half, double wander) {
        List<double[]> way = this.site.way(x0, z0, x1, z1, 1, wander, true);
        this.site.street(way, half);
        return way;
    }

    /** a road from a point to the fields in some direction */
    private List<double[]> away(double x, double z, double angle, double half, double wander) {
        double far = this.r * 1.1;
        List<double[]> way = this.site.way(x, z, Math.cos(angle) * far, Math.sin(angle) * far, 1, wander, false);
        this.site.lane(way, half);
        return way;
    }

    private static double[] at(List<double[]> way, double r) {
        if (way.isEmpty()) return new double[]{0, 0};
        double[] best = way.getLast();
        for (double[] p : way) if (Math.abs(Math.hypot(p[0], p[1]) - r) < Math.abs(Math.hypot(best[0], best[1]) - r)) best = p;
        return best;
    }

    /** angles all around with gaps that are never the same */
    private double[] fan(int n, double turn) {
        double[] a = new double[n];
        double sum = 0;
        for (int i = 0; i < n; i++) sum += a[i] = this.roll(0.62, 1.38);
        double at = turn;
        for (int i = 0; i < n; i++) {
            double gap = a[i] / sum * Math.PI * 2;
            a[i] = at;
            at += gap;
        }
        return a;
    }

    private static double turn(double a) {
        return Math.atan2(Math.sin(a), Math.cos(a));
    }

    /** the way uphill, or any if it is flat */
    private double uphill() {
        double gx = 0, gz = 0;
        int s = (int) (this.r * 0.7);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12, h = this.land.soft((int) (Math.cos(a) * s), (int) (Math.sin(a) * s));
            gx += Math.cos(a) * h;
            gz += Math.sin(a) * h;
        }
        return Math.hypot(gx, gz) < 14 ? this.dice.nextDouble() * Math.PI * 2 : Math.atan2(gz, gx);
    }

    // ---- the families

    private void cross() {
        double b = this.base(), turn = this.roll(0, Math.PI * 2);
        this.square(0, 0, b, 0.6, 0, 0);
        int n = this.kind == Kind.INN ? 3 + this.dice.nextInt(2) : 3 + this.dice.nextInt(town() ? 3 : 2);
        double[] fan = this.fan(n, turn);
        // the square runs into one or two of its streets like a wedge
        for (int i = 0; i < 1 + this.dice.nextInt(2); i++) this.site.plaza(Math.cos(fan[i]) * b * 0.85, Math.sin(fan[i]) * b * 0.85, b * 0.6, 0.5, 0);
        this.early.run();
        List<List<double[]>> roads = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            List<double[]> way = this.away(Math.cos(fan[i]) * b * 0.8, Math.sin(fan[i]) * b * 0.8, fan[i] + this.roll(-0.25, 0.25), i < 2 ? this.broad : this.broad - 0.3, 1.5);
            roads.add(way);
            if (this.kind != Kind.INN && this.dice.nextInt(town() ? 2 : 3) == 0) {
                double[] fork = at(way, this.r * this.roll(0.42, 0.6));
                this.away(fork[0], fork[1], fan[i] + this.roll(0.45, 0.7) * (this.dice.nextBoolean() ? 1 : -1), this.thin, 1.8);
            }
        }
        if (this.kind == Kind.INN) return;
        for (double part : town() ? new double[]{0.42, 0.78} : this.kind == Kind.BIG_HAMLET ? new double[]{0.6} : new double[]{0.7})
            for (int i = 0; i < n; i++) {
                if (this.dice.nextInt(town() ? 6 : 4) == 0) continue;
                double[] p = at(roads.get(i), this.r * (part + this.roll(-0.09, 0.09))), q = at(roads.get((i + 1) % n), this.r * (part + this.roll(-0.12, 0.12)));
                if (Math.hypot(p[0] - q[0], p[1] - q[1]) < this.r * 1.35) this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.9);
            }
    }

    private void road() {
        double b = this.base() * 0.8, along = this.uphill() + Math.PI / 2 + this.roll(-0.2, 0.2);
        double cx = Math.cos(along), cz = Math.sin(along);
        // the road gets broader in the middle: that is the square
        this.site.plaza(cx * b * 0.95, cz * b * 0.95, b * 0.72, 0.4, 0);
        this.site.plaza(-cx * b * 0.95, -cz * b * 0.95, b * 0.78, 0.4, 0);
        this.square(0, 0, b, 0.35, 0, 0);
        this.early.run();
        List<List<double[]>> halves = new ArrayList<>();
        for (int s = -1; s <= 1; s += 2) halves.add(this.away(s * cx * b * 1.5, s * cz * b * 1.5, along + (s < 0 ? Math.PI : 0) + this.roll(-0.4, 0.4), this.broad + 0.2, 1.3));
        double step = town() ? 21 : 19, first = this.kind == Kind.INN ? 99 : b * 2 + 5;
        List<List<double[]>> ends = List.of(new ArrayList<>(), new ArrayList<>());
        int hand = this.dice.nextInt(2);
        for (int s = 0; s < 2; s++) for (double t = first; t < this.r * 0.92; t += step + this.dice.nextInt(7)) {
            double[] p = at(halves.get(s), t);
            for (int side = 0; side < 2; side++) {
                if (tiny() && (hand++ & 1) == 0) continue;
                double a = along + (side == 0 ? 1 : -1) * Math.PI / 2 + this.roll(-0.3, 0.3), far = this.roll(0.27, 0.42) * this.r;
                double qx = p[0] + Math.cos(a) * far, qz = p[1] + Math.sin(a) * far;
                if (Math.hypot(qx, qz) > this.r) continue;
                this.stroll(p[0], p[1], qx, qz, this.thin, 1.2);
                ends.get(side).add(new double[]{qx, qz, t * (s == 0 ? -1 : 1)});
            }
        }
        // a back lane behind the gardens
        if (!tiny()) for (List<double[]> side : ends) {
            side.sort(java.util.Comparator.comparingDouble(p -> p[2]));
            for (int i = 0; i + 1 < side.size(); i++) if (this.dice.nextInt(6) > 0) this.stroll(side.get(i)[0], side.get(i)[1], side.get(i + 1)[0], side.get(i + 1)[1], this.thin, 1.4);
        }
        // and one way across the land
        double[] p = at(halves.get(this.dice.nextInt(2)), b * 1.7);
        this.away(p[0], p[1], along + (this.dice.nextBoolean() ? 1 : -1) * (Math.PI / 2 + this.roll(-0.3, 0.3)), this.thin, 1.6);
    }

    private void green() {
        double scale = switch (this.kind) {
            case INN -> 0.55;
            case HAMLET -> 0.82;
            case BIG_HAMLET -> 1.05;
            default -> 1.25;
        }, a = this.roll(17, 21) * scale, b = this.roll(10.5, 14) * scale, turn = this.dice.nextInt(3) == 0 ? this.roll(0, Math.PI) : this.dice.nextInt(2) * Math.PI / 2, c = Math.cos(turn), s = Math.sin(turn);
        this.land.flatten(0, 0, a * 0.85, 0, 15);
        int n = (int) a + 3;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            double u = x * c + z * s, v = -x * s + z * c, bump = (this.site.plan.noise(x * 0.13 + 3, 1, z * 0.13) - 0.5) * 0.3;
            if (Math.hypot(u / a, v / b) + bump > 1) continue;
            this.land.pad(x, z, 0, Land.PLAZA);
            // two trodden paths cross in the middle
            boolean trod = Math.hypot(x, z) < 4.4 * Math.max(0.8, scale) || Math.abs(v - Math.sin(u * 0.13) * 2.2) < 1 || Math.abs(u * 0.35 + v + Math.sin(v * 0.2) * 1.5) < 1 && this.kind != Kind.INN;
            if (!trod) this.grass.add(key(x, z));
        }
        this.hearts.add(new Heart(0, 0, b, 0));
        this.early.run();
        List<double[]> ring = new ArrayList<>();
        for (int i = 0; i <= 36; i++) {
            double t = i * Math.PI / 18, u = Math.cos(t) * (a + 1.6), v = Math.sin(t) * (b + 1.6);
            ring.add(new double[]{u * c - v * s, u * s + v * c});
        }
        this.site.street(ring, this.broad);
        double[] fan = this.fan(this.kind == Kind.INN ? 3 : 3 + this.dice.nextInt(town() ? 3 : 2), turn + this.roll(-0.4, 0.4));
        List<List<double[]>> roads = new ArrayList<>();
        for (double t : fan) {
            double u = Math.cos(t - turn), v = Math.sin(t - turn), k = 1 / Math.hypot(u / (a + 1.6), v / (b + 1.6));
            roads.add(this.away(Math.cos(t) * k, Math.sin(t) * k, t, this.broad, 1.3));
        }
        if (this.kind == Kind.INN) return;
        for (int i = 0; i < roads.size(); i++) if (this.dice.nextInt(4) > (tiny() ? 1 : 0)) {
            double[] p = at(roads.get(i), this.r * this.roll(0.6, 0.76)), q = at(roads.get((i + 1) % roads.size()), this.r * this.roll(0.6, 0.76));
            if (Math.hypot(p[0] - q[0], p[1] - q[1]) < this.r * 1.3) this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.7);
        }
    }

    // on a slope: u goes down the hill
    private int tread = 19, rise = 3;

    private int[] turned(int u, int v) {
        return switch (this.site.front()) {
            case SOUTH -> new int[]{-v, u};
            case NORTH -> new int[]{v, -u};
            case EAST -> new int[]{u, v};
            default -> new int[]{-u, -v};
        };
    }

    /** cuts the slope into broad steps */
    private void steps() {
        Direction down = this.site.front();
        double drop = 0;
        int s = (int) (this.r * 0.6);
        for (int v = -s / 2; v <= s / 2; v += 4) {
            int[] lo = this.turned(s, v), hi = this.turned(-s, v);
            drop += (this.land.soft(hi[0], hi[1]) - this.land.soft(lo[0], lo[1])) / (s / 4 * 1.0 + 1);
        }
        this.tread = 18 + this.dice.nextInt(3);
        this.rise = Math.clamp((int) Math.round(drop / (2.0 * s) * this.tread), 2, 6);
        int most = (int) Math.ceil(this.r / this.tread);
        for (int x = -this.land.radius; x <= this.land.radius; x++) for (int z = -this.land.radius; z <= this.land.radius; z++) {
            double u = x * down.getStepX() + z * down.getStepZ();
            int i = Math.clamp(Math.round(u / this.tread), -most, most);
            this.land.soft[this.land.index(x, z)] = Math.max(-i * this.rise, this.land.sea + 1);
        }
    }

    private void terrace() {
        int half = this.tread / 2, street = half - 4;
        // the square is as deep as its step
        this.court(-half + 5, half - 3, tiny() ? 10 : town() ? 17 : 13);
        this.hearts.add(new Heart(0, 0, 8, 0));
        int most = (int) (this.r * 0.86 / this.tread);
        List<double[]> ends = new ArrayList<>();
        for (int i = -most; i <= most; i++) {
            int u = i * this.tread + street;
            int far = (int) Math.sqrt(Math.max(100, this.r * this.r * 0.86 - u * u));
            int a = -(int) (far * this.roll(0.72, 1)), b = (int) (far * this.roll(0.72, 1));
            int[] p = this.turned(u, a), q = this.turned(u, b);
            this.site.street(p[0], p[1], q[0], q[1], i == 0 ? this.broad : this.thin + 0.2);
            ends.add(new double[]{u, a, b});
            if (i == 0 || Math.abs(i) == most && this.dice.nextBoolean()) for (int[] e : new int[][]{p, q}) this.away(e[0], e[1], Math.atan2(e[1], e[0]) + this.roll(-0.2, 0.2), this.thin + 0.2, 1);
        }
        // stairs from one to the next, never one over the other
        int before = this.dice.nextInt(2) == 0 ? 1 : -1;
        for (int i = 0; i + 1 < ends.size(); i++) {
            double[] up = ends.get(i), low = ends.get(i + 1);
            int a = (int) Math.max(up[1], low[1]) + 4, b = (int) Math.min(up[2], low[2]) - 4, n = b - a > 60 ? 3 : 2;
            before = -before;
            for (int k = 0; k < n; k++) {
                int v = a + (int) ((b - a) * (k + 0.5 + before * 0.22) / n);
                int[] p = this.turned((int) up[0], v), q = this.turned((int) low[0], v);
                this.site.street(p[0], p[1], q[0], q[1], k == 0 ? 1.4 : 0.9);
            }
        }
        // the edge of every step is held by a wall with something to lean on
        for (int x = -this.land.radius; x <= this.land.radius; x++) for (int z = -this.land.radius; z <= this.land.radius; z++) {
            Direction down = this.site.front();
            int u = x * down.getStepX() + z * down.getStepZ(), i = Math.floorDiv(u + half, this.tread), in = u + half - i * this.tread;
            if (Math.abs(i) > most || in < this.tread - 1 || Math.hypot(x, z) > this.r * 0.8 || this.land.use(x, z) != Land.FREE || Math.abs(this.land.soft(x, z) + i * this.rise) > 1.5) continue;
            this.land.pad(x, z, Math.round(this.land.soft(x, z)), Land.PROP);
            this.brink.add(new int[]{x, z});
        }
    }

    /** a square with straight sides, in the coordinates of the slope */
    private void court(int u0, int u1, int v) {
        for (int a = u0; a <= u1; a++) for (int b = -v; b <= v; b++) {
            int[] p = this.turned(a, b);
            this.land.pad(p[0], p[1], 0, Land.PLAZA);
        }
    }

    /** how many steps it is from every column to the water, up to 60 */
    private byte[] shoreline() {
        byte[] far = new byte[this.land.use.length];
        Arrays.fill(far, (byte) 60);
        ArrayDeque<Integer> open = new ArrayDeque<>();
        int n = this.land.side;
        // ponds do not count
        boolean[] seen = new boolean[far.length];
        for (int i = 0; i < far.length; i++) if (this.land.raw[i] < this.land.sea - 1.2 && !seen[i]) {
            List<Integer> lake = new ArrayList<>(List.of(i));
            seen[i] = true;
            for (int k = 0; k < lake.size(); k++) {
                int x = lake.get(k) / n, z = lake.get(k) % n;
                for (int d = 0; d < 4; d++) {
                    int px = x + (d == 0 ? 1 : d == 1 ? -1 : 0), pz = z + (d == 2 ? 1 : d == 3 ? -1 : 0), j = px * n + pz;
                    if (px < 0 || pz < 0 || px >= n || pz >= n || seen[j] || this.land.raw[j] >= this.land.sea - 1.2) continue;
                    seen[j] = true;
                    lake.add(j);
                }
            }
            if (lake.size() < this.r * 7) continue;
            for (int j : lake) {
                far[j] = 0;
                open.add(j);
            }
        }
        while (!open.isEmpty()) {
            int i = open.poll(), x = i / n, z = i % n;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                if (x + a < 0 || z + b < 0 || x + a >= n || z + b >= n) continue;
                int j = i + a * n + b;
                if (far[j] <= far[i] + 1) continue;
                far[j] = (byte) (far[i] + 1);
                open.add(j);
            }
        }
        return far;
    }

    /** the way along which the water is always so many steps away, as long as it goes within the place */
    private List<double[]> bank(byte[] water, int away) {
        int n = this.land.side, m = this.land.radius, best = -1;
        double least = 1e9;
        for (int i = 0; i < water.length; i++) {
            double far = Math.hypot(i / n - m, i % n - m);
            if (water[i] == away && far < least) {
                least = far;
                best = i;
            }
        }
        if (best < 0 || least > this.r * 0.85) return List.of();
        int[] from = new int[water.length];
        for (int turn = 0; turn < 2; turn++) {
            Arrays.fill(from, -2);
            ArrayDeque<Integer> open = new ArrayDeque<>();
            open.add(best);
            from[best] = -1;
            while (!open.isEmpty()) {
                int i = open.poll();
                best = i;
                for (int d = 0; d < 8; d++) {
                    int a = d < 4 ? (d - 1) % 2 : d % 2 * 2 - 1, b = d < 4 ? (2 - d) % 2 : (d / 2 % 2) * 2 - 1, x = i / n + a, z = i % n + b;
                    if (x < 0 || z < 0 || x >= n || z >= n || Math.hypot(x - m, z - m) > this.r * 0.98) continue;
                    int j = x * n + z;
                    if (from[j] != -2 || water[j] < away - 1 || water[j] > away + 1) continue;
                    from[j] = i;
                    open.add(j);
                }
            }
        }
        List<double[]> way = new ArrayList<>();
        int k = 0;
        for (int i = best; i >= 0; i = from[i]) if (k++ % 5 == 0 || from[i] < 0) way.add(new double[]{i / n - m, i % n - m});
        for (int t = 0; t < 2 && way.size() > 3; t++) {
            List<double[]> soft = new ArrayList<>(way);
            for (int i = 1; i + 1 < way.size(); i++) soft.set(i, new double[]{(way.get(i - 1)[0] + way.get(i)[0] * 2 + way.get(i + 1)[0]) / 4, (way.get(i - 1)[1] + way.get(i)[1] * 2 + way.get(i + 1)[1]) / 4});
            way = soft;
        }
        return way;
    }

    private boolean shore() {
        byte[] far0 = this.shoreline();
        List<double[]> bank = this.bank(far0, 6);
        if (bank.size() < 6) return false;
        this.quay = bank;
        for (double[] p : bank) {
            // the hill comes down to the quay
            float h = this.land.soft((int) p[0], (int) p[1]);
            this.land.flatten(p[0], p[1], 3, Math.min(h, Math.max(this.land.sea + 2, h - 3)), 9);
        }
        double b = this.base() * 0.92;
        double[] close = bank.getFirst();
        for (double[] p : bank) if (Math.hypot(p[0], p[1]) < Math.hypot(close[0], close[1])) close = p;
        double far = Math.hypot(close[0], close[1]), water = Math.atan2(close[1], close[0]);
        this.square(0, 0, b, 0.45, 0, 0);
        if (far > b + 14) this.square(close[0], close[1], tiny() ? 5.5 : 8, 0.4, this.height(close[0], close[1]), 8);
        this.site.lane(bank, this.broad);
        this.site.lane(bank.reversed(), this.broad);
        // between the street and the water nobody builds: there the boats are
        for (double[] p : bank) for (int a = -9; a <= 9; a++) for (int c = -9; c <= 9; c++) {
            int x = (int) Math.round(p[0]) + a, z = (int) Math.round(p[1]) + c, i = this.land.index(x, z);
            if (i >= 0 && a * a + c * c < 82 && far0[i] > 0 && far0[i] < 5 && this.land.use[i] == Land.FREE) this.land.use[i] = Land.YARD;
        }
        if (far > b) this.stroll(Math.cos(water) * b * 0.7, Math.sin(water) * b * 0.7, close[0], close[1], this.broad, 0.8);
        // inland
        int n = this.kind == Kind.INN ? 2 : 2 + this.dice.nextInt(2);
        List<List<double[]>> roads = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = water + Math.PI + (i - (n - 1) / 2.0) * this.roll(0.85, 1.2) + this.roll(-0.15, 0.15);
            roads.add(this.away(Math.cos(a) * b * 0.7, Math.sin(a) * b * 0.7, a, this.broad, 1.4));
        }
        if (this.kind == Kind.INN) return true;
        for (int i = 0; i + 1 < n; i++) {
            double[] p = at(roads.get(i), this.r * 0.62), q = at(roads.get(i + 1), this.r * 0.62);
            this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.6);
        }
        // from both ends of the quay back to the roads
        for (int e = 0; e < 2; e++) {
            double[] p = bank.get((int) ((bank.size() - 1) * (e == 0 ? 0.16 : 0.84))), q = at(roads.get(e == 0 == (turn(Math.atan2(p[1], p[0]) - water) > 0) ? 0 : n - 1), this.r * 0.4);
            if (Math.hypot(p[0] - close[0], p[1] - close[1]) > 14) this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.5);
        }
        return true;
    }

    private void grid() {
        int bx = 25 + this.dice.nextInt(4), bz = 23 + this.dice.nextInt(4), sx = bx / 2, sz = bz / 2, n = town() ? 3 : 2;
        // the square is one of the blocks
        this.land.flatten(0, 0, Math.max(sx, sz), 0, 14);
        for (int x = -sx; x <= sx; x++) for (int z = -sz; z <= sz; z++) this.land.pad(x, z, 0, Land.PLAZA);
        this.hearts.add(new Heart(0, 0, Math.min(sx, sz), 0));
        double e = this.r * 0.9;
        int[] xs = new int[n * 2], zs = new int[n * 2];
        for (int i = 0; i < n; i++) {
            xs[n + i] = sx + i * (bx - 1 + this.dice.nextInt(3));
            xs[n - 1 - i] = -sx - i * (bx - 1 + this.dice.nextInt(3));
            zs[n + i] = sz + i * (bz - 1 + this.dice.nextInt(3));
            zs[n - 1 - i] = -sz - i * (bz - 1 + this.dice.nextInt(3));
        }
        for (int turn = 0; turn < 2; turn++) {
            int[] lines = turn == 0 ? xs : zs, over = turn == 0 ? zs : xs;
            for (int i = 0; i < lines.length; i++) {
                boolean great = i == n - 1 || i == n;
                double half = great ? this.broad - 0.2 : this.thin;
                // piece by piece from one crossing to the next; now and then two blocks are one
                for (int k = -1; k < over.length; k++) {
                    int a = k < 0 ? over[0] - (int) this.roll(9, 17) : over[k], b = k + 1 >= over.length ? over[k] + (int) this.roll(9, 17) : over[k + 1];
                    boolean outer = k < 0 || k + 1 >= over.length;
                    if (!great && !outer && this.dice.nextInt(5) == 0 || outer && !great && this.dice.nextInt(3) == 0) continue;
                    double m = lines[i] + (great ? 0 : this.dice.nextInt(3) - 1);
                    if (Math.hypot(m, outer ? k < 0 ? a : b : (a + b) / 2.0) > this.r * 1.04) continue;
                    if (turn == 0) this.site.street(m, a, m, b, half);
                    else this.site.street(a, m, b, m, half);
                }
            }
        }
        // the roads leave from the great streets
        int gone = 0, hand = this.dice.nextInt(4);
        for (int i = 0; i < 4 && gone < 3 + this.dice.nextInt(2); i++) {
            int side = (i + hand) % 4, sign = side < 2 ? 1 : -1;
            double x = side % 2 == 0 ? sign * (xs[2 * n - 1] + 8) : xs[n - 1 + this.dice.nextInt(2)], z = side % 2 == 0 ? zs[n - 1 + this.dice.nextInt(2)] : sign * (zs[2 * n - 1] + 8);
            this.away(x, z, Math.atan2(z, x), this.broad - 0.2, 1);
            gone++;
        }
    }

    private void twin() {
        double b = this.base() * 0.9, a = this.uphill() + this.roll(-0.9, 0.9), far = this.r * this.roll(0.62, 0.74);
        double x = Math.cos(a) * far, z = Math.sin(a) * far;
        this.square(0, 0, b, 0.5, 0, 0);
        for (int t = 0; t < 8 && (this.land.wet((int) x, (int) z) || Math.abs(this.height(x, z)) > far * 0.36); t++) {
            a += Math.PI / 4;
            x = Math.cos(a) * far;
            z = Math.sin(a) * far;
        }
        double c = b * this.roll(0.68, 0.85);
        this.square(x, z, c, 0.5, this.height(x, z), 6);
        this.early.run();
        this.stroll(Math.cos(a) * b * 0.8, Math.sin(a) * b * 0.8, x - Math.cos(a) * c * 0.8, z - Math.sin(a) * c * 0.8, this.broad, 0.9);
        List<List<double[]>> roads = new ArrayList<>();
        int n = tiny() ? 2 : 3;
        for (int i = 0; i < n; i++) {
            double t = a + Math.PI + (i - (n - 1) / 2.0) * this.roll(1, 1.3);
            roads.add(this.away(Math.cos(t) * b * 0.8, Math.sin(t) * b * 0.8, t, this.broad, 1.4));
        }
        for (int i = 0; i < 2; i++) {
            double t = a + (i == 0 ? 1 : -1) * this.roll(0.9, 1.5), rim = a + (i == 0 ? 1 : -1) * this.roll(0.25, 0.75);
            roads.add(this.away(x + Math.cos(t) * c * 0.8, z + Math.sin(t) * c * 0.8, rim, this.broad - 0.2, 1.4));
        }
        // lanes on both sides from one to the other
        for (int i = 0; i < 2; i++) {
            double[] p = at(roads.get(i == 0 ? n - 1 : 0), this.r * this.roll(0.42, 0.55)), q = at(roads.get(n + (Math.sin(Math.atan2(p[1], p[0]) - a) > 0 ? 0 : 1)), this.r * this.roll(0.8, 0.9));
            if (tiny() && i == 1) break;
            this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.8);
        }
        if (town()) for (int i = 0; i + 1 < n; i++) {
            double[] p = at(roads.get(i), this.r * 0.6), q = at(roads.get(i + 1), this.r * 0.6);
            this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.8);
        }
    }

    /** the highest dry point at some distance, thinking a little of chance. @return its angle */
    private double height(double far) {
        double best = 0, most = -1e9;
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8, x = Math.cos(a) * far, z = Math.sin(a) * far, h = 0;
            for (int k = 0; k < 6; k++) h += this.land.wet((int) (x + Math.cos(k) * 12), (int) (z + Math.sin(k) * 12)) ? -20 : 0;
            h += Math.min(10, this.height(x, z)) + this.roll(0, 5);
            if (h > most) {
                most = h;
                best = a;
            }
        }
        return best;
    }

    private static Direction side(double x, double z) {
        return Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.EAST : Direction.WEST : z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private void hill() {
        boolean fort = this.design.family() == Design.Family.FORT;
        int half = fort ? this.kind == Kind.INN ? 9 : tiny() ? 11 : town() ? 17 : 14 : 0;
        double far = Math.max(this.r * (fort ? this.roll(0.56, 0.66) : this.roll(0.42, 0.55)), fort ? half + 19 : 25), a = this.height(far), x = Math.cos(a) * far, z = Math.sin(a) * far;
        int own = this.height(x, z), up = own + (fort ? tiny() ? 3 : 4 : tiny() ? 6 : 8) + this.dice.nextInt(3);
        up = Math.min(up, Math.max(16, own));
        double top = fort ? half * 1.35 + 1 : this.kind == Kind.INN ? 6 : 9.5;
        this.land.flatten(x, z, top, up, Math.max(10, (up - own) * 2.1));
        this.crown = new BlockPos((int) Math.round(x), up, (int) Math.round(z));
        this.crownFront = side(-x, -z);
        this.fort = half;
        double b = this.base();
        this.square(0, 0, b, 0.5, 0, 0);
        double sx = x, sz = z;
        if (fort) {
            Keep.claim(this.site, this.crown, half, this.crownFront);
            sx = x + this.crownFront.getStepX() * (half + 3);
            sz = z + this.crownFront.getStepZ() * (half + 3);
        } else {
            this.site.plaza(x, z, this.kind == Kind.INN ? 3 : 4.5, 0.2, up);
        }
        this.early.run();
        this.stroll(Math.cos(a) * b * 0.8, Math.sin(a) * b * 0.8, sx, sz, this.broad, 0.6);
        // around the foot of the hill, open towards the fields
        double foot = top + Math.max(10, (up - own) * 2.1) * 0.62 + 2;
        List<double[]> ring = new ArrayList<>();
        double from = a + Math.PI - this.roll(1.6, 2.2), to = a + Math.PI + this.roll(1.6, 2.2);
        for (int i = 0; i <= 20; i++) {
            double t = Mth.lerp(i / 20.0, from, to), px = x + Math.cos(t) * foot, pz = z + Math.sin(t) * foot;
            if (Math.hypot(px, pz) < this.r * 1.02) ring.add(new double[]{px, pz});
        }
        if (this.kind != Kind.INN && ring.size() > 4) this.site.street(ring, this.thin + 0.2);
        int n = this.kind == Kind.INN ? 3 : 3 + this.dice.nextInt(2);
        List<List<double[]>> roads = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double t = a + Math.PI + (i - (n - 1) / 2.0) * this.roll(1.05, 1.3);
            roads.add(this.away(Math.cos(t) * b * 0.8, Math.sin(t) * b * 0.8, t, this.broad, 1.5));
        }
        if (this.kind == Kind.INN) return;
        if (ring.size() > 4) for (int e = 0; e < 2; e++) {
            double[] p = e == 0 ? ring.getFirst() : ring.getLast(), q = at(roads.get(Math.sin(Math.atan2(p[1], p[0]) - a) > 0 ? 0 : n - 1), this.r * 0.55);
            if (!tiny() || e == 0) this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.5);
            this.away(p[0], p[1], a + (Math.sin(Math.atan2(p[1], p[0]) - a) > 0 ? 0.8 : -0.8), this.thin, 1.3);
        }
        for (int i = 0; i + 1 < n; i++) if (this.dice.nextInt(4) > 0) {
            double[] p = at(roads.get(i), this.r * this.roll(0.55, 0.7)), q = at(roads.get(i + 1), this.r * this.roll(0.55, 0.7));
            this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.7);
        }
    }

    /** the lamps and trees of an avenue go along here */
    List<double[]> avenue = List.of();

    private void holy() {
        double b = this.base() * 0.9, best = 1e9;
        Direction to = Direction.NORTH;
        int far = (int) (this.r * (tiny() ? 0.55 : 0.5));
        for (Direction f : Direction.Plane.HORIZONTAL) {
            double off = this.roll(0, 5);
            for (int k = 8; k <= far + 22; k += 4) off += this.land.wet(f.getStepX() * k, f.getStepZ() * k) ? 9 : Math.abs(this.height(f.getStepX() * k, f.getStepZ() * k)) * (k > far ? 0.5 : 0.2);
            if (off < best) {
                best = off;
                to = f;
            }
        }
        int x = to.getStepX() * far, z = to.getStepZ() * far, up = Math.clamp(this.height(x, z) + 1, -5, 7);
        this.land.flatten(x + to.getStepX() * 12, z + to.getStepZ() * 12, 17, up, 14);
        this.square(0, 0, b, 0.4, 0, 0);
        double court = tiny() ? 6 : 8.5;
        this.square(x, z, court, 0.1, up, 7);
        this.avenue = List.of(new double[]{to.getStepX() * b * 0.9, to.getStepZ() * b * 0.9}, new double[]{x - to.getStepX() * court * 0.8, z - to.getStepZ() * court * 0.8});
        this.site.street(this.avenue, this.broad + 0.3);
        this.crown = new BlockPos(x + to.getStepX() * (int) (court + (tiny() ? 12 : 17)), up, z + to.getStepZ() * (int) (court + (tiny() ? 12 : 17)));
        this.crownFront = to.getOpposite();
        this.early.run();
        double a = Math.atan2(z, x);
        int n = this.kind == Kind.INN ? 2 : 3 + this.dice.nextInt(2);
        List<List<double[]>> roads = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double t = a + Math.PI + (i - (n - 1) / 2.0) * this.roll(1, 1.25);
            roads.add(this.away(Math.cos(t) * b * 0.8, Math.sin(t) * b * 0.8, t, this.broad, 1.5));
        }
        if (this.kind == Kind.INN) return;
        // the pilgrims go around
        for (int s = -1; s <= 1; s += 2) {
            double px = x + -to.getStepZ() * s * court, pz = z + to.getStepX() * s * court;
            double t = Math.atan2(pz, px) + 0, side = Math.sin(t - a) > 0 ? 1 : -1;
            List<double[]> out = this.away(px, pz, a + side * this.roll(0.75, 1.05), this.thin + 0.2, 1.4);
            double[] p = at(out, this.r * 0.8), q = at(roads.get(side > 0 ? 0 : n - 1), this.r * this.roll(0.5, 0.65));
            this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.7);
        }
        if (town()) for (int i = 0; i + 1 < n; i++) {
            double[] p = at(roads.get(i), this.r * 0.55), q = at(roads.get(i + 1), this.r * 0.55);
            this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.7);
        }
    }

    private void clearings() {
        double b = this.base() * 0.88;
        this.square(0, 0, b, 0.7, 0, 0);
        int want = town() ? 9 : this.kind == Kind.BIG_HAMLET ? 6 : 4;
        for (int t = 0; t < 300 && this.hearts.size() <= want; t++) {
            double a = this.roll(0, Math.PI * 2), far = this.r * this.roll(0.48, 0.84), x = Math.cos(a) * far, z = Math.sin(a) * far, r = this.roll(tiny() ? 4.5 : 5.5, tiny() ? 6 : 8), apart = (tiny() ? 25 : 30) - t * 0.03;
            if (this.land.wet((int) x, (int) z) || Math.abs(this.height(x, z)) > far * 0.4 || this.hearts.stream().anyMatch(h -> Math.hypot(h.x - x, h.z - z) < apart)) continue;
            this.square(x, z, r, 0.7, this.height(x, z), 4);
        }
        this.early.run();
        // each to the closest one that is joined already
        List<Heart> in = new ArrayList<>(List.of(this.hearts.getFirst())), out = new ArrayList<>(this.hearts.subList(1, this.hearts.size()));
        while (!out.isEmpty()) {
            Heart p = null, q = null;
            double least = 1e9;
            for (Heart i : in) for (Heart o : out) {
                double far = Math.hypot(i.x - o.x, i.z - o.z) * this.roll(0.85, 1.15);
                if (far >= least) continue;
                least = far;
                p = i;
                q = o;
            }
            this.link(p, q);
            in.add(q);
            out.remove(q);
        }
        for (int i = 1; i < this.hearts.size(); i++) for (int j = i + 1; j < this.hearts.size(); j++) {
            Heart p = this.hearts.get(i), q = this.hearts.get(j);
            if (Math.hypot(p.x - q.x, p.z - q.z) < this.r * 0.66 && this.dice.nextInt(3) == 0) this.link(p, q);
        }
        double[] fan = this.fan(3 + (tiny() ? 0 : 1), this.roll(0, 6));
        for (double a : fan) {
            Heart best = this.hearts.getFirst();
            for (Heart h : this.hearts) if (h.x * Math.cos(a) + h.z * Math.sin(a) > best.x * Math.cos(a) + best.z * Math.sin(a) + 3) best = h;
            this.away(best.x + Math.cos(a) * best.r * 0.7, best.z + Math.sin(a) * best.r * 0.7, a, this.thin + 0.2, 1.7);
        }
    }

    private void link(Heart p, Heart q) {
        this.stroll(p.x, p.z, q.x, q.z, this.thin + 0.1, 2.6);
    }

    private void hollow() {
        double b = this.base(), turn = this.roll(0, 6.28);
        this.square(0, 0, b, 0.35, 0, 0);
        double ring = this.r * (this.kind == Kind.INN ? 0.55 : tiny() ? 0.6 : 0.62);
        this.early.run();
        double[] fan = this.fan(this.kind == Kind.BIG_HAMLET || town() ? 3 : 2, turn);
        List<List<double[]>> roads = new ArrayList<>();
        for (double a : fan) roads.add(this.away(Math.cos(a) * b * 0.8, Math.sin(a) * b * 0.8, a, this.broad, 0.9));
        if (this.kind != Kind.INN) {
            List<double[]> around = new ArrayList<>();
            for (int i = 0; i <= 40; i++) {
                double a = i * Math.PI / 20, r = ring * (0.92 + this.site.plan.noise(Math.cos(a) + 5, 8, Math.sin(a) + 5) * 0.2);
                around.add(new double[]{Math.cos(a) * r, Math.sin(a) * r});
            }
            this.site.street(around, this.thin + 0.2);
            if (!tiny()) for (int i = 0; i < 2 + this.dice.nextInt(2); i++) {
                double a = fan[0] + (i + 0.5) * Math.PI * 2 / 3 + this.roll(-0.3, 0.3);
                this.stroll(Math.cos(a) * b * 0.8, Math.sin(a) * b * 0.8, Math.cos(a) * ring, Math.sin(a) * ring, this.thin, 0.8);
            }
        }
        // the rim of rock, open where the roads go through
        double crest = this.r * 1.16, high = this.kind == Kind.INN ? 5 : tiny() ? 8 : 10, wide = this.kind == Kind.INN ? 6 : tiny() ? 7.5 : 9;
        for (int x = -this.land.radius; x <= this.land.radius; x++) for (int z = -this.land.radius; z <= this.land.radius; z++) {
            double far = Math.hypot(x, z), a = Math.atan2(z, x), d = (far - crest - (this.site.plan.noise(Math.cos(a) * 2 + 9, 3, Math.sin(a) * 2) - 0.5) * 8) / wide;
            if (Math.abs(d) > 1.6 || this.land.use(x, z) != Land.FREE) continue;
            double t = 1 - Math.clamp((Math.abs(d) - 0.1) / 1.5, 0, 1), hump = high * t * t * (3 - 2 * t) * (0.65 + this.site.plan.noise(x * 0.11, 6, z * 0.11) * 0.7);
            for (List<double[]> way : roads) for (int i = way.size() / 2; i < way.size(); i += 2) {
                double w = Math.hypot(way.get(i)[0] - x, way.get(i)[1] - z);
                if (w < 11) hump = Math.min(hump, Math.max(0, w - 2.6) * 1.15);
            }
            if (hump < 0.6) continue;
            int h = (int) Math.round(this.land.soft(x, z) + hump);
            this.rim.add(new int[]{x, z, h});
        }
    }

    /** Raises the rim of a hollow; to be called when all houses have their plots. */
    void raise() {
        for (int[] p : this.rim) if (this.land.use(p[0], p[1]) == Land.FREE) {
            this.land.pad(p[0], p[1], p[2], Land.FREE);
        }
    }

    /** Stones on the rim of a hollow, once the ground is settled. */
    void rocks() {
        if (this.rim.isEmpty()) return;
        Kit.Paint rock = this.site.mix(switch (this.site.race) {
            case DRAGONBORN, ORC, TIEFLING -> "smooth_basalt*2,basalt,blackstone,tuff";
            default -> switch (this.design.soil()) {
                case DRY -> "sandstone*3,smooth_sandstone,cut_sandstone";
                case RED -> "terracotta*2,red_sandstone,orange_terracotta,brown_terracotta";
                default -> "stone*3,andesite,cobblestone,mossy_cobblestone,tuff";
            };
        });
        for (int[] p : this.rim) {
            int x = p[0], z = p[1];
            if (!this.site.open(x, z) || this.land.near(x, z) < 2) continue;
            int y = this.land.level(x, z), low = y;
            for (Direction f : Kit.SIDES) low = Math.min(low, this.land.level(x + f.getStepX(), z + f.getStepZ()));
            double n = this.site.plan.noise(x * 0.16, 21, z * 0.16);
            if (y - low < 2 && n < 0.52) continue;
            for (int q = Math.min(low, y - 1); q <= y; q++) this.site.plan.set(x, q, z, rock.at(x, q, z));
            // some stand up like teeth
            if (n > 0.72 && this.site.plan.chance(x, 5, z, 3) == 0) for (int q = 1; q <= 1 + this.site.plan.chance(x, 6, z, 4); q++) this.site.plan.set(x, y + q, z, rock.at(x, y + q, z));
        }
    }

    private void water() {
        double b = this.base();
        boolean along = this.dice.nextBoolean();
        int side = this.dice.nextBoolean() ? 1 : -1, off = side * (int) (b + 6), e = (int) (this.r * 0.8), jog = (int) (this.r * this.roll(0.3, 0.5)) * (this.dice.nextBoolean() ? 1 : -1), shift = off + side * (8 + this.dice.nextInt(9)) * (this.dice.nextInt(3) == 0 ? 0 : 1);
        // corner after corner, along x if it is so
        int[][] line = jog > 0 ? new int[][]{{-e, off}, {jog, off}, {jog, shift}, {e, shift}} : new int[][]{{-e, shift}, {jog, shift}, {jog, off}, {e, off}};
        this.land.flatten(0, 0, b + 4, 0, 14);
        List<int[]> cells = new ArrayList<>();
        for (int i = 0; i + 1 < line.length; i++) {
            int n = Math.max(Math.abs(line[i + 1][0] - line[i][0]), Math.abs(line[i + 1][1] - line[i][1]));
            for (int k = 0; k <= n; k++) {
                int p = line[i][0] + Integer.signum(line[i + 1][0] - line[i][0]) * k, q = line[i][1] + Integer.signum(line[i + 1][1] - line[i][1]) * k;
                cells.add(along ? new int[]{p, q} : new int[]{q, p});
                if (k % 4 == 0) this.land.flatten(cells.getLast()[0], cells.getLast()[1], 7, 0, 12);
            }
        }
        this.square(0, 0, b, 0.3, 0, 0);
        // bridges first
        List<int[]> bridges = new ArrayList<>();
        for (int k = 0; k < line.length; k += 2) {
            int from = line[k][0], to = line[k + 1][0], at = line[k][1];
            for (int p = from + 9; p < to - 6; p += 21 + this.dice.nextInt(6)) bridges.add(new int[]{p, at});
        }
        if (bridges.stream().noneMatch(p -> Math.abs(p[0]) < 6)) bridges.add(new int[]{0, jog > 0 ? off : off});
        for (int[] p : bridges) for (int a = -1; a <= 1; a++) for (int c = -4; c <= 4; c++) this.land.pad(along ? p[0] + a : p[1] + c, along ? p[1] + c : p[0] + a, 0, Land.STREET);
        for (int[] p : cells) for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) if (this.land.use(p[0] + a, p[1] + c) == Land.FREE) {
            this.land.pad(p[0] + a, p[1] + c, 0, Land.PROP);
        }
        for (int[] p : cells) this.canal.add(p);
        // a street at each bank
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i + 1 < line.length; i++) {
            double x0 = line[i][0], z0 = line[i][1] + s * 4.5, x1 = line[i + 1][0], z1 = line[i + 1][1] + s * 4.5;
            boolean across = i == 1;
            if (across) {
                if (line[1][1] == line[2][1]) continue;
                // around the bend, inside and outside
                double turn = s * Math.signum(line[1][1] - line[2][1]) * -1;
                x0 = x1 = line[1][0] + 4.5 * turn;
                z0 = line[1][1] + s * 4.5;
                z1 = line[2][1] + s * 4.5;
            } else {
                double turn = s * Math.signum(line[1][1] - line[2][1]) * -1;
                if (i == 0) x1 += 4.5 * turn;
                else x0 += 4.5 * turn;
            }
            if (along) this.site.street(x0, z0, x1, z1, this.thin);
            else this.site.street(z0, x0, z1, x1, this.thin);
        }
        // the square, the banks and the bridges to the roads
        double toward = along ? side * Math.PI / 2 : side > 0 ? 0 : Math.PI;
        this.stroll(0, 0, along ? 0 : side * (Math.abs(off) - 4), along ? side * (Math.abs(off) - 4) : 0, this.broad, 0);
        int n = 2 + this.dice.nextInt(2);
        List<List<double[]>> roads = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = toward + Math.PI + (i - (n - 1) / 2.0) * this.roll(1, 1.3);
            roads.add(this.away(Math.cos(a) * b * 0.8, Math.sin(a) * b * 0.8, a, this.broad, 1.3));
        }
        for (int i = 0; i + 1 < n; i++) {
            double[] p = at(roads.get(i), this.r * 0.6), q = at(roads.get(i + 1), this.r * 0.6);
            this.stroll(p[0], p[1], q[0], q[1], this.thin, 1.7);
        }
        // over the water, from the bridges on
        Collections.shuffle(bridges, new java.util.Random(this.dice.nextLong()));
        for (int i = 0; i < Math.min(2, bridges.size()); i++) {
            int[] p = bridges.get(i);
            double x = along ? p[0] : p[1] + side * 5, z = along ? p[1] + side * 5 : p[0];
            this.away(x, z, Math.atan2(z, x) + this.roll(-0.2, 0.2), this.broad - 0.2, 1.4);
        }
    }

    /** Walls, water and bridges of the canal, once the ground is settled and the streets are paved. */
    void dig() {
        if (this.canal.isEmpty()) return;
        java.util.Set<Long> all = new java.util.HashSet<>();
        for (int[] p : this.canal) for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) all.add(key(p[0] + a, p[1] + c));
        Plan plan = this.site.plan;
        Kit.Paint stone = this.site.foot();
        Style s = this.site.style;
        String ledge = s.trim;
        int n = 0;
        for (long k : all) {
            int x = (int) (k >> 32), z = (int) k;
            boolean inner = true, street = this.land.use(x, z) == Land.STREET, beside = false;
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) inner &= all.contains(key(x + a, z + c));
            for (Direction f : Kit.SIDES) beside |= this.land.use(x + f.getStepX(), z + f.getStepZ()) == Land.STREET && all.contains(key(x + f.getStepX(), z + f.getStepZ()));
            for (int y = -4; y < 0; y++) plan.set(x, y, z, inner && y > -4 ? Kit.of("water") : stone.at(x, y, z));
            if (street) {
                plan.set(x, 0, z, inner ? Kit.of(ledge) : stone.at(x, 0, z));
                for (int y = 1; y <= 3; y++) if (plan.get(x, y, z) == null) plan.set(x, y, z, Kit.AIR);
                continue;
            }
            for (int y = 1; y <= 4; y++) plan.set(x, y, z, Kit.AIR);
            if (beside) {
                // the parapet of a bridge
                plan.set(x, 0, z, stone.at(x, 0, z));
                plan.set(x, 1, z, Kit.of(s.rail));
                if (!inner) plan.set(x, 2, z, Kit.of(s.lamp));
            } else if (inner) plan.set(x, 0, z, Kit.AIR);
            else {
                plan.set(x, 0, z, Kit.of(ledge));
                // now and then steps lead down to the water
                if (Math.floorMod(x + z, 11) == 0) for (Direction f : Kit.SIDES) if (all.contains(key(x + f.getStepX() * 2, z + f.getStepZ() * 2)) && !all.contains(key(x - f.getStepX(), z - f.getStepZ()))) {
                    plan.set(x, 0, z, Kit.facing(Kit.of(s.step + "_stairs"), f.getOpposite()));
                    plan.set(x + f.getStepX(), -1, z + f.getStepZ(), Kit.with(Kit.facing(Kit.of(s.step + "_stairs"), f.getOpposite()), "waterlogged", "true"));
                    break;
                }
            }
        }
        String boat = s.dark.equals("crimson") || s.dark.equals("warped") || s.dark.equals("pale_oak") || s.dark.equals("poplar") ? "oak" : s.dark;
        for (int i = 12; i + 8 < this.canal.size() && n < 3; i += this.canal.size() / 3) {
            int[] p = this.canal.get(i);
            if (this.land.use(p[0], p[1]) == Land.STREET || this.land.use(p[0] + 2, p[1]) == Land.STREET || this.land.use(p[0], p[1] + 2) == Land.STREET) continue;
            plan.beasts.add(new Plan.Beast(new BlockPos(p[0], 0, p[1]), boat + "_boat"));
            n++;
        }
    }

    // ---- how central everything is

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xffffffffL;
    }

    /** Works out how far every column is from the hearts, by way of the streets. */
    private void measure() {
        int n = this.land.side, m = this.land.radius;
        this.core = new float[n * n];
        Arrays.fill(this.core, 1e6F);
        record Node(int at, float far) {
        }
        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Float.compare(a.far, b.far));
        for (Heart h : this.hearts) open.add(new Node(this.land.index(Math.clamp(h.x, -m, m), Math.clamp(h.z, -m, m)), (float) h.rank));
        while (!open.isEmpty()) {
            Node node = open.poll();
            if (this.core[node.at] <= node.far) continue;
            this.core[node.at] = node.far;
            int x = node.at / n, z = node.at % n;
            for (int d = 0; d < 4; d++) {
                int px = x + (d == 0 ? 1 : d == 1 ? -1 : 0), pz = z + (d == 2 ? 1 : d == 3 ? -1 : 0);
                if (px < 0 || pz < 0 || px >= n || pz >= n) continue;
                int j = px * n + pz;
                byte use = this.land.use[j];
                float next = node.far + (use == Land.PLAZA ? 0.6F : use == Land.STREET ? 0.8F : 1.7F);
                if (next < this.core[j]) open.add(new Node(j, next));
            }
        }
    }

    /** whether something round and broad may stand here without being in the way of a square or of what stands on the rise */
    boolean clear(double x, double z, double r) {
        for (Heart h : this.hearts) if (Math.hypot(h.x - x, h.z - z) < h.r + r) return false;
        if (this.crown != null && Math.hypot(this.crown.getX() - x, this.crown.getZ() - z) < (this.fort > 0 ? this.fort * 1.5 : 15) + r) return false;
        for (double[] p : this.avenue) for (double[] q : this.avenue) for (int i = 0; i <= 4; i++) if (Math.hypot(Mth.lerp(i / 4.0, p[0], q[0]) - x, Mth.lerp(i / 4.0, p[1], q[1]) - z) < r + 2) return false;
        return !this.land.wet((int) x, (int) z);
    }

    /** steps from the hearts of the place, as people walk */
    double core(int x, int z) {
        int i = this.land.index(x, z);
        return i < 0 ? 1e6 : this.core[i];
    }

    /** within the place at all; nobody builds on the rim of a hollow */
    private double in(int x, int z) {
        return Math.hypot(x, z) > this.r * (this.rim.isEmpty() ? 1 : this.kind == Kind.INN ? 0.72 : 0.84) ? 1e19 : 0;
    }

    private double out(int x, int z) {
        return this.rim.isEmpty() ? Math.hypot(x, z) > this.r * 1.12 ? 1e19 : 0 : this.in(x, z);
    }

    /** as close to the hearts as possible */
    Taste near() {
        return (x, z, _, _) -> this.core(x, z) * 0.33 + this.in(x, z);
    }

    /** about so far from the hearts, in parts of the whole */
    Taste mid(double part) {
        return (x, z, _, _) -> Math.abs(this.core(x, z) - part * this.r) * 0.3 + this.in(x, z);
    }

    /** at the edge, where the fields begin */
    Taste far() {
        return (x, z, _, _) -> -this.core(x, z) * 0.28 + this.out(x, z);
    }

    Taste around(double cx, double cz, double weight) {
        return (x, z, _, _) -> Math.hypot(x - cx, z - cz) * weight + this.out(x, z);
    }

    /** on the crown of the place, looking to its square */
    Taste crown() {
        return (x, z, out, _) -> Math.hypot(x - this.crown.getX(), z - this.crown.getZ()) * 1.5 + (out == this.crownFront ? 0 : 30);
    }

    // ---- what the streets need to be beautiful, once the ground is settled

    /** To be called before the streets are paved: grass on the common, the banks of the canal, the walls of the terraces. */
    void finish() {
        Plan plan = this.site.plan;
        BlockState turf = Kit.of(this.site.style.turf);
        for (long k : this.grass) {
            int x = (int) (k >> 32), z = (int) k;
            if (this.land.use(x, z) == Land.PLAZA && plan.get(x, 0, z) == null) plan.set(x, 0, z, turf);
        }
    }

    boolean grassy(int x, int z) {
        return this.grass.contains(key(x, z));
    }
}
