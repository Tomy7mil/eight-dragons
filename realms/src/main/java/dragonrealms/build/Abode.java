package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import net.minecraft.core.Direction;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * A house put together from parts: every wing has a roof of its own form, and its front has windows, a porch, a balcony or an arcade as
 * it likes. What it is inside comes from {@link House} and {@link Comfort}.
 */
final class Abode extends House {
    /** how a roof looks: straight ends, all sides falling, clipped ends, ends like stairs, broken in the middle, to one side only */
    enum Form {GABLE, HIP, HALF, STEPPED, GAMBREL, SHED}

    /** one block broad and two high, two by two, a small one, or tall ones close to each other */
    enum Panes {TALL, PAIR, SMALL, CLOSE}

    private final Map<Wing, Form> forms = new IdentityHashMap<>();
    private final Map<Wing, Double> pitches = new IdentityHashMap<>();
    /** where a roof to one side only falls to */
    private final Map<Wing, Direction> falls = new IdentityHashMap<>();
    /** no roof goes further than this to the left and to the right: there is the next house */
    int left = -99, right = 999;
    Panes panes = Panes.TALL;
    /** boards in the gables, corners of cut stone, posts all along the walls, and a small roof over the door */
    boolean boards, quoins, studs, canopy;
    int dormers;

    Abode(Site site, Style style, Site.Lot lot, int door) {
        super(site, style, lot, door);
    }

    Abode mass(int x0, int z0, int x1, int z1, int storeys, boolean along, Form form, double pitch) {
        this.wing(x0, z0, x1, z1, storeys, along);
        this.forms.put(this.wings.getLast(), form);
        this.pitches.put(this.wings.getLast(), pitch);
        return this;
    }

    /** a low part under a roof that falls away from the house */
    Abode lean(int x0, int z0, int x1, int z1, Direction fall) {
        this.mass(x0, z0, x1, z1, 1, fall.getAxis() == Direction.Axis.Z, Form.SHED, 0.5);
        this.falls.put(this.wings.getLast(), fall);
        return this;
    }

    // ---- roofs

    private int out(Wing v) {
        return v.storeys() > 1 ? this.jetty : 0;
    }

    /** steps from the eaves, or -1 where this roof does not reach */
    private int ring(Wing v, int x, int z) {
        int z1 = v.z1() + this.out(v), a = Math.min(x - v.x0(), v.x1() - x) + 1, c = Math.min(z - v.z0(), z1 - z) + 1;
        if (a < 0 || c < 0 || x < this.left || x > this.right) return -1;
        int u = v.along() ? c : a, q = v.along() ? a : c, half = ((v.along() ? z1 - v.z0() : v.x1() - v.x0()) + 2) / 2;
        return switch (this.forms.getOrDefault(v, Form.GABLE)) {
            case HIP -> Math.min(u, q);
            case HALF -> Math.min(u, q + Math.max(2, half - 2));
            case STEPPED -> q == 0 ? -1 : u;
            case SHED -> switch (this.falls.get(v)) {
                case EAST -> x < v.x0() ? -1 : v.x1() + 1 - x;
                case WEST -> x > v.x1() ? -1 : x - v.x0() + 1;
                case SOUTH -> z < v.z0() ? -1 : z1 + 1 - z;
                default -> z > z1 ? -1 : z - v.z0() + 1;
            };
            default -> u;
        };
    }

    /** the way up from here on a roof, or null on its ridge */
    private Direction rise(Wing v, int x, int z) {
        int z1 = v.z1() + this.out(v);
        if (this.forms.getOrDefault(v, Form.GABLE) == Form.SHED) return this.falls.get(v).getOpposite();
        int dx = v.x0() + v.x1() - 2 * x, dz = v.z0() + z1 - 2 * z, a = Math.min(x - v.x0(), v.x1() - x) + 1, c = Math.min(z - v.z0(), z1 - z) + 1;
        int u = v.along() ? c : a, q = v.along() ? a : c, ring = this.ring(v, x, z);
        boolean across = ring == u;
        int d = across == v.along() ? dz : dx;
        if (d == 0) return null;
        return across == v.along() ? d > 0 ? Kit.S : Kit.N : d > 0 ? Kit.E : Kit.W;
    }

    /** height of the block of the roof of a wing over a column, or -1 */
    @Override
    int top(Wing v, int x, int z) {
        int r = this.ring(v, x, z);
        return r < 0 ? -1 : v.storeys() * this.high + this.lift(v, r);
    }

    private boolean broken(Wing v) {
        return this.forms.get(v) == Form.GAMBREL;
    }

