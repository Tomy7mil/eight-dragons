package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;

import java.util.ArrayList;
import java.util.List;

/** The palace of the lord of a city: a court behind a low wall, a hall with towers in its corners, and the vault under it. */
final class Palace {
    static final int WIDE = 41, DEEP = 43;

    private Palace() {
    }

    static void draw(Site site, Lot lot) {
        Style s = site.style;
        boolean dark = s.grim;
        Brush b = lot.brush();
        Paint wall = site.mix(s.wall), foot = site.foot(), court = site.mix(s.square);
        int c = WIDE / 2;
        String roof = dark ? "deepslate_tiles" : "waxed_oxidized_cut_copper", rake = dark ? "red_nether_bricks" : "smooth_sandstone";
        // the court
        for (int x = 0; x < WIDE; x++) for (int z = 0; z < DEEP; z++) {
            b.set(x, 0, z, court.at(x, 0, z));
            for (int y = 1; y <= 6; y++) b.air(x, y, z);
            boolean rim = x == 0 || x == WIDE - 1 || z == DEEP - 1 || z == 0;
            if (!rim) continue;
            boolean gate = z == DEEP - 1 && Math.abs(x - c) <= 2;
            for (int y = 1; y <= 5; y++) if (!gate || y == 5) b.set(x, y, z, y == 1 ? foot.at(x, y, z) : y == 5 ? Kit.of(s.trim) : wall.at(x, y, z));
            if ((x + z) % 3 == 0) b.set(x, 6, z, s.rail);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 1; y <= 8; y++) for (int k = 0; k <= 1; k++) b.set(c + side * 3, y, DEEP - 1 - k, y == 8 ? s.trim.equals("polished_blackstone") ? "chiseled_polished_blackstone" : "chiseled_quartz_block" : s.trim);
            b.set(c + side * 3, 9, DEEP - 1, s.lamp);
            b.set(c + side * 3, 4, DEEP - 3, Kit.facing(Kit.of(s.banner + "_wall_banner"), Kit.N));
        }
        // the building: a long back with two wings that come forward
        House h = new House(site, s, lot, c);
        h.high = 5;
        h.shutters = false;
        h.path = false;
        h.pitch = 1;
        h.roof = roof;
        h.rake = rake;
        h.upper = dark ? s.wall : "calcite*3,polished_calcite";
        h.wing(5, 5, WIDE - 6, 16, 2, true).wing(5, 5, 14, 24, 2, false).wing(WIDE - 15, 5, WIDE - 6, 24, 2, false).wing(c - 4, 5, c + 4, 19, 3, false).shell();
        int[][] corners = {{5, 5}, {WIDE - 6, 5}, {5, 24}, {WIDE - 6, 24}};
        for (int[] t : corners) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (Math.hypot(x, z) <= 3.2) for (Room r : h.rooms) r.take(t[0] + x, t[1] + z);
        Room hall = h.rooms[0];
        // the throne at the end of the middle axis
        for (int x = c - 3; x <= c + 3; x++) for (int z = 6; z <= 8; z++) if (hall.free(x, z)) {
            hall.take(x, z);
            if (z == 8) b.stairs(x, 1, z, dark ? "polished_blackstone_bricks" : "smooth_quartz", Kit.N, false);
            else b.set(x, 1, z, x == c ? "red_wool" : dark ? "polished_blackstone" : "smooth_quartz");
        }
        b.set(c, 2, 6, dark ? "crimson_stairs[facing=north]" : "dark_oak_stairs[facing=north]");
        b.set(c - 1, 2, 6, "gold_block");
        b.set(c + 1, 2, 6, "gold_block");
        for (int side = -1; side <= 1; side += 2) {
            b.set(c + side * 3, 2, 6, "candle[lit=true,candles=4]");
            if (b.solid(c + side * 2, 4, 5)) b.set(c + side * 2, 4, 6, Kit.facing(Kit.of(s.banner + "_wall_banner"), Kit.S));
        }
        for (int z = 9; z <= 18; z++) for (int x = c - 1; x <= c + 1; x++) if (hall.free(x, z)) hall.keep(x, z);
        // the hall of the throne is two floors high, with a gallery around it
        Room over = h.rooms[1];
        for (int x = c - 4; x <= c + 4; x++) for (int z = 8; z <= 14; z++) over.take(x, z);
        List<int[]> held = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) for (int x = 2; x <= 7; x++) for (int z = 6; z <= 15; z++) if ((z < 10 || z > 12) && hall.free(c + side * x, z)) {
            hall.take(c + side * x, z);
            held.add(new int[]{c + side * x, z});
        }
        for (int side = -1; side <= 1; side += 2) for (int x = 2; x <= 7; x++) hall.keep(c + side * x, 11);
        h.stairs();
        for (int[] at : held) hall.release(at[0], at[1]);
        for (int x = c - 4; x <= c + 4; x++) for (int z = 8; z <= 14; z++) {
            boolean rim = Math.abs(x - c) == 4 || z == 8 || z == 14;
            if (rim) b.set(x, h.high + 1, z, Math.abs(x - c) == 4 && (z == 8 || z == 14) ? s.rail : s.fence);
            else b.air(x, h.high, z);
        }
        site.post(b.pos(c, 2, 7), Job.LORD, 0, lot.house());
        Room west = null, east = null;
        String door = s.door;
        List<Room> parts = hall.split(true, c - 6, s.wall, door);
        if (parts.size() > 1) {
            west = parts.get(0);
            hall = parts.get(1);
        }
        parts = hall.split(true, c + 6, s.wall, door);
        if (parts.size() > 1) {
            hall = parts.get(0);
            east = parts.get(1);
        }
        // pillars that carry the gallery
        String pillar = dark ? "polished_blackstone" : "quartz_pillar", capital = dark ? "chiseled_polished_blackstone" : "chiseled_quartz_block", marble = dark ? "polished_blackstone_bricks" : "smooth_quartz";
        Paint stone = site.mix(dark ? "polished_blackstone*2,red_nether_bricks" : "polished_diorite*2,smooth_quartz");
        for (int x = c - 5; x <= c + 5; x++) for (int z = 6; z <= 18; z++) if (hall.has(x, z)) b.set(x, 0, z, (x + z & 1) == 0 ? Kit.of(dark ? "polished_blackstone" : "smooth_quartz") : stone.at(x, 0, z));
        for (int side = -1; side <= 1; side += 2) for (int z : new int[]{8, 14}) if (hall.free(c + side * 4, z)) {
            int x = c + side * 4;
            hall.take(x, z);
            for (int y = 1; y < h.high; y++) b.set(x, y, z, y == 1 || y == h.high - 1 ? capital : pillar);
            b.set(x, h.high, z, capital);
            if (b.free(x - side, 3, z)) b.set(x - side, 3, z, Kit.facing(Kit.of(s.banner + "_wall_banner"), side > 0 ? Kit.W : Kit.E));
            if (z == 8) {
                for (int y = h.high + 1; y < h.high * 2; y++) b.set(x, y, z, y == h.high * 2 - 1 ? capital : pillar);
                continue;
            }
        }
        // fire at both sides of the throne, and a wheel of candles over the hall
        for (int side = -1; side <= 1; side += 2) if (hall.free(c + side * 3, 9)) {
            hall.take(c + side * 3, 9);
            b.set(c + side * 3, 1, 9, capital);
            b.set(c + side * 3, 2, 9, dark ? "soul_campfire[lit=true]" : "campfire[lit=true]");
        }
        for (int y = 7; y < h.high * 2; y++) b.set(c, y, 11, "iron_chain");
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            int far = Math.max(Math.abs(x), Math.abs(z));
            if (far == 2 && Math.abs(x) == Math.abs(z)) continue;
            if (far == 0) b.set(c, 6, 11, dark ? "shroomlight" : "ochre_froglight[axis=y]");
            else if (far == 2) {
                b.set(c + x, 6, 11 + z, s.dark + "_slab[type=top]");
                b.set(c + x, 7, 11 + z, "candle[lit=true,candles=" + (2 + (x + z & 1)) + "]");
            } else if (x == 0 || z == 0) b.set(c + x, 6, 11 + z, s.dark + "_slab[type=top]");
        }
        for (int side = -1; side <= 1; side += 2) for (int y = 9; y >= 7; y -= 2) if (b.solid(c + side, y, 5) && b.free(c + side, y, 6)) b.set(c + side, y, 6, Kit.facing(Kit.of(s.banner + "_wall_banner"), Kit.S));
        hall.work(Job.KNIGHT, 1, c - 2, 10);
        hall.work(Job.KNIGHT, 1, c + 2, 10);
        for (int z = 9; z <= 18; z++) for (int x = c - 1; x <= c + 1; x++) if (hall.has(x, z) && b.free(x, 1, z)) b.set(x, 1, z, x == c ? "red_carpet" : dark ? "black_carpet" : "yellow_carpet");
        hall.lamps(5);
        // one side for the table of the lord, the other for books and maps
        Room dine = west != null ? west : hall, study = east != null ? east : hall;
        h.chimney(dine.hearth(s.chimney));
        dine.work(Job.COOK, 2, dine.kitchen());
        dine.rug(3, 2);
        dine.table(true);
        dine.table(true);
        dine.chest("rich_house");
        dine.fill("rich_house");
        dine.lamps(5);
        h.chimney(study.hearth(s.chimney));
        for (int k = 0; k < 5; k++) study.shelves(3);
        study.rug(3, 3);
        study.table(true);
        study.thing("cartography_table", false);
        study.thing("lectern", false);
        study.chest("rich_house");
        study.fill("rich_house");
        study.lamps(5);
        if (h.reached > 1) {
            h.rooms[1].chest("rich_house");
            h.rooms[1].thing("lectern", false);
            h.rooms[1].bed(false, true);
            h.rooms[1].bed(false, true);
            h.bedrooms(1, 7, 9);
        }
        if (h.reached > 2) {
            h.rooms[2].fill("rich_house");
            h.rooms[2].chest("vault");
        }
        // towers in the four corners of the building
        for (int[] t : corners) {
            for (int y = 0; y <= 17; y++) b.drum(t[0], t[1], 1.7, 2.7, y, y, y % 6 == 5 ? site.mix(s.trim) : y < 3 ? foot : wall);
            for (int y = 1; y <= 17; y++) b.drum(t[0], t[1], -1, 1.7, y, y, y == 12 ? site.mix(s.dark + "_planks") : wall);
            for (int y = 13; y <= 16; y++) b.drum(t[0], t[1], -1, 1.7, y, y, (_, _, _) -> Kit.AIR);
            for (int y = 13; y <= 15; y++) for (int k = -3; k <= 3; k += 6) {
                b.set(t[0] + k, y, t[1], s.glass);
                b.set(t[0], y, t[1] + k, s.glass);
            }
            b.set(t[0], 13, t[1], s.lamp);
            for (int k = 0; k <= 9; k++) b.drum(t[0], t[1], -1, Math.max(0, 3.7 - k * 0.42), 18 + k, 18 + k, k == 0 ? rake : roof);
            b.set(t[0], 28, t[1], dark ? "polished_blackstone_brick_wall" : "gold_block");
            b.set(t[0], 29, t[1], "lightning_rod");
        }
        // a porch on pillars with a balcony on it
        for (int x = c - 5; x <= c + 5; x++) for (int z = 20; z <= 22; z++) {
            b.set(x, 0, z, marble);
            for (int y = 1; y <= 4; y++) if (z > 20 || Math.abs(x - c) > 4) b.air(x, y, z);
            b.set(x, h.high, z, marble);
            boolean rim = z == 22 || Math.abs(x - c) == 5;
            for (int y = h.high + 1; y <= h.high + 3; y++) b.air(x, y, z);
            if (rim) b.set(x, h.high + 1, z, s.rail);
        }
        for (int x : new int[]{c - 5, c - 2, c + 2, c + 5}) {
            for (int y = 1; y < h.high; y++) b.set(x, y, 22, y == 1 || y == h.high - 1 ? capital : pillar);
            b.set(x, h.high + 2, 22, s.lamp);
        }
        for (int side = -1; side <= 1; side += 2) b.set(c + side * 5, 3, 23, Kit.facing(Kit.of(s.banner + "_wall_banner"), Kit.S));
        for (int side = -1; side <= 1; side += 2) b.set(c + side * 2, 3, 23, Kit.facing(Kit.of(s.banner + "_wall_banner"), Kit.S));
        b.lamp(c, h.high - 1, 21, s.lamp, 0);
        // a garden before the door
        for (int side = -1; side <= 1; side += 2) for (int x = 0; x < 9; x++) for (int z = 28; z <= 38; z++) {
            int px = c + side * (6 + x);
            boolean rim = x == 0 || x == 8 || z == 28 || z == 38, path = x == 4 || z == 33;
            if (path) continue;
            b.set(px, 0, z, "grass_block");
            boolean hedge = rim || x == 3 || x == 5 || z == 32 || z == 34;
            b.set(px, 1, z, hedge ? Kit.with(site.mix(dark ? "red_poplar_leaves" : "oak_leaves*2,flowering_azalea_leaves").at(px, 1, z), "persistent", "true") : Kit.of(site.any(s.flowers)));
        }
        Brush f = b.at(c, 0, 33);
        f.drum(0, 0, -1, 3, 0, 0, s.trim);
        f.drum(0, 0, 2, 3, 1, 1, s.trim);
        f.drum(0, 0, -1, 2, 1, 1, "water");
        for (int y = 1; y <= 3; y++) f.set(0, y, 0, s.rail);
        f.set(0, 4, 0, s.lamp);
        site.post(b.pos(c - 4, 1, DEEP - 3), Job.GUARD, 2, lot.house());
        site.post(b.pos(c + 4, 1, DEEP - 3), Job.GUARD, 2, lot.house());
        site.post(b.pos(c - 3, 1, 24), Job.GUARD, 7, lot.house());
        vault(site, lot, h, study, c);
        site.building(lot).is("palace").part(Access.PUBLIC, "palace", c - 5, 0, 5, c + 5, h.high, 20).part(Access.FORBIDDEN, "vault", 0, -10, 0, WIDE - 1, -1, DEEP - 1);
        h.light();
    }

    /** gold behind bars, down a ladder in one of the wings */
    static void vault(Site site, Lot lot, House h, Room study, int c) {
        Brush b = h.b;
        Room.Slot at = study.wall(1, 1, false, true);
        if (at == null) return;
        Paint wall = site.mix("polished_deepslate*2,deepslate_bricks*3"), floor = site.mix("polished_andesite,deepslate_tiles");
        int lx = at.x(), lz = at.z(), y = -8, x0 = c - 6, x1 = c + 6, z0 = 7, z1 = 17;
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) for (int q = y - 1; q <= y + 5; q++) {
            boolean in = x >= x0 && x <= x1 && z >= z0 && z <= z1 && q >= y && q < y + 4;
            b.set(x, q, z, in ? Kit.AIR : q == y - 1 ? floor.at(x, q, z) : wall.at(x, q, z));
        }
        // the ladder, and a passage from its foot to the vault
        for (int q = y; q < 0; q++) {
            for (int a = -1; a <= 1; a++) for (int d = -1; d <= 1; d++) if (Math.abs(a) + Math.abs(d) > 0 && b.get(lx + a, q, lz + d) == null) b.set(lx + a, q, lz + d, wall.at(a, q, d));
            b.set(lx, q, lz, Kit.facing(Kit.of("ladder"), at.front()));
        }
        b.shutter(lx, 0, lz, h.s.shutter, at.front(), false, true);
        int px = lx + at.front().getStepX(), pz = lz + at.front().getStepZ(), tx = Math.clamp(px, x0, x1), tz = Math.clamp(pz, z0 + 5, z1);
        for (int leg = 0; leg < 2; leg++) while (leg == 1 ? px != tx : pz != tz) {
            tunnel(b, px, y, pz, wall, floor);
            if (leg == 1) px += Integer.signum(tx - px);
            else pz += Integer.signum(tz - pz);
        }
        tunnel(b, px, y, pz, wall, floor);
        tunnel(b, lx + at.front().getStepX(), y, lz + at.front().getStepZ(), wall, floor);
        for (int q = y; q < y + 3; q++) b.set(lx, q, lz, Kit.facing(Kit.of("ladder"), at.front()));
        // the treasure, behind bars with a gate
        for (int x = x0; x <= x1; x++) for (int q = y; q < y + 4; q++) if (x != c) b.set(x, q, 10, "iron_bars");
        b.set(c, y + 2, 10, "iron_bars");
        b.set(c, y + 3, 10, "iron_bars");
        for (int x = c - 5; x <= c + 5; x += 5) b.store(x, y, z0, "chest", Kit.S, "vault");
        String[] piles = {"gold_block", "raw_gold_block", "emerald_block", "gold_block", "iceandfire:silver_block"};
        for (int i = 0; i < 9; i++) {
            int x = x0 + site.dice.nextInt(x1 - x0 + 1), z = z0 + site.dice.nextInt(2);
            if (x == c || !b.free(x, y, z)) continue;
            b.set(x, y, z, piles[site.dice.nextInt(4)]);
        }
        b.set(c - 2, y, z0, "gold_block");
        b.set(c - 2, y + 1, z0, "decorated_pot");
        b.lamp(c - 3, y + 3, 14, "lantern", 0);
        b.lamp(c + 3, y + 3, 14, "lantern", 0);
        b.set(c, y + 3, 8, "lantern[hanging=true]");
        site.post(b.pos(c, y, 13), Job.GUARD, 3, lot.house());
        site.vault = b.pos(c, y, 12);
    }

    private static void tunnel(Brush b, int x, int y, int z, Paint wall, Paint floor) {
        for (int a = -1; a <= 1; a++) for (int d = -1; d <= 1; d++) for (int q = y - 1; q <= y + 3; q++) {
            var old = b.get(x + a, q, z + d);
            if (a == 0 && d == 0 && q >= y && q < y + 3) b.air(x, q, z);
            else if (old == null) b.set(x + a, q, z + d, q == y - 1 ? floor.at(x + a, q, z + d) : wall.at(x + a, q, z + d));
        }
    }

    // ---- where the guards live

    /** Two floors with beds, weapons and a yard, and the prison under it. Its front looks along the great street. */
    static void barracks(Site site, Lot lot, Brush g) {
        Style s = site.style;
        Brush b = lot.brush();
        int w = lot.w(), d = lot.d(), door = w / 2;
        House h = new House(site, s, lot, door);
        h.shutters = false;
        h.upper = s.wall;
        h.wing(1, 1, w - 2, 11, 2, true).shell().stairs();
        Room r = h.rooms[0];
        r.table(true);
        r.table(true);
        r.barrels("barracks");
        r.barrels("barracks");
        r.chest("barracks");
        r.thing("anvil", false);
        r.kitchen();
        r.work(Job.GUARD, 3, door, 6);
        int n = 0;
        for (int k = h.reached - 1; k >= 0; k--) while (n < 12 && h.rooms[k].bed(false, true)) n++;
        if (h.reached > 1) h.rooms[1].chest("barracks");
        // the yard
        for (int x = 0; x < w; x++) for (int z = 13; z < d; z++) {
            b.set(x, 0, z, site.mix("coarse_dirt*2,gravel,packed_mud").at(x, 0, z));
            for (int y = 1; y <= 4; y++) b.air(x, y, z);
            if ((x == 0 || x == w - 1) && z > 13 || z == d - 1 && Math.abs(x - door) > 1) b.set(x, 1, z, s.rail);
        }
        for (int x = 3; x < w - 2; x += 4) if (Math.abs(x - door) > 1) {
            b.set(x, 1, 15, s.fence);
            b.set(x, 2, 15, "target");
            if (x % 8 == 3) b.set(x, 3, 15, "carved_pumpkin[facing=south]");
        }
        site.post(b.pos(door + 3, 1, 17), Job.GUARD, 8, lot.house());
        site.post(b.pos(door - 3, 1, 17), Job.GUARD, 9, lot.house());
        h.light();
        prison(site, g);
        site.building(lot).is("barracks");
        // the way down
        Room.Slot at = r.wall(1, 1, false, true);
        if (at == null) return;
        int lx = at.x(), lz = at.z();
        // from the ladder to the corridor of the cells, whatever way that is
        BlockAt foot = to(g, b, lx + at.front().getStepX(), lz + at.front().getStepZ()), end = new BlockAt(-22, 68);
        Paint wall = site.mix("stone_bricks*2,cracked_stone_bricks,mossy_stone_bricks,cobblestone"), floor = site.mix("cobblestone,stone_bricks");
        int x = foot.x, z = foot.z;
        for (int leg = 0; leg < 2; leg++) while (leg == 0 ? z != end.z : x != Math.clamp(x, -30, -16)) {
            tunnel(g, x, -5, z, wall, floor);
            if (leg == 0) z += Integer.signum(end.z - z);
            else x += Integer.signum(Math.clamp(x, -30, -16) - x);
        }
        tunnel(g, x, -5, z, wall, floor);
        for (int q = -5; q < 0; q++) {
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if (Math.abs(a) + Math.abs(c) > 0 && b.get(lx + a, q, lz + c) == null) b.set(lx + a, q, lz + c, wall.at(a, q, c));
            b.set(lx, q, lz, Kit.facing(Kit.of("ladder"), at.front()));
        }
        b.shutter(lx, 0, lz, s.shutter, at.front(), false, true);
    }

    record BlockAt(int x, int z) {
    }

    /** a block of one brush in the coordinates of another with the same height */
    static BlockAt to(Brush g, Brush b, int x, int z) {
        int px = b.px(x, z) - g.ox, pz = b.pz(x, z) - g.oz;
        return switch (g.turn) {
            case NONE -> new BlockAt(px, pz);
            case CLOCKWISE_90 -> new BlockAt(pz, -px);
            case CLOCKWISE_180 -> new BlockAt(-px, -pz);
            case COUNTERCLOCKWISE_90 -> new BlockAt(-pz, px);
        };
    }

    /** four cells and a corridor, at the place that {@link CityShape} says */
    private static void prison(Site site, Brush g) {
        Paint wall = site.mix("stone_bricks*2,cracked_stone_bricks*2,mossy_stone_bricks,cobblestone"), floor = site.mix("cobblestone,mossy_cobblestone,stone_bricks");
        int y = CityShape.CELL_DOWN;
        for (int x = -32; x <= -15; x++) for (int z = 65; z <= 75; z++) for (int q = y - 1; q <= y + 4; q++) {
            boolean in = x > -32 && x < -15 && z > 65 && z < 75 && q >= y && q < y + 4;
            g.set(x, q, z, !in ? q == y - 1 ? floor.at(x, q, z) : wall.at(x, q, z) : z == 70 ? Math.floorMod(x + 32, 4) == 0 ? wall.at(x, q, z) : Kit.of("iron_bars") : z > 70 && Math.floorMod(x + 32, 4) == 0 ? wall.at(x, q, z) : Kit.AIR);
        }
        for (int x = -30; x < -15; x += 4) {
            g.door(x, y, 70, "iron_door", Kit.N, false);
            g.set(x + 1, y + 1, 69, "air");
            g.set(x + 2, y + 1, 69, "stone_button[face=wall,facing=north]");
            g.set(x + 2, y + 1, 70, wall.at(x, y, 70));
            g.bed(x + 1, y, 73, "straw", Kit.S);
            g.set(x - 1, y, 74, x == -30 ? "skeleton_skull" : "cauldron");
        }
        for (int x = -28; x < -16; x += 6) g.set(x, y + 2, 66, "wall_torch[facing=south]");
        // a loose slab in the first cell: under it one hears water
        int hx = -24, hz = 74;
        g.set(-23, y, 74, "air");
        for (int q = Ramparts.SEWER_FLOOR + 1; q < y; q++) {
            boolean over = q > Ramparts.SEWER_FLOOR + 4;
            if (over) for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if (a != 0 || c != 0) if (g.get(hx + a, q, hz + c) == null) g.set(hx + a, q, hz + c, wall.at(a, q, c));
            if (g.get(hx, q, hz + 1) == null || g.free(hx, q, hz + 1)) g.set(hx, q, hz + 1, wall.at(hx, q, hz));
            g.set(hx, q, hz, "ladder[facing=north]");
        }
        // the ladder stands in the wall between two cells; both have a way to it
        g.set(hx, y - 1, hz, "ladder[facing=north]");
        g.set(hx, y, hz, "ladder[facing=north]");
        g.set(hx, y + 1, hz, "air");
        g.set(hx, y + 2, hz, wall.at(hx, y, hz));
        g.set(hx, y, hz + 1, wall.at(hx, y, hz + 1));
        g.set(hx, y + 1, hz + 1, wall.at(hx, y, hz + 1));
        g.set(hx, y - 1, hz + 1, wall.at(hx, y, hz + 1));
    }

    // ---- where priests and knights live

    /** four wings around a garden with arches */
    static void cloister(Site site, Lot lot) {
        Style s = site.style;
        boolean dark = site.faith == Faith.SATANIC;
        Brush b = lot.brush();
        int w = lot.w(), d = lot.d(), door = w / 2;
        House h = new House(site, s, lot, door);
        h.shutters = false;
        h.pitch = 1;
        h.path = false;
        h.wing(1, 1, w - 2, 7, 2, true).shell().stairs();
        Room low = h.rooms[0];
        low.table(true);
        low.kitchen();
        low.shelves(4);
        low.shelves(3);
        low.barrels(dark ? "temple_satanic" : "temple_catholic");
        low.chest("house");
        low.work(Job.PRIEST, 9, door, 4);
        if (h.reached > 1) {
            Room up = h.rooms[1];
            for (int i = 0; i < 4; i++) up.bed(false, true);
            for (int i = 0; i < 3; i++) up.bed(false, false);
            up.chest("barracks");
            up.fill("house");
        }
        h.light();
        Paint court = site.mix(s.square);
        for (int x = 1; x <= w - 2; x++) for (int z = 9; z < d; z++) {
            int rim = Math.min(Math.min(x - 1, w - 2 - x), Math.min(z - 9, d - 1 - z));
            b.set(x, 0, z, rim < 3 || x == door || z == (d + 9) / 2 ? court.at(x, 0, z) : Kit.of("grass_block"));
            for (int y = 1; y <= 5; y++) b.air(x, y, z);
            if (rim == 2 && z > 9) {
                // the arches of the walk
                int along = x == 3 || x == w - 4 ? z : x;
                boolean pillar = Math.floorMod(along, 3) == 0;
                if (pillar) for (int y = 1; y <= 3; y++) b.set(x, y, z, dark ? "polished_blackstone_brick_wall" : "quartz_pillar");
                b.set(x, 4, z, s.trim);
            }
            if (rim <= 3 && z > 8) b.slab(x, rim == 0 ? 6 : 5, z, h.roof, rim == 1);
            if (rim == 0 && z > 9) for (int y = 1; y <= 5; y++) if (z != d - 1 || Math.abs(x - door) > 1 || y > 3) b.set(x, y, z, site.mix(s.wall).at(x, y, z));
            if (rim > 3 && x != door && z != (d + 9) / 2) b.set(x, 1, z, site.any(s.flowers));
        }
        int cz = (d + 9) / 2;
        b.set(door, 1, cz, Holy.block(site.faith, "font", Kit.S, site.race));
        site.building(lot).is("cloister");
    }

    // ---- the other side of the city

    /** boards, mud and a bed of straw */
    static boolean hut(Site site, Site.Taste taste) {
        int w = 7 + site.dice.nextInt(2), d = 8, door = w / 2;
        Lot lot = site.lot(w, d, door, 0, 5, taste);
        if (lot == null) return false;
        Style s = site.style.vary(site.dice);
        s.frame = "stripped_spruce_log";
        s.door = "spruce_door";
        s.floor = "coarse_dirt";
        s.beds = java.util.List.of("straw");
        s.glass = "air";
        House h = new House(site, s, lot, door);
        h.pitch = 0.5;
        h.shutters = false;
        h.high = 4;
        h.wall = "spruce_planks*2,packed_mud,mud_bricks,oak_planks";
        h.upper = h.wall;
        h.roof = "spruce_planks";
        h.rake = "oak_planks";
        h.wing(1, 1, w - 2, d - 2, 1, false).shell();
        Room r = h.rooms[0];
        r.bed(false, false);
        r.bed(false, false);
        r.barrels("house_junk");
        r.thing("crafting_table", false);
        r.torches(1);
        return true;
    }
}
