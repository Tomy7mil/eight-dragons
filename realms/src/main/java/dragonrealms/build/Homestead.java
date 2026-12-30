package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Abode.Form;
import dragonrealms.build.Abode.Panes;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/** Houses for families, none like the one beside it: it remembers what stands where in its place. */
final class Homestead {
    /** what a house looks like from above */
    enum Shape {
        /** one floor, perhaps with a lean-to */
        COT,
        /** two floors under one roof */
        GABLED,
        /** two wings in an angle */
        ELL,
        /** a gable that comes out in the middle */
        TEE,
        /** long and low */
        LONG,
        /** three wings around a yard behind a gate */
        COURT,
        /** small, and three or four floors high */
        TOWER,
        /** several under one roof line, each with its door */
        ROW,
        /** the upper floor on posts over the street */
        ARCADE
    }

    private record Seen(int x, int z, Shape shape, String roof, String upper, Panes panes) {
    }

    private final Site site;
    private final RandomSource dice;
    private final Design design;
    private final List<Seen> seen = new ArrayList<>();
    private Shape last;
    /** free ground between a house and the next, and how steep it may be */
    int gap = 1;
    double steep = 5;
    /** how many beds there are in houses so far */
    int beds;

    Homestead(Site site) {
        this.site = site;
        this.dice = site.dice;
        this.design = site.design;
    }

    private boolean flat() {
        return this.site.race == Race.FELINE && !this.site.style.bright && !this.site.style.grim;
    }

    // ---- which one

    /**
     * A house for some people.
     *
     * @param beds  about how many
     * @param tight in the middle of a place, where there is no room for gardens
     */
    boolean home(Taste taste, int beds, boolean tight) {
        for (int t = 0; t < 4; t++) {
            Shape shape = this.pick(beds, tight, t);
            if (shape == this.last && t < 3) continue;
            if (!this.build(shape, taste, beds, tight)) continue;
            this.last = shape;
            return true;
        }
        return this.build(Shape.COT, taste, Math.min(beds, 3), true);
    }

    private Shape pick(int beds, boolean tight, int t) {
        int rich = this.design == null ? 1 : this.design.wealth();
        double[] w = new double[Shape.values().length];
        w[Shape.COT.ordinal()] = beds <= 3 ? tight ? 1 : 3 - rich : 0.1;
        w[Shape.GABLED.ordinal()] = beds >= 3 ? tight ? 3 : 2 : 1;
        w[Shape.ELL.ordinal()] = beds >= 4 ? 2 : 0.6;
        w[Shape.TEE.ordinal()] = beds >= 4 ? 1.4 : 0.2;
        w[Shape.LONG.ordinal()] = beds <= 4 && !tight ? 1.3 : 0.1;
        w[Shape.COURT.ordinal()] = beds >= 5 ? 0.4 + rich * 0.8 : 0;
        w[Shape.TOWER.ordinal()] = beds >= 3 ? tight ? 1 : 0.5 : 0;
        w[Shape.ROW.ordinal()] = tight && beds >= 3 ? 2.6 : 0.2;
        w[Shape.ARCADE.ordinal()] = tight && beds >= 3 ? 1.6 : 0;
        switch (this.site.race) {
            case FELINE -> {
                w[Shape.COURT.ordinal()] *= 2.4;
                w[Shape.LONG.ordinal()] = 0;
            }
            case LYCAN, ORC -> {
                w[Shape.LONG.ordinal()] *= 2.5;
                w[Shape.ARCADE.ordinal()] = w[Shape.ROW.ordinal()] = 0;
            }
            case REVENANT, TIEFLING -> w[Shape.TOWER.ordinal()] *= 2.5;
            case DWARF -> w[Shape.COURT.ordinal()] *= 0.4;
            case ELF -> w[Shape.ROW.ordinal()] *= 0.3;
            default -> {
            }
        }
        double sum = 0;
        for (double v : w) sum += v;
        double at = this.dice.nextDouble() * sum;
        for (Shape s : Shape.values()) if ((at -= w[s.ordinal()]) < 0) return s;
        return Shape.GABLED;
    }

