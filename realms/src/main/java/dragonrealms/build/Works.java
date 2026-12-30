package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Job;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;

/** The buildings that every town has, in whatever its lineage builds with. Each one looks for its plot; if there is none, it is not built. */
final class Works {
    private final Site site;
    private final RandomSource dice;
    /** how much free ground between a house and the next */
    int gap = 1;
    double steep = 5;

    Works(Site site) {
        this.site = site;
        this.dice = site.dice;
    }

    private House start(Lot lot, int door) {
        House h = new House(this.site, this.site.style.vary(this.dice), lot, door);
        // under the sun of the desert roofs are flat, to sit on them
        if (this.site.race == dragonheroes.Race.FELINE && this.site.kind != dragonrealms.realm.Kind.CITY) {
            h.flat = true;
            h.shutters = false;
        }
        return h;
    }

    // ---- houses

    /** one floor, two beds */
    boolean cottage(Taste taste) {
        int w = 8 + this.dice.nextInt(3), d = 9 + this.dice.nextInt(2), door = 3 + this.dice.nextInt(w - 6);
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        House h = this.start(lot, door).wing(1, 1, w - 2, d - 2, 1, this.dice.nextBoolean()).shell();
        Room r = h.rooms[0];
        r.bed(false, false);
        r.bed(false, false);
        if (this.dice.nextInt(3) > 0) h.chimney(r.hearth(h.s.chimney));
        else r.kitchen();
        r.chest("house");
        r.table(false);
        r.barrels("house_food");
        r.plant();
        h.light();
        return true;
    }

    /** two floors, three or four beds */
    boolean house(Taste taste) {
        int w = 9 + this.dice.nextInt(4), d = 10 + this.dice.nextInt(3), door = 3 + this.dice.nextInt(w - 6), out = this.dice.nextInt(3) > 0 ? 1 : 0;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        House h = this.start(lot, door);
        h.jetty = out;
        h.wing(1, 1, w - 2, d - 2 - out, 2, this.dice.nextBoolean()).shell().stairs();
        h.chimney(h.rooms[0].hearth(h.s.chimney));
        h.rooms[0].living(true);
        if (h.reached > 1) h.rooms[1].bedroom(3 + this.dice.nextInt(2));
        else h.rooms[0].bedroom(2);
        h.light();
        return true;
    }

    /** two wings, five beds */
    boolean manor(Taste taste) {
        int w = 15 + this.dice.nextInt(3), d = 14 + this.dice.nextInt(2), side = this.dice.nextInt(2);
        // one wing along the street and another that comes to the front
        int x0 = side == 0 ? 1 : w - 9, door = side == 0 ? 4 : w - 5;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        House h = this.start(lot, door);
        h.wing(1, 1, w - 2, 8, 2, true).wing(x0, 4, x0 + 7, d - 2, 2, false).shell().stairs();
        h.chimney(h.rooms[0].hearth(h.s.chimney));
        h.rooms[0].living(true);
        h.rooms[0].table(true);
        h.rooms[0].fill("house_food");
        if (h.reached > 1) {
            h.rooms[1].thing("lectern", false);
            h.rooms[1].chest("rich_house");
            h.bedrooms(1, 5, 7);
        }
        Room cellar = this.dice.nextBoolean() ? h.cellar() : null;
        if (cellar != null) this.store(cellar, "house_food");
        h.light();
        return true;
    }

    /** barrels along the walls of a cellar, and a light */
    private void store(Room cellar, String loot) {
        for (int i = 0; i < 3; i++) cellar.barrels(loot);
        cellar.shelves(2);
        cellar.torches(2);
    }

    // ---- trades

    /** a sign over the street, with what is sold behind that door */
    private void sign(House h, String thing) {
        int z = h.d - 1;
        while (z > 0 && !h.in(0, h.door, z)) z--;
        int x = h.door + (h.b.free(h.door + 1, 3, z + 1) ? 1 : -1);
        h.b.set(x, 3, z + 1, Kit.of(h.s.dark + "_wall_hanging_sign[facing=east]"));
        this.site.plan.signs.put(h.b.pos(x, 3, z + 1), thing);
    }

