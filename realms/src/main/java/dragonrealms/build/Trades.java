package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Abode.Form;
import dragonrealms.build.Abode.Panes;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/** Taverns, smithies, shops and halls, each in one of several forms: what belongs into them is always there, but never twice in the same way. */
final class Trades {
    private final Site site;
    private final RandomSource dice;
    private final Works works;
    int gap = 1;
    double steep = 5;

    Trades(Site site) {
        this.site = site;
        this.dice = site.dice;
        this.works = new Works(site);
    }

    private boolean flat() {
        return this.site.race == Race.FELINE && !this.site.style.bright && !this.site.style.grim;
    }

    private int roll(int least, int most) {
        return least + this.dice.nextInt(most - least + 1);
    }

    private Lot lot(int w, int d, int door, Taste taste) {
        return this.site.lot(w, d, door, this.gap, this.steep, taste);
    }

    private Abode start(Lot lot, int door) {
        Abode h = new Abode(this.site, this.site.style.vary(this.dice), lot, door);
        h.flat = this.flat();
        h.shutters = !h.flat && this.dice.nextInt(3) > 0;
        h.panes = Panes.values()[this.dice.nextInt(4)];
        h.boards = !h.flat && this.dice.nextInt(3) == 0;
        h.studs = h.s.frame != null && this.dice.nextInt(3) == 0;
        h.quoins = !h.studs && this.dice.nextInt(3) == 0;
        return h;
    }

    private Form form(Form... of) {
        return of[this.dice.nextInt(of.length)];
    }

    /** a sign over the street, with what is behind that door */
    private void sign(House h, String thing) {
        int z = h.d - 1;
        while (z > 0 && !h.in(0, h.door, z)) z--;
        int x = h.door + (h.b.free(h.door + 1, 3, z + 1) ? 1 : -1);
        if (!h.b.free(x, 3, z + 1)) return;
        h.b.set(x, 3, z + 1, Kit.of(h.s.dark + "_wall_hanging_sign[facing=east]"));
        this.site.plan.signs.put(h.b.pos(x, 3, z + 1), thing);
    }

    private void shed(Room cellar, String loot) {
        for (int i = 0; i < 3; i++) cellar.barrels(loot);
        cellar.shelves(2);
        cellar.torches(2);
    }

    // ---- where people drink

    /** the keeper stands between the counter and the barrels */
    private boolean bar(House h, Room r, String loot) {
        for (int length = 6; length > 2; length--) {
            Room.Slot bar = r.wall(length, 3, false, true);
            if (bar == null) continue;
            for (int i = 0; i < length; i++) {
                r.b.set(bar.x(i, 0), r.y, bar.z(i, 0), Kit.facing(Kit.of("barrel"), bar.front()));
                if (r.b.solid(bar.x(i, -1), r.y + 1, bar.z(i, -1))) r.b.set(bar.x(i, 0), r.y + 1, bar.z(i, 0), i % 3 == 1 ? Kit.facing(Kit.of(h.s.wood + "_shelf"), bar.front()) : Kit.facing(Kit.of("barrel"), bar.front()));
                r.release(bar.x(i, 1), bar.z(i, 1));
                if (i == length - 1) {
                    r.release(bar.x(i, 2), bar.z(i, 2));
                    r.keep(bar.x(i, 2), bar.z(i, 2));
                    continue;
                }
                r.keep(bar.x(i, 1), bar.z(i, 1));
                r.b.set(bar.x(i, 2), r.y, bar.z(i, 2), i == 1 ? h.s.dark + "_planks" : h.s.dark + "_slab[type=top]");
                if (i == 1) r.b.set(bar.x(i, 2), r.y + 1, bar.z(i, 2), "candle[lit=true,candles=3]");
                else if (i == 3) r.b.set(bar.x(i, 2), r.y + 1, bar.z(i, 2), "brewing_stand");
            }
            r.b.store(bar.x(0, 0), r.y, bar.z(0, 0), "barrel", bar.front(), loot);
            if (length > 3) r.b.store(bar.x(2, 0), r.y, bar.z(2, 0), "barrel", bar.front(), loot);
            r.work(Job.COOK, 1, bar.x(1, 1), bar.z(1, 1));
            return true;
        }
        return false;
    }

