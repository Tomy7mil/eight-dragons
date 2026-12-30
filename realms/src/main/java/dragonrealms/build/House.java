package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * A house with walls, floors, windows, stairs inside and a gabled roof over one or more wings. Its plot has one block more
 * than the walls on every side, for the eaves.
 */
class House {
    /** a wing, walls included; its ridge runs along x or along z */
    record Wing(int x0, int z0, int x1, int z1, int storeys, boolean along) {
        boolean has(int x, int z) {
            return x >= this.x0 && x <= this.x1 && z >= this.z0 && z <= this.z1;
        }
    }

    /** a straight piece of wall between two corners */
    record Run(int x, int z, Direction out, int length) {
        int x(int i, int away) {
            return this.x + (this.out.getAxis() == Direction.Axis.Z ? i : 0) + this.out.getStepX() * away;
        }

        int z(int i, int away) {
            return this.z + (this.out.getAxis() == Direction.Axis.X ? i : 0) + this.out.getStepZ() * away;
        }
    }

    final Site site;
    final Site.Lot lot;
    final Brush b;
    final Style s;
    final RandomSource dice;
    final int w, d;
    final List<Wing> wings = new ArrayList<>();
    /** from one floor to the next */
    int high = 4;
    /** of round houses: the middle, and half of the breadth of each floor with its walls */
    double cx, cz;
    double[] radii;
    enum Cover {CONE, DOME, CAP, FLAT}
    Cover cover = Cover.CONE;
    /** a tree or a pillar goes through the middle of it, this broad; under 0 for none */
    double core = -1;
    /** roofs of the wings: flat with a parapet, or one over another as in a pagoda, each floor so much narrower */
    boolean flat, pagoda;
    int inset;
    /** how far each floor stands to one side of the one under it: crooked houses */
    int[] lean = {0, 0, 0, 0, 0, 0};
    boolean windows = true, path = true;
    /** no lamp beside the door, for one could not get past it */
    boolean narrow;
    /** the stones of the hearth can be seen outside */
    boolean stack = true;
    /** how far the upper floors come out over the street */
    int jetty;
    double pitch;
    int door;
    boolean shutters = true;
    /** paints of the ground floor, of those over it, and of the roof */
    String wall, upper, roof, rake;
    Room[] rooms;

    House(Site site, Style style, Site.Lot lot, int door) {
        this.site = site;
        this.lot = lot;
        this.b = lot.brush();
        this.s = style;
        this.dice = lot.dice();
        this.w = lot.w();
        this.d = lot.d();
        this.door = door;
        this.pitch = style.pitch;
        this.wall = style.wall;
        this.upper = style.upper;
        this.roof = style.roof;
        this.rake = style.rake;
    }

    House wing(int x0, int z0, int x1, int z1, int storeys, boolean along) {
        this.wings.add(new Wing(x0, z0, x1, z1, storeys, along));
        return this;
    }

    /** round, one radius for each floor */
    House round(double cx, double cz, Cover cover, double... radii) {
        this.cx = cx;
        this.cz = cz;
        this.radii = radii;
        this.cover = cover;
        return this;
    }

    int storeys() {
        if (this.radii != null) return this.radii.length;
        return this.wings.stream().mapToInt(Wing::storeys).max().orElse(1);
    }

    boolean in(int k, int x, int z) {
        if (this.radii != null) return k < this.radii.length && Math.hypot(x - this.cx, z - this.cz) <= this.radii[k] + 0.3;
        int in = k * this.inset, off = this.lean[k];
        for (Wing v : this.wings) if (v.storeys > k && x - off >= v.x0 + in && x - off <= v.x1 - in && z >= v.z0 + in && z <= v.z1 - in + (k > 0 ? this.jetty : 0)) return true;
        return false;
    }

    boolean inner(int k, int x, int z) {
        if (this.core >= 0 && Math.hypot(x - this.cx, z - this.cz) <= this.core + 0.3) return false;
        for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if (!this.in(k, x + a, z + c)) return false;
        return true;
    }

