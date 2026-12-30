package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Design.Family;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Livelihood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Walled cities and capitals since version 20: the walls come from {@link Outline}, and within them every city has its own streets, its
 * great houses at places of their own, and quarters that lie differently. Coordinates are thought with the main gate in the south.
 */
final class Burg {
    private final Site site;
    private final Design design;
    private final Land land;
    private final RandomSource dice;
    private final Outline o;
    private final Race race;
    private final boolean great, dark;
    /** a city is 1, a capital so much more */
    private final double by;
    /** g has its zero in the main square, gate where a city of old would have it, seen from the main gate */
    private final Brush g, gate, west;
    private final Ramparts ramparts;
    private final Grand grand;
    private final Trades trades;
    private final Homestead homes;
    private final Crafts crafts;
    private final Folk folk;
    private final Works works;
    private final Landmarks marks;
    private Green green;
    private final float[] past;
    /** squares besides the main one: x, z, radius */
    private final List<double[]> squares = new ArrayList<>();
    private double[] palace = {0, -60}, temple = {-50, 0};
    private double r;

    private Burg(Site site) {
        this.site = site;
        this.design = site.design;
        this.land = site.land;
        this.dice = site.dice;
        this.race = site.race;
        this.dark = site.faith == Faith.SATANIC;
        this.great = site.kind == Kind.KINGDOM;
        this.by = this.great ? 1.72 : 1;
        this.o = Outline.of(site.kind, site.plan.seed);
        this.g = new Brush(site.plan, 0, 0, 0, switch (this.o.front) {
            case SOUTH -> Rotation.NONE;
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            default -> Rotation.COUNTERCLOCKWISE_90;
        });
        this.gate = this.g.at(this.o.mid[0], 0, this.o.out[0] - CityShape.WALL);
        this.west = this.g.at(CityShape.WALL - this.o.out[1], 0, this.o.den);
        this.ramparts = new Ramparts(site, this.g);
        int seat = Arrays.asList(Outline.ROUND).indexOf(this.o.seat);
        this.grand = new Grand(site, this.g.turned(Outline.ROUND[(seat + 2) % 4]));
        this.trades = new Trades(site);
        this.trades.gap = 0;
        this.homes = new Homestead(site);
        this.homes.gap = 0;
        this.crafts = new Crafts(site);
        this.folk = new Folk(site);
        this.works = new Works(site);
        this.works.gap = 0;
        this.marks = new Landmarks(site);
        // looked up very often
        int n = this.land.side, m = this.land.radius;
        this.past = new float[n * n];
        for (int x = -m; x <= m; x++) for (int z = -m; z <= m; z++) this.past[(x + m) * n + z + m] = (float) this.o.pastPlan(x, z);
    }

    static void draw(Site site) {
        new Burg(site).all();
    }

    // ---- where things are

    private double past(int x, int z) {
        int i = this.land.index(x, z);
        return i < 0 ? 99 : this.past[i];
    }

    private double[] turn(double x, double z) {
        return switch (this.g.turn) {
            case NONE -> new double[]{x, z};
            case CLOCKWISE_90 -> new double[]{-z, x};
            case CLOCKWISE_180 -> new double[]{-x, -z};
            case COUNTERCLOCKWISE_90 -> new double[]{z, -x};
        };
    }

    private double roll(double from, double to) {
        return from + (to - from) * this.dice.nextDouble();
    }

    private int roll(int least, int most) {
        return least + this.dice.nextInt(most - least + 1);
    }

    /** how far out the line lies, in some direction of the plan, that is so many blocks within the walls */
    private double within(double angle, double depth) {
        double c = Math.cos(angle), s = Math.sin(angle), far = 8;
        while (far < this.land.radius && this.past((int) Math.round(c * far), (int) Math.round(s * far)) < -depth) far += 1;
        return far;
    }

    private Taste around(double x, double z, double weight) {
        return (px, pz, _, _) -> Math.hypot(px - x, pz - z) * weight;
    }

    /** close to the walls and far from those who rule */
    private Taste poor() {
        double a = Math.atan2(this.palace[1], this.palace[0]) + Math.PI, far = this.within(a, 24);
        return this.around(Math.cos(a) * far, Math.sin(a) * far, 0.35);
    }

    // ---- streets

    private void street(double x0, double z0, double x1, double z1, double half) {
        this.site.street(x0, z0, x1, z1, half);
    }

    private List<double[]> stroll(double x0, double z0, double x1, double z1, double half, double wander) {
        List<double[]> way = this.site.way(x0, z0, x1, z1, 0.6, wander, true);
        this.site.street(way, half);
        return way;
    }

    /** a line that stays so far within the walls */
    private void ring(double depth, double part, double half, double from, double to) {
        List<double[]> way = new ArrayList<>();
        int n = this.great ? 90 : 60;
        for (int i = 0; i <= n; i++) {
            double a = Mth.lerp(i / (double) n, from, to), far = this.within(a, depth) * part;
            way.add(new double[]{Math.cos(a) * far, Math.sin(a) * far});
        }
        this.site.street(way, half);
    }

    /** from a gate to the main square */
    private void entry(Outline.Gate at, boolean main) {
        int[] p = Outline.local(at.turn(), at.side(), at.out() - 8), q = Outline.local(at.turn(), at.side(), at.out() - (int) (34 * this.by));
        double[] a = this.turn(p[0], p[1]), b = this.turn(q[0], q[1]);
        double half = main ? 3 : 2.6;
        this.street(a[0], a[1], b[0], b[1], half);
        double far = Math.hypot(b[0], b[1]), k = this.r * 0.7 / far;
        // it bends once, softly
        double bend = main && Math.abs(at.side()) < 5 ? 0 : this.roll(-6.0, 6.0);
        double mx = b[0] * (0.5 + k / 2) - b[1] / far * bend, mz = b[1] * (0.5 + k / 2) + b[0] / far * bend;
        List<double[]> way = new ArrayList<>();
        double ex = b[0] * k, ez = b[1] * k;
        for (int i = 0; i <= 16; i++) {
            double t = i / 16.0, u = 1 - t;
            way.add(new double[]{b[0] * u * u + 2 * mx * u * t + ex * t * t, b[1] * u * u + 2 * mz * u * t + ez * t * t});
        }
        this.site.street(way, half);
    }