    private void taproom(Abode h, int tables) {
        Room r = h.rooms[0];
        if (!this.bar(h, r, "tavern")) r.work(Job.COOK, 1, h.door, h.d / 2);
        Comfort.hearth(h, r);
        if (r.area() > 70) Comfort.hearth(h, r);
        Room.Slot stove = r.kitchen();
        if (stove != null && r.area() > 60) r.work(Job.COOK, 3, stove);
        for (int i = 0; i < tables; i++) r.table(i < tables / 2);
        r.barrels("tavern");
        r.thing(this.dice.nextBoolean() ? "jukebox" : "note_block", false);
        if (r.area() > 60) r.work(Job.MERCHANT, 30, h.door, h.d / 2 + 2);
        r.lamps(Math.clamp(r.area() / 22, 2, 5));
    }

    /** tables outside, for the evenings in summer */
    private void garden(Abode h, int x0, int x1, int z0, int z1) {
        for (int x = x0 + 1; x + 1 <= x1; x += 4) {
            if (Math.abs(x - h.door) < 3 || z1 - z0 < 2) continue;
            int z = z0 + 1;
            if (!h.b.free(x, 1, z) || !h.b.free(x, 1, z - 1) || !h.b.free(x, 1, z + 1)) continue;
            h.b.set(x, 1, z, h.s.dark + "_slab[type=top]");
            h.b.set(x, 2, z, "candle[lit=true,candles=2]");
            h.b.stairs(x, 1, z - 1, h.s.wood + "_planks", Kit.N, false);
            h.b.stairs(x, 1, z + 1, h.s.wood + "_planks", Kit.S, false);
        }
    }

    /** @param size 0 an alehouse, 1 a tavern, 2 an inn with a yard */
    boolean tavern(Taste taste, int size) {
        int kind = size == 0 ? 0 : size == 2 ? 2 + this.dice.nextInt(2) : 1 + this.dice.nextInt(4);
        for (int t = 0; t < 3; t++, kind = t == 1 ? 1 : 0) if (switch (kind) {
            case 0 -> this.alehouse(taste);
            case 2, 3 -> size == 2 || this.dice.nextBoolean() ? this.coaching(taste) : this.gabled(taste);
            case 4 -> this.mead(taste);
            default -> this.gabled(taste);
        }) return true;
        return false;
    }

    private void done(Abode h, Lot lot, int beds) {
        if (h.reached > 1) {
            int floors = h.reached - 1;
            for (int k = 1; k <= floors; k++) h.bedrooms(k, (beds + floors - 1) / floors, 5);
        } else Comfort.bedroom(h.rooms[0], 2);
        Room cellar = h.cellar();
        if (cellar != null) {
            this.shed(cellar, "tavern");
            cellar.barrels("tavern");
        }
        this.sign(h, "tavern");
        this.site.building(lot).is("tavern");
        h.light();
    }

    private boolean alehouse(Taste taste) {
        int bw = this.roll(11, 13), bd = this.roll(8, 9), w = bw + 2, d = bd + 5, door = this.roll(5, bw - 4);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.mass(1, 1, bw, bd, 2, true, this.form(Form.GABLE, Form.HALF, Form.GAMBREL, Form.HIP), h.s.pitch);
        h.dormers = 2;
        h.shell().stairs();
        if (this.dice.nextBoolean()) h.porch(Math.max(1, door - 3), Math.min(bw, door + 3), 2);
        this.taproom(h, 2);
        this.done(h, lot, 4);
        this.garden(h, 0, w - 1, bd + 1, d - 1);
        return true;
    }

    private boolean gabled(Taste taste) {
        int bw = this.roll(16, 20), main = this.roll(8, 9), wing = this.roll(8, 10), more = this.roll(4, 5), w = bw + 2, d = main + more + 3, at = this.dice.nextInt(3), a0 = at == 0 ? 1 : at == 1 ? 1 + (bw - wing) / 2 : 1 + bw - wing, door = a0 + wing / 2;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.jetty = h.flat ? 0 : 1;
        Form form = this.form(Form.GABLE, Form.HALF, Form.HIP);
        h.mass(1, 1, bw, main, 2, true, form, h.s.pitch).mass(a0, 3, a0 + wing - 1, d - 3, 2, false, this.form(Form.GABLE, Form.HALF, Form.GAMBREL), h.s.pitch);
        h.dormers = this.dice.nextInt(3);
        h.shell().stairs();
        this.taproom(h, 4);
        this.done(h, lot, 7);
        if (at == 2) this.garden(h, 0, a0 - 2, main + 2, d - 1);
        else this.garden(h, a0 + wing + 1, w - 1, main + 2, d - 1);
        return true;
    }

