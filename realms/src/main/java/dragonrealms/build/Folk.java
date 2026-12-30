package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.List;

/** The houses that only one lineage builds. */
final class Folk {
    private final Site site;
    private final Plan plan;
    private final Land land;
    private final RandomSource dice;
    private final Style s;

    Folk(Site site) {
        this.site = site;
        this.plan = site.plan;
        this.land = site.land;
        this.dice = site.dice;
        this.s = site.style;
    }

    private Lot lot(int w, int d, int door, Taste taste) {
        return this.site.lot(w, d, door, 1, 4, taste);
    }

    /** what everybody has at home */
    private void home(House h, int beds, boolean fire) {
        h.stairs();
        Room r = h.rooms[0];
        if (h.reached > 1) {
            h.rooms[1].bedroom(beds);
            if (h.reached > 2) h.rooms[2].fill("house");
        } else for (int i = 0; i < beds; i++) r.bed(false, false);
        if (fire) h.chimney(r.hearth(h.s.chimney));
        else r.kitchen();
        r.chest("house");
        r.table(false);
        r.barrels("house_food");
        r.plant();
        if (r.area() > 16) r.fill("house_food");
        else r.rug(1, 1);
        h.light();
    }

    // ---- elves: round rooms around the trunks of great trees, high over the ground, with bridges from one to another

    /** nobody builds close to the trees */
    boolean roomy;

    /** @param decks where the trees stand; all their floors are at the same height over the square */
    void trees(List<BlockPos> decks, int height) {
        for (int i = 0; i < decks.size(); i++) {
            BlockPos t = decks.get(i), a = decks.get((i + 1) % decks.size()), b = decks.get((i + decks.size() - 1) % decks.size());
            this.treeHouse(t.getX(), t.getZ(), height, Math.atan2(a.getZ() - t.getZ(), a.getX() - t.getX()), Math.atan2(b.getZ() - t.getZ(), b.getX() - t.getX()));
        }
        for (int i = 0; i < decks.size(); i++) {
            BlockPos a = decks.get(i), b = decks.get((i + 1) % decks.size());
            if (a.distSqr(b) < 44 * 44) this.bridge(a.getX(), a.getZ(), b.getX(), b.getZ(), height, 7.4);
        }
    }