    private int lift(Wing v, int r) {
        double pitch = this.pitches.getOrDefault(v, this.pitch);
        if (this.broken(v)) return r <= 2 ? r * 2 : 5 + (r - 3) / 2;
        return pitch == 0.5 ? 1 + Math.floorDiv(r - 1, 2) : (int) (r * pitch);
    }

    /** flat steps of half a block */
    private boolean gentle(Wing v, int r) {
        return this.broken(v) ? r > 2 : this.pitches.getOrDefault(v, this.pitch) == 0.5;
    }

    private boolean steep(Wing v, int r) {
        return this.broken(v) ? r <= 2 : this.pitches.getOrDefault(v, this.pitch) == 2;
    }

    @Override
    void roofs() {
        Paint upper = this.site.mix(this.boards ? this.s.dark + "_planks" : this.storeys() > 1 || this.s.frame != null ? this.upper : this.wall);
        for (Wing v : this.wings) {
            int z1 = v.z1() + this.out(v), base = v.storeys() * this.high;
            Form form = this.forms.getOrDefault(v, Form.GABLE);
            for (int x = v.x0() - 1; x <= v.x1() + 1; x++) for (int z = v.z0() - 1; z <= z1 + 1; z++) {
                int r = this.ring(v, x, z);
                if (r < 0) continue;
                int y = base + this.lift(v, r);
                boolean hidden = false;
                for (Wing o : this.wings) if (o != v && x >= o.x0() && x <= o.x1() && z >= o.z0() && z <= o.z1() + this.out(o) && (this.top(o, x, z) > y || this.top(o, x, z) == y && this.wings.indexOf(o) < this.wings.indexOf(v) || o.storeys() * this.high >= y)) hidden = true;
                if (hidden) continue;
                int q = v.along() ? x : z, q0 = v.along() ? v.x0() : v.z0(), q1 = v.along() ? v.x1() : z1;
                boolean over = x < v.x0() || x > v.x1() || z < v.z0() || z > z1, rim = (q < q0 || q > q1) && r > 0;
                String of = over ? this.rake : this.roof;
                Direction up = this.rise(v, x, z);
                boolean steep = this.steep(v, r);
                if (this.gentle(v, r)) this.b.slab(x, y, z, of, Math.floorMod(this.broken(v) ? r - 3 : r - 1, 2) == 1);
                else if (up == null) this.b.slab(x, y, z, of, false);
                else this.b.stairs(x, y, z, of, up, false);
                if (steep && r > 0) this.b.set(x, y - 1, z, of);
                if (this.broken(v) && r == 3) this.b.set(x, y - 1, z, of);
                if (up == null && !this.gentle(v, r)) {
                    if (over) this.b.set(x, y - 1, z, of);
                    else this.beamAlong(x, y - (steep ? 2 : 1), z, v.along());
                } else if (rim && !this.gentle(v, r) && up != null && this.b.free(x, y - (steep ? 2 : 1), z)) this.b.stairs(x, y - (steep ? 2 : 1), z, of, up.getOpposite(), true);
                if (over) continue;
                // the walls go up to it, and there is nothing inside
                boolean inside = this.inner(v.storeys() - 1, x, z), end = q == q0 || q == q1;
                int to = y - (steep && r > 0 || this.broken(v) && r == 3 ? 2 : 1);
                boolean middle = up == null || Math.abs((v.along() ? v.z0() + z1 - 2 * z : v.x0() + v.x1() - 2 * x)) == 1 && form != Form.SHED;
                int peak = this.peak(v);
                for (int h = base + (inside ? 0 : 1); h <= to; h++) {
                    if (up == null && !this.gentle(v, r) && h == y - (steep ? 2 : 1)) continue;
                    if (this.higher(v, x, h, z)) continue;
                    if (inside) this.b.air(x, h, z);
                    else if (end && middle && (h == base + 1 || h == base + 2) && peak > base + 4 && form != Form.SHED && this.open(x, h, z, v)) this.b.set(x, h, z, this.s.glass);
                    else if (end && this.s.frame != null && !this.boards && h == base + 3) this.b.set(x, h, z, Kit.with(Kit.of(this.s.frame), "axis", v.along() ? "z" : "x"));
                    else this.b.set(x, h, z, upper.at(x, h, z));
                }
                // ends like stairs stand over the roof
                if (form == Form.STEPPED && end) {
                    Paint stone = this.site.mix(this.wall);
                    for (int h = base + 1; h <= y; h++) if (this.b.get(x, h, z) == null || !Kit.of(this.s.glass).equals(this.b.get(x, h, z))) this.b.set(x, h, z, stone.at(x, h, z));
                    this.b.set(x, y + 1, z, r % 2 == 0 || up == null ? stone.at(x, y + 1, z) : Kit.of(Kit.kin(this.s.step, "slab")));
                    if (up == null) this.b.set(x, y + 2, z, Kit.of(Kit.kin(this.s.step, "slab")));
                }
            }
        }
        for (Wing v : this.wings) if (this.dormers > 0 && v == this.wings.getFirst()) this.dormers(v);
    }