    /** an inn around a yard, with a gate for carts */
    private boolean coaching(Taste taste) {
        int inner = this.roll(7, 9), a = this.roll(6, 7), c = this.roll(6, 7), back = this.roll(8, 9), deep = this.roll(9, 11), w = inner + a + c + 2, d = back + deep + 2, door = 1 + a + inner / 2;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        Form form = this.form(Form.HIP, Form.HALF, Form.GABLE);
        h.mass(1, 1, w - 2, back, 2, true, form, h.s.pitch).mass(1, 3, a, d - 2, this.dice.nextInt(3) == 0 ? 1 : 2, false, form, h.s.pitch).mass(w - 1 - c, 3, w - 2, d - 2, 2, false, form, h.s.pitch);
        h.dormers = 2;
        h.shell().stairs();
        this.taproom(h, 5);
        this.done(h, lot, 8);
        Brush b = h.b;
        int x0 = a + 1, x1 = w - 2 - c, z1 = d - 2;
        Paint square = this.site.mix(this.site.style.square), wall = this.site.mix(h.wall);
        for (int x = x0; x <= x1; x++) {
            for (int z = back + 1; z < d; z++) {
                b.set(x, 0, z, square.at(b.px(x, z), 0, b.pz(x, z)));
                for (int y = 1; y <= 3; y++) if (b.get(x, y, z) == null) b.air(x, y, z);
            }
            boolean gate = Math.abs(x - door) <= 1;
            for (int y = 1; y <= 6; y++) {
                if (gate && y <= 4) b.air(x, y, z1);
                else if (y == 6) b.slab(x, y, z1, h.s.roof, false);
                else b.set(x, y, z1, gate || Math.abs(x - door) == 2 ? Kit.of(h.s.trim) : wall.at(x, y, z1));
            }
        }
        b.set(door, 4, z1, Kit.with(Kit.of(h.s.lamp), "hanging", "true"));
        for (int s = -1; s <= 1; s += 2) {
            int x = door + s * (inner / 2 - (s > 0 ? 0 : 0));
            if (!b.free(x, 1, back + 3) || Math.abs(x - door) < 2) continue;
            b.set(x, 1, back + 3, s < 0 ? "water_cauldron[level=3]" : "hay_block");
            b.set(x, 1, back + 4, s < 0 ? "barrel[facing=up]" : "hay_block[axis=x]");
        }
        return true;
    }

    /** a great hall with the fire in the middle; the guests sleep behind it */
    private boolean mead(Taste taste) {
        int bw = this.roll(17, 21), bd = this.roll(10, 11), w = bw + 2, d = bd + 4, door = this.roll(7, bw - 6);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.high = 5;
        h.shutters = false;
        h.mass(1, 1, bw, bd, 1, true, this.form(Form.HALF, Form.HIP, Form.GABLE), h.s.pitch);
        h.shell();
        Room whole = h.rooms[0];
        var two = whole.split(true, door > bw / 2 ? 6 : bw - 5, h.wall, h.s.door);
        Room hall = whole, back = null;
        if (two.size() > 1) {
            hall = two.get(two.get(0).has(door, bd - 1) ? 0 : 1);
            back = two.get(hall == two.get(0) ? 1 : 0);
        }
        h.rooms[0] = hall;
        // the fire that everybody sits around
        int[] fire = hall.middle(3, 1);
        if (fire != null) for (int i = 0; i < 3; i++) h.b.set(fire[0] + i, 1, fire[1], i == 1 ? "campfire[lit=true]" : h.s.chimney);
        this.bar(h, hall, "tavern");
        hall.table(true);
        hall.table(true);
        hall.table(false);
        hall.barrels("tavern");
        hall.kitchen();
        hall.thing("jukebox", false);
        hall.torches(5);
        if (back != null) {
            for (int i = 0; i < 5; i++) back.bed(false, false);
            back.chest("house");
            back.torches(1);
        } else Comfort.dormitory(hall, 3, false);
        h.porch(Math.max(1, door - 3), Math.min(bw, door + 3), 2);
        this.sign(h, "tavern");
        this.site.building(lot).is("tavern");
        return true;
    }

    // ---- the smith

    boolean smithy(Taste taste) {
        return this.dice.nextInt(3) == 0 && this.forge(taste) || this.workshop(taste) || this.forge(taste);
    }

    /** what a forge needs, in a box of three by two with its back to the north */
    private void hearth(Brush b, int x, int z, int up) {
        Paint brick = this.site.mix(this.site.style.chimney + "*2,polished_blackstone_bricks");
        b.box(x, 1, z, x + 2, 1, z + 1, brick);
        b.set(x + 1, 1, z + 1, "blast_furnace[facing=south,lit=true]");
        b.set(x, 1, z + 1, "lava_cauldron");
        b.set(x + 2, 1, z + 1, "polished_blackstone_brick_slab[type=top]");
        for (int y = 2; y < up; y++) for (int a = 0; a <= 2; a++) if (a == 1 || y < 4) b.set(x + a, y, z, brick.at(x + a, y, z));
        b.set(x + 1, up, z, "campfire[lit=true]");
    }