    /** a big room with a bar and tables, beds for guests, and a full cellar */
    boolean tavern(Taste taste) {
        int w = 19, d = 16, door = 9;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        House h = this.start(lot, door);
        h.jetty = 1;
        h.wing(1, 1, w - 2, 9, 2, true).wing(5, 4, 13, d - 3, 2, false).shell().stairs();
        Room r = h.rooms[0];
        // the bar: the keeper stands between it and the barrels
        for (int length = 6; length > 3; length--) {
            Room.Slot bar = r.wall(length, 3, false, true);
            if (bar == null) continue;
            for (int i = 0; i < length; i++) {
                r.b.set(bar.x(i, 0), 1, bar.z(i, 0), Kit.facing(Kit.of("barrel"), bar.front()));
                if (r.b.solid(bar.x(i, -1), 2, bar.z(i, -1))) r.b.set(bar.x(i, 0), 2, bar.z(i, 0), Kit.facing(Kit.of("barrel"), bar.front()));
                r.release(bar.x(i, 1), bar.z(i, 1));
                if (i == length - 1) {
                    r.release(bar.x(i, 2), bar.z(i, 2));
                    r.keep(bar.x(i, 2), bar.z(i, 2));
                    continue;
                }
                r.keep(bar.x(i, 1), bar.z(i, 1));
                r.b.set(bar.x(i, 2), 1, bar.z(i, 2), i == 1 ? h.s.dark + "_planks" : h.s.dark + "_slab[type=top]");
                if (i == 1) r.b.set(bar.x(i, 2), 2, bar.z(i, 2), "candle[lit=true,candles=3]");
                else if (i == 3) r.b.set(bar.x(i, 2), 2, bar.z(i, 2), "brewing_stand");
            }
            r.b.store(bar.x(0, 0), 1, bar.z(0, 0), "barrel", bar.front(), "tavern");
            r.b.store(bar.x(2, 0), 1, bar.z(2, 0), "barrel", bar.front(), "tavern");
            r.work(Job.COOK, 1, bar.x(1, 1), bar.z(1, 1));
            break;
        }
        h.chimney(r.hearth(h.s.chimney));
        h.chimney(r.hearth(h.s.chimney));
        Room.Slot stove = r.kitchen();
        if (stove != null) r.work(Job.COOK, 3, stove);
        r.table(true);
        r.table(true);
        r.table(false);
        r.table(false);
        r.barrels("tavern");
        r.thing("jukebox", false);
        r.work(Job.MERCHANT, 30, w / 2, d / 2 + 2);
        r.lamps(4);
        if (h.reached > 1) {
            h.bedrooms(1, 7, 5);
        }
        Room cellar = h.cellar();
        if (cellar != null) {
            this.store(cellar, "tavern");
            cellar.barrels("tavern");
        }
        this.sign(h, "tavern");
        this.site.building(lot).is("tavern");
        h.light();
        return true;
    }