    /** a room of a wing with more floors is there */
    private boolean higher(Wing v, int x, int h, int z) {
        for (Wing o : this.wings) if (o.storeys() > v.storeys() && x >= o.x0() && x <= o.x1() && z >= o.z0() && z <= o.z1() + this.out(o) && h <= o.storeys() * this.high) return true;
        return false;
    }

    /** something can be seen from here: no other wing stands before it */
    private boolean open(int x, int h, int z, Wing v) {
        for (Wing o : this.wings) if (o != v && x >= o.x0() - 1 && x <= o.x1() + 1 && z >= o.z0() - 1 && z <= o.z1() + this.out(o) + 1 && Math.max(this.top(o, x, z), o.storeys() * this.high) >= h) return false;
        return x > this.left && x < this.right;
    }

    private int peak(Wing v) {
        int x = (v.x0() + v.x1()) / 2, z = (v.z0() + v.z1() + this.out(v)) / 2;
        return this.top(v, x, z);
    }

    /** small windows with a roof of their own on the slope over the front */
    private void dormers(Wing v) {
        int z1 = v.z1() + this.out(v), base = v.storeys() * this.high, half = (z1 - v.z0() + 2) / 2;
        if (!v.along() || this.steep(v, 1) || this.gentle(v, 1) || half < 5) return;
        int n = Math.min(this.dormers, (v.x1() - v.x0() - 2) / 5);
        for (int i = 0; i < n; i++) {
            int c = v.x0() + (int) ((i + 0.5) * (v.x1() - v.x0() + 1) / n), z = z1 - 1;
            boolean free = true;
            for (Wing o : this.wings) if (o != v && c + 2 >= o.x0() && c - 2 <= o.x1() && o.z1() + this.out(o) >= z1 - 2) free = false;
            if (!free) continue;
            for (int a = -1; a <= 1; a++) for (int k = 0; k <= 3; k++) {
                if (a == 0) {
                    this.b.air(c, base + 3, z - k);
                    if (k > 0 && k < 3) this.b.air(c, base + 2, z - k);
                    this.b.set(c, base + 4, z - k, this.roof);
                    this.b.slab(c, base + 5, z - k, this.roof, false);
                } else {
                    if (k < 2) this.b.set(c + a, base + 3, z - k, this.s.dark + "_planks");
                    if (k < 3) this.b.stairs(c + a, base + 4, z - k, k == 0 ? this.rake : this.roof, a < 0 ? Kit.E : Kit.W, false);
                }
            }
            this.b.set(c, base + 2, z, this.s.dark + "_planks");
            this.b.set(c, base + 3, z, this.s.glass);
            this.b.set(c, base + 4, z + 1, this.rake);
            for (int a = -1; a <= 1; a += 2) this.b.stairs(c + a, base + 4, z + 1, this.rake, a < 0 ? Kit.E : Kit.W, false);
            this.b.set(c, base + 5, z + 1, Kit.of(Kit.kin(this.rake, "slab")));
        }
    }

    // ---- fronts