    private void tools(Brush b, int x0, int x1, int z, int house) {
        boolean left = this.dice.nextBoolean();
        b.set(left ? x0 : x1, 1, z, "smithing_table");
        b.set(left ? x1 : x0, 1, z, "water_cauldron[level=3]");
        b.set((x0 + x1) / 2, 1, z, "anvil[facing=west]");
        b.set(left ? x0 : x1, 1, z - 1, "grindstone[face=floor,facing=west]");
        this.site.post(b.pos((x0 + x1) / 2, 1, z + 1), Job.SMITH, 1, house);
        this.site.post(b.pos((x0 + x1) / 2, 1, z - 1), Job.SMITH, 4, house);
    }

    /** the house of the smith with an open workshop at its side */
    private boolean workshop(Taste taste) {
        int hw = this.roll(7, 9), sw = this.roll(6, 7), bd = this.roll(8, 10), side = this.dice.nextInt(2), floors = this.dice.nextInt(3) == 0 ? 1 : 2, w = hw + sw + 2, d = bd + 2, x0 = side == 0 ? 1 : sw + 1, x1 = x0 + hw - 1, door = x0 + this.roll(2, hw - 3);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        Brush b = h.b;
        int s0 = side == 0 ? x1 + 1 : 1, s1 = side == 0 ? w - 2 : x0 - 1;
        Paint square = this.site.mix(this.site.style.square), foot = this.site.foot();
        b.box(s0, 0, 1, s1, 0, d - 1, square);
        b.clear(s0, 1, 1, s1, 5, d - 1);
        b.box(s0, 1, 1, s1, 4, 1, foot);
        int outer = side == 0 ? s1 : s0;
        b.box(outer, 1, 1, outer, 3, 3, foot);
        String post = h.s.frame == null ? h.s.trim : h.s.frame;
        for (int z : new int[]{bd, (bd + 4) / 2}) for (int y = 1; y <= 3; y++) b.set(outer, y, z, post);
        for (int y = 1; y <= 3; y++) b.set(side == 0 ? s0 : s1, y, bd, post);
        h.mass(x0, 1, x1, bd, floors, this.dice.nextBoolean(), this.form(Form.GABLE, Form.HALF, Form.HIP), h.s.pitch).shell();
        // the roof falls away from the house
        for (int x = s0; x <= s1 + (side == 0 ? 1 : 0); x++) for (int z = 0; z <= d - 1; z++) {
            int fall = side == 0 ? x - s0 : s1 - x, half = 11 - fall;
            boolean rim = z == 0 || z == d - 1 || fall == sw || x == outer;
            b.slab(x, half / 2, z, rim ? h.rake : h.roof, (half & 1) == 1);
            if (z == bd && half / 2 > 4) for (int y = 4; y < half / 2; y++) b.set(x, y, z, h.s.dark + "_planks");
            if (z == 1) for (int y = 4; y < half / 2; y++) b.set(x, y, z, foot.at(x, y, z));
        }
        if (side == 1) for (int z = 0; z <= d - 1; z++) b.slab(s0 - 1, (11 - sw) / 2, z, h.rake, (11 - sw & 1) == 1);
        int fx = side == 0 ? s1 - 3 : s0 + 1;
        this.hearth(b, fx, 2, 8);
        // along the front one gets from the door to the workshop
        for (int x = Math.min(door, side == 0 ? s0 : s1); x <= Math.max(door, side == 0 ? s0 : s1); x++) for (int y = 1; y <= 2; y++) b.air(x, y, d - 1);
        this.tools(b, s0 + (side == 0 ? 1 : 2), s1 - (side == 0 ? 2 : 1), 6, lot.house());
        b.store(side == 0 ? s0 : s1, 1, 2, "chest", Kit.S, "shop_smith");
        b.store(side == 0 ? s0 : s1, 1, 3, "barrel", side == 0 ? Kit.E : Kit.W, "shop_smith");
        h.stairs();
        if (h.reached > 1) {
            Comfort.living(h, Comfort.Trait.COOK);
            h.rooms[0].chest("shop_smith");
            Comfort.bedroom(h.rooms[1], 3);
        } else {
            Comfort.bedroom(h.rooms[0], 2);
            h.rooms[0].kitchen();
            h.rooms[0].table(false);
            h.rooms[0].chest("shop_smith");
        }
        this.sign(h, "smith");
        this.site.building(lot).is("smithy");
        h.light();
        return true;
    }