    /** a workshop open to the street under the same roof as the house of the smith */
    boolean smithy(Taste taste) {
        int w = 15, d = 11, door = 3;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        House h = this.start(lot, door);
        Brush b = h.b;
        Paint foot = this.site.foot(), square = this.site.mix(this.site.style.square);
        String post = h.s.frame == null ? h.s.trim : h.s.frame;
        // the porch goes first, so that the house closes it
        b.box(7, 0, 1, 13, 0, 10, square);
        b.clear(7, 1, 1, 13, 5, 10);
        b.box(7, 1, 1, 13, 4, 1, foot);
        b.box(13, 1, 1, 13, 4, 4, foot);
        for (int x : new int[]{7, 10, 13}) for (int y = 1; y <= 4; y++) b.set(x, y, 9, post);
        for (int y = 1; y <= 4; y++) b.set(13, y, 6, post);
        for (int x = 7; x <= 13; x++) b.set(x, 5, 9, Kit.with(Kit.of(post), "axis", "x"));
        for (int z = 0; z <= 10; z++) for (int x = 7; x <= 14; x++) {
            // a lean-to that falls to the side
            int fall = x - 7;
            b.slab(x, 7 - (fall + 1) / 2, z, z == 0 || z == 10 || x == 14 ? h.rake : h.roof, (fall & 1) == 1);
            if (x < 14 && (z == 1 || z == 9)) for (int y = 5; y < 7 - (fall + 1) / 2; y++) if (z == 1 || y > 5) b.set(x, y, z, h.s.dark + "_planks");
        }
        // the forge
        b.box(8, 1, 2, 11, 1, 3, this.site.mix("bricks,polished_blackstone_bricks"));
        b.set(9, 1, 3, "blast_furnace[facing=south,lit=true]");
        b.set(10, 1, 2, "lava_cauldron");
        b.set(10, 1, 3, "polished_blackstone_brick_slab[type=top]");
        for (int y = 2; y <= 8; y++) b.set(9, y, 2, "bricks");
        b.set(9, 9, 2, "campfire[lit=true]");
        b.set(9, 1, 6, "anvil[facing=west]");
        b.set(11, 1, 6, "smithing_table");
        b.set(12, 1, 5, "grindstone[face=floor,facing=west]");
        b.set(12, 1, 7, "water_cauldron[level=3]");
        b.store(12, 1, 2, "chest", Kit.S, "shop_smith");
        b.store(12, 1, 3, "barrel", Kit.W, "shop_smith");
        b.lamp(10, 4, 7, h.s.lamp, 0);
        b.set(10, 5, 7, h.s.dark + "_planks");
        this.site.post(b.pos(10, 1, 6), Job.SMITH, 1, lot.house());
        this.site.post(b.pos(9, 1, 4), Job.SMITH, 4, lot.house());
        h.wing(1, 1, 7, d - 2, 2, false).shell().stairs();
        h.rooms[0].living(true);
        h.rooms[0].chest("shop_smith");
        if (h.reached > 1) h.rooms[1].bedroom(3);
        this.sign(h, "smith");
        this.site.building(lot).is("smithy");
        h.light();
        return true;
    }

    /** a shop with a counter; the family sleeps over it */
    boolean shop(String kind, Job job, Taste taste) {
        int w = 11, d = 11, door = 5;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        House h = this.start(lot, door);
        h.jetty = 1;
        h.wing(1, 1, w - 2, d - 3, 2, this.dice.nextBoolean()).shell().stairs();
        Room r = h.rooms[0];
        Room.Slot bar = null;
        int length = 5;
        while (bar == null && --length > 1) bar = r.wall(length, 1, true, true);
        if (bar != null) for (int i = 0; i < length; i++) {
            r.b.store(bar.x(i, 0), 1, bar.z(i, 0), "barrel", bar.front(), kind);
            r.b.set(bar.x(i, 0), 2, bar.z(i, 0), kind.equals("shop_food") ? "hay_block" : "bookshelf");
        }
        r.work(job, 2, bar);
        switch (kind) {
            case "shop_food" -> {
                r.kitchen();
                r.thing("smoker[lit=true]", false);
                r.thing("composter[level=5]", false);
                r.work(Job.COOK, 5, w / 2, d / 2);
            }
            case "shop_mage" -> {
                r.thing("brewing_stand", false);
                r.thing("enchanting_table", false);
                r.shelves(2);
                r.thing("water_cauldron[level=2]", false);
            }
            case "shop_cloth" -> {
                r.thing("loom", false);
                r.thing("loom", false);
                for (int i = 0; i < 2; i++) {
                    Room.Slot at = r.wall(1, 1, true, true);
                    if (at != null) for (int y = 1; y <= 2; y++) r.b.set(at.x(), y, at.z(), this.site.any(h.s.rugs) + "_wool");
                }
                r.work(Job.MERCHANT, 12, w / 2, d / 2);
            }
            default -> {
                r.thing("fletching_table", false);
                r.thing("cartography_table", false);
                r.thing("target", false);
                r.barrels(kind);
            }
        }
        r.chest(kind);
        r.table(false);
        if (h.reached > 1) h.rooms[1].bedroom(3);
        this.sign(h, kind.substring(5));
        this.site.building(lot).is(kind.substring(5) + "_shop");
        h.light();
        return true;
    }