    @Override
    void windows(int k) {
        int base = k * this.high, wide = this.panes == Panes.PAIR ? 2 : 1, low = this.panes == Panes.SMALL ? base + 2 : base + 2, tall = this.panes == Panes.SMALL ? 1 : this.high - 2;
        for (Run run : this.runs(k)) {
            if (run.length() < wide) continue;
            int step = this.panes == Panes.CLOSE ? 2 : wide + 2, n = Math.max(1, (run.length() + 1) / step);
            if (this.panes == Panes.CLOSE) n = Math.min(n, 4);
            for (int i = 0; i < n; i++) {
                int at = (int) ((i + 0.5) * run.length() / n - (wide - 1) / 2.0);
                boolean good = true;
                for (int w = 0; w < wide; w++) {
                    int x = run.x(at + w, 0), z = run.z(at + w, 0);
                    if (k == 0 && run.out() == Kit.S && Math.abs(x - this.door) <= 1) good = false;
                    if (this.b.solid(run.x(at + w, 1), base + 2, run.z(at + w, 1)) || !this.b.solid(x, base + 2, z)) good = false;
                    if (run.x(at + w, 1) <= this.left || run.x(at + w, 1) >= this.right) good = false;
                }
                if (!good) continue;
                for (int w = 0; w < wide; w++) for (int y = low; y < low + tall; y++) this.b.set(run.x(at + w, 0), y, run.z(at + w, 0), this.s.glass);
                if (this.shutters && this.panes != Panes.CLOSE) for (int side : new int[]{-1, wide}) for (int y = low; y < low + tall; y++) {
                    int sx = run.x(at + side, 1), sz = run.z(at + side, 1);
                    if (this.b.solid(run.x(at + side, 0), y, run.z(at + side, 0)) && this.b.free(sx, y, sz) && this.lone(sx, sz)) this.b.shutter(sx, y, sz, this.s.shutter, run.out(), true, y > low);
                }
                boolean flowers = this.dice.nextInt(k == 0 ? 4 : 2) == 0;
                for (int w = 0; w < wide && flowers; w++) {
                    int fx = run.x(at + w, 1), fz = run.z(at + w, 1);
                    if (!this.lone(fx, fz) || !this.b.free(fx, base + 1, fz) || !this.b.free(fx, base + 2, fz)) continue;
                    this.b.shutter(fx, base + 1, fz, this.s.shutter, run.out(), false, true);
                    this.b.set(fx, base + 2, fz, "potted_" + this.potted());
                }
            }
            if (this.studs && this.s.frame != null && this.radii == null) for (int i = 0; i < run.length(); i++) {
                int x = run.x(i, 0), z = run.z(i, 0);
                if (Math.floorMod(i, 3) != 2 || k == 0 && run.out() == Kit.S && Math.abs(x - this.door) <= 1) continue;
                boolean clear = true;
                for (int y = base + 1; y < base + this.high; y++) clear &= this.b.solid(x, y, z);
                if (clear) for (int y = base + 1; y < base + this.high; y++) this.b.set(x, y, z, this.s.frame);
            }
        }
        if (this.quoins) for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.wall(k, x, z) && this.out(k, x, z) == null && x > this.left && x < this.right)
            for (int y = base + 1; y <= base + this.high; y++) if (this.b.solid(x, y, z)) this.b.set(x, y, z, this.s.trim);
    }

    @Override
    void front() {
        super.front();
        int z = this.facade();
        if (!this.canopy || z + 1 >= this.d || !this.in(0, this.door, z)) return;
        boolean clear = true;
        for (int a = -1; a <= 1; a++) clear &= this.lone(this.door + a, z + 1) && this.b.free(this.door + a, 4, z + 1);
        if (!clear) return;
        for (int a = -1; a <= 1; a++) this.b.stairs(this.door + a, 4, z + 1, this.roof, Kit.N, false);
        for (int a = -1; a <= 1; a += 2) if (this.b.free(this.door + a, 3, z + 1)) this.b.stairs(this.door + a, 3, z + 1, this.s.dark + "_planks", Kit.N, true);
    }

    /** posts and a low roof along the front. @param x0 its left end @param deep how far it comes out */
    void porch(int x0, int x1, int deep) {
        int z = this.facade();
        for (int x = x0; x <= x1; x++) for (int k = 1; k <= deep; k++) {
            this.b.set(x, 0, z + k, this.s.floor);
            for (int y = 1; y <= 2; y++) this.b.air(x, y, z + k);
        }
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int k = 1; k <= deep; k++) {
            if (z + k >= this.d || x < 0 || x >= this.w) continue;
            // high enough to walk under it
            if (this.b.free(x, 3, z + k)) this.b.slab(x, 3, z + k, x < x0 || x > x1 || k == deep ? this.rake : this.roof, k < deep);
        }
        for (int x = x0; x <= x1; x++) {
            boolean post = x == x0 || x == x1 || Math.abs(x - this.door) == 2 && x1 - x0 > 6;
            if (post && x != this.door) for (int y = 1; y <= 2; y++) if (this.b.free(x, y, z + deep)) this.b.set(x, y, z + deep, this.s.post);
            if (!post && Math.abs(x - this.door) > 1 && x1 - x0 > 5) this.b.set(x, 1, z + deep, this.s.fence);
        }
    }

    /** the upper floor stands on posts over the street. To be called on houses whose {@link #jetty} is that deep */
    void arcade() {
        int z = this.facade() + this.jetty;
        for (int x = 0; x < this.w; x++) if (this.in(1, x, z)) {
            for (int k = 1; k <= this.jetty; k++) {
                this.b.set(x, 0, z - this.jetty + k, this.site.mix(this.s.square).at(x, 0, z));
                for (int y = 1; y < this.high - 1; y++) this.b.air(x, y, z - this.jetty + k);
            }
            boolean end = !this.in(1, x - 1, z) || !this.in(1, x + 1, z);
            if (end || Math.floorMod(x - this.door, 4) == 2) {
                for (int y = 1; y < this.high; y++) this.b.set(x, y, z, y == 1 ? Kit.of(this.s.trim) : Kit.of(this.s.frame == null ? this.s.trim : this.s.frame));
                for (int a = -1; a <= 1; a += 2) if (this.b.free(x + a, this.high - 1, z) && this.in(1, x + a, z)) this.b.stairs(x + a, this.high - 1, z, this.s.dark + "_planks", a < 0 ? Kit.E : Kit.W, true);
            }
        }
        for (int x = this.door - 4; x <= this.door + 4; x += 8) if (this.in(1, x, z - 1) && this.b.free(x, this.high - 1, z - 1)) this.b.set(x, this.high - 1, z - 1, Kit.with(Kit.of(this.s.lamp), "hanging", "true"));
    }

    /** a door on the first floor and some boards before it. @return whether there was a wall for it */
    boolean balcony(int k) {
        if (k >= this.reached || this.rooms == null) return false;
        int base = k * this.high;
        for (Run run : this.runs(k)) {
            if (run.out() != Kit.S || run.length() < 5) continue;
            int m = run.length() / 2, x = run.x(m, 0), z = run.z(m, 0);
            if (z + 1 >= this.d || !this.rooms[k].free(x, z - 1)) continue;
            boolean clear = true;
            for (int a = -2; a <= 2; a++) clear &= this.b.free(x + a, base, z + 1) && this.b.free(x + a, base + 1, z + 1) && this.b.free(x + a, base + 2, z + 1) || Math.abs(a) == 2;
            for (int a = -1; a <= 1; a++) clear &= this.b.get(x + a, base, z + 1) == null || this.b.free(x + a, base, z + 1);
            if (!clear) continue;
            for (int a = -2; a <= 2; a++) {
                if (!this.lone(x + a, z + 1)) return false;
                for (int y = 1; y <= 3; y++) this.b.air(x + a, base + y, z + 1);
                this.b.slab(x + a, base, z + 1, this.s.dark + "_planks", true);
                this.b.set(x + a, base + 1, z + 1, this.s.fence);
                if (Math.abs(a) == 2) this.b.stairs(x + a, base - 1, z + 1, this.s.dark + "_planks", Kit.N, true);
            }
            for (int a = -1; a <= 1; a++) for (int y = 1; y < this.high; y++) if (a != 0 || y == this.high - 1) this.b.set(x + a, base + y, z, this.s.frame == null ? Kit.of(this.s.trim) : Kit.with(Kit.of(this.s.frame), "axis", y == this.high - 1 ? "x" : "y"));
            this.b.door(x, base + 1, z, this.s.door, Kit.S, this.dice.nextBoolean());
            this.rooms[k].keep(x, z - 1);
            return true;
        }
        return false;
    }

    /** the stones of a hearth do not stand in the way before the door */
    @Override
    void chimney(Room.Slot hearth) {
        this.stack = hearth == null || hearth.front() != Kit.N && hearth.x(1, -1) > this.left && hearth.x(1, -1) < this.right;
        super.chimney(hearth);
    }

    /** some steps outside, a wreath of ivy, a bench under the window */
    void ivy(double much) {
        for (int k = 0; k < this.storeys(); k++) for (Run run : this.runs(k)) for (int i = 0; i < run.length(); i++) {
            int x = run.x(i, 1), z = run.z(i, 1), wx = run.x(i, 0), wz = run.z(i, 0);
            if (!this.lone(x, z) || this.site.plan.noise(this.b.px(x, z) * 0.35, run.out().ordinal() + 3, this.b.pz(x, z) * 0.35) > much) continue;
            Direction side = run.out().getOpposite();
            for (int y = k * this.high + 1; y <= (k + 1) * this.high; y++) if (this.b.get(x, y, z) == null && this.b.solid(wx, y, wz) && this.b.solid(wx, k * this.high + 2, wz)) this.b.set(x, y, z, Kit.with(Kit.of("vine"), side.getSerializedName(), "true"));
        }
    }
}