    private double[] fan(int n, double turn) {
        double[] a = new double[n];
        double sum = 0, at = turn;
        for (int i = 0; i < n; i++) sum += a[i] = this.roll(0.7, 1.3);
        for (int i = 0; i < n; i++) {
            double gap = a[i] / sum * Math.PI * 2;
            a[i] = at;
            at += gap;
        }
        return a;
    }

    /** a smaller square with something of its own */
    private void square(double x, double z, double r) {
        int height = Math.round(this.land.soft((int) x, (int) z));
        this.site.plaza(x, z, r, 0.25, height);
        this.squares.add(new double[]{Math.round(x), Math.round(z), r});
        this.site.squares.add(new BlockPos((int) Math.round(x), height + 1, (int) Math.round(z)));
    }

    private void lanes() {
        double turn = this.roll(0, 6.28);
        switch (this.design.family()) {
            case GRID -> this.grid();
            case TWIN -> {
                // the heart of the new town
                double a = 0, best = -1e9;
                for (int i = 0; i < 12; i++) {
                    double t = i * Math.PI / 6, x = Math.cos(t) * 48 * this.by, z = Math.sin(t) * 48 * this.by, s = this.roll(0, 6.0) + (this.free(x, z, 15) ? 20 : 0) + Math.min(0, -this.past((int) x, (int) z) - 24);
                    if (s > best) {
                        best = s;
                        a = t;
                    }
                }
                double x = Math.cos(a) * 48 * this.by, z = Math.sin(a) * 48 * this.by;
                this.square(x, z, 11 * Math.sqrt(this.by));
                this.stroll(Math.cos(a) * this.r * 0.8, Math.sin(a) * this.r * 0.8, x, z, 2.2, 0.8);
                double[] fan = this.fan(5, a + Math.PI + 0.6);
                for (double t : fan) {
                    double far = 30 * this.by, ex = x + Math.cos(t) * far, ez = z + Math.sin(t) * far;
                    while (this.past((int) ex, (int) ez) > -11 && far > 8) {
                        far -= 2;
                        ex = x + Math.cos(t) * far;
                        ez = z + Math.sin(t) * far;
                    }
                    this.stroll(x, z, ex, ez, 1.5, 1);
                }
                this.spokes(this.great ? 8 : 6, turn, 1);
            }
            case CANAL -> {
                this.spokes(this.great ? 9 : 7, turn, 0.9);
            }
            case HOLY -> {
                // rings around the middle, one within the other
                this.ring(11, 0.5, 1.6, 0, Math.PI * 2);
                if (this.great) this.ring(11, 0.74, 1.6, 0, Math.PI * 2);
                this.spokes(this.great ? 10 : 8, turn, 0.4);
            }
            default -> this.spokes(this.great ? 10 : 7, turn, 1.3);
        }
        this.ring(11, 1, 1.4, 0, Math.PI * 2);
    }

