package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/** The houses of the faiths in villages and towns: a church, a black chapel, or a shrine to the old gods. */
final class Temples {
    private final Site site;
    private final RandomSource dice;

    Temples(Site site) {
        this.site = site;
        this.dice = site.dice;
    }

    boolean temple(boolean big, Taste taste) {
        return switch (this.site.faith) {
            case CATHOLIC -> this.church(big, taste);
            case SATANIC -> this.chapel(big, taste);
            case OLD -> this.shrine(big, taste);
        };
    }

    private void put(Brush b, int x, int y, int z, String role, Direction front) {
        b.set(x, y, z, Holy.block(this.site.faith, role, front, this.site.race));
    }

    private void people(Brush b, int priests, int knights, int[][] at, int house) {
        int i = 0;
        for (int[] p : at) {
            BlockPos pos = b.pos(p[0], p[1], p[2]);
            if (i < priests) this.site.post(pos, Job.PRIEST, i == 0 ? 0 : 8, house);
            else if (i < priests + knights) this.site.post(pos, Job.KNIGHT, 3 + i, house);
            i++;
        }
    }

    /** nave, apse and a bell tower over the door; the sacristy behind has the beds */
    boolean church(boolean big, Taste taste) {
        int half = big ? 6 : 4, w = half * 2 + 3, d = big ? 34 : 24, door = half + 1, c = door, tall = big ? 9 : 6;
        Lot lot = this.site.lot(w, d, door, 1, 5, taste);
        if (lot == null) return false;
        Style s = this.site.style;
        Brush b = lot.brush();
        String stone = this.site.style.bright ? "smooth_sandstone*2,cut_sandstone,sandstone" : "stone_bricks*4,polished_andesite,cracked_stone_bricks", trim = this.site.style.bright ? "polished_calcite_bricks" : "polished_andesite", post = "chiseled_stone_bricks", roof = "deepslate_tiles", rake = "polished_deepslate";
        if (this.site.design != null && !(this.site.race == dragonheroes.Race.HUMAN && this.dice.nextInt(3) == 0)) {
            // of what the land gives, like the houses
            stone = s.wall;
            trim = s.trim;
            post = s.frame == null ? s.trim : s.frame;
            roof = s.roof;
            rake = s.rake;
        }
        Paint wall = this.site.mix(stone);
        int x0 = 1, x1 = w - 2, z0 = 7, z1 = big ? d - 7 : d - 6;   // the nave
        b.box(x0, 0, z0, x1, 0, z1, trim);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean side = x == x0 || x == x1, end = z == z0 || z == z1;
            for (int y = 1; y <= tall; y++) if (side || end) b.set(x, y, z, side && (z - z0) % 4 == 0 ? Kit.of(trim) : wall.at(x, y, z));
            else b.air(x, y, z);
            if (!side && !end) b.set(x, 0, z, Math.abs(x - c) <= 1 ? Kit.of("polished_andesite") : (x + z) % 2 == 0 ? Kit.of("spruce_planks") : Kit.of("stripped_spruce_log[axis=z]"));
        }
        // windows between buttresses
        for (int z = z0 + 2; z < z1 - 1; z += 4) for (int side = 0; side < 2; side++) {
            int x = side == 0 ? x0 : x1, out = side == 0 ? -1 : 1;
            for (int y = 3; y <= tall - 2; y++) b.set(x, y, z, Holy.block(Faith.CATHOLIC, (z / 4 & 1) == 0 ? "glass" : "glass2", side == 0 ? Kit.E : Kit.W, Race.HUMAN));
            b.set(x, tall - 1, z, "chiseled_stone_bricks");
            for (int y = 0; y <= tall - 2; y++) b.set(x + out, y, z + 2, y == tall - 2 ? Kit.with(Kit.of(Kit.kin("stone_bricks", "stairs")), "facing", side == 0 ? "east" : "west") : wall.at(x, y, z));
        }
        this.gable(b, x0, x1, z0, z1, tall, roof, rake, wall);
        // the apse
        double ar = half - 1.6;
        for (int x = x0; x <= x1; x++) for (int z = 0; z < z0; z++) {
            double far = Math.hypot(x - c, z - z0);
            if (far > ar + 0.4) continue;
            boolean rim = far > ar - 0.6;
            b.set(x, 0, z, trim);
            for (int y = 1; y < tall; y++) if (rim) b.set(x, y, z, wall.at(x, y, z));
            else b.air(x, y, z);
            int lift = (int) Math.round((ar + 0.6 - far) * 0.9);
            b.set(x, tall + lift, z, roof);
            if (lift > 0) b.set(x, tall + lift - 1, z, roof);
            if (rim) b.set(x, tall, z, roof);
        }
        for (int x = c - half + 3; x <= c + half - 3; x++) for (int y = 1; y < tall - 1; y++) b.air(x, y, z0);
        int back = z0 - (int) Math.round(ar);
        for (int y = 3; y < tall - 1; y++) b.set(c, y, back, Holy.block(Faith.CATHOLIC, "glass3", Kit.S, Race.HUMAN));
        // two steps up to the altar
        for (int x = c - half + 2; x <= c + half - 2; x++) for (int z = back + 1; z <= z0 + 2; z++) if (b.get(x, 1, z) != null && b.free(x, 1, z)) {
            if (z == z0 + 2) b.stairs(x, 1, z, "stone_bricks", Kit.N, false);
            else b.set(x, 1, z, x == c ? "red_wool" : "polished_diorite");
        }
        this.put(b, c, 2, z0 - 2, "altar", Kit.S);
        this.put(b, c, 2, back + 1, "crucifix", Kit.S);
        for (int side = -1; side <= 1; side += 2) this.put(b, c + side * 2, 2, z0 - 1, "candelabra", Kit.S);
        this.put(b, c - half + 2, 1, z0 + 3, "pulpit", Kit.S);
        for (int z = z0 + 4; z <= z1 - 3; z += 2) for (int x = x0 + 2; x < x1 - 1; x++) if (Math.abs(x - c) > 1) b.stairs(x, 1, z, "spruce_planks", Kit.S, false);
        for (int z = z0 + 3; z <= z1 - 1; z++) b.set(c, 1, z, "red_carpet");
        this.put(b, x1 - 1, 1, z1 - 1, "font", Kit.W);
        this.put(b, x0 + 1, 1, z1 - 1, "confessional", Kit.E);
        for (int z = z0 + 5; z < z1; z += 6) b.lamp(c, tall + 1, z, s.lamp, 2);
        // the tower, with the door under it
        int tw = big ? 3 : 2, t0 = z1, t1 = z1 + tw * 2, high = big ? 22 : 15, tz = z1 + tw;
        for (int x = c - tw; x <= c + tw; x++) for (int z = t0; z <= t1; z++) for (int y = 0; y <= high; y++) {
            int m = Math.abs(x - c), n = Math.abs(z - tz);
            boolean corner = m == tw && n == tw, rim = m == tw || n == tw;
            if (y == 0) b.set(x, y, z, trim);
            else if (corner) b.set(x, y, z, trim);
            else if (rim) {
                boolean open = y >= high - 3 && y < high && (m == tw ? n : m) <= tw - 1;
                b.set(x, y, z, open ? Kit.AIR : wall.at(x, y, z));
            } else if (y == 5 || y == high - 4 || y == high) b.set(x, y, z, "spruce_planks");
            else b.air(x, y, z);
        }
        for (int y = 1; y <= 3; y++) b.air(c, y, t0);
        b.door(c, 1, t1, "spruce_door", Kit.S, false);
        for (int y = 6; y <= 7 + tw; y++) b.set(c, y, t1, Holy.block(Faith.CATHOLIC, "glass3", Kit.S, Race.HUMAN));
        this.put(b, c, high - 1, tz, "bell", Kit.S);
        b.lamp(c, 4, tz, s.lamp, 0);
        new Works(this.site).spire(b, c, high, tz, tw + 1, 2, roof, rake);
        int top = high + (tw + 1) * 2 + 1;
        b.set(c, top, tz, "gold_block");
        b.set(c, top + 1, tz, "polished_calcite_wall");
        b.set(c, top + 2, tz, "polished_calcite_wall");
        // sacristy: two beds and what is worth taking
        int house = lot.house();
        Room vestry = new Room(this.site, s, lot, 1, 3);
        for (int x = x0 + 1; x <= x0 + 1; x++) for (int z = z0 + 5; z < z1 - 2; z++) vestry.open(x, z);
        for (int z = z1 - 4; z > z1 - 7; z -= 3) {
            for (int x : new int[]{x0 + 1, x1 - 1}) {
                b.air(x, 1, z);
                b.air(x, 1, z - 1);
                this.site.beds.add(new Site.Bed(b.bed(x, 1, z, "white", Kit.N), house, false));
            }
        }
        b.store(x1 - 1, 1, z0 + 1, "chest", Kit.S, "temple_catholic");
        b.store(x0 + 1, 1, z0 + 1, "barrel", Kit.S, "temple_catholic");
        this.people(b, big ? 2 : 1, big ? 2 : 0, new int[][]{{c, 2, z0}, {c, 1, z0 + 4}, {c - 1, 1, z1 - 1}, {c + 1, 1, z1 - 1}}, house);
        if (big) {
            for (int side = -1; side <= 1; side += 2) this.put(b, c + side * (half - 1), 1, z1 + 3, "statue", Kit.S);
            this.barracks(b, x0, x1, z0, house);
        }
        this.site.building(lot).is("temple").high(tall);
        return true;
    }

    /** two beds more for its knights, under the windows */
    private void barracks(Brush b, int x0, int x1, int z0, int house) {
        for (int x : new int[]{x0 + 1, x1 - 1}) {
            b.air(x, 1, z0 + 5);
            b.air(x, 1, z0 + 6);
            this.site.beds.add(new Site.Bed(b.bed(x, 1, z0 + 6, "red", Kit.N), house, true));
        }
    }

    /** a steep roof along z over the walls, open from below */
    void gable(Brush b, int x0, int x1, int z0, int z1, int tall, String roof, String rake, Paint wall) {
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0; z <= z1 + 1; z++) {
            int r = Math.min(x - x0, x1 - x) + 1, y = tall + r;
            boolean middle = x - x0 == x1 - x, rim = z == z1 + 1 || z == z0 || r == 0;
            if (middle) {
                b.slab(x, y, z, rim ? rake : roof, false);
                b.set(x, y - 1, z, rim ? rake : roof);
            } else b.stairs(x, y, z, rim ? rake : roof, x - x0 < x1 - x ? Kit.E : Kit.W, false);
            if (r > 0 && (z == z0 || z == z1)) for (int h = tall + 1; h < y - (middle ? 1 : 0); h++) b.set(x, h, z, wall.at(x, h, z));
            else if (r > 1 && z > z0 && z < z1) for (int h = tall + 1; h < y - (middle ? 1 : 0); h++) b.air(x, h, z);
        }
    }

    /** black stone, spikes, and a hall that goes down to the pentagram */
    boolean chapel(boolean big, Taste taste) {
        int half = big ? 7 : 5, w = half * 2 + 3, d = big ? 28 : 21, door = half + 1, c = door, tall = big ? 10 : 7;
        Lot lot = this.site.lot(w, d, door, 1, 5, taste);
        if (lot == null) return false;
        Style s = Style.SATANIC;
        Brush b = lot.brush();
        Paint wall = this.site.mix("polished_blackstone_bricks*3,cracked_polished_blackstone_bricks,blackstone"), red = this.site.mix("red_nether_bricks");
        int x0 = 1, x1 = w - 2, z0 = 1, z1 = d - 6, low = -3;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            // eight sides
            int cut = Math.min(x - x0, x1 - x) + Math.min(z - z0, z1 - z), k = half - 3;
            if (cut < k) continue;
            boolean rim = x == x0 || x == x1 || z == z0 || z == z1 || cut == k;
            int fall = z < z1 - 4 ? Math.max(low, -(z1 - 4 - z)) : 0;
            boolean aisle = Math.min(x - x0, x1 - x) <= 2 || z < z0 + 2;
            int floor = rim ? 0 : fall;
            for (int y = low - 1; y <= tall; y++) {
                if (rim) b.set(x, y, z, (x == x0 || x == x1) && z % 4 == 2 ? Kit.of("polished_blackstone") : wall.at(x, y, z));
                else if (y < floor) b.set(x, y, z, wall.at(x, y, z));
                else if (y == floor) b.set(x, y, z, fall < 0 && fall > low ? Kit.facing(Kit.of("polished_blackstone_brick_stairs"), Kit.S) : (x + z & 1) == 0 && !aisle ? Kit.of("polished_blackstone") : Kit.of("deepslate_tiles"));
                else b.air(x, y, z);
            }
        }
        for (int x = x0; x <= x1; x += x1 - x0) for (int z = z0 + half - 1; z <= z1 - half + 3; z += 2) if (z % 4 != 2) for (int y = 3; y < tall - 1; y++) b.set(x, y, z, Holy.block(Faith.SATANIC, y % 3 == 0 ? "glass2" : "glass", x == x0 ? Kit.E : Kit.W, Race.HUMAN));
        // the roof: steps that close towards a spire, and spikes on the corners
        double mx = c, mz = (z0 + z1) / 2.0;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int cut = Math.min(x - x0, x1 - x) + Math.min(z - z0, z1 - z);
            if (cut < half - 3) continue;
            int r = Math.min(Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z)), (cut - (half - 3)) * 2 / 3);
            int y = tall + 1 + r;
            b.set(x, y, z, r == 0 ? "red_nether_bricks" : "deepslate_tiles");
            if (r > 0) b.set(x, y - 1, z, "deepslate_tiles");
            if (r == 0 && (x + z) % 3 == 0) b.set(x, y + 1, z, "polished_blackstone_brick_wall");
        }
        int ty = tall + half - 1;
        int cz = (int) Math.round(mz);
        for (int y = ty; y < ty + (big ? 16 : 11); y++) {
            int r = y < ty + 4 ? 2 : y < ty + 8 ? 1 : 0;
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (r == 0 || Math.max(Math.abs(x), Math.abs(z)) == r) b.set(c + x, y, cz + z, r == 0 ? Kit.of("polished_blackstone_brick_wall") : y == ty + 2 && (x == 0 || z == 0) ? Holy.block(Faith.SATANIC, "glass3", Kit.S, Race.HUMAN) : wall.at(x, y, z));
        }
        // inside
        int hall = low + 1, deep = z0 + half - 1;
        this.put(b, c, hall, deep, "pentagram", Kit.S);
        this.put(b, c, hall, z0 + 2, "altar", Kit.S);
        this.put(b, c, 2, z0 + 1, "crucifix", Kit.S);
        for (int side = -1; side <= 1; side += 2) {
            this.put(b, c + side * 3, hall, z0 + 2, "candelabra", Kit.S);
            this.put(b, c + side * (half - 3), hall, deep, "brazier", Kit.S);
            this.put(b, c + side * (half - 2), 1, z1 - 2, "statue", Kit.S);
        }
        for (int z = deep + 3; z <= z1 - 3; z += 4) b.lamp(c, tall, z, "soul_lantern", 3);
        // the porch, with its door between two horns
        for (int x = c - 3; x <= c + 3; x++) for (int z = z1; z <= z1 + 3; z++) {
            boolean rim = Math.abs(x - c) == 3 || z == z1 + 3;
            b.set(x, 0, z, "polished_blackstone_bricks");
            for (int y = 1; y <= 6; y++) if (rim) b.set(x, y, z, wall.at(x, y, z));
            else if (Math.abs(x - c) < 3 && (z > z1 || y < 4 && Math.abs(x - c) < 2)) b.air(x, y, z);
            b.set(x, 7, z, Math.abs(x - c) == 3 ? "red_nether_bricks" : "deepslate_tiles");
        }
        b.door(c, 1, z1 + 3, "crimson_door", Kit.S, false);
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 1; y <= 11 - 0; y++) b.set(c + side * 3, y, z1 + 3, y > 8 ? "polished_blackstone_brick_wall" : "polished_blackstone");
            b.set(c + side * 2, 4, z1 + 4, Kit.facing(Kit.of("red_wall_banner"), Kit.S));
            this.put(b, c + side * 2, 1, z1 + 4, "brazier", Kit.S);
            for (int y = 3; y <= 6; y++) b.set(c + side, y == 3 ? 4 : y, z1 + 3, "red_stained_glass_pane");
        }
        b.lamp(c, 6, z1 + 1, "soul_lantern", 0);
        for (int z = z1 + 4; z < d; z++) b.box(c - 1, 0, z, c + 1, 0, z, wall);
        int house = lot.house();
        // cells of the cultists, at the sides of the entrance
        for (int side = -1; side <= 1; side += 2) {
            int x = c + side * (half - 1);
            if (b.free(x, 1, z1 - 3) && b.free(x, 1, z1 - 4)) this.site.beds.add(new Site.Bed(b.bed(x, 1, z1 - 3, "red", Kit.N), house, false));
            if (big && b.free(x, 1, z1 - 1)) b.set(x, 1, z1 - 1, "polished_blackstone_wall");
        }
        b.store(c + 2, hall, z0 + 1, "chest", Kit.S, "temple_satanic");
        b.store(c - 2, hall, z0 + 1, "barrel", Kit.S, "temple_satanic");
        if (big) for (int side = -1; side <= 1; side += 2) this.site.beds.add(new Site.Bed(b.bed(c + side * (half - 1), 1, z1 - 6 > z1 - 5 ? z1 - 6 : z1 - 5, "black", Kit.S), house, true));
        this.people(b, big ? 2 : 1, big ? 2 : 0, new int[][]{{c, hall, z0 + 3}, {c - 2, hall, deep + 1}, {c - 2, 1, z1 - 1}, {c + 2, 1, z1 - 1}}, house);
        this.site.building(lot).is("temple").high(tall).part(Access.PUBLIC, "temple", 0, low - 1, 0, w - 1, tall, d - 1);
        return true;
    }

    /** the old ways: a round place under the sky with the god of the lineage in the middle */
    boolean shrine(boolean big, Taste taste) {
        int r = big ? 8 : 6, w = r * 2 + 3, d = r * 2 + 3, c = r + 1;
        Lot lot = this.site.lot(w, d, c, 1, 4, taste);
        if (lot == null) return false;
        Style s = this.site.style;
        Brush b = lot.brush();
        Paint floor = this.site.mix(s.square);
        b.drum(c, c, -1, r + 0.7, 0, 0, floor);
        b.drum(c, c, -1, r + 0.7, 1, 9, (_, _, _) -> Kit.AIR);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            int x = (int) Math.round(c + Math.cos(a) * (r - 0.4)), z = (int) Math.round(c + Math.sin(a) * (r - 0.4)), tall = 5;
            for (int y = 1; y <= tall; y++) b.set(x, y, z, s.frame == null ? s.trim : s.frame);
            b.set(x, tall + 1, z, s.trim);
        }
        // a ring of roof on the pillars, open in the middle
        b.drum(c, c, r - 2.6, r + 0.7, 7, 7, (_, _, _) -> Kit.with(Kit.of(Kit.kin(s.roof, "slab")), "type", "bottom"));
        b.drum(c, c, r - 1.6, r - 0.5, 7, 7, s.roof);
        b.drum(c, c, r - 0.9, r - 0.2, 6, 6, s.trim);
        b.drum(c, c, -1, 2.6, 0, 0, s.trim);
        b.drum(c, c, -1, 1.5, 1, 1, s.trim);
        for (Direction f : Kit.SIDES) b.set(c + f.getStepX() * 2, 1, c + f.getStepZ() * 2, Kit.facing(Kit.of(s.step + "_stairs"), f.getOpposite()));
        this.put(b, c, 2, c, "statue", Kit.S);
        this.put(b, c, 1, c + 4, "altar", Kit.S);
        for (int side = -1; side <= 1; side += 2) {
            this.put(b, c + side * 4, 1, c, "brazier", Kit.S);
            this.put(b, c + side * 3, 1, c + 3, "candelabra", Kit.S);
        }
        this.put(b, c - 3, 1, c - 3, "font", Kit.S);
        b.store(c + 3, 1, c - 3, "chest", Kit.W, "temple_old");
        for (int i = 0; i < 3; i++) b.set(c - 1 + i, 1, c - r + 2, Kit.facing(Kit.of(s.wood + "_stairs"), Kit.N));
        this.people(b, big ? 2 : 1, 0, new int[][]{{c + 1, 1, c + 5}, {c - 2, 1, c - 4}}, lot.house());
        this.site.building(lot).is("temple").whole();
        return true;
    }
}
