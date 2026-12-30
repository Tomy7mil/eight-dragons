package dragonrealms.build;

import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the walls of a city or a capital run since version 20. It comes out of the seed alone, so that guards, gates and judges know it
 * without looking at the world. Its own coordinates are thought like those of {@link CityShape}: the main gate is in the south.
 */
final class Outline {
    /** A gate: which side it is on, counted from the main one, how far to that side's right hand, and how far out. */
    record Gate(Rotation turn, int side, int out) {
    }

    /** the four sides in the order in which they are walked: south, west, north, east */
    static final Rotation[] ROUND = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};
    final Kind kind;
    final Direction front;
    /** the corners, one after another */
    final int[][] points;
    /** the first one is the main gate */
    final List<Gate> gates = new ArrayList<>();
    /** how far the straight piece of every side is from the centre, where its middle is, and how far it goes to both sides of that */
    final int[] out = new int[4], mid = new int[4], low = new int[4], high = new int[4];
    /** where towers stand, besides those of the gates */
    final List<int[]> towers = new ArrayList<>();
    /** the sewer runs along this line from under the prison to here */
    final int sewer, outfall;
    /** on the west side: where the zero of the ivy and that of the house of the smugglers are; a gate there needs room */
    final int ivy, den;
    /** the side where the castle or the citadel is, and that where the water is or might be */
    final Rotation seat;

    private static final Map<Long, Outline> KNOWN = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Outline> eldest) {
            return this.size() > 64;
        }
    };

    /** the walls of a place, or null if they are the old ones, or if there are none */
    @Nullable
    static Outline of(Kind kind, long seed) {
        if (!kind.walled() || !Places.fresh(seed)) return null;
        synchronized (KNOWN) {
            return KNOWN.computeIfAbsent(seed * 2 + (kind == Kind.KINGDOM ? 1 : 0), _ -> new Outline(kind, seed));
        }
    }

    private Outline(Kind kind, long seed) {
        this.kind = kind;
        this.front = CityShape.gate(seed);
        Design design = Design.of(seed);
        RandomSource dice = new LegacyRandomSource(seed * 0x9E3779B97F4A7C15L + 99);
        boolean great = kind == Kind.KINGDOM;
        // everything is thought for a city whose walls are about 90 blocks away
        double by = great ? 1.72 : 1;
        Design.Family family = design.family();
        for (int i = 0; i < 4; i++) {
            this.out[i] = roll(dice, 80, 95);
            this.mid[i] = roll(dice, -10, 10);
            this.low[i] = roll(dice, 27, 40);
            this.high[i] = roll(dice, 27, 40);
        }
        // the seat of who rules is never at the main gate
        // in the west are the ways of the thieves: a castle would sit on them
        int seat = great ? 2 + dice.nextInt(2) : family == Design.Family.KNOLL ? 2 : family == Design.Family.FORT ? 2 + dice.nextInt(2) : 1 + dice.nextInt(3);
        this.seat = ROUND[seat];
        // points between one side and the next where the wall does not simply go straight on, by the side that they follow
        List<List<double[]>> between = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        switch (family) {
            case GRID -> {
                int a = roll(dice, 72, 80), b = roll(dice, 74, 82);
                for (int i = 0; i < 4; i++) {
                    this.out[i] = (i % 2 == 0 ? a : b) + roll(dice, -2, 2);
                    this.mid[i] = roll(dice, -9, 9);
                    int most = (i % 2 == 0 ? b : a) - roll(dice, 9, 15);
                    this.low[i] = most + this.mid[i];
                    this.high[i] = most - this.mid[i];
                }
            }
            case HOLY -> {   // as round as stones allow
                for (int i = 0; i < 4; i++) {
                    this.out[i] = i == 2 ? 95 : roll(dice, 91, 94);
                    this.mid[i] = 0;
                    this.low[i] = this.high[i] = 27;
                    for (double t : new double[]{33, 57}) {
                        int[] p = local(ROUND[i], (int) Math.round(-Math.sin(Math.toRadians(t)) * 98), (int) Math.round(Math.cos(Math.toRadians(t)) * 98));
                        between.get(i).add(new double[]{p[0], p[1]});
                    }
                }
            }
            case KNOLL -> {   // like an egg, narrow where the palace is
                this.out[0] = roll(dice, 80, 87);
                this.low[0] = 44;
                this.high[0] = 44;
                this.out[2] = 97;
                this.low[2] = this.high[2] = roll(dice, 24, 27);
                this.mid[2] = 0;
                this.out[1] = this.out[3] = roll(dice, 80, 90);
                this.mid[1] = roll(dice, 7, 13);
                this.mid[3] = -roll(dice, 12, 20);
                this.low[1] = this.high[1] = 36;
                this.low[3] = this.high[3] = 27;
            }
            case SHORE -> {   // straight along the water, round behind
                int side = this.water(seed);
                for (int i = 0; i < 4; i++) {
                    this.mid[i] = 0;
                    this.low[i] = this.high[i] = 27;
                    this.out[i] = roll(dice, 88, 93);
                    if (i == side || (i + 1) % 4 == side) continue;
                    for (double t : new double[]{33, 57}) {
                        int[] p = local(ROUND[i], (int) Math.round(-Math.sin(Math.toRadians(t)) * 95), (int) Math.round(Math.cos(Math.toRadians(t)) * 95));
                        between.get(i).add(new double[]{p[0], p[1]});
                    }
                }
                this.out[side] = roll(dice, 68, 76);
                this.low[side] = this.high[side] = roll(dice, 68, 74);
            }
            case TWIN -> {   // an old town and a new one, and a waist between them
                int hand = dice.nextBoolean() ? 1 : -1, waist = roll(dice, 58, 64);
                this.out[1] = roll(dice, 93, 98);
                this.out[3] = roll(dice, 93, 98);
                this.out[0] = roll(dice, 76, 82);
                this.out[2] = roll(dice, 76, 82);
                this.mid[0] = hand > 0 ? 36 : -22;
                this.low[0] = 38;
                this.high[0] = 24;
                this.mid[2] = -hand * 38;
                this.low[2] = this.high[2] = 23;
                this.low[1] = this.high[1] = this.low[3] = this.high[3] = roll(dice, 34, 40);
                // the south is walked from the east to the west, the north the other way
                double other = 80;
                if (hand > 0) {
                    between.get(0).add(new double[]{-16, waist});
                    between.get(0).add(new double[]{-32, other - 4});
                    between.get(0).add(new double[]{-60, other});
                } else {
                    between.get(3).add(new double[]{60, other});
                    between.get(3).add(new double[]{32, other - 4});
                    between.get(3).add(new double[]{14, waist});
                }
                // and in the north
                if (hand > 0) {
                    between.get(1).add(new double[]{-60, -other});
                    between.get(1).add(new double[]{-30, -other + 4});
                    between.get(1).add(new double[]{-8, -waist});
                } else {
                    between.get(2).add(new double[]{8, -waist});
                    between.get(2).add(new double[]{30, -other + 4});
                    between.get(2).add(new double[]{60, -other});
                }
            }
            case CANAL -> {   // long, with the water down its middle
                int across = dice.nextInt(2);
                for (int i = 0; i < 4; i++) {
                    boolean end = i % 2 == across;
                    this.out[i] = end ? roll(dice, 93, 98) : roll(dice, 72, 78);
                    this.mid[i] = end ? 0 : roll(dice, -8, 8);
                    this.low[i] = this.high[i] = end ? 28 : 50;
                }
            }
            case FORT -> {   // the palace has walls of its own, stuck to those of the town
                for (int i = 0; i < 4; i++) {
                    this.out[i] = roll(dice, 78, 86);
                    if (i != seat) continue;
                    this.out[i] = 98;
                    this.mid[i] = 0;
                    this.low[i] = this.high[i] = 27;
                    int before = (i + 3) % 4;
                    for (int[] p : new int[][]{{58, 62}, {33, 68}}) {
                        int[] q = local(ROUND[i], p[0], p[1]);
                        between.get(before).add(new double[]{q[0], q[1]});
                    }
                    for (int[] p : new int[][]{{-33, 68}, {-58, 62}}) {
                        int[] q = local(ROUND[i], p[0], p[1]);
                        between.get(i).add(new double[]{q[0], q[1]});
                    }
                }
            }
            default -> {
                for (int i = 0; i < 4; i++) this.out[i] = roll(dice, 74, 97);
            }
        }
        // the barracks, the ivy and the tunnels need a straight wall
        this.low[0] = Math.max(this.low[0], 40);
        this.high[0] = Math.max(this.high[0], 24);
        this.low[1] = Math.max(this.low[1], 37);
        this.high[1] = Math.max(this.high[1], 34);
        for (int i = 0; i < 4; i++) {
            this.out[i] = (int) Math.round(this.out[i] * by);
            this.mid[i] = (int) Math.round(this.mid[i] * by);
            this.low[i] = (int) Math.round(this.low[i] * by);
            this.high[i] = (int) Math.round(this.high[i] * by);
        }
        this.gates.add(new Gate(Rotation.NONE, this.mid[0], this.out[0]));
        if (great) {
            for (int i = 0; i < 4; i++) if (ROUND[i] == this.seat) {
                this.out[i] = Math.max(158, Math.min(164, this.out[i]));
                this.mid[i] = 0;
                this.low[i] = this.high[i] = Math.max(66, Math.min(80, this.low[i]));
            }
            for (int i = 1; i < 4; i++) if (ROUND[i] != this.seat && this.gates.size() < 3) this.gates.add(new Gate(ROUND[i], this.mid[i], this.out[i]));
        } else if (dice.nextInt(3) == 0) {
            // some cities have a second gate
            int i = 1 + dice.nextInt(3);
            if (i != 1 && ROUND[i] != this.seat) this.gates.add(new Gate(ROUND[i], this.mid[i], this.out[i]));
        }
        boolean gate = this.gates.stream().anyMatch(g -> g.turn == Rotation.CLOCKWISE_90);
        this.ivy = this.mid[1] - (gate ? 14 : 0);
        this.den = this.mid[1] + (gate ? 28 : 0);
        if (gate) this.high[1] = Math.max(this.high[1], 62);
        // nothing goes further than the place itself
        int most = kind.radius - 4;
        List<int[]> all = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            int next = (i + 1) % 4;
            for (int[] end : new int[][]{{1, 0}, {0, 1}}) {
                int[] len = end[0] == 1 ? this.high : this.low;
                while (Math.hypot(this.mid[i] + (end[0] == 1 ? len[i] : -len[i]), this.out[i]) > most && len[i] > 24) len[i]--;
            }
            int[] a = local(ROUND[i], this.mid[i] + this.high[i], this.out[i]), b = local(ROUND[i], this.mid[i] - this.low[i], this.out[i]);
            all.add(a);
            all.add(b);
        }
        List<int[]> whole = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            whole.add(all.get(i * 2));
            whole.add(all.get(i * 2 + 1));
            int[] b = all.get(i * 2 + 1), a = all.get((i * 2 + 2) % 8);
            double gap = Math.hypot(a[0] - b[0], a[1] - b[1]);
            // the walls of a castle that is as broad as a side leave no room for more
            boolean own = great && (ROUND[i] == this.seat || ROUND[(i + 1) % 4] == this.seat) && family != Design.Family.GRID;
            if (!between.get(i).isEmpty() && !own) {
                for (double[] p : between.get(i)) {
                    double far = Math.hypot(p[0], p[1]) * by, less = Math.min(1, most / far);
                    whole.add(new int[]{(int) Math.round(p[0] * by * less), (int) Math.round(p[1] * by * less)});
                }
                continue;
            }
            if (gap < 26 * by) continue;
            // the corner between two sides, further out if the wall is round, or a little inwards as if somebody had not wanted to sell
            double mx = (a[0] + b[0]) / 2.0, mz = (a[1] + b[1]) / 2.0, far = Math.hypot(mx, mz), push = (family == Design.Family.CROSS || family == Design.Family.FORT ? dice.nextInt(17) - 9 : dice.nextInt(7) - 1) * by;
            // the prison and the house of the smugglers are in this corner
            if (i == 0) push = Math.max(push, 3 * by);
            push = Math.min(push, most - far);
            whole.add(new int[]{(int) Math.round(mx * (far + push) / far), (int) Math.round(mz * (far + push) / far)});
        }
        this.points = blunt(whole).toArray(new int[0][]);
        for (int k = 0; k < this.points.length; k++) {
            int[] p = this.points[k], q = this.points[(k + 1) % this.points.length];
            int[] o = this.points[(k + this.points.length - 1) % this.points.length];
            double far = Math.hypot(q[0] - p[0], q[1] - p[1]), back = Math.hypot(o[0] - p[0], o[1] - p[1]);
            // in the corner if its door has room there, or else a few steps beside it
            for (int[] at : new int[][]{p, {(int) Math.round(p[0] + (q[0] - p[0]) / far * Math.min(9, far / 2)), (int) Math.round(p[1] + (q[1] - p[1]) / far * Math.min(9, far / 2))}, {(int) Math.round(p[0] + (o[0] - p[0]) / back * Math.min(9, back / 2)), (int) Math.round(p[1] + (o[1] - p[1]) / back * Math.min(9, back / 2))}}) {
                Direction in = this.inward(at[0], at[1]);
                if (this.past(at[0] + in.getStepX() * 9, at[1] + in.getStepZ() * 9) > -5.8) continue;
                this.tower(at[0], at[1]);
                break;
            }
            int n = (int) Math.round(far / (great ? 46 : 40));
            for (int i = 1; i < n; i++) this.tower((int) Math.round(p[0] + (q[0] - p[0]) * i / (double) n), (int) Math.round(p[1] + (q[1] - p[1]) * i / (double) n));
        }
        this.sewer = this.mid[0] - 26;
        int z = 0;
        while (this.past(this.sewer, z) < 16 && z > -kind.radius - 6) z--;
        this.outfall = z;
    }

    /** Sharp corners are cut off: a tower that stands in one has to have its door in the city. */
    private static List<int[]> blunt(List<int[]> all) {
        List<int[]> out = new ArrayList<>();
        int n = all.size();
        for (int k = 0; k < n; k++) {
            int[] a = all.get((k + n - 1) % n), p = all.get(k), b = all.get((k + 1) % n);
            double ax = a[0] - p[0], az = a[1] - p[1], bx = b[0] - p[0], bz = b[1] - p[1], la = Math.hypot(ax, az), lb = Math.hypot(bx, bz);
            if (la < 1 || lb < 1) continue;
            double angle = Math.toDegrees(Math.acos(Math.clamp((ax * bx + az * bz) / (la * lb), -1, 1)));
            // the walk goes round the middle, so a turn to the other side is a notch
            boolean notch = ax * bz - az * bx > 0 != all.get(0)[0] * (double) all.get(1)[1] - all.get(0)[1] * (double) all.get(1)[0] < 0;
            if (angle > 118 || notch) {
                out.add(p);
                continue;
            }
            double cut = Math.min(13, Math.min(la, lb) * 0.4);
            out.add(new int[]{(int) Math.round(p[0] + ax / la * cut), (int) Math.round(p[1] + az / la * cut)});
            out.add(new int[]{(int) Math.round(p[0] + bx / lb * cut), (int) Math.round(p[1] + bz / lb * cut)});
        }
        return out;
    }

    /** which of the four sides looks to the water, if there is any */
    private int water(long seed) {
        Direction d = Design.water(seed);
        for (int i = 0; i < 4; i++) if (ROUND[i].rotate(this.front) == d) return i;
        return 2;
    }

    private static int roll(RandomSource dice, int least, int most) {
        return least + dice.nextInt(most - least + 1);
    }

    /** a tower, unless something else has to be there */
    private void tower(int x, int z) {
        for (Gate g : this.gates) {
            int[] p = local(g.turn, g.side, g.out);
            if (Math.hypot(x - p[0], z - p[1]) < 27) return;
        }
        int[] ivy = local(Rotation.CLOCKWISE_90, this.ivy - 19, this.out[1]), tunnel = local(Rotation.CLOCKWISE_90, this.den + 15, this.out[1]);
        if (Math.hypot(x - ivy[0], z - ivy[1]) < 11 || Math.hypot(x - tunnel[0], z - tunnel[1]) < 10) return;
        for (int[] t : this.towers) if (Math.hypot(x - t[0], z - t[1]) < 21) return;
        this.towers.add(new int[]{x, z});
    }

    /** from a side to the coordinates of the main gate */
    static int[] local(Rotation turn, int side, int out) {
        return switch (turn) {
            case NONE -> new int[]{side, out};
            case CLOCKWISE_90 -> new int[]{-out, side};
            case CLOCKWISE_180 -> new int[]{-side, -out};
            case COUNTERCLOCKWISE_90 -> new int[]{out, -side};
        };
    }

    private static double[] turned(Direction front, double x, double z) {
        return switch (front) {
            case SOUTH -> new double[]{x, z};
            case WEST -> new double[]{-z, x};
            case NORTH -> new double[]{-x, -z};
            default -> new double[]{z, -x};
        };
    }

    /** from its own coordinates to those of the plan */
    BlockPos plan(int x, int y, int z) {
        double[] p = turned(this.front, x, z);
        return new BlockPos((int) Math.round(p[0]), y, (int) Math.round(p[1]));
    }

    /** blocks beyond the middle of the walls, less than 0 inside; its own coordinates */
    double past(double x, double z) {
        double least = 1e9;
        boolean in = false;
        for (int i = 0, j = this.points.length - 1; i < this.points.length; j = i++) {
            double ax = this.points[i][0], az = this.points[i][1], bx = this.points[j][0], bz = this.points[j][1];
            if (az > z != bz > z && x < (bx - ax) * (z - az) / (bz - az) + ax) in = !in;
            double dx = bx - ax, dz = bz - az, t = Math.clamp(((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz), 0, 1);
            least = Math.min(least, Math.hypot(ax + dx * t - x, az + dz * t - z));
        }
        return in ? -least : least;
    }

    /** the same in the coordinates of the plan */
    double pastPlan(double x, double z) {
        double[] p = switch (this.front) {
            case SOUTH -> new double[]{x, z};
            case WEST -> new double[]{z, -x};
            case NORTH -> new double[]{-x, -z};
            default -> new double[]{-z, x};
        };
        return this.past(p[0], p[1]);
    }

    /** which way the door of a tower that stands here has to look to lead into the city */
    Direction inward(int x, int z) {
        Direction best = Direction.NORTH;
        double least = 1e9;
        for (Direction d : Kit.SIDES) {
            double p = this.past(x + d.getStepX() * 9, z + d.getStepZ() * 9);
            if (p >= least) continue;
            least = p;
            best = d;
        }
        return best;
    }

    /** the side of a piece of wall that looks out, one of four; its own coordinates */
    Direction outside(double x, double z) {
        double least = 1e9, nx = 0, nz = 1;
        for (int i = 0, j = this.points.length - 1; i < this.points.length; j = i++) {
            double ax = this.points[i][0], az = this.points[i][1], bx = this.points[j][0], bz = this.points[j][1], dx = bx - ax, dz = bz - az, t = Math.clamp(((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz), 0, 1);
            double far = Math.hypot(ax + dx * t - x, az + dz * t - z);
            if (far >= least) continue;
            least = far;
            nx = dz;
            nz = -dx;
            // away from the middle
            if (nx * (ax + dx * 0.5) + nz * (az + dz * 0.5) < 0) {
                nx = -nx;
                nz = -nz;
            }
        }
        return Math.abs(nx) > Math.abs(nz) ? nx > 0 ? Direction.EAST : Direction.WEST : nz > 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