    /** round and high, with books up to its pointed roof */
    boolean mageTower(Taste taste) {
        int w = 13, d = 13, door = 6;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        Style style = this.site.style;
        House h = new House(this.site, style, lot, door);
        h.shutters = false;
        h.pitch = 2;
        h.upper = style.wall;
        h.roof = this.site.race == dragonheroes.Race.HUMAN ? "warped_planks" : style.roof;
        h.round(6, 6, House.Cover.CONE, 4.6, 4.6, 4.6, 5).shell().stairs();
        Room a = h.rooms[0];
        a.shelves(2);
        a.thing("lectern", false);
        a.table(false);
        a.chest("house");
        a.work(Job.MAGE, 1, 6, 6);
        if (h.reached > 1) {
            Room r = h.rooms[1];
            r.thing("brewing_stand", false);
            r.thing("water_cauldron[level=3]", false);
            r.shelves(2);
            r.barrels("shop_mage");
        }
        if (h.reached > 2) {
            h.rooms[2].bedroom(2);
            h.rooms[2].shelves(1);
        }
        if (h.reached > 3) {
            Room r = h.rooms[3];
            if (r.free(6, 6)) {
                r.b.set(6, r.y, 6, "enchanting_table");
                r.take(6, 6);
            }
            r.shelves(2);
            r.shelves(2);
            r.chest("shop_mage");
            r.work(Job.MAGE, 6, 5, 4);
        }
        this.sign(h, "mage");
        this.site.building(lot).is("mage_tower");
        h.light();
        return true;
    }

    /** a long roof on posts with stalls for the horses */
    boolean stables(Taste taste) {
        int w = 19, d = 10, door = 11;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        Style s = this.site.style.vary(this.dice);
        Brush b = lot.brush();
        String post = s.frame == null ? s.trim : s.frame;
        b.box(1, 0, 1, w - 2, 0, d - 1, this.site.mix("coarse_dirt*2,dirt_path*2,hay_block[axis=x]"));
        b.clear(0, 1, 0, w - 1, 7, d - 1);
        b.box(1, 1, 1, w - 2, 3, 1, this.site.mix(s.dark + "_planks"));
        b.box(1, 1, 1, w - 2, 1, 1, this.site.foot());
        for (int x = 1; x <= w - 2; x++) for (int z : new int[]{1, d - 3}) {
            if (x % 4 == 1) for (int y = 1; y <= 3; y++) b.set(x, y, z, post);
            b.set(x, 4, z, Kit.with(Kit.of(post), "axis", "x"));
        }
        for (int x = 0; x < w; x++) for (int z = 0; z < d - 1; z++) {
            int y = z <= 4 ? 4 + z : 4 + d - 2 - z;
            boolean rim = x == 0 || x == w - 1 || z == 0 || z == d - 2;
            b.stairs(x, y, z, rim ? s.rake : s.roof, z <= 4 ? Kit.S : Kit.N, false);
            if ((x == 1 || x == w - 2) && z > 0 && z < d - 2) for (int q = 5; q < y; q++) b.set(x, q, z, s.dark + "_planks");
        }
        for (int x = 1; x <= w - 2; x += 4) for (int z = 2; z <= d - 4; z++) for (int y = 1; y <= (x == 1 || x == w - 2 ? 4 : 1); y++) b.set(x, y, z, x == 1 || x == w - 2 ? s.dark + "_planks" : s.fence);
        for (int i = 0; i < 4; i++) {
            int x = 2 + i * 4;
            if (i == 2) {
                b.store(x, 1, 2, "chest", Kit.S, "house");
                b.set(x + 1, 1, 2, "hay_block");
                b.set(x + 1, 2, 2, "hay_block[axis=x]");
                b.set(x + 2, 1, 2, "hay_block[axis=z]");
                this.site.post(b.pos(x + 1, 1, 4), Job.TAMER, 2, lot.house());
            } else {
                for (int k = 0; k < 3; k++) b.set(x + k, 1, d - 3, k == 1 ? Kit.facing(Kit.of(s.gate), Kit.S) : Kit.of(s.fence));
                b.set(x, 1, 2, "water_cauldron[level=3]");
                b.set(x + 2, 1, 2, "hay_block");
                this.site.plan.beasts.add(new Plan.Beast(b.pos(x + 1, 1, 4), this.dice.nextInt(4) == 0 ? "donkey" : "horse"));
            }
            b.lamp(x + 1, 3, d - 3, s.lamp, 0);
        }
        this.site.building(lot).is("stables");
        return true;
    }