    /** the forge under the arches of the house, open to the street */
    private boolean forge(Taste taste) {
        int bw = this.roll(11, 13), bd = 6, w = bw + 2, d = bd + 6, door = this.dice.nextBoolean() ? 3 : bw - 2;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, 2, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.jetty = 4;
        h.mass(1, 1, bw, bd, 2, true, this.form(Form.GABLE, Form.HALF, Form.HIP), h.s.pitch);
        h.shell();
        h.arcade();
        Brush b = h.b;
        boolean left = door > bw / 2;
        int x0 = left ? 2 : bw - 4;
        Paint brick = this.site.mix(h.s.chimney + "*2,polished_blackstone_bricks");
        for (int a = 0; a <= 2; a++) b.set(x0 + a, 1, bd + 1, a == 1 ? Kit.of("blast_furnace[facing=south,lit=true]") : a == 0 ? Kit.of("lava_cauldron") : brick.at(x0, 1, bd));
        for (int a = 0; a <= 2; a++) b.set(x0 + a, 3, bd + 1, Kit.facing(Kit.of(Kit.kin(h.s.chimney, "stairs")), Kit.N));
        b.set(x0 + 1, 1, bd + 3, "anvil[facing=west]");
        int far = left ? x0 + 4 : x0 - 2;
        if (Math.abs(far - door) > 1) {
            b.set(far, 1, bd + 1, "smithing_table");
            b.set(far, 1, bd + 3, "grindstone[face=floor,facing=west]");
        }
        b.set(left ? 2 : bw - 1, 1, bd + 3, "water_cauldron[level=3]");
        this.site.post(b.pos(x0 + 2, 1, bd + 3), Job.SMITH, 1, lot.house());
        this.site.post(b.pos(x0 + 1, 1, bd + 2), Job.SMITH, 4, lot.house());
        h.stairs();
        h.rooms[0].chest("shop_smith");
        h.rooms[0].barrels("shop_smith");
        Comfort.living(h, Comfort.Trait.COOK);
        if (h.reached > 1) h.bedrooms(1, 4, 6);
        else Comfort.bedroom(h.rooms[0], 2);
        this.sign(h, "smith");
        this.site.building(lot).is("smithy");
        h.light();
        return true;
    }

    // ---- shops

    /** striped cloth over the window of a shop */
    private void awning(Abode h, String color) {
        int z = h.facade();
        while (z + 1 < h.d && h.in(1, h.door, z + 1)) z++;
        int y = 4;
        if (z + 2 >= h.d + 1) return;
        for (int x = 1; x < h.w - 1; x++) {
            if (!h.in(0, x, h.facade()) || !h.b.free(x, y - 1, z + 1)) continue;
            String wool = (x & 1) == 0 ? color : "white";
            if (h.b.get(x, y, z + 1) == null || h.b.free(x, y, z + 1)) h.b.stairs(x, y, z + 1, wool + "_wool", Kit.N, false);
        }
    }

    boolean shop(String kind, Job job, Taste taste) {
        int form = this.dice.nextInt(3), bw = this.roll(9, 12), out = form == 0 ? 3 : 1, bd = this.roll(7, 9), floors = this.dice.nextInt(4) == 0 ? 3 : 2, w = bw + 2, d = bd + out + 2, door = 1 + bw / 2 + this.dice.nextInt(3) - 1;
        Lot lot = form == 0 ? this.site.lot(w, d, door, this.gap, this.steep, 2, taste) : this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.jetty = h.flat && form != 0 ? 0 : out;
        h.panes = this.dice.nextBoolean() ? Panes.PAIR : Panes.CLOSE;
        boolean along = this.dice.nextInt(3) > 0;
        h.mass(1, 1, bw, bd, floors, along, this.form(Form.GABLE, Form.HALF, Form.GAMBREL, h.s.frame == null ? Form.STEPPED : Form.GABLE), h.s.pitch);
        if (along) h.dormers = this.dice.nextInt(3);
        h.shell();
        if (form == 0) h.arcade();
        h.stairs();
        Room r = h.rooms[0];
        Room.Slot bar = null;
        int length = 5;
        while (bar == null && --length > 1) bar = r.wall(length, 1, true, true);
        if (bar != null) for (int i = 0; i < length; i++) {
            r.b.store(bar.x(i, 0), 1, bar.z(i, 0), "barrel", bar.front(), kind);
            r.b.set(bar.x(i, 0), 2, bar.z(i, 0), kind.equals("shop_food") ? Kit.of(i % 2 == 0 ? "hay_block" : "pumpkin") : i % 2 == 0 ? Kit.of("bookshelf") : Kit.facing(Kit.of(h.s.wood + "_shelf"), bar.front()));
        }
        r.work(job, 2, bar);
        String color;
        switch (kind) {
            case "shop_food" -> {
                r.kitchen();
                r.thing("smoker[lit=true]", false);
                r.thing("composter[level=5]", false);
                r.work(Job.COOK, 5, w / 2, d / 2);
                color = "orange";
            }
            case "shop_mage" -> {
                r.thing("brewing_stand", false);
                r.thing("enchanting_table", false);
                r.shelves(2);
                r.thing("water_cauldron[level=2]", false);
                color = "purple";
            }
            case "shop_cloth" -> {
                r.thing("loom", false);
                r.thing("loom", false);
                Comfort.trait(r, Comfort.Trait.WEAVER);
                r.work(Job.MERCHANT, 12, w / 2, d / 2);
                color = "blue";
            }
            default -> {
                r.thing("fletching_table", false);
                r.thing("cartography_table", false);
                r.thing("target", false);
                r.barrels(kind);
                color = "green";
            }
        }
        r.chest(kind);
        r.table(false);
        for (int k = 1; k < h.reached; k++) Comfort.bedroom(h.rooms[k], k == 1 ? 3 : 2);
        if (h.reached == 1) Comfort.bedroom(r, 1);
        this.sign(h, kind.substring(5));
        if (form == 1 && !h.flat) this.awning(h, this.site.style.grim ? "red" : color);
        this.site.building(lot).is(kind.substring(5) + "_shop");
        h.light();
        return true;
    }