    /** streets from the main square outwards, and pieces of rings between them */
    private void spokes(int n, double turn, double wander) {
        double[] fan = this.fan(n, turn);
        List<List<double[]>> all = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double far = this.within(fan[i], 11);
            all.add(this.stroll(Math.cos(fan[i]) * this.r * 0.85, Math.sin(fan[i]) * this.r * 0.85, Math.cos(fan[i]) * far, Math.sin(fan[i]) * far, i % 3 == 0 ? 2 : 1.6, wander));
        }
        double[] parts = this.great ? new double[]{0.34, 0.55, 0.78} : new double[]{0.46, 0.74};
        for (double part : parts) for (int i = 0; i < n; i++) {
            if (this.dice.nextInt(7) == 0) continue;
            double[] p = this.on(all.get(i), fan[i], part + this.roll(-0.07, 0.07)), q = this.on(all.get((i + 1) % n), fan[(i + 1) % n], part + this.roll(-0.07, 0.07));
            if (p != null && q != null) this.stroll(p[0], p[1], q[0], q[1], 1.4, wander);
        }
    }

    private double[] on(List<double[]> way, double angle, double part) {
        if (way.isEmpty()) return null;
        double want = this.within(angle, 11) * part;
        double[] best = way.getLast();
        for (double[] p : way) if (Math.abs(Math.hypot(p[0], p[1]) - want) < Math.abs(Math.hypot(best[0], best[1]) - want)) best = p;
        return best;
    }

    private void grid() {
        int step = this.roll(25, 29), first = (int) this.r + 1, most = (int) (this.o.kind.radius);
        for (int turn = 0; turn < 2; turn++) for (int side = -1; side <= 1; side += 2) for (int at = first; at < most; at += step + this.dice.nextInt(4)) {
            // piece by piece, so that now and then two blocks are one
            for (int from = -most; from < most; from += step) {
                if (this.dice.nextInt(7) == 0) continue;
                double[] a = turn == 0 ? new double[]{side * at, from} : new double[]{from, side * at}, b = turn == 0 ? new double[]{side * at, from + step} : new double[]{from + step, side * at};
                for (int k = 0; k < step; k += 3) {
                    double x0 = Mth.lerp(k / (double) step, a[0], b[0]), z0 = Mth.lerp(k / (double) step, a[1], b[1]), x1 = Mth.lerp(Math.min(1, (k + 3) / (double) step), a[0], b[0]), z1 = Mth.lerp(Math.min(1, (k + 3) / (double) step), a[1], b[1]);
                    if (this.past((int) x0, (int) z0) < -10 && this.past((int) x1, (int) z1) < -10) this.street(x0, z0, x1, z1, at == first ? 1.9 : 1.4);
                }
            }
        }
    }

    /** the cells of the canal, corner after corner; drawn by {@link Lanes#dig} */
    private Lanes water;

    private void canal() {
        this.water = new Lanes(this.site);
        // the longer way
        boolean along = this.within(0, 11) + this.within(Math.PI, 11) > this.within(Math.PI / 2, 11) + this.within(-Math.PI / 2, 11);
        int side = this.dice.nextBoolean() ? 1 : -1, off = (int) (this.r + 7) * side, jog = this.roll(-20, 20), shift = off + side * this.roll(6, 13);
        for (int t = 0; t < 4; t++) {
            // where there is room for it
            int bad = 0;
            for (int k = -60; k <= 60; k += 4) if (this.land.use(along ? k : k < jog ? off : shift, along ? k < jog ? off : shift : k) == Land.HOUSE) bad++;
            if (bad == 0) break;
            if (t % 2 == 0) side = -side;
            else along = !along;
            off = (int) (this.r + 7) * side;
            shift = off + side * this.roll(6, 13);
        }
        int e = 0;
        while (this.past(along ? e : shift, along ? shift : e) < -17) e++;
        int b = 0;
        while (this.past(along ? -b : off, along ? off : -b) < -17) b++;
        int[][] line = {{-b, off}, {jog, off}, {jog, shift}, {e, shift}};
        List<int[]> cells = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            int n = Math.max(Math.abs(line[i + 1][0] - line[i][0]), Math.abs(line[i + 1][1] - line[i][1]));
            for (int k = 0; k <= n; k++) {
                int p = line[i][0] + Integer.signum(line[i + 1][0] - line[i][0]) * k, q = line[i][1] + Integer.signum(line[i + 1][1] - line[i][1]) * k;
                int[] c = along ? new int[]{p, q} : new int[]{q, p};
                // it goes under the great houses, or rather ends before them
                boolean free = true;
                for (int a = -3; a <= 3; a++) for (int d = -3; d <= 3; d++) free &= this.land.use(c[0] + a, c[1] + d) == Land.FREE || this.land.use(c[0] + a, c[1] + d) == Land.STREET;
                if (free) cells.add(c);
                else if (!cells.isEmpty() && cells.size() < 40) cells.clear();
                else if (cells.size() >= 40) {
                    i = 3;
                    break;
                }
                if (k % 4 == 0) this.land.flatten(c[0], c[1], 7, 0, 12);
            }
        }
        if (cells.size() < 40) {
            this.water = null;
            return;
        }
        int next = 7;
        for (int i = 5; i + 5 < cells.size(); i++) {
            int[] p = cells.get(i), q = cells.get(i + 1);
            boolean street = this.land.use(p[0], p[1]) == Land.STREET;
            boolean x = q[0] != p[0], straight = cells.get(i - 4)[x ? 1 : 0] == p[x ? 1 : 0] && cells.get(i + 4)[x ? 1 : 0] == p[x ? 1 : 0];
            if (street || !straight || --next > 0) continue;
            next = 19 + this.dice.nextInt(6);
            for (int a = -1; a <= 1; a++) for (int c = -4; c <= 4; c++) this.land.pad(x ? p[0] + a : p[0] + c, x ? p[1] + c : p[1] + a, 0, Land.STREET);
        }
        for (int[] p : cells) for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) {
            byte use = this.land.use(p[0] + a, p[1] + c);
            if (use == Land.FREE) this.land.pad(p[0] + a, p[1] + c, 0, Land.PROP);
            else if (use == Land.STREET) this.land.pad(p[0] + a, p[1] + c, 0, Land.STREET);
        }
        this.water.canal.addAll(cells);
        List<double[]> one = new ArrayList<>(), other = new ArrayList<>();
        for (int i = 0; i + 1 < cells.size(); i++) {
            int[] p = cells.get(i), q = cells.get(i + 1);
            int dx = q[0] - p[0], dz = q[1] - p[1];
            one.add(new double[]{p[0] - dz * 4.4, p[1] + dx * 4.4});
            other.add(new double[]{p[0] + dz * 4.4, p[1] - dx * 4.4});
        }
        this.site.street(one, 1.3);
        this.site.street(other, 1.3);
    }

    private boolean free(double x, double z, int r) {
        for (int a = -r; a <= r; a += 3) for (int c = -r; c <= r; c += 3) if (this.land.use((int) x + a, (int) z + c) != Land.FREE) return false;
        return true;
    }

    /** What cannot be reached from the main square gets a lane, or is no street at all. */
    private void stitch() {
        int n = this.land.side, m = this.land.radius;
        for (int turn = 0; turn < 12; turn++) {
            boolean[] seen = new boolean[n * n];
            ArrayDeque<Integer> open = new ArrayDeque<>();
            int start = this.land.index(0, 0);
            open.add(start);
            seen[start] = true;
            while (!open.isEmpty()) {
                int i = open.poll();
                for (int d : new int[]{1, -1, n, -n}) {
                    int j = i + d;
                    if (j < 0 || j >= seen.length || seen[j] || this.land.use[j] != Land.STREET && this.land.use[j] != Land.PLAZA) continue;
                    seen[j] = true;
                    open.add(j);
                }
            }
            // the first piece that is on its own
            List<Integer> piece = new ArrayList<>();
            for (int i = 0; i < seen.length && piece.isEmpty(); i++) if (!seen[i] && (this.land.use[i] == Land.STREET || this.land.use[i] == Land.PLAZA) && this.past[i] < 0) {
                piece.add(i);
                seen[i] = true;
            }
            if (piece.isEmpty()) return;
            for (int k = 0; k < piece.size(); k++) for (int d : new int[]{1, -1, n, -n}) {
                int j = piece.get(k) + d;
                if (j < 0 || j >= seen.length || seen[j] || this.land.use[j] != Land.STREET && this.land.use[j] != Land.PLAZA) continue;
                seen[j] = true;
                piece.add(j);
            }
            int from = piece.get(piece.size() / 2);
            List<double[]> way = this.site.way(0, 0, from / n - m, from % n - m, 0.6, 0.5, false);
            if (way.isEmpty()) {
                for (int i : piece) if (this.land.pad(i / n - m, i % n - m) == Short.MIN_VALUE) this.land.use[i] = Land.FREE;
                    else this.land.use[i] = Land.YARD;
                continue;
            }
            // the last piece of the way, from where the known streets end
            way.add(new double[]{from / n - m, from % n - m});
            this.site.street(way, 1.3);
        }
    }

    // ---- the great houses

    private Lot lot(int w, int d, int door, int walk, Taste taste) {
        for (int steep = 5; steep <= 11; steep += 3) {
            Lot lot = this.site.lot(w, d, door, 1, steep, walk, taste);
            if (lot != null) return lot;
        }
        return null;
    }

    private static int turnX(Rotation t, int x, int z) {
        return switch (t) {
            case NONE -> x;
            case CLOCKWISE_90 -> -z;
            case CLOCKWISE_180 -> -x;
            case COUNTERCLOCKWISE_90 -> z;
        };
    }

    private static int turnZ(Rotation t, int x, int z) {
        return switch (t) {
            case NONE -> z;
            case CLOCKWISE_90 -> x;
            case CLOCKWISE_180 -> -z;
            case COUNTERCLOCKWISE_90 -> -x;
        };
    }

    /**
     * Room for a great house anywhere within the walls; it gets a street of its own.
     *
     * @param apron free ground before its door
     * @param taste is asked with the place of its door
     */
    private Lot room(int w, int d, int door, int apron, Taste taste) {
        this.land.count();
        int m = this.land.radius, bx = 0, bz = 0;
        Rotation best = null;
        double least = 1e18;
        for (Rotation turn : Rotation.values()) {
            Direction out = turn.rotate(Direction.SOUTH);
            for (int x = -m; x <= m; x += 2) for (int z = -m; z <= m; z += 2) {
                if (this.past(x, z) > -9) continue;
                int ax = x + turnX(turn, -1, -1), az = z + turnZ(turn, -1, -1), cx = x + turnX(turn, w, d - 1 + apron), cz = z + turnZ(turn, w, d - 1 + apron);
                if (this.past(cx, cz) > -9 || this.past(ax, cz) > -9 || this.past(cx, az) > -9 || !this.land.room(Math.min(ax, cx), Math.min(az, cz), Math.max(ax, cx), Math.max(az, cz))) continue;
                int fx = x + turnX(turn, door, d + apron), fz = z + turnZ(turn, door, d + apron);
                double score = taste.of(fx, fz, out, 0) + this.dice.nextDouble() * 3;
                if (score >= least) continue;
                least = score;
                bx = x;
                bz = z;
                best = turn;
            }
        }
        if (best == null) return null;
        Brush b = new Brush(this.site.plan, bx, 0, bz, best);
        double sum = 0;
        for (int i = 0; i < w; i += 3) for (int k = 0; k < d; k += 3) sum += this.land.soft(b.px(i, k), b.pz(i, k));
        int pad = (int) Math.round(sum / (((w + 2) / 3) * ((d + 2) / 3)));
        this.land.flatten(b.px(w / 2, d / 2), b.pz(w / 2, d / 2), Math.min(w, d) / 2.0, pad, 12);
        Lot lot = this.site.take(bx, bz, best, w, d, door, pad, apron);
        int fx = b.px(door, d + apron), fz = b.pz(door, d + apron);
        // to the closest street, or to the square
        List<double[]> way = this.site.way(fx, fz, 0, 0, 0.4, 0.3, false);
        List<double[]> piece = new ArrayList<>();
        piece.add(new double[]{fx, fz});
        for (double[] p : way) {
            byte use = this.land.use((int) Math.round(p[0]), (int) Math.round(p[1]));
            piece.add(p);
            if ((use == Land.STREET || use == Land.PLAZA) && Math.hypot(p[0] - fx, p[1] - fz) > 5) break;
        }
        this.site.street(piece, 1.9);
        return lot;
    }

    private double[] middle(Lot lot) {
        BlockPos p = lot.brush().pos(lot.w() / 2, 0, lot.d() / 2);
        return new double[]{p.getX(), p.getZ()};
    }

    private Lot hallLot, templeLot, barracks, den, cloister;

    /** a point of a side of the city, so far from the square */
    private double[] side(Rotation turn, double far) {
        int[] p = Outline.local(turn, 0, (int) far);
        return this.turn(p[0], p[1]);
    }

    private int high;

    private int seat() {
        return Arrays.asList(Outline.ROUND).indexOf(this.o.seat);
    }

    /** the first row of the palace on its rock, from the square */
    private int foot() {
        return this.o.out[this.seat()] - 12 - Palace.DEEP;
    }

    /** the rock that the palace stands on, with the walls behind it. To be called before anything is built */
    private void heap() {
        int w = Palace.WIDE, front = this.foot(), back = this.o.out[this.seat()] + 7;
        this.high = Math.clamp(front / 3, 5, 9);
        Brush q = this.g.turned(this.o.seat);
        for (int x = -w / 2 - 26; x <= w / 2 + 26; x++) for (int z = front - 4; z <= back + 16; z++) {
            double far = Math.max(Math.abs(x) - w / 2.0 - 12, Math.max(front - z, z - back)), i0 = this.land.index(q.px(x, z), q.pz(x, z));
            if (i0 < 0) continue;
            int i = (int) i0;
            double t = Math.clamp((far - 1) / 13.0, 0, 1);
            this.land.soft[i] = (float) Mth.lerp(t * t * (3 - 2 * t), this.high, this.land.soft[i]);
        }
    }

    private void rock() {
        int w = Palace.WIDE, d = Palace.DEEP, front = this.foot();
        Brush q = this.g.turned(this.o.seat);
        // a broad way up from the square
        for (int z = (int) this.r - 2; z <= front - 1; z++) for (int x = -5; x <= 5; x++) {
            int px = q.px(x, z), pz = q.pz(x, z), i = this.land.index(px, pz);
            float h = this.high * (float) Math.clamp((z - this.r) / (front - 5 - this.r), 0, 1);
            if (Math.abs(x) <= 2 && z >= front - 4) this.land.pad(px, pz, this.high, Land.STREET);
            else {
                this.land.soft[i] = Math.abs(x) <= 3 ? h : h + (this.land.soft[i] - h) * (Math.abs(x) - 3) / 3F;
                if (Math.abs(x) <= 2 && this.land.use[i] == Land.FREE) this.land.use[i] = Land.STREET;
            }
        }
        this.hallLot = this.grand.fixed(q, w / 2, front + d - 1, w, d, w / 2, 1, Rotation.CLOCKWISE_180, this.high);
    }

    private boolean rocky() {
        return !this.great && (this.design.family() == Family.KNOLL || this.design.family() == Family.FORT);
    }

    private void houses() {
        boolean rock = this.rocky();
        if (this.great) {
            this.palace = this.side(this.o.seat, Grand.CASTLE);
        } else if (rock) {
            this.rock();
            this.palace = this.middle(this.hallLot);
        }
        int half = this.great && this.site.faith == Faith.OLD ? Grand.ROUND / 2 : this.dark ? BlackTemple.HALF : Cathedral.HALF, deep = this.great && this.site.faith == Faith.OLD ? Grand.ROUND : 62;
        // the temple closes the view from the gate, or stands at one side of the square
        double[] axis = this.turn(0, -this.r - 6);
        Direction toGate = this.o.front;
        boolean view = this.design.family() == Family.HOLY || !rock && this.o.seat != Rotation.CLOCKWISE_180 && this.dice.nextBoolean();
        Taste taste = view ? (x, z, out, _) -> Math.hypot(x - axis[0], z - axis[1]) + (out == toGate ? 0 : 25) : (x, z, out, _) -> Math.hypot(x, z) * 0.8 + (x * out.getStepX() + z * out.getStepZ() > 0 ? 24 : 0);
        for (int apron = 6; apron > 0 && this.templeLot == null; apron -= 2) this.templeLot = this.room(half * 2 + 1, deep, half, apron, taste);
        if (this.templeLot != null) this.temple = this.middle(this.templeLot);
        if (this.great || rock) return;
        double[] at = this.side(this.o.seat, 34);
        // it looks to the square
        this.hallLot = this.room(Palace.WIDE, Palace.DEEP, Palace.WIDE / 2, 4, (x, z, out, _) -> Math.hypot(x - at[0], z - at[1]) * 0.8 + (x * out.getStepX() + z * out.getStepZ() > 0 ? 40 : 0));
        if (this.hallLot != null) this.palace = this.middle(this.hallLot);
    }

    // ---- all of it

    private void all() {
        Site site = this.site;
        Land land = this.land;
        site.strangers = this.great || this.design.living() == Livelihood.TRADE ? 4 : 6;
        this.r = this.great ? this.roll(21, 25) : this.roll(16, 19);
        land.smooth(this.great ? 14 : 12, 3);
        land.squeeze(this.great ? 6.5 : 4.5, 0);
        int n = land.side, m = land.radius;
        land.homing(6, this.great ? 40 : 6 + land.blend, (x, z) -> this.past(x, z));
        if (this.rocky()) this.heap();
        if (this.great) this.grand.rise();
        this.ramparts.claim();
        this.ramparts.shore();
        this.square0();
        this.shut();
        for (int i = 0; i < this.o.gates.size(); i++) this.entry(this.o.gates.get(i), i == 0);
        this.barracks = this.grand.fixed(this.gate, -34, 81, 21, 20, 10, 5, Rotation.COUNTERCLOCKWISE_90, 0);
        this.den = this.grand.fixed(this.west, -78, 19, 10, 10, 4, 4, Rotation.COUNTERCLOCKWISE_90, null);
        if (this.design.family() == Family.CANAL) this.canal();
        this.houses();
        this.cloister = this.room(23, 25, 11, 3, this.around(this.temple[0], this.temple[1], 0.5));
        if (this.great) this.sights();
        this.lanes();
        
        this.corners();
        this.stitch();
        this.roads();
        land.grade();
        this.build();
        for (int i = 0; i < land.use.length; i++) if (land.use[i] == Land.KEEP && this.past[i] > -9.4) land.use[i] = Land.FREE;
        if (this.great) {
            this.grand.slopes();
            this.outside();
        }
        site.pave();
        if (this.water != null) this.water.dig();
        if (this.great) this.grand.castle();
        this.ramparts.curtain();
        this.ramparts.gate();
        this.ramparts.ivy();
        this.ramparts.docks();
        this.ramparts.sewer();
        this.ramparts.guild();
        this.ramparts.smugglers();
        if (this.great) this.grand.founder();
        this.finish();
    }

    private void square0() {
        double bumps = this.design.family() == Family.GRID ? 0 : 0.28;
        if (this.design.family() == Family.GRID) {
            int a = (int) this.r;
            this.land.flatten(0, 0, a, 0, 14);
            for (int x = -a; x <= a; x++) for (int z = -a; z <= a; z++) this.land.pad(x, z, 0, Land.PLAZA);
        } else {
            this.site.plaza(0, 0, this.r, bumps, 0);
            double a = this.roll(0, 6.28);
            if (!this.great && this.dice.nextBoolean()) this.site.plaza(Math.cos(a) * this.r * 0.7, Math.sin(a) * this.r * 0.7, this.r * 0.66, 0.3, 0);
        }
    }

    /** small squares where streets meet, each at another place */
    private void corners() {
        int want = this.great ? 5 : 2;
        for (int t = 0; t < 200 && this.squares.size() < want; t++) {
            double a = this.roll(0, 6.28), far = this.within(a, 26) * this.roll(0.5, 1), x = Math.cos(a) * far, z = Math.sin(a) * far, r = this.roll(6.5, 9);
            if (this.land.use((int) x, (int) z) != Land.STREET || this.squares.stream().anyMatch(q -> Math.hypot(q[0] - x, q[1] - z) < 40 * this.by)) continue;
            int busy = 0;
            for (int px = -9; px <= 9; px += 3) for (int pz = -9; pz <= 9; pz += 3) {
                byte use = this.land.use((int) x + px, (int) z + pz);
                if (use != Land.FREE && use != Land.STREET) busy++;
            }
            if (busy == 0) this.square(x, z, r);
        }
    }

    /** From each gate a road looks for the easiest way to the ground of the world. */
    private void roads() {
        for (Outline.Gate gate : this.o.gates) {
            Brush q = this.g.turned(gate.turn()).at(gate.side(), 0, gate.out() - CityShape.WALL);
            for (int x = -5; x <= 5; x++) for (int z = 100; z <= 104; z++) this.land.pad(q.px(x, z), q.pz(x, z), 0, Math.abs(x) <= 2 ? Land.STREET : Land.YARD);
            int m = this.land.radius;
            for (int i = 0; i < this.land.use.length; i++) if (this.land.use[i] == Land.KEEP && this.past[i] > 9) this.land.use[i] = Land.FREE;
            int x = q.px(0, 105), z = q.pz(0, 105);
            if (this.great) {
                int[] exit = Road.exit(this.site.plan.seed, gate.turn());
                int fx = q.px(0, 1) - q.px(0, 0), fz = q.pz(0, 1) - q.pz(0, 0);
                this.site.road(x, z, 0, 2.4, (px, pz) -> Math.abs(px - exit[0]) <= 1 && Math.abs(pz - exit[1]) <= 1, (px, pz) -> this.past(px, pz) < 12 || px * fx + pz * fz < Math.abs(px * fz - pz * fx) * 0.8);
            } else this.site.road(x, z, 0, 2.4, (px, pz) -> this.past(px, pz) > 29 || Math.max(Math.abs(px), Math.abs(pz)) > m - 4, (px, pz) -> this.past(px, pz) < 12);
        }
        this.shut();
    }

    /** nobody builds at the foot of the walls or beyond them */
    private void shut() {
        for (int i = 0; i < this.land.use.length; i++) if (this.land.use[i] == Land.FREE && this.past[i] > -9.4) this.land.use[i] = Land.KEEP;
    }

    private Lot university, arena, theatre;

    /** what only capitals have: each looks for a round place of its own */
    private void sights() {
        double[] a = this.place(27, 0.62), level = a;
        if (a != null) {
            int h = Math.round(this.land.soft((int) a[0], (int) a[1]));
            this.square(a[0], a[1], 27);
            this.squares.removeLast();
            this.site.squares.removeLast();
            for (int x = -23; x <= 23; x++) for (int z = -23; z <= 23; z++) if (Math.hypot(x, z) <= 22.6) this.land.use((int) a[0] + x, (int) a[1] + z, Land.FREE);
            Brush b = new Brush(this.site.plan, (int) a[0], 0, (int) a[1], Rotation.NONE);
            this.arena = this.grand.fixed(b, -22, -22, 45, 45, 22, 1, Rotation.NONE, h);
        }
        a = this.place(19, 0.7);
        if (a != null) {
            int h = Math.round(this.land.soft((int) a[0], (int) a[1]));
            this.square(a[0], a[1], 19);
            this.squares.removeLast();
            this.site.squares.removeLast();
            Brush b = new Brush(this.site.plan, (int) a[0], 0, (int) a[1], this.g.turn);
            for (int x = -15; x <= 14; x++) for (int z = -16; z <= 15; z++) this.land.use(b.px(x, z), b.pz(x, z), Land.FREE);
            this.theatre = this.grand.fixed(b, 14, -15, 31, 28, 15, 1, Rotation.CLOCKWISE_90, h);
        }
        // a second market
        a = this.place(16, 0.6);
        if (a != null) this.square(a[0], a[1], 15);
    }

    /** a free round piece within the walls, about so far out. @return its middle or null */
    private double[] place(int r, double part) {
        double[] best = null;
        double least = 1e9;
        for (int t = 0; t < 400; t++) {
            double a = this.roll(0, 6.28), far = this.within(a, 13 + r) * this.roll(0.55, 1);
            int x = (int) Math.round(Math.cos(a) * far), z = (int) Math.round(Math.sin(a) * far);
            if (this.past(x, z) > -13 - r || far < this.r + r + 6) continue;
            boolean free = true;
            for (int px = -r - 2; px <= r + 2 && free; px += 2) for (int pz = -r - 2; pz <= r + 2; pz += 2) if (Math.hypot(px, pz) <= r + 2 && this.land.use(x + px, z + pz) != Land.FREE) free = false;
            double score = Math.abs(far / this.within(a, 11) - part) * 60 + this.roll(0, 14.0);
            if (!free || score >= least) continue;
            least = score;
            best = new double[]{x, z};
        }
        return best;
    }

    private void build() {
        Site site = this.site;
        if (this.templeLot != null) {
            if (this.great && site.faith == Faith.OLD) this.grand.shrine(this.templeLot);
            else if (this.dark) BlackTemple.draw(site, this.templeLot);
            else Cathedral.draw(site, this.templeLot);
        } else new Temples(site).temple(true, this.around(0, 0, 0.4));
        if (this.hallLot != null) Palace.draw(site, this.hallLot);
        if (this.arena != null) this.grand.arena(this.arena);
        if (this.theatre != null) this.grand.theatre(this.theatre);
        if (this.great) {
            this.university = this.lot(41, 36, 20, 5, this.around(-this.temple[0] * 0.6, -this.temple[1] * 0.6, 0.3));
            if (this.university != null) this.grand.university(this.university);
        }
        Palace.barracks(site, this.barracks, this.gate);
        if (this.cloister != null) Palace.cloister(site, this.cloister);
        this.ramparts.towers();
        this.ramparts.den(this.den);
        this.green = new Green(site);
        this.trades();
    }

    private void stalls(double cx, double cz, double r, int n) {
        List<String> colors = List.of("red", "blue", "yellow", "green", "orange", "purple", "light_blue", "white");
        List<String> goods = List.of("shop_food", "shop_cloth", "shop_smith", "shop_food", "shop_hunt", "shop_mage", "shop_food", "shop_cloth");
        double turn = this.roll(0, 1.0);
        for (int i = 0; i < n; i++) {
            double a = (i + turn) * Math.PI * 2 / n;
            int dx = (int) Math.round(Math.cos(a) * r), dz = (int) Math.round(Math.sin(a) * r), px = (int) cx + dx, pz = (int) cz + dz, y = this.land.pad(px, pz);
            boolean clear = y != Short.MIN_VALUE;
            for (int ax = -2; ax <= 2; ax++) for (int az = -2; az <= 2; az++) {
                clear &= this.land.use(px + ax, pz + az) == Land.PLAZA && this.land.pad(px + ax, pz + az) == y;
                for (int q = 1; q <= 4; q++) clear &= this.site.plan.free(px + ax, y + q, pz + az);
            }
            if (!clear) continue;
            Rotation turned = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90 : dz > 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
            this.works.stall(new Brush(this.site.plan, px, y, pz, turned).at(-1, 0, -1), this.dark ? i % 2 == 0 ? "red" : "black" : colors.get(i % 8), goods.get(i % 8), i == 4 ? Job.HUNTER : i % 8 == 0 ? Job.COOK : Job.MERCHANT);
        }
    }

    private void trades() {
        Taste square = this.around(0, 0, 0.4), nobles = this.around(this.palace[0], this.palace[1], 0.3), poor = this.poor(), any = this.around(0, 0, 0.1);
        BlockPos w = this.west.pos(-60, 0, 30), s = this.gate.pos(20, 0, 66);
        Taste crafts = this.around(w.getX(), w.getZ(), 0.35), gate = this.around(s.getX(), s.getZ(), 0.35);
        double[] second = this.squares.isEmpty() ? new double[]{30, 30, 0} : this.squares.getFirst();
        Taste market = this.around(second[0], second[1], 0.4);
        if (!this.great) {
            if (this.dice.nextInt(3) > 0) this.works.fountain(4);
            else this.marks.heart(this.r);
        }
        this.stalls(0, 0, this.great ? 15 : this.r * 0.68, this.great ? 8 : this.roll(5, 8));
        for (int i = 0; i < this.squares.size(); i++) {
            double[] q = this.squares.get(i);
            int x = (int) q[0], z = (int) q[1], y = this.land.pad(x, z);
            if (y == Short.MIN_VALUE || this.land.use(x, z) != Land.PLAZA) continue;
            Landmarks.Mark[] all = {Landmarks.Mark.WELL, Landmarks.Mark.CROSS, Landmarks.Mark.STATUE, Landmarks.Mark.OBELISK, Landmarks.Mark.BELL, Landmarks.Mark.SUNDIAL};
            Landmarks.Mark m = all[(i + this.dice.nextInt(3)) % all.length];
            this.marks.draw(m, new Brush(this.site.plan, x, y, z, Rotation.NONE));
            if (q[2] > 9) this.stalls(x, z, q[2] * 0.72, this.great ? 8 : 5);
        }
        this.trades.tavern(square, this.roll(1, 2));
        this.trades.hall(square);
        this.shops(square);
        this.trades.envoys(nobles);
        this.trades.smithy(crafts);
        this.trades.smithy(crafts);
        this.works.stables(gate);
        this.trades.tavern(gate, 1);
        this.trades.mageTower(this.around(this.temple[0] * 0.8, this.temple[1] * 0.8, 0.35));
        this.crafts.training(gate);
        this.crafts.caravan(gate);
        Taste mid = this.around(second[0], second[1], 0.2);
        this.trade(this.design.living(), mid, crafts);
        if (this.great) {
            this.trades.tavern(market, 2);
            this.trades.tavern(crafts, 1);
            this.grand.baths(nobles);
            this.shops(market);
            this.trades.smithy(crafts);
            this.trades.shop("shop_food", Job.COOK, crafts);
            this.trades.shop("shop_mage", Job.MAGE, this.around(this.temple[0], this.temple[1], 0.4));
            this.trades.shop("shop_cloth", Job.MERCHANT, nobles);
            this.works.stables(market);
            this.trades.mageTower(poor);
            this.trades.guardhouse(8, market);
            this.trades.guardhouse(8, crafts);
            this.trades.guardhouse(8, nobles);
            this.crafts.marketHall(market);
            this.crafts.warehouse(gate);
            this.crafts.washhouse(poor);
            this.folk.graveyard(this.around(this.temple[0] * 1.3, this.temple[1] * 1.3, 0.3));
        } else if (this.dice.nextBoolean()) this.crafts.washhouse(poor);
        int rich = this.great ? this.roll(9, 13) : 2 + this.design.wealth() * 2;
        for (int i = 0; i < rich; i++) this.homes.home(nobles, this.roll(5, 7), false);
        for (int i = 0; i < (this.great ? 16 : 10 - this.design.wealth() * 3); i++) Palace.hut(this.site, poor);
        // some of them in the oldest way of their lineage
        if (this.great) for (int i = 0; i < 24; i++) switch (this.race) {
            case ELF -> this.folk.bower(any);
            case FELINE -> this.folk.adobe(any, i % 3 == 0 ? 2 : 1);
            case ORC -> {
                if (i < 6) this.folk.longhouse(any);
                else if (i < 16) this.folk.tent(any);
            }
            default -> {
            }
        }
        for (int i = 0; i < (this.great ? 3 : this.design.age() == 0 ? 2 : 1); i++) this.homes.unfinished(any);
        int want = this.great ? 420 : 190, misses = 0;
        for (int t = 0; t < (this.great ? 150 : 70) && this.site.beds.size() < want && misses < 3; t++) if (!this.homes.home(any, this.roll(2, 4), true)) misses++;
        this.green.things(this.great ? 46 : 24, this.great ? 146 : 78);
    }

    private void shops(Taste taste) {
        this.trades.shop("shop_food", Job.COOK, taste);
        this.trades.shop("shop_cloth", Job.MERCHANT, taste);
        this.trades.shop("shop_mage", Job.MAGE, taste);
        this.trades.shop("shop_hunt", Job.HUNTER, taste);
    }

    /** the quarter of what the city lives from */
    private void trade(Livelihood living, Taste mid, Taste crafts) {
        switch (living) {
            case FARMING, HERDING -> {
                this.crafts.marketHall(mid);
                this.crafts.barn(crafts);
                this.crafts.dyers(crafts);
            }
            case LUMBER, MINING -> {
                this.crafts.warehouse(mid);
                this.crafts.sawyard(crafts);
                this.trades.smithy(crafts);
            }
            case CRAFT -> {
                this.crafts.pottery(crafts);
                this.crafts.dyers(crafts);
                this.trades.shop("shop_cloth", Job.MERCHANT, mid);
            }
            case TRADE -> {
                this.crafts.marketHall(mid);
                this.crafts.warehouse(mid);
                this.crafts.warehouse(crafts);
            }
            case ARMS -> {
                this.trades.guardhouse(6, mid);
                this.trades.smithy(crafts);
                this.crafts.watch(mid, 3);
            }
            case ARCANE -> {
                this.trades.mageTower(mid);
                this.crafts.herbs(mid);
                this.trades.shop("shop_mage", Job.MAGE, mid);
            }
            case HOLY -> {
                this.crafts.hostel(mid);
                this.crafts.herbs(mid);
            }
            default -> {
                this.crafts.smokehouse(crafts, this.folk);
                this.trades.shop("shop_hunt", Job.HUNTER, mid);
            }
        }
    }

    /** farms, mills and pens along the roads before the walls */
    private void outside() {
        Works w = new Works(this.site);
        for (Outline.Gate gate : this.o.gates) {
            int[] p = Outline.local(gate.turn(), gate.side(), 190);
            double[] c = this.turn(p[0], p[1]);
            Taste near = (px, pz, _, _) -> Math.hypot(px - c[0], pz - c[1]) * 0.2 + (this.past(px, pz) > 13 && Math.max(Math.abs(px), Math.abs(pz)) < 200 ? 0 : 1e19);
            if (this.dice.nextBoolean()) w.mill(near);
            else this.crafts.barn(near);
            this.homes.gap = 1;
            this.homes.home(near, 3, false);
            this.homes.home(near, 2, false);
            this.green.pen(near);
            for (int f = 0; f < 4; f++) this.green.field(near);
            if (this.dice.nextBoolean()) this.crafts.orchard(near);
            else this.crafts.fold(near);
        }
    }

    private void finish() {
        this.green.lamps(12);
        boolean dry = !this.site.style.turf.equals("grass_block");
        String trunk = this.site.style.trunk;
        this.green.bare = (x, z) -> this.past(x, z) > -5 && this.past(x, z) < 13;
        this.green.trees(this.race == Race.ELF ? 0.8 : dry ? 0.2 : 0.38, this.great ? 204 : 116, trunk.startsWith("spruce") ? new Green.Tree[]{Green.Tree.CONE, Green.Tree.CONE, Green.Tree.ROUND} : trunk.startsWith("acacia") || trunk.startsWith("jungle") ? new Green.Tree[]{Green.Tree.WIDE} : new Green.Tree[]{Green.Tree.ROUND, Green.Tree.ROUND, Green.Tree.GREAT});
        this.green.weeds(dry ? 0.05 : 0.12, 0.04);
        Site site = this.site;
        if (this.great) {
            site.patrol(6, 9, 23, 8);
            site.patrol(12, 24, 95, 12);
            site.patrol(10, 95, 148, 16);
        } else {
            site.patrol(4, 5, 18, 8);
            site.patrol(8, 24, 80, 12);
        }
        for (int i = 0; i < (this.great ? 7 : 4); i++) {
            BlockPos at = site.corner(this.great ? 60 : 46, this.great ? 146 : 80);
            if (at != null) site.post(at, Job.BEGGAR, 14 + i * (this.great ? 3 : 1), -1);
        }
        site.settle(this.great ? 180 : 100, () -> site.idle(this.great ? 130 : 70));
    }
}