    /** a windmill whose sails look to the street */
    boolean mill(Taste taste) {
        int w = 17, d = 14, door = 8;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        House h = this.start(lot, door);
        h.shutters = false;
        h.pitch = 1;
        h.round(8, 7, House.Cover.CONE, 5, 4.6, 4.2, 3.6).shell().stairs();
        Room r = h.rooms[0];
        r.barrels("shop_food");
        r.barrels("shop_food");
        Room.Slot stone = r.thing("stonecutter", false);
        r.chest("shop_food");
        r.work(Job.COOK, 3, stone);
        if (h.reached > 1) h.rooms[1].bedroom(2);
        if (h.reached > 2) h.rooms[2].barrels("shop_food");
        // the shaft and four sails of cloth
        Brush b = h.b;
        int cx = 8, cy = 14, cz = 13;
        for (int z = 10; z <= cz; z++) b.set(cx, cy, z, "stripped_spruce_log[axis=z]");
        for (int arm = 0; arm < 4; arm++) for (int i = 1; i <= 8; i++) {
            int dx = arm == 0 ? 1 : arm == 1 ? -1 : 0, dy = arm == 2 ? 1 : arm == 3 ? -1 : 0;
            b.set(cx + dx * i, cy + dy * i, cz, h.s.fence);
            if (i > 1) for (int k = 1; k <= 2; k++) b.set(cx + dx * i - dy * k, cy + dy * i + dx * k, cz, "white_wool");
        }
        this.site.building(lot).is("mill");
        h.light();
        return true;
    }

    /** the house of the guards: beds one next to another, weapons */
    boolean guardhouse(int beds, Taste taste) {
        int w = 13, d = 13, door = 6;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        House h = this.start(lot, door);
        h.shutters = false;
        h.upper = h.wall;
        h.wing(1, 1, w - 2, d - 2, 2, false).shell().stairs();
        Room r = h.rooms[0];
        int n = 0;
        for (int k = h.reached - 1; k >= 0; k--) while (n < beds && h.rooms[k].bed(false, true)) n++;
        r.thing("anvil", false);
        r.thing("target", false);
        r.chest("barracks");
        r.barrels("barracks");
        r.table(false);
        if (h.reached > 1) h.rooms[1].chest("barracks");
        r.work(Job.GUARD, 3, 6, 6);
        this.sign(h, "guard");
        this.site.building(lot).is("guardhouse");
        h.light();
        return true;
    }