    // ---- where the place is ruled from

    boolean hall(Taste taste) {
        int kind = this.dice.nextInt(this.flat() ? 2 : 3);
        return switch (kind) {
            case 0 -> this.arches(taste) || this.belfry(taste);
            case 1 -> this.belfry(taste) || this.arches(taste);
            default -> this.towered(taste) || this.belfry(taste);
        } || this.works.hall(taste);
    }

    /** the seat of who rules, guards and books. @param seat where the lord stands */
    private void council(Abode h, Room r, int cx) {
        int z = 0;
        while (z < h.d && !r.has(cx, z)) z++;
        for (int x = cx - 2; x <= cx + 2; x++) if (r.free(x, z) && !r.kept(x, z)) {
            if (x == cx) r.b.stairs(x, r.y, z, h.s.dark + "_planks", Kit.N, false);
            else r.b.slab(x, r.y, z, h.s.dark + "_planks", false);
            r.take(x, z);
        }
        for (int x = cx - 3; x <= cx + 3; x += 6) if (r.has(x, z) && r.b.free(x, r.y + 2, z) && r.b.solid(x, r.y + 2, z - 1)) r.b.set(x, r.y + 2, z, Kit.facing(Kit.of(h.s.banner + "_wall_banner"), Kit.S));
        r.work(Job.LORD, 0, cx, z + 1);
        r.work(Job.GUARD, 4, cx - 2, z + 2);
        Comfort.hearth(h, r);
        r.shelves(3);
        r.shelves(2);
        r.table(true);
        r.thing("cartography_table", false);
        r.chest("rich_house");
        r.fill("rich_house");
        r.lamps(4);
    }

    /** two wings and a belfry over the ridge */
    private boolean belfry(Taste taste) {
        int bw = this.roll(17, 21), main = this.roll(9, 11), wing = 9, more = this.roll(4, 6), w = bw + 2, d = main + more + 2, a0 = 1 + (bw - wing) / 2, door = a0 + wing / 2;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep + 1, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.high = 5;
        Form form = this.form(Form.GABLE, Form.HIP, Form.HALF, h.s.frame == null ? Form.STEPPED : Form.GABLE);
        h.mass(1, 1, bw, main, 2, true, form, h.s.pitch).mass(a0, 3, a0 + wing - 1, d - 2, 2, false, form == Form.HIP ? Form.GABLE : form, h.s.pitch);
        h.shell().stairs();
        this.council(h, h.rooms[0], door);
        this.upstairs(h);
        this.bells(h, door, 1 + main / 2, 5);
        this.site.building(lot).is("town_hall");
        h.light();
        return true;
    }

    private void upstairs(Abode h) {
        if (h.reached < 2) return;
        Room up = h.rooms[1];
        up.chest("rich_house");
        up.thing("lectern", false);
        h.bedrooms(1, 5, 7);
    }

