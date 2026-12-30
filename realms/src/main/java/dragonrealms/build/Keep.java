package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;

/** A small fort on its rise: a wall with a walk, a gate to the village, a tower where the guards live, and a yard to train in. */
final class Keep {
    private Keep() {
    }

    /** its zero is the back left corner; the gate is in the south */
    private static Brush brush(Site site, BlockPos at, int half, Direction front) {
        Rotation turn = switch (front) {
            case SOUTH -> Rotation.NONE;
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            default -> Rotation.COUNTERCLOCKWISE_90;
        };
        return new Brush(site.plan, at.getX(), at.getY(), at.getZ(), turn).at(-half, 0, -half);
    }

    /** Takes the ground, before there are any streets. */
    static void claim(Site site, BlockPos at, int half, Direction front) {
        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) site.land.pad(at.getX() + x, at.getZ() + z, at.getY(), Land.HOUSE);
        for (int k = half + 1; k <= half + 4; k++) for (int a = -3; a <= 3; a++) if (Math.abs(a) <= 1 || k < half + 4) site.land.pad(at.getX() + front.getStepX() * k + front.getStepZ() * a, at.getZ() + front.getStepZ() * k + front.getStepX() * a, at.getY(), Math.abs(a) <= 1 ? Land.STREET : Land.YARD);
    }

    static void draw(Site site, BlockPos at, int half, Direction front) {
        Brush b = brush(site, at, half, front);
        Style s = site.style;
        boolean stakes = site.race == Race.ORC || site.design.wealth() == 0 && site.race != Race.DWARF && site.race != Race.STONEKIN;
        String log = s.trunk.endsWith("_log") ? s.trunk : "oak_log";
        Paint foot = site.foot(), wall = site.mix(stakes ? "stripped_" + log + "," + log : s.wall), court = site.mix("coarse_dirt*2,gravel,dirt_path".replace("dirt_path", s.turf.equals("grass_block") ? "dirt_path" : s.turf)), plank = site.mix(s.dark + "_planks");
        int n = half * 2, door = half, high = half >= 14 ? 7 : 6;
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            int ring = Math.min(Math.min(x, z), n - Math.max(x, z));
            b.set(x, 0, z, court.at(b.px(x, z), 0, b.pz(x, z)));
            for (int y = 1; y <= high + 4; y++) b.air(x, y, z);
            boolean gate = z >= n - 1 && Math.abs(x - door) <= 1;
            int along = z == 0 || z == n ? x : z;
            if (ring == 0) {
                int tall = high + (stakes ? along % 2 : along % 4 < 2 ? 1 : 0);
                for (int y = -1; y <= tall; y++) if (!gate || y > 4 || y < 1) b.set(x, y, z, stakes || y > 2 ? wall.at(b.px(x, z), y, b.pz(x, z)) : foot.at(b.px(x, z), y, b.pz(x, z)));
            } else if (ring == 1) {
                b.slab(x, high - 2, z, s.dark + "_planks", true);
                if (along % 5 == 2 && !gate) for (int y = 1; y < high - 2; y++) b.set(x, y, z, s.dark + "_fence");
            }
        }
        // corners stand higher
        for (int x : new int[]{0, n - 3}) for (int z : new int[]{0, n - 3}) {
            for (int a = 0; a <= 3; a++) for (int c = 0; c <= 3; c++) {
                boolean rim = a == 0 || c == 0 || a == 3 || c == 3, corner = (a == 0 || a == 3) && (c == 0 || c == 3);
                b.set(x + a, high + 1, z + c, plank.at(x + a, 0, z + c));
                if (corner) for (int y = 1; y <= high + 4; y++) b.set(x + a, y, z + c, stakes ? Kit.of(log) : foot.at(b.px(x + a, z + c), y, b.pz(x + a, z + c)));
                else if (rim) b.set(x + a, high + 2, z + c, stakes ? Kit.of(s.fence) : Kit.of(s.rail));
            }
            for (int a = -1; a <= 4; a++) for (int c = -1; c <= 4; c++) {
                int ring = Math.min(Math.min(a, c), 3 - Math.max(a, c)) + 1;
                b.slab(x + a, high + 5 + ring / 2, z + c, ring == 0 ? s.rake : s.roof, ring % 2 == 1);
            }
        }
        // the gate, with beams over it
        for (int a = -3; a <= 3; a++) for (int y = 1; y <= high + 3; y++) for (int z = n - 1; z <= n; z++) {
            boolean way = Math.abs(a) <= 1 && y <= 4;
            if (way) b.air(door + a, y, z);
            else if (y == high + 3) {
                if (a % 2 != 0) b.set(door + a, y, z, foot.at(b.px(door + a, z), y, b.pz(door + a, z)));
            } else b.set(door + a, y, z, Math.abs(a) == 3 || y == 5 ? stakes ? Kit.of(y == 5 ? log + "[axis=x]" : log) : Kit.of(s.trim) : wall.at(b.px(door + a, z), y, b.pz(door + a, z)));
        }
        for (int a = -2; a <= 2; a += 4) {
            b.set(door + a, 6, n + 1, Kit.facing(Kit.of(s.banner + "_wall_banner"), Kit.S));
            b.set(door + a, 3, n + 1, Kit.facing(Kit.of(s.lamp.startsWith("soul") ? "soul_wall_torch" : "wall_torch"), Kit.S));
        }
        // ladders to the walk
        for (int x : new int[]{2, n - 2}) for (int y = 1; y <= high - 2; y++) b.set(x, y, n / 2, Kit.facing(Kit.of("ladder"), x == 2 ? Kit.E : Kit.W));
        for (int x : new int[]{2, n - 2}) for (int y = 1; y < high - 1; y++) b.set(x == 2 ? 1 : n - 1, y, n / 2, plank.at(x, y, 0));
        site.post(b.pos(1, high - 1, n / 2 + 2), Job.GUARD, 6, -1);
        if (half >= 11) site.post(b.pos(n - 1, high - 1, n / 2 - 2), Job.GUARD, 9, -1);
        site.post(b.pos(door + 2, 1, n + 2), Job.GUARD, 2, -1);
        // the tower at the back
        int bw = half >= 14 ? 11 : half >= 11 ? 9 : 7, w = bw + 2, x0 = door - w / 2, floors = half >= 14 ? 4 : 3;
        Lot lot = new Lot(b.at(x0, 0, 2), w, w, site.houses++, site.dice);
        Abode h = new Abode(site, s.vary(site.dice), lot, w / 2);
        h.shutters = false;
        h.quoins = !stakes;
        h.panes = Abode.Panes.SMALL;
        if (stakes) h.wall = h.upper = log + "[axis=x]*2,stripped_" + log + "[axis=x]";
        else h.upper = h.wall;
        boolean flat = site.race == Race.FELINE || !stakes && site.dice.nextInt(3) == 0;
        h.flat = flat;
        h.mass(1, 1, bw, bw, floors, false, Abode.Form.HIP, site.dice.nextBoolean() ? 2 : 1).shell().stairs();
        Room low = h.rooms[0];
        low.table(true);
        low.chest("barracks");
        low.barrels("barracks");
        low.thing("anvil", false);
        int beds = half >= 14 ? 8 : half >= 11 ? 5 : 3, have = 0;
        for (int k = 1; k < h.reached; k++) {
            if (k == h.reached - 1 && k > 1) {
                h.rooms[k].thing("cartography_table", false);
                h.rooms[k].shelves(2);
                h.rooms[k].chest("rich_house");
                h.rooms[k].work(Job.LORD, 9, w / 2, w / 2);
            }
            while (have < beds && h.rooms[k].bed(false, true)) have++;
            h.rooms[k].barrels("barracks");
        }
        if (h.reached == 1) for (int i = 0; i < 2; i++) low.bed(false, true);
        low.work(Job.GUARD, 3, w / 2, w / 2);
        h.light();
        BlockPos before = h.b.pos(w / 2, 1, w);
        site.doors.add(before);
        site.building(lot).is("keep").door = before;
        // the yard
        int ring = w + 3 + (n - 2 - w - 3) / 2;
        double r = Math.min(4.2, (n - 6 - w) / 2.0);
        if (r >= 2.4) {
            b.drum(door, ring, -1, r, 0, 0, s.turf.equals("red_sand") ? "red_sand" : "sand");
            site.yard = b.pos(door, 1, ring);
        }
        for (int side = -1; side <= 1; side += 2) {
            int x = door + side * (half - 3);
            b.set(x, 1, 4, "hay_block");
            b.set(x, 2, 4, side < 0 ? "target" : "carved_pumpkin[facing=south]");
            b.set(x, 1, n - 4, side < 0 ? "barrel[facing=up]" : "water_cauldron[level=3]");
        }
    }
}
