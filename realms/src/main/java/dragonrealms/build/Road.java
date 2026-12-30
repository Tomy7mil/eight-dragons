package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** A road over open land from one of the gates of a capital to a village that belongs to it. */
final class Road {
    /** how far from the middle of the capital the streets of its own end */
    static final int START = 209;
    private static final int STEP = 4;
    private static final double HALF = 1.7;

    private record Key(Object world, BlockPos from, BlockPos to) {
    }

    private static final Map<Key, Road> KNOWN = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Road> eldest) {
            return this.size() > 12;
        }
    });

    /** one point for every block: x, z and height, in the world */
    private final List<double[]> way;
    private final Site site;
    private final java.util.Set<Long> kept = new java.util.HashSet<>();

    Road(List<double[]> way, Site site) {
        this.way = way;
        this.site = site;
        for (double[] p : way) for (int a = -4; a <= 4; a += 4) for (int b = -4; b <= 4; b += 4) this.kept.add((long) (Mth.floor(p[0]) + a >> 2) << 32 | (Mth.floor(p[1]) + b >> 2) & 0xffffffffL);
    }

    static void forget() {
        KNOWN.clear();
    }

    /** Where the road of a gate leaves the capital, from its middle. The drawing of the capital leads its street to the same point. */
    static int[] exit(long seed, Rotation gate) {
        int side = (int) Math.floorMod(seed >> 17 + gate.ordinal() * 5, 21L) * 6 - 60;
        Direction f = CityShape.gate(seed), r = f.getClockWise();
        f = gate.rotate(f);
        r = gate.rotate(r);
        return new int[]{f.getStepX() * START + r.getStepX() * side, f.getStepZ() * START + r.getStepZ() * side};
    }

    static Road of(ServerLevel level, Realm capital, Realm vassal, Rotation gate, int sea, Relief relief) {
        Key key = new Key(level.dimension(), capital.centre(), vassal.centre());
        Road known = KNOWN.get(key);
        if (known != null) return known;
        Site site = Sites.get(level, vassal, sea, relief);
        Road road = new Road(find(capital, vassal, gate, sea, relief, site), site);
        KNOWN.put(key, road);
        return road;
    }

    static List<double[]> find(Realm capital, Realm vassal, Rotation gate, int sea, Relief relief, Site site) {
        List<double[]> way = site.design == null ? List.of() : find(capital, vassal, gate, sea, relief, site, true);
        return way.isEmpty() ? find(capital, vassal, gate, sea, relief, site, false) : way;
    }

    /** whether a house or its yard is so close that a road would go through it */
    private static boolean built(Site site, int x, int z) {
        for (int a = -5; a <= 5; a++) for (int b = -5; b <= 5; b++) {
            byte use = site.land.use(x + a, z + b);
            if (use == Land.HOUSE || use == Land.PROP) return true;
        }
        return false;
    }

    private static List<double[]> find(Realm capital, Realm vassal, Rotation gate, int sea, Relief relief, Site site, boolean careful) {
        BlockPos c = capital.centre(), v = vassal.centre();
        int[] exit = exit(capital.seed(), gate);
        int x0 = c.getX() + exit[0], z0 = c.getZ() + exit[1];
        // to that lane of the village that is closest
        int x1 = v.getX(), z1 = v.getZ();
        double least = 1e18;
        for (Site.End e : site.ends) {
            double far = Math.hypot(v.getX() + e.x() - x0, v.getZ() + e.z() - z0);
            if (far < least) {
                least = far;
                x1 = v.getX() + (int) Math.round(e.x());
                z1 = v.getZ() + (int) Math.round(e.z());
            }
        }
        int margin = 56, left = Math.min(x0, x1) - margin, back = Math.min(z0, z1) - margin, n = (Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)) + margin * 2) / STEP + 2;
        int[] high = relief.grid(left, back, n, STEP);
        double[] cost = new double[n * n];
        int[] from = new int[n * n];
        Arrays.fill(cost, 1e18);
        int start = (x0 - left) / STEP * n + (z0 - back) / STEP, end = (x1 - left) / STEP * n + (z1 - back) / STEP;
        record Node(int at, double cost) {
        }
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::cost));
        cost[start] = 0;
        from[start] = -1;
        open.add(new Node(start, 0));
        while (!open.isEmpty()) {
            Node node = open.poll();
            if (node.at == end) break;
            if (node.cost > cost[node.at]) continue;
            int i = node.at / n, j = node.at % n;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                int p = i + a, q = j + b;
                if (a == 0 && b == 0 || p < 0 || q < 0 || p >= n || q >= n) continue;
                int next = p * n + q, wx = left + p * STEP, wz = back + q * STEP;
                // around both places, not through them
                if (next != end && (Math.max(Math.abs(wx - c.getX()), Math.abs(wz - c.getZ())) < START - 3 || Math.hypot(wx - v.getX(), wz - v.getZ()) < Math.min(40, Math.hypot(x1 - v.getX(), z1 - v.getZ()) - 3))) continue;
                if (careful && next != end && Math.max(Math.abs(wx - x1), Math.abs(wz - z1)) > 5 && built(site, wx - v.getX(), wz - v.getZ())) continue;
                double length = Math.hypot(a, b), rise = (high[next] - high[node.at]) / (length * STEP);
                double sum = node.cost + length * (1 + rise * rise * 30 + (high[next] < sea ? 3 : 0) + site.plan.noise(wx * 0.03, 5, wz * 0.03) * 0.8);
                if (sum >= cost[next]) continue;
                cost[next] = sum;
                from[next] = node.at;
                open.add(new Node(next, sum));
            }
        }
        if (cost[end] > 1e17) return List.of();
        List<double[]> way = new ArrayList<>();
        for (int at = end; at >= 0; at = from[at]) way.addFirst(new double[]{left + at / n * STEP, back + at % n * STEP, Math.max(high[at], sea + 1)});
        way.getFirst()[0] = x0;
        way.getFirst()[1] = z0;
        way.getLast()[0] = x1;
        way.getLast()[1] = z1;
        for (int k = 0; k < 2; k++) {
            List<double[]> soft = new ArrayList<>();
            soft.add(way.getFirst());
            for (int i = 0; i + 1 < way.size(); i++) for (int t = 1; t <= 3; t += 2) {
                double[] a = way.get(i), b = way.get(i + 1);
                soft.add(new double[]{Mth.lerp(t / 4.0, a[0], b[0]), Mth.lerp(t / 4.0, a[1], b[1]), Mth.lerp(t / 4.0, a[2], b[2])});
            }
            soft.add(way.getLast());
            way = soft;
        }
        List<double[]> all = new ArrayList<>();
        for (int i = 0; i + 1 < way.size(); i++) {
            double[] a = way.get(i), b = way.get(i + 1);
            int m = Math.max(1, (int) Math.round(Math.hypot(b[0] - a[0], b[1] - a[1])));
            for (int k = 0; k < m; k++) all.add(new double[]{Mth.lerp(k / (double) m, a[0], b[0]), Mth.lerp(k / (double) m, a[1], b[1]), Mth.lerp(k / (double) m, a[2], b[2])});
        }
        // never steeper than a stair of slabs
        for (int turn = 0; turn < 6; turn++) {
            for (int i = 1; i < all.size(); i++) all.get(i)[2] = Math.clamp(all.get(i)[2], all.get(i - 1)[2] - 0.45, all.get(i - 1)[2] + 0.45);
            for (int i = all.size() - 2; i >= 0; i--) all.get(i)[2] = Math.clamp(all.get(i)[2], all.get(i + 1)[2] - 0.45, all.get(i + 1)[2] + 0.45);
        }
        return all;
    }

    /** where no tree may grow */
    static boolean forbids(Object world, int x, int z) {
        synchronized (KNOWN) {
            for (Map.Entry<Key, Road> e : KNOWN.entrySet()) if (e.getKey().world == world && e.getValue().kept.contains((long) (x >> 2) << 32 | (z >> 2) & 0xffffffffL)) return true;
        }
        return false;
    }

    /** the part of it in the columns of a box */
    void place(Mason.Canvas c, int x0, int z0, int x1, int z1, int sea) {
        if (this.way.isEmpty()) return;
        int w = x1 - x0 + 1, d = z1 - z0 + 1;
        double[] near = new double[w * d], high = new double[w * d];
        int[] index = new int[w * d];
        Arrays.fill(near, 99);
        for (int i = 0; i < this.way.size(); i++) {
            double[] p = this.way.get(i);
            if (p[0] < x0 - 6 || p[0] > x1 + 6 || p[1] < z0 - 6 || p[1] > z1 + 6) continue;
            for (int x = Math.max(x0, Mth.floor(p[0] - 5)); x <= Math.min(x1, p[0] + 5); x++) for (int z = Math.max(z0, Mth.floor(p[1] - 5)); z <= Math.min(z1, p[1] + 5); z++) {
                double far = Math.hypot(x - p[0], z - p[1]);
                int k = (x - x0) * d + z - z0;
                if (far >= near[k]) continue;
                near[k] = far;
                high[k] = p[2];
                index[k] = i;
            }
        }
        Style s = this.site.style;
        Paint path = this.site.mix(s.path);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int k = (x - x0) * d + z - z0;
            if (near[k] > HALF + 3.3) continue;
            int top = c.top(x, z), a = top;
            while (a > c.floor() && !Mason.ground(c.get(x, a, z))) a--;
            int halves = (int) Math.round(high[k] * 2), want = Math.floorDiv(halves, 2);
            if (near[k] > HALF + 0.2) {
                // the hill gives way at both sides
                int most = want + (int) Math.ceil(near[k] - HALF);
                if (a > most && a < most + 12) {
                    BlockState skin = c.get(x, a, z);
                    for (int y = most + 1; y <= top; y++) c.set(x, y, z, Kit.AIR);
                    c.set(x, most, z, skin);
                }
                continue;
            }
            boolean bridge = a < sea - 1 || a < want - 4;
            for (int y = want + 1; y <= Math.max(Math.min(top, want + 14), want + 3); y++) c.set(x, y, z, Kit.AIR);
            if (bridge) {
                c.set(x, want, z, Kit.of(s.dark + "_planks"));
                boolean rim = near[k] > HALF - 0.8;
                if (rim) c.set(x, want + 1, z, Kit.of(s.fence));
                if (rim && index[k] % 6 == 0) for (int y = want - 1; y > a; y--) c.set(x, y, z, Kit.of("stripped_" + s.dark + "_log"));
                continue;
            }
            for (int y = a; y < want; y++) c.set(x, y, z, Kit.of(y > want - 3 ? s.soil : s.rock));
            c.set(x, want, z, path.at(x, want, z));
            if ((halves & 1) != 0) c.set(x, want + 1, z, Kit.of(s.step + "_slab"));
        }
        // lamps at one side and the other, and a bench half way
        for (int i = 14; i + 8 < this.way.size(); i += 22) {
            double[] p = this.way.get(i), q = this.way.get(i + 3);
            double far = Math.max(0.1, Math.hypot(q[0] - p[0], q[1] - p[1])), side = i / 22 % 2 == 0 ? 1 : -1;
            int x = (int) Math.round(p[0] - (q[1] - p[1]) / far * side * (HALF + 1.5)), z = (int) Math.round(p[1] + (q[0] - p[0]) / far * side * (HALF + 1.5));
            if (x < x0 || x > x1 || z < z0 || z > z1) continue;
            int a = c.top(x, z);
            while (a > c.floor() && !Mason.ground(c.get(x, a, z))) a--;
            if (a < sea || Math.abs(a - p[2]) > 4) continue;
            for (int y = a + 1; y <= a + 4; y++) c.set(x, y, z, y <= a + 1 ? this.site.foot().at(x, y, z) : Kit.of(y <= a + 3 ? s.rail : s.lamp));
        }
    }
}