    /** colours that the houses around do not have */
    private Style style(Lot lot) {
        BlockPos at = lot.brush().pos(lot.w() / 2, 0, lot.d() / 2);
        Style best = null;
        int least = 99;
        for (int t = 0; t < 5 && least > 0; t++) {
            Style s = this.site.style.vary(this.dice);
            int same = 0;
            for (Seen o : this.seen) if (Math.hypot(o.x - at.getX(), o.z - at.getZ()) < 24) same += (o.roof.equals(s.roof) ? 1 : 0) + (o.upper.equals(s.upper) ? 1 : 0) + (o.roof.equals(s.roof) && o.upper.equals(s.upper) ? 2 : 0);
            if (same >= least) continue;
            least = same;
            best = s;
        }
        return best;
    }

    private Abode newest;

    private Abode start(Lot lot, int door, Shape shape) {
        Abode h = new Abode(this.site, this.style(lot), lot, door);
        this.newest = h;
        BlockPos at = lot.brush().pos(lot.w() / 2, 0, lot.d() / 2);
        List<Panes> all = new ArrayList<>(List.of(Panes.values()));
        for (Seen o : this.seen) if (all.size() > 1 && Math.hypot(o.x - at.getX(), o.z - at.getZ()) < 20) all.remove(o.panes);
        h.panes = all.get(this.dice.nextInt(all.size()));
        h.flat = this.flat();
        h.shutters = !h.flat && this.dice.nextInt(4) > 0;
        h.boards = !h.flat && this.dice.nextInt(3) == 0;
        h.quoins = h.s.frame == null ? this.dice.nextBoolean() : this.dice.nextInt(5) == 0;
        h.studs = h.s.frame != null && !h.quoins && this.dice.nextInt(3) == 0;
        h.canopy = !h.flat && this.dice.nextInt(3) == 0;
        // some have walls of stone up to the roof, some are of wood from the ground on
        int skin = this.dice.nextInt(6);
        if (skin == 0) h.upper = h.wall;
        else if (skin == 1 && h.s.frame != null) h.wall = h.upper;
        this.seen.add(new Seen(at.getX(), at.getZ(), shape, h.s.roof, h.s.upper, h.panes));
        return h;
    }

    private Form form(Form... of) {
        return of[this.dice.nextInt(of.length)];
    }

    private double pitch(Abode h) {
        return h.s.pitch;
    }

    private int roll(int least, int most) {
        return least + this.dice.nextInt(most - least + 1);
    }

    /** stairs, rooms and lamps. @return how many beds there are */
    private int furnish(Abode h, int beds) {
        h.stairs();
        Comfort.Trait trait = Comfort.any(this.dice, this.design);
        int n = 0, floors = h.reached;
        if (floors == 1) n += Comfort.bedroom(h.rooms[0], Math.min(beds, h.rooms[0].area() > 34 ? 3 : 2));
        Comfort.living(h, trait);
        for (int k = 1; k < floors; k++) {
            int left = beds - n, share = Math.max(1, (left + floors - k - 1) / (floors - k));
            if (k == floors - 1 && k > 1 && left <= 0) {
                Comfort.trait(h.rooms[k], trait);
                Comfort.trophy(h.rooms[k]);
                continue;
            }
            if (h.rooms[k].area() > 46) n += h.bedrooms(k, share, 7);
            else n += Comfort.bedroom(h.rooms[k], share);
        }
        if (floors < h.rooms.length && n == 0) n += Comfort.bedroom(h.rooms[0], 2);
        this.beds += n;
        return n;
    }

    // ---- one by one

    boolean build(Shape shape, Taste taste, int beds, boolean tight) {
        return switch (shape) {
            case COT -> this.cot(taste, beds, tight);
            case GABLED -> this.gabled(taste, beds, tight);
            case ELL -> this.ell(taste, beds, tight);
            case TEE -> this.tee(taste, beds);
            case LONG -> this.longhouse(taste, beds, tight);
            case COURT -> this.court(taste, beds);
            case TOWER -> this.tower(taste, beds, tight);
            case ROW -> this.row(taste, beds);
            case ARCADE -> this.arcade(taste, beds);
        };
    }

    private Lot lot(int w, int d, int door, Taste taste) {
        return this.site.lot(w, d, door, this.gap, this.steep, taste);
    }