    boolean wall(int k, int x, int z) {
        return this.in(k, x, z) && !this.inner(k, x, z);
    }

    /** the only way out of this wall block, or null in the corners */
    Direction out(int k, int x, int z) {
        Direction out = null;
        for (Direction f : Kit.SIDES) if (!this.in(k, x + f.getStepX(), z + f.getStepZ())) {
            if (out != null) return null;
            out = f;
        }
        return out;
    }

    List<Run> runs(int k) {
        List<Run> runs = new ArrayList<>();
        for (Direction f : Kit.SIDES) for (int line = 0; line < Math.max(this.w, this.d); line++) {
            boolean z = f.getAxis() == Direction.Axis.Z;
            int from = -1;
            for (int i = 0; i <= Math.max(this.w, this.d); i++) {
                int x = z ? i : line, q = z ? line : i;
                boolean on = this.wall(k, x, q) && this.out(k, x, q) == f;
                if (on && from < 0) from = i;
                if (!on && from >= 0) {
                    runs.add(new Run(z ? from : line, z ? line : from, f, i - from));
                    from = -1;
                }
            }
        }
        return runs;
    }

    /** walls, floors, windows, door and roof */
    House shell() {
        Paint foot = this.site.mix(this.s.foot), wall = this.site.mix(this.wall), upper = this.site.mix(this.upper);
        int storeys = this.storeys();
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) {
            if (this.in(0, x, z)) this.b.set(x, 0, z, this.wall(0, x, z) ? foot.at(x, 0, z) : Kit.of(this.s.floor));
            for (int k = 0; k < storeys; k++) {
                int base = k * this.high;
                if (!this.in(k, x, z)) continue;
                boolean edge = this.wall(k, x, z);
                Direction out = edge ? this.out(k, x, z) : null;
                for (int y = base + 1; y < base + this.high; y++) {
                    if (!edge) this.b.air(x, y, z);
                    else if (out == null && this.s.frame != null && this.radii == null && (k > 0 || y > 1)) this.b.set(x, y, z, this.s.frame);
                    else if (out == null && this.radii == null) this.b.set(x, y, z, foot.at(x, y, z));
                    else this.b.set(x, y, z, k == 0 ? y == 1 ? foot.at(x, y, z) : wall.at(x, y, z) : upper.at(x, y, z));
                }
                boolean over = this.in(k + 1, x, z);
                if (edge) this.beam(x, base + this.high, z, out);
                else if (over) this.b.set(x, base + this.high, z, this.s.floor);
            }
            // the floor of what comes out over the street
            for (int k = 1; k < storeys; k++) if (this.in(k, x, z) && !this.in(k - 1, x, z)) {
                boolean end = this.out(k, x, z) == null;
                this.beam(x, k * this.high, z, end ? null : Kit.S);
                if (end || this.dice.nextInt(3) == 0) this.b.stairs(x, k * this.high - 1, z, this.s.dark + "_planks", Kit.N, true);
            }
        }
        if (this.radii != null) this.dome();
        else if (this.pagoda) this.tiers();
        else if (this.flat) this.terraces();
        else this.roofs();
        if (this.windows) for (int k = 0; k < storeys; k++) this.windows(k);
        this.front();
        this.rooms = new Room[storeys];
        for (int k = 0; k < storeys; k++) this.rooms[k] = this.room(k);
        Building known = this.site.building(this.lot).high(this.high);
        known.cells = new java.util.BitSet(this.w * this.d);
        for (int k = 0; k < storeys; k++) for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.in(k, x, z)) known.cells.set(x * this.d + z);
        return this;
    }

    void beam(int x, int y, int z, Direction out) {
        if (this.s.frame == null || this.radii != null) {
            this.b.set(x, y, z, this.s.trim);
            return;
        }
        this.b.set(x, y, z, Kit.with(Kit.of(this.s.frame), "axis", out == null ? "y" : out.getAxis() == Direction.Axis.Z ? "x" : "z"));
    }

    // ---- roofs

    /** height of the roof of a wing over a block, or -1 */
    int top(Wing v, int x, int z) {
        int front = v.storeys > 1 ? this.jetty : 0, z1 = v.z1 + front;
        int u = v.along ? z : x, u0 = v.along ? v.z0 : v.x0, u1 = v.along ? z1 : v.x1, q = v.along ? x : z, q0 = v.along ? v.x0 : v.z0, q1 = v.along ? v.x1 : z1;
        if (q < q0 - 1 || q > q1 + 1 || u < u0 - 1 || u > u1 + 1) return -1;
        int r = Math.min(u - u0, u1 - u) + 1, base = v.storeys * this.high;
        return this.pitch == 0.5 ? base + 1 + Math.floorDiv(r - 1, 2) : base + (int) (r * this.pitch);
    }

    void roofs() {
        Paint upper = this.site.mix(this.storeys() > 1 || this.s.frame != null ? this.upper : this.wall);
        for (Wing v : this.wings) {
            int front = v.storeys > 1 ? this.jetty : 0, z1 = v.z1 + front;
            int u0 = v.along ? v.z0 : v.x0, u1 = v.along ? z1 : v.x1, q0 = v.along ? v.x0 : v.z0, q1 = v.along ? v.x1 : z1;
            Direction low = v.along ? Kit.S : Kit.E, high = low.getOpposite();
            for (int u = u0 - 1; u <= u1 + 1; u++) for (int q = q0 - 1; q <= q1 + 1; q++) {
                int x = v.along ? q : u, z = v.along ? u : q, y = this.top(v, x, z), r = Math.min(u - u0, u1 - u) + 1;
                boolean hidden = false;
                for (Wing o : this.wings) if (o != v && x >= o.x0 && x <= o.x1 && z >= o.z0 && z <= o.z1 + (o.storeys > 1 ? this.jetty : 0) && this.top(o, x, z) >= y) hidden = true;
                boolean rim = q < q0 || q > q1, eave = r == 0;
                String of = rim || eave ? this.rake : this.roof;
                if (hidden) continue;
                boolean middle = u - u0 == u1 - u;
                Direction up = u - u0 < u1 - u ? low : high;
                if (this.pitch == 0.5) this.b.slab(x, y, z, of, Math.floorMod(r - 1, 2) == 1);
                else {
                    if (middle) this.b.slab(x, y, z, of, false);
                    else this.b.stairs(x, y, z, of, up, false);
                    if (r > 0 && this.pitch == 2) this.b.set(x, y - 1, z, of);
                    if (middle && !rim) this.beamAlong(x, y - (this.pitch == 2 ? 2 : 1), z, v.along);
                    else if (middle) this.b.set(x, y - 1, z, of);
                    else if (rim && r > 0 && this.b.free(x, y - (int) this.pitch, z)) this.b.stairs(x, y - (int) this.pitch, z, of, up.getOpposite(), true);
                }
                if (!v.has(x, z) && !(z > v.z1 && z <= z1)) continue;
                // the gable, and nothing inside
                int from = v.storeys * this.high, to = y - (this.pitch == 2 && r > 0 ? 2 : 1), tall = this.top(v, v.along ? q : (u0 + u1) / 2, v.along ? (u0 + u1) / 2 : q);
                boolean gable = q == q0 || q == q1, inside = this.inner(v.storeys - 1, x, z);
                for (int h = from + (inside ? 0 : 1); h <= to; h++) {
                    if (middle && !rim && this.pitch != 0.5 && h == y - (this.pitch == 2 ? 2 : 1)) continue;
                    if (inside) this.b.air(x, h, z);
                    else if (gable && middle && (h == from + 1 || h == from + 2) && tall > from + 4) this.b.set(x, h, z, this.s.glass);
                    else if (gable && this.s.frame != null && h == from + 3) this.b.set(x, h, z, Kit.with(Kit.of(this.s.frame), "axis", v.along ? "z" : "x"));
                    else if (gable && this.s.frame != null && middle) this.b.set(x, h, z, this.s.frame);
                    else this.b.set(x, h, z, upper.at(x, h, z));
                }
            }
        }
    }

    /** flat roofs with something to lean on */
    void terraces() {
        int storeys = this.storeys();
        for (int k = 0; k < storeys; k++) for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) {
            if (!this.in(k, x, z) || this.in(k + 1, x, z)) continue;
            int y = (k + 1) * this.high;
            boolean edge = this.wall(k, x, z);
            this.b.set(x, y, z, edge ? this.rake : this.s.floor);
            for (int h = 1; h <= 3; h++) this.b.air(x, y + h, z);
            Direction out = edge ? this.out(k, x, z) : null;
            if (edge) this.b.set(x, y + 1, z, out == null ? this.rake : (x + z & 1) == 0 ? this.s.rail : this.rake);
            if (edge && out == null) this.b.set(x, y + 2, z, this.s.rail);
        }
    }

    /** a roof around the top of every floor, whose corners turn up, and a pointed one over the last */
    private void tiers() {
        int storeys = this.storeys();
        for (int k = 0; k < storeys; k++) {
            int top = (k + 1) * this.high, over = 2;
            boolean last = k == storeys - 1;
            for (int x = -1; x <= this.w; x++) for (int z = -1; z <= this.d; z++) {
                int far = 99;   // from the walls of this floor: 0 on them, more outside, less inside
                for (Wing v : this.wings) {
                    int in = k * this.inset;
                    if (v.storeys <= k) continue;
                    int dx = Math.max(v.x0 + in - x, x - v.x1 + in), dz = Math.max(v.z0 + in - z, z - v.z1 + in);
                    far = Math.min(far, Math.max(dx, dz));
                }
                if (far > over || !last && this.in(k + 1, x, z)) continue;
                boolean corner = false;
                for (Wing v : this.wings) {
                    int in = k * this.inset, dx = Math.max(v.x0 + in - x, x - v.x1 + in), dz = Math.max(v.z0 + in - z, z - v.z1 + in);
                    if (v.storeys > k && dx == over && dz == over) corner = true;
                }
                int half = over - far;   // steps of half a block from the eaves inwards
                if (far == over) this.b.slab(x, top, z, this.rake, true);
                else if (last) {
                    int y = top + 1 + (half - 1) / 2 + Math.max(0, half - 5) / 2;
                    this.b.slab(x, y, z, this.roof, (half - 1 & 1) == 1);
                    if (half > 2) this.b.set(x, y - 1, z, this.roof);
                    if (this.inner(k, x, z)) for (int q = top; q < y - (half > 2 ? 1 : 0); q++) this.b.air(x, q, z);
                } else {
                    this.b.slab(x, top + 1 + (half - 1) / 2, z, this.roof, (half - 1 & 1) == 1);
                    if (half > 2) this.b.set(x, top + (half - 1) / 2, z, this.roof);
                }
                if (corner) {
                    this.b.slab(x, top + 1, z, this.rake, false);
                    this.b.set(x, top - 1, z, Kit.with(Kit.of(this.s.lamp), "hanging", "true"));
                }
            }
        }
        for (Wing v : this.wings) {
            int k = v.storeys - 1, in = k * this.inset, cx = (v.x0 + v.x1) / 2, cz = (v.z0 + v.z1) / 2;
            for (int y = (k + 1) * this.high + 24; y > this.high; y--) if (!this.b.free(cx, y, cz)) {
                this.b.set(cx, y + 1, cz, this.s.trim);
                this.b.set(cx, y + 2, cz, this.s.rail);
                this.b.set(cx, y + 3, cz, "lightning_rod");
                break;
            }
        }
    }

    /** the roof of a round house */
    private void dome() {
        int base = this.storeys() * this.high;
        double r = this.radii[this.radii.length - 1];
        Paint roof = this.site.mix(this.roof), edge = this.site.mix(this.rake);
        double reach = this.cover == Cover.CAP ? r + 3 : this.cover == Cover.FLAT ? r + 1 : r + 1.3;
        for (int x = (int) (this.cx - reach - 1); x <= this.cx + reach + 1; x++) for (int z = (int) (this.cz - reach - 1); z <= this.cz + reach + 1; z++) {
            double far = Math.hypot(x - this.cx, z - this.cz);
            if (far > reach + 0.3) continue;
            int from, to;
            if (this.cover == Cover.CONE) {
                int ring = (int) Math.floor(reach + 0.3 - far);
                to = base + (int) (ring * this.pitch);
                from = ring == 0 ? to : base + (int) ((ring - 1) * this.pitch) + 1;
                double dx = this.cx - x, dz = this.cz - z;
                Direction up = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Kit.E : Kit.W : dz > 0 ? Kit.S : Kit.N;
                for (int y = from; y < to; y++) this.b.set(x, y, z, roof.at(x, y, z));
                if (far < 0.8) this.b.set(x, to, z, roof.at(x, to, z));
                else this.b.stairs(x, to, z, ring == 0 ? this.rake : this.roof, up, false);
            } else if (this.cover == Cover.FLAT) {
                from = to = base;
                this.b.set(x, base, z, far > r ? edge.at(x, base, z) : Kit.of(this.s.floor));
                if (far > r - 0.7) this.b.set(x, base + 1, z, this.s.rail);
            } else {
                double tall = this.cover == Cover.CAP ? r * 0.75 + 1.5 : r * 0.95, wide = reach + 0.6;
                int low = this.cover == Cover.CAP ? base - 1 : base;
                to = low + (int) Math.round(tall * Math.sqrt(Math.max(0, 1 - far * far / (wide * wide))));
                from = far + 1 > reach + 0.3 ? low - (this.cover == Cover.CAP ? 1 : 0) : Math.min(to, low + (int) Math.round(tall * Math.sqrt(Math.max(0, 1 - (far + 1) * (far + 1) / (wide * wide)))) + 1);
                for (int y = from; y <= to; y++) this.b.set(x, y, z, far + 1 > reach + 0.3 && this.cover == Cover.CAP ? edge.at(x, y, z) : roof.at(x, y, z));
            }
            int k = this.radii.length - 1;
            if (this.inner(k, x, z)) for (int y = base; y < from; y++) this.b.air(x, y, z);
            else if (this.in(k, x, z)) for (int y = base + 1; y < from; y++) this.b.set(x, y, z, this.site.mix(this.upper).at(x, y, z));
        }
        if (this.cover == Cover.CONE) {
            int x = (int) Math.round(this.cx), z = (int) Math.round(this.cz), y = base + (int) (Math.floor(reach + 0.3) * this.pitch);
            this.b.set(x, y + 1, z, this.s.rail);
            this.b.set(x, y + 2, z, "lightning_rod");
        }
    }

    void beamAlong(int x, int y, int z, boolean along) {
        this.b.set(x, y, z, this.s.frame == null ? Kit.of(this.roof) : Kit.with(Kit.of(this.s.frame), "axis", along ? "x" : "z"));
    }

    // ---- windows and doors

    void windows(int k) {
        int base = k * this.high;
        for (Run run : this.runs(k)) {
            int n = run.length < 2 ? run.length == 1 && k == 0 ? 1 : 0 : Math.max(1, (run.length + 1) / 3);
            for (int i = 0; i < n; i++) {
                int at = (int) ((i + 0.5) * run.length / n), x = run.x(at, 0), z = run.z(at, 0);
                if (k == 0 && run.out == Kit.S && Math.abs(x - this.door) <= 1) continue;
                // nothing to look at but another wing
                if (this.b.solid(run.x(at, 1), base + 2, run.z(at, 1)) || !this.b.solid(run.x(at, 0), base + 2, run.z(at, 0))) continue;
                for (int y = base + 2; y < base + this.high; y++) this.b.set(x, y, z, this.s.glass);
                boolean flowers = this.dice.nextInt(k == 0 ? 4 : 2) == 0;
                for (int side = -1; side <= 1; side += 2) if (this.shutters) for (int y = base + 2; y < base + this.high; y++) {
                    int sx = run.x(at + side, 1), sz = run.z(at + side, 1);
                    if (this.b.solid(run.x(at + side, 0), y, run.z(at + side, 0)) && this.b.free(sx, y, sz) && this.lone(sx, sz)) this.b.shutter(sx, y, sz, this.s.shutter, run.out, true, y > base + 2);
                }
                int fx = run.x(at, 1), fz = run.z(at, 1);
                if (flowers && this.lone(fx, fz) && this.b.free(fx, base + 1, fz) && this.b.free(fx, base + 2, fz)) {
                    this.b.shutter(fx, base + 1, fz, this.s.shutter, run.out, false, true);
                    this.b.set(fx, base + 2, fz, "potted_" + this.potted());
                }
            }
            if (this.s.frame != null && k > 0 && this.radii == null) for (int i = 1; i < n; i++) {
                int at = (int) Math.round(i * run.length / (double) n - 0.5), x = run.x(at, 0), z = run.z(at, 0);
                if (this.b.solid(x, base + 2, z)) for (int y = base + 1; y < base + this.high; y++) this.b.set(x, y, z, this.s.frame);
            }
        }
    }

    String potted() {
        for (int i = 0; i < 8; i++) {
            String f = this.site.any(this.s.flowers);
            if (!f.equals("moss_carpet") && !f.equals("short_dry_grass")) return f;
        }
        return "poppy";
    }

    /** still on the plot */
    boolean lone(int x, int z) {
        return x >= 0 && z >= 0 && x < this.w && z < this.d;
    }

    int facade() {
        for (int z = this.d - 1; z >= 0; z--) if (this.in(0, this.door, z)) return z;
        return this.d - 1;
    }

    void front() {
        int z = this.facade();
        for (int side = -1; side <= 1; side++) for (int y = 1; y <= 3; y++)
            if (this.in(0, this.door + side, z)) this.b.set(this.door + side, y, z, this.s.frame == null ? Kit.of(this.s.trim) : Kit.with(Kit.of(this.s.frame), "axis", y == 3 ? "x" : "y"));
        this.b.door(this.door, 1, z, this.s.door, Kit.S, this.dice.nextBoolean());
        // what is before the door, up to the end of the plot, belongs to the street
        for (int q = z + 1; q < this.d && this.path; q++) {
            this.b.set(this.door, 0, q, this.s.trim);
            for (int y = 1; y <= 2; y++) this.b.air(this.door, y, q);
        }
        int side = this.dice.nextBoolean() ? 1 : -1;
        if (!this.narrow && this.b.free(this.door + side, 3, z + 1) && this.lone(this.door + side, z + 1)) {
            this.b.set(this.door + side, 3, z + 1, Kit.with(Kit.of(this.s.post), "north", "true"));
            this.b.set(this.door + side, 2, z + 1, Kit.with(Kit.of(this.s.lamp), "hanging", "true"));
        }
    }

    // ---- inside

    private Room room(int k) {
        Room room = new Room(this.site, this.s, this.lot, k * this.high + 1, k + 1 < this.storeys() || this.flat ? this.high - 1 : this.high + 1);
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.inner(k, x, z)) room.open(x, z);
        if (k == 0) room.keep(this.door, this.facade() - 1);
        return room;
    }

    /** Stairs from a floor to the next one, along the walls; they may turn in a corner. */
    boolean climb(int k) {
        Room low = this.rooms[k], up = this.rooms[k + 1];
        int base = k * this.high, n = this.high;
        List<int[]> best = null;
        double most = -1e9;
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) for (Direction first : Kit.SIDES) for (int hand = -1; hand <= 1; hand += 2) {
            // from here on with the wall at one hand
            List<int[]> way = new ArrayList<>();
            int px = x, pz = z;
            Direction f = first;
            double score = this.dice.nextDouble() * 2;
            boolean fits = true;
            for (int i = 0; i < n && fits; i++) {
                if (!low.free(px, pz) || !up.free(px, pz) || low.kept(px, pz) || up.kept(px, pz)) {
                    fits = false;
                    break;
                }
                int[] cell = {px, pz, 0};
                way.add(cell);
                Direction side = hand > 0 ? f.getClockWise() : f.getCounterClockWise();
                if (low.has(px + side.getStepX(), pz + side.getStepZ()) && low.has(px + side.getStepX() + f.getStepX(), pz + side.getStepZ() + f.getStepZ()) && low.has(px + side.getStepX() - f.getStepX(), pz + side.getStepZ() - f.getStepZ())) fits = false;
                if (this.b.get(px + side.getStepX(), base + 2, pz + side.getStepZ()) != null && !this.b.solid(px + side.getStepX(), base + 2, pz + side.getStepZ())) score -= 1.5;
                if (i == n - 1) {
                    cell[2] = f.get2DDataValue();
                    break;
                }
                if (!low.has(px + f.getStepX(), pz + f.getStepZ())) {
                    f = side.getOpposite();
                    score -= 1;
                }
                cell[2] = f.get2DDataValue();
                px += f.getStepX();
                pz += f.getStepZ();
            }
            if (!fits || score <= most) continue;
            for (int[] c : way) {
                low.take(c[0], c[1]);
                up.take(c[0], c[1]);
            }
            int[] a = way.getFirst(), e = way.getLast();
            Direction in = Direction.from2DDataValue(a[2]), on = Direction.from2DDataValue(e[2]);
            boolean opens = low.free(a[0] - in.getStepX(), a[1] - in.getStepZ()) || low.free(a[0] - (hand > 0 ? in.getClockWise() : in.getCounterClockWise()).getStepX(), a[1] - (hand > 0 ? in.getClockWise() : in.getCounterClockWise()).getStepZ());
            boolean leaves = up.free(e[0] + on.getStepX(), e[1] + on.getStepZ()) || up.free(e[0] - (hand > 0 ? on.getClockWise() : on.getCounterClockWise()).getStepX(), e[1] - (hand > 0 ? on.getClockWise() : on.getCounterClockWise()).getStepZ());
            if (opens && leaves && low.whole() && up.whole()) {
                best = way;
                most = score;
            }
            for (int[] c : way) {
                low.release(c[0], c[1]);
                up.release(c[0], c[1]);
            }
        }
        if (best == null) return false;
        if (k == 0) {
            Direction in = Direction.from2DDataValue(best.getFirst()[2]);
            this.site.building(this.lot).stairs = this.b.pos(best.getFirst()[0] - in.getStepX(), 1, best.getFirst()[1] - in.getStepZ());
        }
        for (int i = 0; i < n; i++) {
            int[] c = best.get(i);
            int y = base + 1 + i;
            for (int q = base + 1; q < y; q++) this.b.set(c[0], q, c[1], this.s.dark + "_planks");
            for (int q = y + 1; q <= base + n + (i == n - 1 ? 2 : 0); q++) this.b.air(c[0], q, c[1]);
            this.b.stairs(c[0], y, c[1], this.s.dark + "_planks", Direction.from2DDataValue(c[2]), false);
            low.take(c[0], c[1]);
            up.take(c[0], c[1]);
        }
        for (int end = 0; end < 2; end++) {
            int[] c = end == 0 ? best.getFirst() : best.getLast();
            Room room = end == 0 ? low : up;
            for (Direction f : Kit.SIDES) room.keep(c[0] + f.getStepX(), c[1] + f.getStepZ());
        }
        if (up.area() > 30) for (int i = 0; i < n - 2; i++) for (Direction f : Kit.SIDES) {
            int x = best.get(i)[0] + f.getStepX(), z = best.get(i)[1] + f.getStepZ();
            if (!up.free(x, z) || up.kept(x, z)) continue;
            up.take(x, z);
            if (up.whole()) this.b.set(x, base + n + 1, z, this.s.fence);
            else up.release(x, z);
        }
        return true;
    }

    /** all the stairs; what cannot be reached stays empty */
    House stairs() {
        for (int k = 0; k + 1 < this.rooms.length; k++) if (!this.climb(k)) {
            this.reached = k + 1;
            return this;
        }
        this.reached = this.rooms.length;
        return this;
    }

    /** how many floors have a way up */
    int reached = 1;

    /** the bedrooms of a floor: walls between them every so many blocks. @return how many beds there are */
    int bedrooms(int k, int beds, int broad) {
        List<Room> rooms = new ArrayList<>(List.of(this.rooms[k]));
        for (Wing v : this.wings) {
            int long1 = v.along ? v.x0 : v.z0, long2 = v.along ? v.x1 : v.z1, n = (long2 - long1) / broad;
            for (int i = 1; i < n; i++) {
                int at = long1 + (long2 - long1) * i / n;
                List<Room> next = new ArrayList<>();
                for (Room r : rooms) next.addAll(r.split(v.along, at, this.upper, this.s.door));
                rooms = next;
            }
        }
        int done = 0;
        for (int i = 0; i < rooms.size(); i++) done += rooms.get(i).bedroom(Math.max(1, (beds - done + rooms.size() - i - 1) / (rooms.size() - i)));
        return done;
    }

    /** The chimney behind a hearth, up to over the roof. */
    void chimney(Room.Slot hearth) {
        if (hearth == null) return;
        int x = hearth.x(1, -1), z = hearth.z(1, -1), top = this.storeys() * this.high + 3;
        for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) for (int y = top + 16; y > top - 2; y--) if (!this.b.free(x + a, y, z + c) && this.b.get(x + a, y, z + c) != null) {
            top = y + 2;
            break;
        }
        for (int y = 1; y < top; y++) this.b.set(x, y, z, this.s.chimney);
        for (Room room : this.rooms) if (room.has(x, z)) room.take(x, z);
        this.b.set(x, top, z, "campfire[lit=true]");
        for (Direction f : Kit.SIDES) this.b.shutter(x + f.getStepX(), top, z + f.getStepZ(), this.s.shutter, f, true, false);
        Direction out = hearth.front().getOpposite();
        int ox = x + out.getStepX(), oz = z + out.getStepZ();
        if (this.stack && this.lone(ox, oz) && !this.in(0, ox, oz)) {
            Paint stone = this.site.mix(this.s.foot);
            for (int y = 0; y < this.high; y++) if (this.b.free(ox, y, oz) || y < 4) this.b.set(ox, y, oz, stone.at(ox, y, oz));
            this.b.set(ox, this.high, oz, Kit.facing(Kit.of(this.s.step + "_stairs"), out.getOpposite()));
        }
    }

    /** A room of stone under the house, with a ladder. @return null if there is no room for the ladder */
    Room cellar() {
        Room up = this.rooms[0], room = new Room(this.site, this.s, this.lot, -4, 3);
        Room.Slot at = up.wall(1, 1, false, true);
        if (at == null) return null;
        Paint foot = this.site.mix(this.s.foot);
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) {
            if (!this.in(0, x, z)) continue;
            boolean inside = this.inner(0, x, z);
            for (int y = -5; y < 0; y++) this.b.set(x, y, z, inside && y > -5 ? Kit.AIR : foot.at(x, y, z));
            if (inside) room.open(x, z);
        }
        for (int y = -4; y < 0; y++) this.b.set(at.x(), y, at.z(), Kit.facing(Kit.of("ladder"), at.front()));
        this.b.shutter(at.x(), 0, at.z(), this.s.shutter, at.front(), false, true);
        room.take(at.x(), at.z());
        room.keep(at.x(0, 1), at.z(0, 1));
        return room;
    }

    /** Lamps on every floor: what has a ceiling gets them hanging, the attic on its walls. */
    void light() {
        for (int k = 0; k < this.rooms.length; k++) {
            if (k + 1 < this.rooms.length || this.flat || this.cover == Cover.FLAT && this.radii != null) this.rooms[k].lamps(this.rooms[k].area() > 40 ? 2 : 1);
            else this.rooms[k].torches(this.rooms[k].area() > 40 ? 4 : 2);
        }
    }

    BlockPos inside() {
        return this.b.pos(this.door, 1, this.facade() - 1);
    }
}