    /** the council meets over open arches where the market is held when it rains */
    private boolean arches(Taste taste) {
        int bw = this.roll(15, 19) | 1, bd = 8, w = bw + 2, d = bd + 7, door = 1 + bw / 2;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, 2, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.high = 5;
        h.jetty = 5;
        h.quoins = h.s.frame == null;
        h.mass(1, 1, bw, bd, 2, true, this.form(Form.HIP, Form.GABLE, Form.HALF), h.s.pitch);
        h.dormers = h.flat ? 0 : 3;
        h.shell();
        h.arcade();
        h.stairs();
        this.council(h, h.rooms[0], door);
        this.upstairs(h);
        this.bells(h, door, 1 + (bd + 5) / 2, 4);
        this.site.building(lot).is("town_hall");
        h.light();
        return true;
    }

    /** a tower beside the hall that can be seen from far */
    private boolean towered(Taste taste) {
        int bw = this.roll(12, 15), bd = this.roll(9, 11), t = 7, side = this.dice.nextInt(2), w = bw + t + 1, d = bd + 3, x0 = side == 0 ? 1 : t, x1 = x0 + bw - 1, door = (x0 + x1) / 2;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.high = 5;
        h.quoins = true;
        h.mass(x0, 1, x1, bd, 2, true, this.form(Form.GABLE, Form.HIP, Form.HALF), h.s.pitch).mass(side == 0 ? x1 : 1, d - 2 - t + 1, side == 0 ? x1 + t - 1 : t, d - 2, 4, false, Form.HIP, 2);
        h.shell().stairs();
        this.council(h, h.rooms[0], door);
        this.upstairs(h);
        for (int k = 2; k < h.reached; k++) {
            h.rooms[k].shelves(2);
            h.rooms[k].chest("house");
        }
        // the bell hangs in the tower
        int tx = side == 0 ? x1 + t / 2 : 1 + t / 2, tz = d - 2 - t / 2;
        h.b.set(tx, 21, tz, h.s.dark + "_planks");
        h.b.set(tx, 20, tz, "bell[attachment=ceiling]");
        this.site.building(lot).is("town_hall");
        h.light();
        return true;
    }