    private boolean cot(Taste taste, int beds, boolean tight) {
        int bw = this.roll(7, 9), bd = this.roll(7, 9), lean = this.dice.nextInt(3) == 0 && !this.flat() ? 3 : 0, yard = tight ? 0 : this.roll(4, 7), side = this.dice.nextInt(2);
        int w = bw + 2 + lean + yard, d = bd + 2 + (this.dice.nextInt(3) == 0 && !tight ? 3 : 0), x0 = side == 0 ? 1 + lean : 1 + yard;
        int door = x0 + this.roll(2, bw - 3);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door, Shape.COT);
        boolean porch = d > bd + 2;
        int z1 = bd, x1 = x0 + bw - 1;
        Form form = this.form(Form.GABLE, Form.GABLE, Form.HALF, Form.HIP, h.s.frame == null ? Form.STEPPED : Form.GABLE);
        h.mass(x0, 1, x1, z1, 1, this.dice.nextBoolean(), form, this.pitch(h));
        if (lean > 0) {
            // against the side that has no garden
            if (side == 0) h.lean(x0 - lean, 2, x0, z1 - 1, Direction.WEST);
            else h.lean(x1, 2, x1 + lean, z1 - 1, Direction.EAST);
        }
        h.shell();
        if (porch) h.porch(x0, x1, 2);
        this.furnish(h, beds);
        h.light();
        this.old(h);
        if (yard > 0) new Yard(this.site, h.b, h.s).draw(side == 0 ? x1 + 2 : 0, 1, side == 0 ? w - 1 : x0 - 2, d - 1);
        return true;
    }

    private boolean gabled(Taste taste, int beds, boolean tight) {
        int bw = this.roll(7, 10), bd = this.roll(8, 11), yard = tight || this.dice.nextInt(3) == 0 ? 0 : this.roll(4, 6), side = this.dice.nextInt(2), out = this.dice.nextInt(3) == 0 ? 0 : 1, floors = beds > 5 || this.dice.nextInt(7) == 0 ? 3 : 2;
        int w = bw + 2 + yard, d = bd + 2 + out, x0 = side == 0 ? 1 : 1 + yard, door = x0 + this.roll(2, bw - 3);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door, Shape.GABLED);
        h.jetty = h.flat ? 0 : out;
        boolean along = this.dice.nextInt(5) < 2;
        Form form = this.form(Form.GABLE, Form.GABLE, Form.HALF, Form.HIP, Form.GAMBREL, h.s.frame == null ? Form.STEPPED : Form.HALF);
        h.mass(x0, 1, x0 + bw - 1, bd, floors, along, form, this.pitch(h));
        if (along && form != Form.GAMBREL) h.dormers = this.dice.nextInt(3);
        h.shell();
        this.furnish(h, beds);
        if (out == 0 && !h.flat && this.dice.nextBoolean()) h.balcony(1);
        h.light();
        this.old(h);
        if (yard > 0) new Yard(this.site, h.b, h.s).draw(side == 0 ? x0 + bw + 1 : 0, 1, side == 0 ? w - 1 : x0 - 2, d - 1);
        return true;
    }

    private boolean ell(Taste taste, int beds, boolean tight) {
        int bw = this.roll(12, 16), main = this.roll(7, 8), wing = this.roll(6, 8), more = this.roll(4, 6), side = this.dice.nextInt(2);
        boolean forward = this.dice.nextBoolean();
        int w = bw + 2, d = main + more + 2, x0 = 1, x1 = bw;
        int a0 = side == 0 ? x0 : x1 - wing + 1, a1 = a0 + wing - 1;
        // the door is in the long part if the wing goes back, or in either if it comes to the street
        int door = forward && this.dice.nextBoolean() ? a0 + wing / 2 : side == 0 ? this.roll(a1 + 2, x1 - 2) : this.roll(x0 + 2, a0 - 2);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door, Shape.ELL);
        int low = this.dice.nextInt(3) == 0 ? 1 : 2, z = forward ? 1 : more + 1;
        Form form = this.form(Form.GABLE, Form.GABLE, Form.HALF, h.s.frame == null ? Form.STEPPED : Form.HALF, Form.HIP);
        h.mass(x0, z, x1, z + main - 1, 2, true, form, this.pitch(h));
        if (forward) h.mass(a0, 3, a1, d - 2, low == 1 ? 1 : 2, false, form == Form.STEPPED ? form : this.form(Form.GABLE, Form.HALF), this.pitch(h));
        else h.mass(a0, 1, a1, z + 3, low, false, this.form(Form.GABLE, Form.HIP), this.pitch(h));
        if (this.dice.nextInt(3) == 0) h.dormers = 1 + this.dice.nextInt(2);
        h.shell();
        this.furnish(h, beds);
        if (this.dice.nextInt(3) == 0 && !h.flat) h.balcony(1);
        h.light();
        this.old(h);
        // the corner between the wings
        int y0 = side == 0 ? a1 + 2 : 0, y1 = side == 0 ? w - 1 : a0 - 2;
        Yard yard = new Yard(this.site, h.b, h.s);
        if (forward) yard.court(y0, z + main + 1, y1, d - 1, door);
        else yard.draw(y0, 0, y1, z - 2);
        return true;
    }

    private boolean tee(Taste taste, int beds) {
        int bw = this.roll(13, 17), main = this.roll(7, 9), wing = this.roll(5, 7), more = this.roll(2, 4), w = bw + 2, d = main + more + 2, a0 = 1 + (bw - wing) / 2 + this.dice.nextInt(3) - 1, door = a0 + wing / 2;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door, Shape.TEE);
        boolean high = this.dice.nextInt(3) == 0;
        Form form = this.form(Form.GABLE, Form.HALF, Form.HIP, Form.GABLE);
        h.mass(1, 1, bw, main, 2, true, form, this.pitch(h)).mass(a0, 3, a0 + wing - 1, d - 2, high ? 3 : 2, false, this.form(Form.GABLE, Form.HALF, Form.HIP), high ? Math.max(1, this.pitch(h)) : this.pitch(h));
        h.canopy = true;
        h.shell();
        this.furnish(h, beds);
        if (!h.flat && this.dice.nextBoolean()) h.balcony(1);
        h.light();
        this.old(h);
        Yard yard = new Yard(this.site, h.b, h.s);
        yard.bed(0, main + 1, a0 - 2, d - 1);
        yard.bed(a0 + wing + 1, main + 1, w - 1, d - 1);
        return true;
    }

    private boolean longhouse(Taste taste, int beds, boolean tight) {
        int bw = this.roll(13, 17), bd = this.roll(7, 8), front = this.dice.nextBoolean() ? 3 : 0, w = bw + 2, d = bd + 2 + front, door = this.roll(4, bw - 3);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door, Shape.LONG);
        h.mass(1, 1, bw, bd, 1, true, this.form(Form.HALF, Form.HIP, Form.GABLE), this.pitch(h));
        h.shell();
        if (front > 0 && this.dice.nextInt(3) > 0) h.porch(Math.max(1, door - 4), Math.min(bw, door + 4), 2);
        List<Room> rooms = h.rooms[0].split(true, door < bw / 2 ? bw - 5 : 6, h.wall, h.s.door);
        int n = 0;
        Room living = h.rooms[0];
        if (rooms.size() > 1) {
            living = rooms.get(rooms.get(0).has(door, bd - 1) ? 0 : 1);
            Room other = rooms.get(living == rooms.get(0) ? 1 : 0);
            n += Comfort.bedroom(other, beds);
            other.torches(1);
        }
        h.rooms[0] = living;
        if (n < beds) n += Comfort.bedroom(living, Math.max(n == 0 ? 2 : 0, beds - n));
        this.beds += n;
        Comfort.living(h, Comfort.any(this.dice, this.design));
        living.torches(3);
        this.old(h);
        if (front == 0) return true;
        Yard yard = new Yard(this.site, h.b, h.s);
        if (door > 7) yard.bed(0, bd + 1, door - 6, d - 1);
        if (door < bw - 6) yard.bed(door + 6, bd + 1, w - 1, d - 1);
        return true;
    }

    private boolean court(Taste taste, int beds) {
        int inner = this.roll(5, 7), a = this.roll(5, 6), c = this.roll(5, 6), back = this.roll(7, 8), deep = this.roll(8, 10), w = inner + a + c + 2, d = back + deep + 2, door = 1 + a + inner / 2;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door, Shape.COURT);
        h.canopy = false;
        int left = this.dice.nextInt(3) == 0 ? 2 : 1, right = left == 2 ? 1 : 1 + this.dice.nextInt(2);
        Form form = this.form(Form.HIP, Form.GABLE, Form.HALF);
        h.mass(1, 1, w - 2, back, 2, true, form, this.pitch(h)).mass(1, 3, a, d - 2, left, false, form, this.pitch(h)).mass(w - 1 - c, 3, w - 2, d - 2, right, false, form, this.pitch(h));
        h.shell();
        this.furnish(h, beds);
        h.light();
        // the yard and its gate
        Brush b = h.b;
        Paint wall = this.site.mix(h.wall), paving = this.site.mix(this.site.style.square);
        int z1 = d - 2, x0 = a + 1, x1 = w - 2 - c;
        for (int x = x0; x <= x1; x++) {
            for (int z = back + 1; z <= d - 1; z++) {
                if (x != door) b.set(x, 0, z, (x + z) % 5 == 0 || z == d - 1 ? Kit.of(this.site.style.step.equals("cherry") ? "cherry_planks" : h.s.trim) : paving.at(x, 0, z));
                for (int y = 1; y <= 3; y++) if (z != z1 && b.get(x, y, z) == null) b.air(x, y, z);
            }
            boolean gate = Math.abs(x - door) <= 1;
            for (int y = 1; y <= 5; y++) {
                if (gate && y <= 3) b.air(x, y, z1);
                else if (y == 5) b.slab(x, y, z1, h.s.roof, false);
                else b.set(x, y, z1, gate ? Kit.of(h.s.trim) : wall.at(x, y, z1));
            }
        }
        for (int s = -1; s <= 1; s += 2) if (b.solid(door + s * 2, 3, z1) && b.free(door + s * 2, 3, z1 + 1)) b.set(door + s * 2, 3, z1 + 1, Kit.facing(Kit.of(this.site.style.lamp.startsWith("soul") ? "soul_wall_torch" : "wall_torch"), Kit.S));
        Yard yard = new Yard(this.site, h.b, h.s);
        yard.middle(x0 + (door - x0) / 2, back + deep / 2, x1, door);
        this.old(h);
        return true;
    }

    private boolean tower(Taste taste, int beds, boolean tight) {
        int bw = this.roll(7, 8), yard = tight ? 0 : this.roll(3, 5), side = this.dice.nextInt(2), floors = this.roll(3, 4), low = this.dice.nextInt(3) == 0 ? 0 : this.roll(4, 5);
        int w = bw + 2 + yard + low, d = bw + 2, x0 = side == 0 ? 1 + low : 1 + yard, x1 = x0 + bw - 1, door = x0 + bw / 2 - this.dice.nextInt(2);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door, Shape.TOWER);
        h.quoins = true;
        h.shutters = this.dice.nextBoolean();
        h.mass(x0, 1, x1, bw, floors, false, Form.HIP, this.dice.nextBoolean() ? 2 : Math.max(1, this.pitch(h)));
        if (low > 0) {
            if (side == 0) h.lean(x0 - low, 2, x0, bw - 1, Direction.WEST);
            else h.lean(x1, 2, x1 + low, bw - 1, Direction.EAST);
        }
        h.shell();
        this.furnish(h, beds);
        if (!h.flat) h.balcony(2);
        h.light();
        this.old(h);
        if (yard > 0) new Yard(this.site, h.b, h.s).draw(side == 0 ? x1 + 2 : 0, 1, side == 0 ? w - 1 : x0 - 2, d - 1);
        return true;
    }

    private boolean row(Taste taste, int beds) {
        int n = this.roll(2, 4), u = this.roll(6, 7), bd = this.roll(8, 10), w = n * u + 3, d = bd + 3, first = 1 + this.roll(2, u - 2);
        Lot lot = this.site.lot(w, d, first, this.gap, this.steep, 2, taste);
        if (lot == null && n > 2) {
            n = 2;
            w = n * u + 3;
            lot = this.site.lot(w, d, first, this.gap, this.steep, 3, taste);
        }
        if (lot == null) return false;
        // a pavement along all of them
        for (int x = 0; x < w; x++) {
            int px = lot.brush().px(x, d), pz = lot.brush().pz(x, d);
            byte use = this.site.land.use(px, pz);
            if (use != Land.FREE && use != Land.YARD) continue;
            // half way between the doors and the street if they are not at the same height
            byte next = this.site.land.use(lot.brush().px(x, d + 1), lot.brush().pz(x, d + 1));
            int oy = lot.brush().oy, by = next == Land.STREET || next == Land.PLAZA ? Math.round(this.site.land.soft(lot.brush().px(x, d + 1), lot.brush().pz(x, d + 1))) - oy : 0;
            this.site.land.pad(px, pz, Math.abs(by) < 2 ? oy : oy + Integer.signum(by), Land.STREET);
        }
        int[] floors = new int[n];
        for (int i = 0; i < n; i++) floors[i] = 2 + (this.dice.nextInt(3) == 0 ? 1 : 0);
        boolean gables = this.dice.nextBoolean();
        for (int i = 0; i < n; i++) {
            int x0 = 1 + i * u, x1 = x0 + u, door = i == 0 ? first : x0 + this.roll(2, u - 2);
            Lot own = i == 0 ? lot : new Lot(lot.brush(), w, d, this.site.houses++, this.dice);
            Abode h = this.start(own, door, Shape.ROW);
            h.left = i == 0 ? -99 : x0 + (floors[i - 1] > floors[i] ? 1 : 0);
            h.right = i == n - 1 ? 999 : x1 - (floors[i + 1] > floors[i] ? 1 : 0);
            h.jetty = h.flat || this.dice.nextInt(3) == 0 ? 0 : 1;
            boolean along = !(gables && this.dice.nextInt(3) > 0);
            h.mass(x0, 1, x1, bd, floors[i], along, along ? Form.GABLE : this.form(Form.GABLE, Form.HALF), this.pitch(h));
            if (along) h.dormers = this.dice.nextInt(2);
            h.shell();
            this.furnish(h, Math.max(2, beds - 1));
            h.light();
            if (i > 0) {
                BlockPos at = h.b.pos(door, 1, d);
                this.site.doors.add(at);
                this.site.building(own).door = at;
            }
        }
        return true;
    }

    private boolean arcade(Taste taste, int beds) {
        int bw = this.roll(9, 13), bd = this.roll(6, 7), w = bw + 2, d = bd + 5, door = 1 + bw / 2 + this.dice.nextInt(3) - 1, floors = this.dice.nextInt(3) == 0 ? 3 : 2;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, 2, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door, Shape.ARCADE);
        h.jetty = 3;
        h.canopy = false;
        boolean along = this.dice.nextInt(3) > 0;
        h.mass(1, 1, bw, bd, floors, along, this.form(Form.GABLE, Form.HALF, Form.GAMBREL), this.pitch(h));
        if (along) h.dormers = this.dice.nextInt(3);
        h.shell();
        h.arcade();
        this.furnish(h, beds);
        h.light();
        this.old(h);
        return true;
    }

    /** something of the builders, that is taken away in the end if nothing else comes there */
    private void lent(Brush b, java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> whole, int x, int y, int z, String what) {
        b.set(x, y, z, what);
        whole.putIfAbsent(b.pos(x, y, z), Kit.AIR);
    }

    /**
     * A house whose walls are still growing, with scaffolding around it. It is drawn whole and then taken down again, so that it is
     * known what is missing; {@link Growth} finishes it when the place prospers.
     */
    boolean unfinished(Taste taste) {
        Plan plan = this.site.plan;
        int beds = this.site.beds.size(), posts = this.site.posts.size(), beasts = plan.beasts.size(), count = this.beds;
        java.util.Set<BlockPos> boxes = new java.util.HashSet<>(plan.loot.keySet());
        if (!this.build(this.dice.nextBoolean() ? Shape.GABLED : Shape.TEE, taste, 4, true)) return false;
        Abode h = this.newest;
        Lot lot = h.lot;
        Brush b = lot.brush();
        this.beds = count;
        // who sleeps and works there comes later
        List<Site.Bed> later = new ArrayList<>(this.site.beds.subList(beds, this.site.beds.size()));
        this.site.beds.subList(beds, this.site.beds.size()).clear();
        this.site.posts.subList(posts, this.site.posts.size()).clear();
        plan.beasts.subList(beasts, plan.beasts.size()).clear();
        java.util.Map<BlockPos, String> loot = new java.util.HashMap<>();
        for (var e : plan.loot.entrySet()) if (!boxes.contains(e.getKey())) loot.put(e.getKey(), e.getValue());
        java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> whole = new java.util.HashMap<>();
        int top = 0;
        for (int x = -1; x <= lot.w(); x++) for (int z = -1; z <= lot.d(); z++) for (int y = -6; y <= 44; y++) {
            BlockPos p = b.pos(x, y, z);
            var s = plan.get(p.getX(), p.getY(), p.getZ());
            if (s == null || (x < 0 || z < 0 || x >= lot.w() || z >= lot.d()) && y < 1) continue;
            whole.put(p, s);
            if (!s.isAir()) top = Math.max(top, y);
        }
        this.site.building(lot).is("works").whole();
        if (this.site.grown) {
            this.site.building(lot).id = "house";
            this.site.building(lot).whole = false;
            this.site.halves.add(new Site.Half(lot, java.util.Map.of(), java.util.Map.of(), later.stream().map(Site.Bed::at).toList(), new ArrayList<>()));
            return true;
        }
        plan.loot.keySet().removeAll(loot.keySet());
        RandomSource own = new net.minecraft.world.level.levelgen.LegacyRandomSource(plan.hash(b.ox, 91, b.oz));
        Paint ground = this.site.mix("coarse_dirt*2,gravel,dirt");
        for (int x = -1; x <= lot.w(); x++) for (int z = -1; z <= lot.d(); z++) for (int y = -6; y <= top; y++) {
            BlockPos p = b.pos(x, y, z);
            var s = whole.get(p);
            if (s == null) continue;
            boolean wall = h.wall(0, x, z), corner = wall && h.out(0, x, z) == null;
            int tall = corner ? 5 + own.nextInt(1) : (int) (plan.noise(p.getX() * 0.3, 17, p.getZ() * 0.3) * 6);
            boolean stays = y <= 0 && !(y == 0 && !wall) || wall && y <= tall && s.isSolidRender();
            if (stays) continue;
            if (y == 0) b.set(x, y, z, h.in(0, x, z) || h.site.land.use(p.getX(), p.getZ()) == Land.HOUSE ? ground.at(p.getX(), 0, p.getZ()) : s.rotate(net.minecraft.world.level.block.Rotation.NONE));
            else plan.set(p.getX(), p.getY(), p.getZ(), Kit.AIR);
        }
        // boards to stand on along the front and one side, and what the builders need
        for (int x = 1; x < lot.w() - 1; x++) if (Math.abs(x - h.door) > 1 && x % 7 != 6) for (int y = 1; y <= 4; y++) if (h.in(0, x, h.facade()) && b.free(x, y, h.facade() + 1)) this.lent(b, whole, x, y, h.facade() + 1, "scaffolding[distance=0,bottom=false]");
        int cx = lot.w() / 2, cz = lot.d() / 2 - 1;
        for (int i = 0; i < 3; i++) for (int k = 0; k < 2; k++) for (int y = 1; y <= 1 + own.nextInt(2); y++) if (h.inner(0, cx - 2 + i, cz + k)) this.lent(b, whole, cx - 2 + i, y, cz + k, h.s.wood + "_planks");
        if (h.inner(0, cx + 2, cz)) this.lent(b, whole, cx + 2, 1, cz, "stonecutter");
        if (h.inner(0, cx + 2, cz + 2)) this.lent(b, whole, cx + 2, 1, cz + 2, h.s.foot.split("[*,]")[0]);
        if (h.inner(0, cx + 1, cz + 3)) this.lent(b, whole, cx + 1, 1, cz + 3, "crafting_table");
        this.site.post(b.pos(h.door, 1, lot.d() - 1), dragonrealms.realm.Job.MINER, 9, -1);
        this.site.halves.add(new Site.Half(lot, whole, loot, later.stream().map(Site.Bed::at).toList(), new ArrayList<>()));
        return true;
    }

    /** what time does to a house: ivy, moss */
    private void old(Abode h) {
        int age = this.design == null ? 1 : this.design.age();
        if (h.s.turf.equals("grass_block") && this.dice.nextInt(4) < age) h.ivy(0.3 + age * 0.05);
    }
}