    /** where the one who rules receives, with a bell tower */
    boolean hall(Taste taste) {
        int w = 21, d = 18, door = 10;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep + 1, taste);
        if (lot == null) return false;
        House h = this.start(lot, door);
        h.high = 5;
        h.wing(1, 1, w - 2, 11, 2, true).wing(6, 4, 14, d - 2, 2, false).shell().stairs();
        Room r = h.rooms[0];
        // the seat of the lord at the back, with a carpet up to it
        for (int x = 8; x <= 12; x++) if (r.free(x, 2)) {
            r.b.slab(x, 1, 2, h.s.dark + "_planks", false);
            r.take(x, 2);
        }
        if (this.dice != null && !r.free(10, 2)) r.b.stairs(10, 1, 2, h.s.dark + "_planks", Kit.N, false);
        for (int x = 7; x <= 13; x += 6) if (r.b.free(x, 3, 2) && r.b.solid(x, 3, 1)) r.b.set(x, 3, 2, Kit.facing(Kit.of(h.s.banner + "_wall_banner"), Kit.S));
        for (int z = 3; z <= d - 4; z++) if (r.free(10, z)) r.keep(10, z);
        r.work(Job.LORD, 0, 10, 3);
        r.work(Job.GUARD, 4, 8, 4);
        h.chimney(r.hearth(h.s.chimney));
        r.shelves(3);
        r.shelves(3);
        r.table(true);
        r.thing("cartography_table", false);
        r.chest("rich_house");
        r.fill("rich_house");
        for (int z = 4; z <= d - 4; z++) if (r.free(10, z) && r.b.free(10, 1, z)) r.b.set(10, 1, z, "red_carpet");
        r.lamps(5);
        if (h.reached > 1) {
            Room up = h.rooms[1];
            up.chest("rich_house");
            up.thing("lectern", false);
            h.bedrooms(1, 5, 7);
        }
        this.belfry(h, 10, 6);
        this.site.building(lot).is("town_hall");
        h.light();
        return true;
    }

    /** a small tower on the ridge, open under its roof, with a bell */
    private void belfry(House h, int cx, int cz) {
        Brush b = h.b;
        int top = 0;
        for (int y = 34; y > 5; y--) if (!b.free(cx, y, cz)) {
            top = y;
            break;
        }
        String post = h.s.frame == null ? h.s.trim : h.s.frame;
        Paint wall = this.site.mix(h.upper);
        for (int y = h.flat ? top : top - 3; y <= top + 5; y++) for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) {
            int m = Math.abs(x - cx), n = Math.abs(z - cz);
            if (m == 2 && n == 2) b.set(x, y, z, post);
            else if (m == 2 || n == 2) {
                if (y <= top + 1) b.set(x, y, z, wall.at(x, y, z));
                else if (y == top + 2) b.set(x, y, z, h.s.fence);
                else if (y == top + 5) b.set(x, y, z, Kit.with(Kit.of(post), "axis", m == 2 ? "z" : "x"));
            } else if (y == top + 1) b.set(x, y, z, h.s.floor);
            else if (y == top + 5) b.set(x, y, z, h.s.floor);
        }
        b.set(cx, top + 4, cz, "bell[attachment=ceiling]");
        this.spire(b, cx, top + 5, cz, 3, 2, h.roof, h.rake);
    }

    /** a square pointed roof. @param y of its eaves */
    void spire(Brush b, int cx, int y, int cz, int r, int pitch, String roof, String rake) {
        for (int ring = 0; ring <= r; ring++) for (int x = cx - r + ring; x <= cx + r - ring; x++) for (int z = cz - r + ring; z <= cz + r - ring; z++) {
            int dx = x - cx, dz = z - cz;
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r - ring) continue;
            int h = y + ring * pitch;
            Direction up = Math.abs(dx) > Math.abs(dz) ? dx < 0 ? Kit.E : Kit.W : dz < 0 ? Kit.S : Kit.N;
            for (int k = 1; k < pitch && ring > 0; k++) b.set(x, h - k, z, roof);
            if (ring == r) b.set(x, h, z, roof);
            else b.stairs(x, h, z, ring == 0 ? rake : roof, up, false);
        }
        b.set(cx, y + r * pitch + 1, cz, this.site.style.rail);
        b.set(cx, y + r * pitch + 2, cz, "lightning_rod");
    }

    /** a mine that goes down under a wooden frame */
    boolean mine(Taste taste) {
        int w = 9, d = 21, door = 4;
        Lot lot = this.site.lot(w, d, door, this.gap, 6, taste);
        if (lot == null) return false;
        Style s = this.site.style;
        Brush b = lot.brush().at(0, 0, 7);
        d -= 7;
        Paint foot = this.site.mix("stone*2,cobblestone,andesite,coal_ore"), floor = this.site.mix("gravel*2,cobblestone,stone");
        String post = s.frame == null ? s.dark + "_planks" : s.frame;
        b.box(0, 0, 5, w - 1, 0, d - 1, floor);
        // a mound of rock with the way down in it
        for (int x = 0; x < w; x++) for (int z = -7; z < d - 4; z++) {
            int tall = (int) (6 - Math.hypot((x - 4) * 0.9, (z - 4) * 0.5) + this.site.plan.noise(x * 0.4, 0, z * 0.4) * 2);
            for (int y = 1; y <= tall; y++) b.set(x, y, z, foot.at(x, y, z));
        }
        for (int i = 0; i < 9; i++) {
            int z = d - 5 - i, y = -i;
            for (int x = 2; x <= 6; x++) for (int q = y - 1; q <= y + 4; q++) {
                boolean in = x > 2 && x < 6 && q > y && q < y + 4;
                if (in) b.air(x, q, z);
                else if (q < 0 || q == y + 4 && z > 0) b.set(x, q, z, foot.at(x, q, z));
            }
            for (int x = 3; x <= 5; x++) b.stairs(x, y, z, "cobblestone", Kit.S, false);
            if (i > 0 && i % 3 == 0) for (int x = 3; x <= 5; x++) {
                if (x != 4) for (int q = y + 1; q <= y + 3; q++) b.set(x, q, z, s.fence);
                b.set(x, y + 4, z, s.dark + "_planks");
            }
        }
        // a gallery at the end: z from 0 to -6, its floor at -9
        Paint rock = this.site.mix("stone*3,coal_ore,iron_ore,cobblestone");
        for (int x = 0; x <= 8; x++) for (int z = -7; z <= 0; z++) for (int y = -9; y <= -4; y++) {
            boolean in = x > 0 && x < 8 && z > -7 && z <= -1 && y > -9 && y < -4 || z == 0 && x > 2 && x < 6 && y > -9 && y < -4;
            if (in) b.air(x, y, z);
            else b.set(x, y, z, y == -9 ? floor.at(x, y, z) : rock.at(x, y, z));
        }
        b.set(1, -6, -4, "wall_torch[facing=east]");
        b.set(7, -6, -4, "wall_torch[facing=west]");
        b.store(7, -8, -6, "chest", Kit.W, "house");
        b.set(1, -8, -6, "raw_iron_block");
        this.site.post(b.pos(4, -8, -4), Job.MINER, 9, -1);
        this.site.post(b.pos(4, 1, d - 3), Job.MINER, 2, -1);
        this.site.post(b.pos(2, 1, d - 2), Job.MINER, 6, -1);
        for (int y = 1; y <= 4; y++) for (int x = 2; x <= 6; x += 4) b.set(x, y, d - 4, post);
        for (int x = 1; x <= 7; x++) b.set(x, 5, d - 4, Kit.with(Kit.of(post), "axis", "x"));
        b.lamp(4, 4, d - 4, s.lamp, 0);
        b.set(7, 1, d - 2, "barrel[facing=up]");
        b.set(7, 1, d - 3, "raw_iron_block");
        b.set(1, 1, d - 2, "raw_copper_block");
        this.site.building(lot).is("mine").whole();
        return true;
    }

    /** logs, a saw and a shed */
    boolean lumber(Taste taste) {
        int w = 13, d = 10, door = 6;
        Lot lot = this.site.lot(w, d, door, this.gap, this.steep, taste);
        if (lot == null) return false;
        Style s = this.site.style.vary(this.dice);
        Brush b = lot.brush();
        b.box(0, 0, 0, w - 1, 0, d - 1, this.site.mix("coarse_dirt*2,podzol,dirt_path"));
        b.clear(0, 1, 0, w - 1, 5, d - 1);
        String log = s.trunk.endsWith("_log") ? s.trunk : "oak_log";
        for (int y = 1; y <= 3; y++) for (int z = y; z <= 6 - y; z++) for (int x = 1; x <= 4; x++) b.set(x, y, z, log + "[axis=x]");
        for (int x = 7; x <= 11; x += 4) for (int z = 1; z <= 5; z += 4) for (int y = 1; y <= 3; y++) b.set(x, y, z, s.fence);
        for (int x = 6; x <= 12; x++) for (int z = 0; z <= 6; z++) b.slab(x, z > 1 && z < 5 ? 5 : 4, z, x == 6 || x == 12 || z == 0 || z == 6 ? s.rake : s.roof, z == 1 || z == 5);
        b.set(9, 1, 2, "stonecutter");
        b.set(8, 1, 2, "crafting_table");
        b.store(10, 1, 2, "barrel", Kit.S, "house");
        b.set(2, 1, 8, log);
        b.set(10, 1, 8, log + "[axis=x]");
        this.site.post(b.pos(9, 1, 3), Job.MINER, 4, -1);
        this.site.post(b.pos(3, 1, 8), Job.HUNTER, 7, -1);
        this.site.building(lot).is("lumber").whole();
        return true;
    }

    // ---- the square

    /** a stall with a roof of cloth, four blocks broad; its front looks to the south */
    void stall(Brush b, String color, String loot, Job job) {
        String fence = this.site.style.fence;
        for (int x = 0; x <= 3; x += 3) for (int z = 0; z <= 2; z += 2) for (int y = 1; y <= 3; y++) b.set(x, y, z, fence);
        for (int x = 0; x <= 3; x++) {
            b.set(x, 1, 2, x == 1 || x == 2 ? this.site.style.dark + "_slab[type=top]" : fence);
            String wool = (x & 1) == 0 ? color : "white";
            b.stairs(x, 4, 0, wool + "_wool", Kit.S, false);
            b.set(x, 4, 1, wool + "_wool");
            b.stairs(x, 4, 2, wool + "_wool", Kit.N, false);
            b.slab(x, 3, 3, wool + "_wool", true);
        }
        b.store(1, 1, 0, "barrel", Kit.S, loot);
        b.set(2, 1, 0, this.dice.nextBoolean() ? "barrel[facing=up]" : "hay_block");
        b.set(1, 2, 2, switch (this.dice.nextInt(4)) {
            case 0 -> "potted_poppy";
            case 1 -> "cake";
            case 2 -> "decorated_pot";
            default -> "candle[candles=3]";
        });
        b.lamp(2, 3, 1, this.site.style.lamp, 0);
        this.site.post(b.pos(1, 1, 1), job, 5, -1);
    }

    /** water in the middle of the square */
    void fountain(int r) {
        Brush b = new Brush(this.site.plan, 0, 0, 0, Rotation.NONE);
        Style s = this.site.style;
        String rim = s.trim;
        b.drum(0, 0, -1, r, 0, 0, rim);
        b.drum(0, 0, r - 1, r, 1, 1, rim);
        b.drum(0, 0, -1, r - 1, 1, 1, "water");
        for (int y = 1; y <= 3; y++) b.set(0, y, 0, s.rail);
        b.set(0, 4, 0, rim);
        for (Direction f : Kit.SIDES) b.set(f.getStepX(), 4, f.getStepZ(), Kit.with(Kit.facing(Kit.of(s.step + "_stairs"), f.getOpposite()), "half", "top"));
        b.set(0, 5, 0, s.lamp);
    }
}