    private void treeHouse(int cx, int cz, int height, double... bridges) {
        int pad = Math.round(this.land.soft(cx, cz));
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) if (Math.hypot(x, z) < 3.4) this.land.pad(cx + x, cz + z, pad, Land.HOUSE);
        else if (Math.hypot(x, z) < 9.3 && this.land.use(cx + x, cz + z) == Land.FREE) this.land.pad(cx + x, cz + z, pad, Land.PROP);
        // one has to get away from the foot of the stair
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) if (this.roomy && Math.hypot(x, z) >= 9.3 && Math.hypot(x, z) < 12.2 && this.land.use(cx + x, cz + z) == Land.FREE) this.land.use(cx + x, cz + z, Land.PROP);
        // its door looks to the square
        Rotation turn = Math.abs(cx) > Math.abs(cz) ? cx > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90 : cz > 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
        Brush b = new Brush(this.plan, cx, height, cz, turn).at(-9, 0, -9);
        Paint bark = this.site.mix("oak_wood*4,moss_block"), floor = this.site.mix("birch_planks*3,pale_oak_planks");
        int down = pad - height;
        b.drum(9, 9, -1, 7.6, 0, 0, floor);
        b.drum(9, 9, 5, 9.4, 1, 3, (_, _, _) -> Kit.AIR);
        b.drum(9, 9, 6.7, 7.6, 1, 1, this.s.fence);
        b.drum(9, 9, 5.8, 6.7, -1, -1, "stripped_pale_oak_wood");
        Lot lot = new Lot(b, 19, 19, this.site.houses++, this.dice);
        House h = new House(this.site, this.s, lot, 9);
        h.core = 1.6;
        h.path = false;
        h.narrow = Places.modern(this.plan.seed);
        h.shutters = false;
        h.wall = this.s.upper;
        h.pitch = 1;
        h.round(9, 9, House.Cover.CONE, 5).shell();
        // braces from the trunk to the edge of the deck
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            b.line(9 + Math.cos(a) * 2, -5, 9 + Math.sin(a) * 2, 9 + Math.cos(a) * 6.4, -1, 9 + Math.sin(a) * 6.4, 0, bark);
        }
        this.home(h, 2, false);
        for (int y = down - 1; y <= 13; y++) b.drum(9, 9, -1, y < down + 3 ? 2.6 - (y - down) * 0.3 : y < 6 ? 1.6 : 1.2, y, y, bark);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.4;
            b.line(9 + Math.cos(a) * 2, down + 1.5, 9 + Math.sin(a) * 2, 9 + Math.cos(a) * 4.5, down, 9 + Math.sin(a) * 4.5, 0.2, bark);
        }
        this.crown(b, 9, 14, 9);
        // the stair winds up around it
        int rise = -down;
        double step = 0.21, from = 0, most = -1;
        // it ends as far as possible from the bridges
        double turned = switch (turn) {
            case NONE -> 0;
            case CLOCKWISE_90 -> Math.PI / 2;
            case CLOCKWISE_180 -> Math.PI;
            case COUNTERCLOCKWISE_90 -> -Math.PI / 2;
        };
        for (int i = 0; i < 36; i++) {
            double a = i * Math.PI / 18, least = 9;
            for (double bridge : bridges) for (int k = 0; k <= 4; k++) least = Math.min(least, Math.abs(Mth.wrapDegrees(Math.toDegrees(a + k * step - bridge + turned))));
            if (least > most) {
                most = least;
                from = a;
            }
        }
        for (int x = -2; x <= 20; x++) for (int z = -2; z <= 20; z++) {
            double r = Math.hypot(x - 9, z - 9), t = (Math.atan2(z - 9, x - 9) - from) / step;
            double full = Math.PI * 2 / step;
            t = ((t + 1) % full + full) % full - 1;   // steps down from the deck
            if (r < 7.5 || r > 9.6) continue;
            if (t < 0 && t > -1 || t >= 0 && t < 1) {   // the landing
                b.set(x, 0, z, "birch_planks");
                for (int q = 1; q <= 3; q++) b.air(x, q, z);
                continue;
            }
            if (t < 1 || t >= rise + 1) continue;
            int y = -(int) Math.floor(t);
            b.set(x, y, z, t % 1 > 0.5 ? "birch_slab[type=bottom]" : "birch_planks");
            if (y - 1 > down) b.set(x, y - 1, z, t % 1 > 0.5 ? "birch_slab[type=top]" : "birch_planks");
            for (int q = 1; q <= 3; q++) if (y + q > 1 || b.get(x, y + q, z) == null) b.air(x, y + q, z);
        }
        // the end of the stair opens the rail
        for (int x = 0; x <= 18; x++) for (int z = 0; z <= 18; z++) {
            double r = Math.hypot(x - 9, z - 9), t = Mth.wrapDegrees(Math.toDegrees(Math.atan2(z - 9, x - 9) - from)) / Math.toDegrees(step);
            if (r > 6 && r <= 7.9 && t > -1.2 && t < 1.2) {
                b.set(x, 0, z, "birch_planks");
                b.air(x, 1, z);
                b.air(x, 2, z);
            }
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            int x = (int) Math.round(9 + Math.cos(a) * 6), z = (int) Math.round(9 + Math.sin(a) * 6);
            b.set(x, -1, z, "iron_chain");
            b.set(x, -2, z, "lantern[hanging=true]");
        }
        this.site.doors.add(b.pos(9, 1, 15));
    }

    /** a big crown of leaves, made of balls */
    private void crown(Brush b, int cx, int cy, int cz) {
        var leaf = this.site.mix("oak_leaves[persistent=true]*3,azalea_leaves[persistent=true]*2,flowering_azalea_leaves[persistent=true]");
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 8 + this.dice.nextDouble() * 0.6, out = i == 8 ? 0 : 4.5 + this.dice.nextDouble() * 2, h = cy + (i == 8 ? 3 : this.dice.nextDouble() * 3), r = 3.2 + this.dice.nextDouble();
            double ex = cx + Math.cos(a) * out, ez = cz + Math.sin(a) * out;
            b.line(cx, cy - 3, cz, ex, h, ez, 0.2, (_, _, _) -> Kit.of("oak_wood"));
            for (int x = Mth.floor(ex - r); x <= ex + r; x++) for (int y = Mth.floor(h - r * 0.7); y <= h + r * 0.8; y++) for (int z = Mth.floor(ez - r); z <= ez + r; z++)
                if (Math.sqrt((x - ex) * (x - ex) + (y - h) * (y - h) * 1.6 + (z - ez) * (z - ez)) + this.plan.noise(x * 0.6 + b.ox, y * 0.6, z * 0.6 + b.oz) * 1.3 < r) if (b.get(x, y, z) == null) b.set(x, y, z, leaf.at(x, y, z));
        }
    }

    private void bridge(double x0, double z0, double x1, double z1, int y, double skip) {
        double length = Math.hypot(x1 - x0, z1 - z0), dx = (x1 - x0) / length, dz = (z1 - z0) / length;
        Brush b = new Brush(this.plan, 0, 0, 0, Rotation.NONE);
        List<int[]> floor = new ArrayList<>(), rail = new ArrayList<>();
        for (int x = Mth.floor(Math.min(x0, x1)) - 3; x <= Math.max(x0, x1) + 3; x++) for (int z = Mth.floor(Math.min(z0, z1)) - 3; z <= Math.max(z0, z1) + 3; z++) {
            double t = (x - x0) * dx + (z - z0) * dz, off = Math.abs((x - x0) * dz - (z - z0) * dx);
            if (t < skip - 0.8 || t > length - skip + 0.8) continue;
            if (off <= 1.1) floor.add(new int[]{x, z});
            else if (off <= 2.05) rail.add(new int[]{x, z});
        }
        for (int[] c : rail) if (b.free(c[0], y, c[1])) {
            b.slab(c[0], y, c[1], "pale_oak_planks", true);
            b.set(c[0], y + 1, c[1], this.s.fence);
            if ((c[0] * 3 + c[1]) % 7 == 0) b.set(c[0], y + 2, c[1], "lantern");
        }
        for (int[] c : floor) {
            if (b.free(c[0], y, c[1])) b.slab(c[0], y, c[1], "birch_planks", true);
            for (int q = 1; q <= 3; q++) b.air(c[0], y + q, c[1]);
        }
    }

    /** a house of the ground, with a roof like a leaf */
    boolean bower(Taste taste) {
        Lot lot = this.lot(12, 12, 5, taste);
        if (lot == null) return false;
        House h = new House(this.site, this.s, lot, 5);
        h.pitch = 2;
        h.shutters = false;
        h.wall = "polished_calcite*2,polished_calcite_bricks";
        h.wing(1, 1, 9, 9, 1, false).shell();
        this.home(h, 2, true);
        return true;
    }

    // ---- fae and stonekin: round houses

    /** a mushroom with a door in its stem */
    boolean mushroom(Taste taste, int size) {
        double r = 3.6 + size * 0.7;
        int c = (int) Math.ceil(r) + 3, w = c * 2 + 1;
        Lot lot = this.lot(w, w, c, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        House h = new House(this.site, this.s, lot, c);
        String[] caps = {"red_mushroom_block", "brown_mushroom_block", "pink_wool", "light_blue_wool", "magenta_wool", "yellow_wool"};
        h.roof = caps[this.dice.nextInt(caps.length)];
        h.rake = h.roof;
        h.upper = "mushroom_stem";
        h.wall = "mushroom_stem";
        h.high = size > 1 ? 4 : 5;
        h.round(c, c, House.Cover.CAP, size > 1 ? new double[]{r, r - 0.7} : new double[]{r}).shell();
        // white spots
        for (int i = 0; i < 9; i++) {
            double a = this.dice.nextDouble() * Math.PI * 2, out = this.dice.nextDouble() * (r + 1.5);
            int x = (int) Math.round(c + Math.cos(a) * out), z = (int) Math.round(c + Math.sin(a) * out);
            for (int y = 24; y > 4; y--) if (!b.free(x, y, z) && b.get(x, y, z) != null) {
                b.set(x, y, z, "white_wool");
                if (this.dice.nextBoolean() && !b.free(x + 1, y, z)) b.set(x + 1, y, z, "white_wool");
                break;
            }
        }
        for (int i = 0; i < 5; i++) {   // lights under the cap
            double a = i * Math.PI * 2 / 5 + 0.5;
            int x = (int) Math.round(c + Math.cos(a) * (r + 1.6)), z = (int) Math.round(c + Math.sin(a) * (r + 1.6)), y = h.storeys() * h.high - 1;
            while (y > 2 && !b.free(x, y, z)) y--;
            if (!b.free(x, y + 1, z)) b.set(x, y, z, "lantern[hanging=true]");
        }
        this.home(h, 2, false);
        return true;
    }

    /** a flower as high as a house */
    void flower(int x, int y, int z) {
        Brush b = new Brush(this.plan, x, y, z, Rotation.NONE);
        String[] colors = {"pink", "magenta", "yellow", "light_blue", "orange", "purple", "white"};
        String color = colors[this.dice.nextInt(colors.length)];
        int tall = 6 + this.dice.nextInt(5);
        double lean = this.dice.nextDouble() - 0.5;
        int tx = 0;
        for (int i = 1; i <= tall; i++) {
            tx = (int) Math.round(lean * i * i / tall * 0.6);
            b.set(tx, i, 0, "lime_concrete");
            if (i == tall / 2 || i == tall / 2 + 2) {
                int side = i % 2 == 0 ? 1 : -1;
                b.set(tx + side, i, 0, "lime_wool");
                b.set(tx + side * 2, i + 1, 0, "lime_wool");
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            b.set((int) Math.round(tx + Math.cos(a) * 1.4), tall + 1, (int) Math.round(Math.sin(a) * 1.4), color + "_wool");
            b.set((int) Math.round(tx + Math.cos(a) * 2.4), tall + 1, (int) Math.round(Math.sin(a) * 2.4), color + "_wool");
            b.set((int) Math.round(tx + Math.cos(a) * 3), tall + 2, (int) Math.round(Math.sin(a) * 3), color + "_wool");
        }
        b.set(tx, tall + 1, 0, "ochre_froglight");
        this.land.use(x, z, Land.PROP);
    }

    /** thick walls of raw stone under a dome with moss */
    boolean barrow(Taste taste, int size) {
        double r = 4.4 + size * 0.8;
        int c = (int) Math.ceil(r) + 2, w = c * 2 + 1;
        Lot lot = this.lot(w, w + 1, c, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        House h = new House(this.site, this.s, lot, c);
        h.shutters = false;
        h.roof = "tuff*2,moss_block*2,stone,andesite,mossy_cobblestone";
        h.wall = this.s.wall;
        h.upper = h.wall;
        h.round(c, c, House.Cover.DOME, r).shell();
        // great stones lean on it, and three make the door
        for (int i = 0; i < 9; i++) {
            double a = Math.PI / 2 + (i + 0.5) * Math.PI * 2 / 9;
            int x = (int) Math.round(c + Math.cos(a) * (r + 1)), z = (int) Math.round(c + Math.sin(a) * (r + 1)), tall = 2 + this.dice.nextInt(3);
            for (int y = 0; y <= tall; y++) if (b.free(x, y, z)) b.set(x, y, z, this.site.mix("andesite*2,stone,polished_andesite").at(x, y, z));
        }
        int front = (int) Math.round(c + r);
        for (int side = -1; side <= 1; side += 2) for (int y = 0; y <= 3; y++) b.set(c + side * 2, y, front + 1, "polished_tuff");
        for (int x = c - 2; x <= c + 2; x++) b.set(x, 4, front + 1, "polished_andesite");
        for (int x = c - 1; x <= c + 1; x++) for (int y = 1; y <= 3; y++) b.air(x, y, front + 1);
        b.set(c, 3, front + 1, "lantern[hanging=true]");
        this.crystal(b, c + (int) r - 1, (int) r + 3, c - 2, 2);
        this.home(h, 2, true);
        return true;
    }

    /** a bunch of crystals that grows from a block */
    void crystal(Brush b, int x, int y, int z, int tall) {
        for (int i = 0; i < tall; i++) b.set(x, y + i, z, "amethyst_block");
        b.set(x, y + tall, z, "amethyst_cluster[facing=up]");
        for (Direction f : Kit.SIDES) if (b.free(x + f.getStepX(), y + tall - 1, z + f.getStepZ())) b.set(x + f.getStepX(), y + tall - 1, z + f.getStepZ(), Kit.facing(Kit.of("large_amethyst_bud"), f));
    }

    /** standing stones in a ring, some with another one across */
    void henge(int cx, int cz, int y, double r, int n, String stone, String light) {
        Brush b = new Brush(this.plan, cx, y, cz, Rotation.NONE);
        Paint paint = this.site.mix(stone);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + 0.2;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r), tall = 4 + this.dice.nextInt(2);
            double na = (i + 1) * Math.PI * 2 / n + 0.2;
            int nx = (int) Math.round(Math.cos(na) * r), nz = (int) Math.round(Math.sin(na) * r);
            for (int q = 0; q <= 5; q++) {
                b.set(x, q, z, paint.at(x, q, z));
                if (q < tall) b.set(x + (Math.abs(x) > Math.abs(z) ? 0 : 1), q, z + (Math.abs(x) > Math.abs(z) ? 1 : 0), paint.at(x, q, z));
            }
            if (i % 2 == 0) b.line(x, 6, z, nx, 6, nz, 0, paint);
            if (i % 2 == 1 && light != null) b.set(x, 3, z, light);
        }
    }

    // ---- orcs

    /** hides over poles */
    boolean tent(Taste taste) {
        int w = 11, c = 5;
        Lot lot = this.lot(w, w, c, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        String[] hides = {"brown_wool*3,light_gray_wool", "gray_wool*2,brown_wool", "terracotta*2,brown_wool*2", "white_terracotta,brown_wool*2,packed_mud"};
        Paint hide = this.site.mix(hides[this.dice.nextInt(hides.length)]);
        Room room = new Room(this.site, this.s, lot, 1, 3);
        b.drum(c, c, -1, 4.4, 0, 0, "packed_mud*2,coarse_dirt");
        for (int y = 1; y <= 8; y++) {
            double r = y <= 2 ? 4.4 - (y - 1) * 0.3 : 4.4 - (y - 1) * 0.56;
            b.drum(c, c, -1, r, y, y, (_, _, _) -> Kit.AIR);
            b.drum(c, c, Math.max(-1, r - 0.9), r, y, y, hide);
        }
        for (int x = 0; x < w; x++) for (int z = 0; z < w; z++) if (b.free(x, 1, z) && Math.hypot(x - c, z - c) < 4) room.open(x, z);
        // the way in, with tusks at both sides
        for (int z = c + 3; z < w; z++) for (int x = c - 1; x <= c + 1; x++) for (int y = 1; y <= 3; y++) if (x == c && y < 3) b.air(x, y, z);
        for (int side = -1; side <= 1; side += 2) {
            b.set(c + side * 2, 1, c + 5, "bone_block");
            b.set(c + side * 2, 2, c + 5, "bone_block");
            b.set(c + side, 3, c + 5, "bone_block[axis=x]");
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            b.line(c, 8, c, c + Math.cos(a) * 1.6, 11, c + Math.sin(a) * 1.6, 0, (_, _, _) -> Kit.of("spruce_fence"));
        }
        room.keep(c, c + 3);
        for (int i = 0; i < 2; i++) {
            Room.Slot at = room.wall(1, 2, false, false);
            if (at == null) at = room.wall(1, 2, false, false);
            if (at != null) this.site.beds.add(new Site.Bed(b.bed(at.x(0, 1), 1, at.z(0, 1), "straw", at.front().getOpposite()), lot.house(), false));
        }
        room.chest("house");
        room.barrels("house_food");
        int[] fire = room.middle(1, 1);
        if (fire != null) b.set(fire[0], 0, fire[1], "campfire[lit=true]");
        b.set(c, 7, c, "air");
        room.rug(1, 1);
        room.b.set(c, 5, c, "lantern[hanging=true]");
        b.set(c, 6, c, "iron_chain");
        b.set(c, 7, c, "iron_chain");
        return true;
    }

    /** the long house of the chief, under hides and tusks */
    boolean longhouse(Taste taste) {
        int w = 13, d = 20, door = 6;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        House h = new House(this.site, this.s, lot, door);
        h.shutters = false;
        h.roof = "brown_wool";
        h.rake = "spruce_planks";
        h.upper = "spruce_planks,stripped_spruce_wood";
        h.wing(1, 1, 11, d - 4, 1, false).shell();
        Brush b = h.b;
        Room r = h.rooms[0];
        for (int x = 5; x <= 7; x++) if (r.free(x, 2)) {
            b.set(x, 1, 2, x == 6 ? Kit.facing(Kit.of("dark_oak_stairs"), Kit.N) : Kit.of("bone_block"));
            r.take(x, 2);
        }
        b.set(6, 3, 2, "piglin_wall_head[facing=south]");
        for (int z = 4; z <= d - 5; z++) if (r.free(6, z)) r.keep(6, z);
        this.site.building(lot).is("town_hall");
        r.work(Job.LORD, 0, 6, 3);
        for (int z = 6; z <= 10; z += 4) {
            b.set(6, 0, z, "campfire[lit=true]");
            r.take(6, z);
            r.keep(5, z);
            r.keep(7, z);
        }
        for (int i = 0; i < 3; i++) r.bed(false, i > 0);
        r.table(true);
        r.chest("rich_house");
        r.barrels("barracks");
        r.barrels("house_food");
        r.thing("anvil", false);
        h.light();
        // tusks over the door and along the ridge
        for (int side = -1; side <= 1; side += 2) {
            int x = 6 + side * 4;
            b.line(x, 0, d - 2, x + side, 4, d - 2, 0, (_, _, _) -> Kit.of("bone_block"));
            b.line(x + side, 4, d - 2, x - side, 7, d - 2, 0, (_, _, _) -> Kit.of("bone_block"));
        }
        for (int z = 1; z < d - 3; z += 4) {
            b.set(6, 11, z, "bone_block");
            b.set(6, 12, z, "bone_block");
        }
        return true;
    }

    /** stakes around the camp, open where the roads come in. To be called before the houses look for their plots, and again once the ground is settled */
    void palisade(double r, boolean draw) {
        int n = (int) (r * Math.PI * 4);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, far = r + (this.plan.noise(Math.cos(a) * 2 + 5, 2, Math.sin(a) * 2) - 0.5) * 5;
            int x = (int) Math.round(Math.cos(a) * far), z = (int) Math.round(Math.sin(a) * far);
            if (!draw) {
                if (this.land.use(x, z) == Land.FREE) this.land.use(x, z, Land.WALL);
                continue;
            }
            if (this.land.use(x, z) != Land.WALL) continue;
            int y = this.land.level(x, z), tall = 4 + this.plan.chance(x, 1, z, 3);
            boolean gate = false;
            for (Direction f : Kit.SIDES) gate |= this.land.use(x + f.getStepX(), z + f.getStepZ()) == Land.STREET;
            for (int q = 1; q <= (gate ? 6 : tall); q++) this.plan.set(x, y + q, z, Kit.of(gate ? "stripped_spruce_wood" : this.plan.chance(x, 2, z, 4) == 0 ? "stripped_spruce_log" : "spruce_log"));
            this.plan.set(x, y + (gate ? 7 : tall + 1), z, Kit.of(gate ? "skeleton_skull" : "spruce_fence"));
        }
    }

    /** a platform on posts with a ladder, where somebody keeps watch */
    boolean lookout(Taste taste, int tall) {
        Lot lot = this.lot(6, 6, 2, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        String post = this.s.frame == null ? this.s.trim : this.s.frame, plank = this.s.dark + "_planks";
        for (int x = 1; x <= 4; x += 3) for (int z = 1; z <= 4; z += 3) for (int y = 0; y <= tall + 4; y++) b.set(x, y, z, y > tall ? this.s.fence : post);
        for (int x = 0; x <= 5; x++) for (int z = 0; z <= 5; z++) {
            b.set(x, tall, z, plank);
            if (x == 0 || z == 0 || x == 5 || z == 5) b.set(x, tall + 1, z, this.s.fence);
            int m = Math.min(Math.min(x, 5 - x), Math.min(z, 5 - z));
            b.slab(x, tall + 5 + m / 2, z, m == 0 ? this.s.rake : this.s.roof, m % 2 == 1);
        }
        for (int y = 1; y <= tall; y++) {
            b.set(2, y, 1, plank);
            b.set(2, y, 2, "ladder[facing=south]");
        }
        b.set(3, 1, 1, plank);
        b.lamp(3, tall + 4, 3, this.s.lamp, 0);
        this.site.post(b.pos(3, tall + 1, 3), Job.GUARD, 4, -1);
        return true;
    }

    // ---- dragonborn

    /** floors one over another, each narrower and with its own roof */
    boolean pagoda(Taste taste, int size) {
        int body = 7 + size * 2, w = body + 4, door = w / 2;
        Lot lot = this.lot(w, w, door, taste);
        if (lot == null) return false;
        House h = new House(this.site, this.s, lot, door);
        h.shutters = false;
        h.pagoda = true;
        h.inset = size > 1 ? 2 : 1;
        h.wing(2, 2, w - 3, w - 3, size > 1 ? 3 : 2, false).shell();
        this.home(h, size > 1 ? 4 : 2, false);
        for (int side = -1; side <= 1; side += 2) h.b.set(door + side * 2, 1, w - 2, "campfire[lit=true]");
        return true;
    }

    /** a dragon of stone on a rock, wings open */
    void dragon(int cx, int y, int cz, String scale, String horn) {
        Brush b = new Brush(this.plan, cx, y, cz, Rotation.values()[this.dice.nextInt(4)]);
        Paint skin = this.site.mix(scale), bone = this.site.mix(horn), rock = this.site.mix("blackstone*2,smooth_basalt,magma_block,basalt");
        b.ball(0, 0, 0, 5, 4, 4, 0, 0, rock);
        // body, neck and head to the south
        b.ball(0, 6, 0, 2.3, 2.3, 3.6, 0, 0, skin);
        b.line(0, 7, 3, 0, 11, 5, 1.0, skin);
        b.line(0, 11, 5, 0, 13, 7, 0.7, skin);
        b.box(-1, 12, 7, 1, 14, 10, skin);
        b.box(-1, 12, 10, 1, 12, 12, skin);
        b.box(-1, 13, 11, 1, 13, 12, skin);
        for (int side = -1; side <= 1; side += 2) {
            b.set(side, 14, 9, "shroomlight");
            b.line(side, 14, 7, side * 2, 17, 4, 0.3, bone);
            // legs
            b.line(side * 2, 5, 2, side * 3, 3, 3, 0.6, skin);
            b.line(side * 2, 5, -2, side * 3, 3, -2, 0.6, skin);
            // wings: three fingers and the skin between them
            for (int f = 0; f <= 24; f++) {
                double t = f / 24.0, tx = side * (4 + 9 * Math.cos(t * 1.5)), ty = 9 + 7 * Math.sin(0.6 + t * 1.2), tz = -1 - t * 9;
                b.line(side * 2, 8, 0, tx, ty - t * 5, tz, f % 8 == 0 ? 0.3 : 0, f % 8 == 0 ? skin : (_, _, _) -> Kit.of("red_terracotta"));
            }
        }
        b.line(0, 6, -3, 0, 5, -7, 0.9, skin);
        b.line(0, 5, -7, 3, 3, -10, 0.5, skin);
        for (int z = -2; z <= 2; z += 2) b.set(0, 9, z, bone.at(0, 9, z));
        b.set(0, 12, 13, "fire");
        b.set(0, 11, 13, "air");
        b.air(0, 12, 13);
    }

    // ---- felines

    /** boxes of clay one over another, with a terrace on every roof */
    boolean adobe(Taste taste, int size) {
        int w = 11 + size * 2, d = 12 + size, door = 3 + this.dice.nextInt(3);
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        House h = new House(this.site, this.s.vary(this.dice), lot, door);
        h.flat = true;
        h.shutters = false;
        String[] coats = {"white_terracotta*3,smooth_sandstone", "smooth_sandstone*3,sandstone", "orange_terracotta,terracotta,smooth_sandstone*2", "yellow_terracotta,smooth_sandstone*2"};
        h.wall = coats[this.dice.nextInt(coats.length)];
        h.upper = coats[this.dice.nextInt(coats.length)];
        h.rake = "smooth_sandstone";
        h.wing(1, 1, 7, d - 4, 2, false).wing(5, 1 + this.dice.nextInt(2), w - 2, d - 5, 1, false);
        if (size > 1) h.wing(1, 1, 6, 6, 3, false);
        h.shell();
        this.home(h, 2 + size / 2, false);
        Brush b = h.b;
        String[] cloth = {"orange", "magenta", "cyan", "yellow", "red", "lime"};
        String color = cloth[this.dice.nextInt(cloth.length)];
        int front = d - 4;
        // a cloth over the door
        for (int x = door - 1; x <= door + 2; x++) for (int z = front + 1; z <= front + 2; z++) b.slab(x, 4, z, (x & 1) == 0 ? color + "_wool" : "white_wool", z == front + 1);
        for (int x = door - 1; x <= door + 2; x += 3) for (int y = 1; y <= 3; y++) b.set(x, y, front + 2, this.s.fence);
        // cushions and shade on the lower roof, with a ladder up to it
        int y = h.high;
        for (int x = 9; x <= w - 3; x++) for (int z = 4; z <= 6; z++) if (b.free(x, y + 1, z) && !b.free(x, y, z)) b.set(x, y + 1, z, this.site.any(this.s.rugs) + "_carpet");
        for (int x = 8; x <= w - 2; x++) for (int z = 3; z <= 7; z++) if ((x == 8 || x == w - 2) && (z == 3 || z == 7)) for (int q = 1; q <= 3; q++) b.set(x, y + q, z, this.s.fence);
        for (int x = 8; x <= w - 2; x++) for (int z = 3; z <= 7; z++) b.slab(x, y + 4, z, (z & 1) == 0 ? color + "_wool" : "white_wool", false);
        b.set(w - 3, y + 1, d - 7, "potted_cactus");
        int lx = w - 3;
        for (int q = 1; q <= y + 1; q++) if (b.solid(lx, Math.min(q, y), d - 5)) b.set(lx, q, d - 4, "ladder[facing=south]");
        b.air(lx, y + 1, d - 5);
        return true;
    }

    /** posts with platforms, one higher than the other, to lie in the sun */
    void perch(Brush b) {
        if (b == null) return;
        int[][] at = {{1, 1, 4}, {4, 2, 7}, {2, 5, 10}};
        for (int i = 0; i < 3; i++) {
            int x = at[i][0], z = at[i][1], y = at[i][2];
            for (int q = 1; q <= y; q++) b.set(x, q, z, "stripped_jungle_log");
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) {
                b.slab(x + a, y, z + c, "jungle_planks", true);
                if (Math.abs(a) + Math.abs(c) < 2) b.set(x + a, y + 1, z + c, this.site.any(this.s.rugs) + "_carpet");
            }
            b.set(x, y, z, "jungle_planks");
        }
    }

    // ---- tieflings and revenants: high and narrow

    /** three narrow floors, none quite over the other */
    boolean crooked(Taste taste, int floors) {
        int w = 11, d = 11, door = 5;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Style s = this.s.vary(this.dice);
        House h = new House(this.site, s, lot, door);
        h.pitch = 2;
        h.shutters = false;
        h.jetty = 1;
        if (floors > 1) h.lean[1] = this.dice.nextInt(3) - 1;
        if (floors > 2) h.lean[2] = h.lean[1] + (h.lean[1] == 0 ? this.dice.nextBoolean() ? 1 : -1 : -h.lean[1]);
        h.wing(2, 1, 8, 8, floors, this.dice.nextInt(3) == 0).shell();
        this.home(h, 2, true);
        this.needle(h);
        return true;
    }

    /** a point of iron on both ends of the ridge */
    private void needle(House h) {
        for (int[] c : new int[][]{{5, 1}, {5, h.d - 2}}) for (int y = 40; y > 6; y--) if (h.b.get(c[0], y, c[1]) != null && !h.b.free(c[0], y, c[1])) {
            h.b.set(c[0], y + 1, c[1], h.s.rail);
            h.b.set(c[0], y + 2, c[1], "lightning_rod");
            break;
        }
    }

    /** takes bites out of a roof that nobody has mended, and lets the ivy and the spiders in */
    void ruin(House h, double how) {
        int top = h.storeys() * h.high;
        for (int x = 0; x < h.w; x++) for (int z = 0; z < h.d; z++) for (int y = top + 1; y < top + 24; y++) {
            if (h.b.free(x, y, z)) continue;
            double n = this.plan.noise((h.b.ox + x) * 0.28, y * 0.28, (h.b.oz + z) * 0.28);
            if (n > 1 - how) h.b.air(x, y, z);
            else if (n > 0.97 - how && h.b.free(x, y - 1, z) && this.dice.nextInt(3) == 0) h.b.set(x, y - 1, z, "cobweb");
        }
    }

    boolean gaunt(Taste taste) {
        int w = 11, d = 12, door = 5;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        House h = new House(this.site, this.s.vary(this.dice), lot, door);
        h.pitch = 2;
        h.shutters = this.dice.nextBoolean();
        h.wing(1, 1, 9, 10, 2, this.dice.nextBoolean()).shell();
        this.ruin(h, 0.34);
        this.home(h, 2, true);
        this.needle(h);
        return true;
    }

    /** graves in rows behind a fence, and a vault with a door */
    boolean graveyard(Taste taste) {
        int w = 17, d = 15, door = 8;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        Paint ground = this.site.mix("podzol,coarse_dirt,grass_block,moss_block,soul_soil"), stone = this.site.mix("mossy_stone_bricks,cracked_stone_bricks,stone_bricks");
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            b.set(x, 0, z, Math.abs(x - door) < 1 ? Kit.of("gravel") : ground.at(x, 0, z));
            for (int y = 1; y < 5; y++) b.air(x, y, z);
            boolean rim = x == 0 || z == 0 || x == w - 1 || z == d - 1;
            if (rim && x != door) b.set(x, 1, z, (x + z) % 4 == 0 ? Kit.of("stone_brick_wall") : Kit.of("iron_bars"));
            if (rim && (x + z) % 8 == 0 && x != door) b.set(x, 2, z, "soul_lantern");
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 1; y <= 3; y++) b.set(door + side, y, d - 1, "stone_bricks");
            b.set(door + side, 4, d - 1, "soul_lantern");
        }
        for (int x = 2; x < w - 1; x += 3) for (int z = 7; z < d - 2; z += 4) {
            if (Math.abs(x - door) < 1) continue;
            b.set(x, 1, z, this.dice.nextBoolean() ? "mossy_stone_brick_wall" : "chiseled_stone_bricks");
            if (this.dice.nextBoolean()) b.set(x, 2, z, "stone_brick_slab");
            b.set(x, 0, z + 1, "coarse_dirt");
            b.set(x, 1, z + 1, this.dice.nextInt(3) == 0 ? "closed_eyeblossom" : this.dice.nextBoolean() ? "stone_slab" : "candle[lit=true,candles=2]");
        }
        // the vault
        for (int x = 5; x <= 11; x++) for (int z = 0; z <= 5; z++) for (int y = 0; y <= 5; y++) {
            boolean rim = x == 5 || x == 11 || z == 0 || z == 5;
            if (y == 0 || rim && y < 5) b.set(x, y, z, stone.at(x, y, z));
            else if (y == 5) b.set(x, y, z, "deepslate_tiles");
            else b.air(x, y, z);
        }
        for (int x = 6; x <= 10; x++) for (int z = 0; z <= 5; z++) b.stairs(x, 6, z, "deepslate_tiles", x < 8 ? Kit.E : Kit.W, false);
        for (int z = 0; z <= 5; z++) b.set(8, 7, z, "deepslate_tile_slab");
        b.door(8, 1, 5, "dark_oak_door", Kit.S, false);
        b.set(7, 1, 2, "polished_andesite_slab[type=top]");
        b.set(9, 1, 2, "polished_andesite_slab[type=top]");
        b.set(9, 2, 2, "skeleton_skull");
        b.store(6, 1, 1, "chest", Kit.S, "grave");
        b.store(10, 1, 1, "chest", Kit.S, "grave");
        b.lamp(8, 4, 2, "soul_lantern", 0);
        this.site.post(b.pos(8, 1, 7), Job.PRIEST, 6, -1);
        return true;
    }

    // ---- lycans

    /** a long house of logs with a porch */
    boolean lodge(Taste taste, int size) {
        int w = 11 + size * 2, d = 12, door = w / 2;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        House h = new House(this.site, this.s, lot, door);
        h.pitch = 1;
        h.shutters = false;
        h.upper = "spruce_planks*2,dark_oak_planks";
        h.wing(1, 1, w - 2, 8, size > 1 ? 2 : 1, true);
        h.wing(door - 2, 5, door + 2, 9, 1, false);
        h.shell();
        this.home(h, 2 + size, true);
        for (int side = -1; side <= 1; side += 2) {
            h.b.set(door + side * 2, 1, 10, "dark_oak_log");
            h.b.set(door + side * 2, 2, 10, "dark_oak_fence");
            h.b.set(door + side * 2, 3, 10, "lantern");
        }
        return true;
    }

    /** hides stretched to dry */
    void rack(Brush b) {
        if (b == null) return;
        for (int x = 0; x <= 4; x += 4) for (int y = 1; y <= 3; y++) b.set(x, y, 0, this.s.fence);
        for (int x = 0; x <= 4; x++) b.set(x, 3, 0, x == 0 || x == 4 ? this.s.dark + "_planks" : this.s.fence);
        for (int x = 1; x <= 3; x++) if (this.dice.nextInt(4) > 0) b.set(x, 2, 0, this.dice.nextBoolean() ? "brown_wool" : "light_gray_wool");
    }
}