    /** a small tower on the ridge, open under its roof, with a bell */
    private void bells(Abode h, int cx, int cz, int tall) {
        Brush b = h.b;
        int top = 0;
        for (int y = 40; y > 5; y--) if (!b.free(cx, y, cz)) {
            top = y;
            break;
        }
        String post = h.s.frame == null ? h.s.trim : h.s.frame;
        Paint wall = this.site.mix(h.upper);
        for (int y = h.flat ? top : top - 3; y <= top + tall; y++) for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) {
            int m = Math.abs(x - cx), n = Math.abs(z - cz);
            if (m == 2 && n == 2) b.set(x, y, z, post);
            else if (m == 2 || n == 2) {
                if (y <= top + 1) b.set(x, y, z, wall.at(x, y, z));
                else if (y == top + 2) b.set(x, y, z, h.s.fence);
                else if (y == top + tall) b.set(x, y, z, Kit.with(Kit.of(post), "axis", m == 2 ? "z" : "x"));
            } else if (y == top + 1 || y == top + tall) b.set(x, y, z, h.s.floor);
        }
        b.set(cx, top + tall - 1, cz, "bell[attachment=ceiling]");
        this.works.spire(b, cx, top + tall, cz, 3, this.dice.nextBoolean() ? 2 : 1, h.roof, h.rake);
    }

    /** where the envoys of others sleep and are heard: a house with the colours of many */
    boolean envoys(Taste taste) {
        int bw = this.roll(13, 15), bd = this.roll(9, 10), w = bw + 2, d = bd + 5, door = 1 + bw / 2;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.high = 5;
        h.quoins = true;
        h.mass(1, 1, bw, bd, 2, true, this.form(Form.HIP, Form.HALF, Form.GABLE), h.s.pitch);
        h.dormers = 2;
        h.shell().stairs();
        if (!h.flat) h.porch(door - 3, door + 3, 2);
        Room r = h.rooms[0];
        // the table where it is talked over, with the same chairs for all
        int[] at = r.middle(5, 3);
        if (at != null) {
            for (int i = 0; i < 5; i++) for (int k = 0; k < 3; k++) {
                int x = at[0] + i, z = at[1] + k;
                if (k == 1 && i > 0 && i < 4) h.b.set(x, 1, z, h.s.dark + "_slab[type=top]");
                else if (k != 1 && i > 0 && i < 4) h.b.stairs(x, 1, z, h.s.wood + "_planks", k == 0 ? Kit.N : Kit.S, false);
                else if (k == 1) h.b.stairs(x, 1, z, h.s.wood + "_planks", i == 0 ? Kit.W : Kit.E, false);
                else r.release(x, z);
            }
            h.b.set(at[0] + 2, 2, at[1] + 1, "candle[lit=true,candles=4]");
        }
        Comfort.hearth(h, r);
        r.thing("cartography_table", false);
        r.shelves(2);
        r.chest("rich_house");
        int n = 0;
        String[] colours = {"red", "blue", "yellow", "green", "white", "purple", "orange", "black"};
        for (int x = 2; x < w - 2; x += 2) if (r.has(x, 2) && h.b.free(x, 3, 2) && h.b.solid(x, 3, 1)) h.b.set(x, 3, 2, Kit.facing(Kit.of(colours[n++ % 8] + "_wall_banner"), Kit.S));
        BlockPos stand = r.stand(door, bd - 2);
        this.site.envoys = stand;
        r.work(Job.LORD, 7, door - 2, bd - 2);
        r.lamps(3);
        if (h.reached > 1) h.bedrooms(1, 5, 5);
        this.site.building(lot).is("envoys");
        h.light();
        return true;
    }

    /** the house of those who keep the peace */
    boolean guardhouse(int beds, Taste taste) {
        int bw = this.roll(9, 12), bd = this.roll(9, 11), t = this.dice.nextInt(3) > 0 && !this.flat() ? 6 : 0, side = this.dice.nextInt(2), w = bw + 2 + Math.max(0, t - 1), d = bd + 2, x0 = t > 0 && side == 1 ? t : 1, door = x0 + bw / 2;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.shutters = false;
        h.quoins = true;
        h.boards = false;
        h.panes = Panes.SMALL;
        h.upper = h.wall;
        h.mass(x0, 1, x0 + bw - 1, bd, 2, this.dice.nextBoolean(), this.form(Form.GABLE, Form.HIP, Form.HALF), h.s.pitch);
        if (t > 0) h.mass(side == 1 ? 1 : x0 + bw - 1, bd - t + 1, side == 1 ? t : x0 + bw + t - 2, bd, 3, false, Form.HIP, Math.max(1, h.s.pitch));
        h.shell().stairs();
        Room r = h.rooms[0];
        int n = 0;
        for (int k = h.reached - 1; k >= 0; k--) while (n < beds && h.rooms[k].bed(false, true)) n++;
        r.thing("anvil", false);
        r.thing("target", false);
        r.chest("barracks");
        r.barrels("barracks");
        r.table(false);
        if (h.reached > 1) h.rooms[1].chest("barracks");
        r.work(Job.GUARD, 3, door, bd / 2 + 1);
        this.sign(h, "guard");
        this.site.building(lot).is("guardhouse");
        h.light();
        return true;
    }

    /** under a tower with a roof like a hat, or on the top of a square one: whoever reads the stars */
    boolean mageTower(Taste taste) {
        if (this.dice.nextInt(5) < 3) return this.works.mageTower(taste);
        int bw = 9, w = bw + 5, d = bw + 2, side = this.dice.nextInt(2), x0 = side == 0 ? 1 : 4, door = x0 + 4, floors = this.roll(4, 5);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = this.start(lot, door);
        h.shutters = false;
        h.quoins = true;
        h.panes = Panes.SMALL;
        h.upper = h.wall;
        h.mass(x0, 1, x0 + bw - 1, bw, floors, false, Form.HIP, 2);
        h.lean(side == 0 ? x0 + bw - 1 : 1, 2, side == 0 ? w - 2 : x0, bw - 1, side == 0 ? Direction.EAST : Direction.WEST);
        if (this.site.race == Race.HUMAN) h.roof = "warped_planks";
        h.shell().stairs();
        Room a = h.rooms[0];
        a.shelves(2);
        a.thing("lectern", false);
        a.table(false);
        a.chest("house");
        a.work(Job.MAGE, 1, door, 5);
        for (int k = 1; k < h.reached; k++) {
            Room r = h.rooms[k];
            if (k == 1) {
                r.thing("brewing_stand", false);
                r.thing("water_cauldron[level=3]", false);
                r.shelves(2);
                r.barrels("shop_mage");
                Comfort.trait(r, Comfort.Trait.HERBALIST);
            } else if (k == 2) Comfort.bedroom(r, 2);
            else if (k == h.reached - 1) {
                r.thing("enchanting_table", false);
                r.shelves(2);
                r.shelves(2);
                r.chest("shop_mage");
                r.work(Job.MAGE, 6, x0 + 3, 4);
            } else {
                r.shelves(3);
                r.shelves(2);
                r.thing("cartography_table", false);
            }
        }
        this.sign(h, "mage");
        this.site.building(lot).is("mage_tower");
        h.light();
        return true;
    }
}
