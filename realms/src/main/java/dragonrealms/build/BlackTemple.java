package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The temple of a satanic city: eight black walls under a needle that hangs upside down between horns, and in the hall a
 * pit of fire with the pentagram over it. The middle of the hall is x 0, z {@link #MID}; the front looks to the south.
 */
final class BlackTemple {
    static final int HALF = 19, DEEP = 62;
    private static final int MID = 20, R = 17, WALLS = 24, PIT = 6;

    private final Site site;
    private final Lot lot;
    private final Brush b;
    private final Paint wall, tile;

    private BlackTemple(Site site, Lot lot) {
        this.site = site;
        this.lot = lot;
        this.b = lot.brush().at(HALF, 0, 0);
        this.wall = site.mix("polished_blackstone_bricks*4,cracked_polished_blackstone_bricks,blackstone,polished_blackstone");
        this.tile = site.mix("deepslate_tiles*3,cracked_deepslate_tiles,polished_blackstone");
    }

    static void draw(Site site, Lot lot) {
        BlackTemple t = new BlackTemple(site, lot);
        t.hall();
        t.roof();
        t.needle();
        t.porch();
        t.fittings();
        Building temple = site.building(lot).is("temple").high(20).part(Access.PUBLIC, "temple", 0, -PIT - 4, 0, HALF * 2, -1, DEEP - 1);
        for (int side = -1; side <= 1; side += 2) temple.part(Access.FORBIDDEN, "cloister", HALF + side * 5, 0, MID + R, HALF + side * 10, 7, DEEP - 7);
    }

    /** as far as the walls if this is {@link #R} */
    private static double far(double x, double z) {
        double a = Math.abs(x), c = Math.abs(z);
        return Math.max(Math.max(a, c), (a + c) * 0.71);
    }

    private void hall() {
        for (int x = -HALF; x <= HALF; x++) for (int dz = -HALF; dz <= HALF; dz++) {
            int z = MID + dz;
            double f = far(x, dz), r = Math.hypot(x, dz);
            if (f > R + 1.4) continue;
            boolean rim = f > R - 0.9, foot = f > R + 0.4;
            if (foot) {
                for (int y = 0; y <= 2; y++) this.b.set(x, y, z, y == 2 ? Kit.of("polished_blackstone_brick_slab") : this.wall.at(x, y, z));
                continue;
            }
            for (int y = -1; y <= WALLS; y++) {
                BlockState s;
                if (y < 0) s = this.wall.at(x, y, z);
                else if (rim) {
                    int u = Math.abs(x) > Math.abs(dz) ? dz : x;
                    boolean flat = Math.abs(u) <= 6, slit = flat && Math.floorMod(u, 4) == 0 && y >= 5 && y <= WALLS - 6 + (Math.floorMod(u, 8) == 0 ? 2 : 0);
                    boolean deep = !flat && (Math.abs(x) + Math.abs(dz)) % 5 == 2 && y >= 6 && y <= WALLS - 8;
                    s = slit || deep ? y % 6 == 5 ? Holy.block(Faith.SATANIC, "glass2", Math.abs(x) > Math.abs(dz) ? x > 0 ? Kit.W : Kit.E : dz > 0 ? Kit.N : Kit.S, Race.HUMAN) : Kit.of("red_stained_glass") : y == 3 || y == WALLS - 2 ? Kit.of("red_nether_bricks") : y == WALLS ? Kit.of("polished_blackstone") : this.wall.at(x, y, z);
                } else s = y == 0 ? r > 13.6 ? Kit.of("polished_blackstone") : (Math.round(r) & 3) == 0 ? Kit.of("red_nether_bricks") : this.tile.at(x, y, z) : Kit.AIR;
                this.b.set(x, y, z, s);
            }
        }
        // the pit
        for (int x = -PIT - 1; x <= PIT + 1; x++) for (int dz = -PIT - 1; dz <= PIT + 1; dz++) {
            double r = Math.hypot(x, dz);
            if (r > PIT + 1.2) continue;
            for (int y = -13; y <= 0; y++) {
                if (r > PIT + 0.3) this.b.set(x, y, MID + dz, y == 0 ? Kit.of("polished_blackstone") : y < -7 ? Kit.of((x + dz + y) % 3 == 0 ? "magma_block" : "blackstone") : this.wall.at(x, y, dz));
                else this.b.set(x, y, MID + dz, y == -13 ? Kit.of("blackstone") : y <= -11 ? Kit.of("lava") : Kit.AIR);
            }
            if (r > PIT + 0.3 && Math.abs(x) > 1 && Math.abs(dz) > 1) this.b.set(x, 1, MID + dz, (x + dz) % 3 == 0 ? "polished_blackstone_brick_wall" : "iron_chain[axis=" + (Math.abs(x) > Math.abs(dz) ? "z" : "x") + "]");
        }
        // four bridges to the stone in the middle, which stands on a pillar
        for (int i = -PIT; i <= PIT; i++) for (int k = -1; k <= 1; k++) {
            this.b.set(i, 0, MID + k, k == 0 ? "polished_blackstone" : "polished_blackstone_brick_slab[type=top]");
            this.b.set(k, 0, MID + i, k == 0 ? "polished_blackstone" : "polished_blackstone_brick_slab[type=top]");
        }
        this.b.drum(0, MID, -1, 2.6, 0, 0, "polished_blackstone");
        for (int y = -12; y < 0; y++) this.b.drum(0, MID, -1, y > -3 ? 1.9 + y * 0.3 : 0.8, y, y, this.wall);
        // pillars around, joined by arches
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 12), z = MID + (int) Math.round(Math.sin(a) * 12);
            for (int y = 1; y <= WALLS + 2; y++) {
                this.b.set(x, y, z, y == 1 || y == 14 ? "chiseled_polished_blackstone" : "polished_basalt");
                if (y == 1 || y == 14 || y > WALLS) for (Direction f : Kit.SIDES) if (this.b.free(x + f.getStepX(), y, z + f.getStepZ())) this.b.stairs(x + f.getStepX(), y, z + f.getStepZ(), "polished_blackstone_bricks", f.getOpposite(), y != 1);
            }
            for (int y = 8; y <= 12; y++) if (y == 12) for (Direction f : Kit.SIDES) if (f.getStepX() * -x + f.getStepZ() * (MID - z) > 6 && this.b.free(x + f.getStepX(), y, z + f.getStepZ())) this.b.set(x + f.getStepX(), y, z + f.getStepZ(), Kit.facing(Kit.of("red_wall_banner"), f));
        }
    }

    private void roof() {
        for (int x = -R - 1; x <= R + 1; x++) for (int dz = -R - 1; dz <= R + 1; dz++) {
            double f = far(x, dz);
            if (f > R + 0.6) continue;
            int step = (int) Math.floor(R + 0.6 - f), y = WALLS + 1 + step * 2 / 3;
            if (f <= 5.4) {
                // the eye: red light falls through it
                this.b.set(x, WALLS + 8, MID + dz, f > 4.4 ? "polished_blackstone" : (x + dz & 1) == 0 ? "red_stained_glass" : "black_stained_glass");
                continue;
            }
            for (int q = y - 1; q <= y; q++) this.b.set(x, q, MID + dz, step == 0 ? Kit.of("red_nether_bricks") : this.tile.at(x, q, dz));
            if (step == 0 && Math.floorMod(x * 3 + dz, 4) == 0) for (int q = 1; q <= 3; q++) this.b.set(x, y + q, MID + dz, "polished_blackstone_brick_wall");
        }
    }

    /** Upside down, its point just over the eye; horns from the corners hold it with chains. */
    private void needle() {
        int tip = WALLS + 12, tall = 25;
        Paint skin = this.site.mix("polished_blackstone_bricks*3,obsidian,blackstone,crying_obsidian");
        for (int k = 0; k <= tall; k++) {
            double r = 0.4 + 8.4 * Math.pow(k / (double) tall, 1.5);
            for (int x = -9; x <= 9; x++) for (int dz = -9; dz <= 9; dz++) {
                double f = far(x, dz);
                if (f > r + 0.4 || f < r - 1.3 && k < tall && k > 2) continue;
                boolean edge = Math.abs(Math.abs(x) - Math.abs(dz)) < 0.6 || x == 0 || dz == 0;
                this.b.set(x, tip + k, MID + dz, k < 2 ? Kit.of("shroomlight") : edge && k % 4 != 0 ? Kit.of("red_nether_bricks") : k % 6 == 3 && f > r - 0.5 ? Kit.of("red_stained_glass") : skin.at(x, k, dz));
            }
            if (k > 2 && k < tall && k % 3 == 0) this.b.set(0, tip + k, MID, "shroomlight");
        }
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            int x = (int) Math.round(Math.cos(a) * 8), z = (int) Math.round(Math.sin(a) * 8), high = i % 3 == 0 ? 5 : 2;
            for (int q = 1; q <= high; q++) this.b.set(x, tip + tall + q, MID + z, q > high - 2 ? "polished_blackstone_brick_wall" : "polished_blackstone_bricks");
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4, c = Math.cos(a), s = Math.sin(a);
            boolean great = i % 2 == 0;
            double px = 0, py = 0, pz = 0;
            int n = great ? 34 : 20;
            for (int k = 0; k <= n; k++) {
                double t = k / (double) n, r = R + 1 + Math.sin(t * Math.PI * 0.95) * (great ? 5 : 3) - t * t * (great ? 6 : 2), y = t * (great ? 48 : 32);
                double x = c * r, z = s * r;
                if (k > 0) this.b.line(px, py, MID + pz, x, y, MID + z, t < 0.5 ? 0.9 : t < 0.8 ? 0.5 : 0, t > 0.86 ? (_, _, _) -> Kit.of("bone_block") : this.wall);
                px = x;
                py = y;
                pz = z;
            }
            if (great) {
                double ex = c * 7, ez = s * 7;
                int m = 9;
                for (int k = 1; k < m; k++) {
                    double t = k / (double) m;
                    int x = (int) Math.round(px + (ex - px) * t), z = (int) Math.round(pz + (ez - pz) * t), y = (int) Math.round(py - 3 + Math.sin(t * Math.PI) * -2);
                    if (this.b.get(x, y, MID + z) == null) this.b.set(x, y, MID + z, "iron_chain[axis=" + (Math.abs(c) > Math.abs(s) ? "x" : "z") + "]");
                }
            }
        }
    }

    /** a dark nave to the south, with the cells of the cultists on both sides */
    private void porch() {
        int z0 = MID + R - 1, z1 = DEEP - 6;
        for (int x = -11; x <= 11; x++) for (int z = z0; z <= z1; z++) {
            int a = Math.abs(x);
            if (z <= MID + R && far(x, z - MID) <= R + 0.4 && a > 3) continue;
            boolean wing = a > 4, end = z == z1 || z == z0 && wing;
            int tall = wing ? 6 : 13;
            for (int y = 0; y <= tall + 1; y++) {
                boolean solid = a == 4 || a == 11 || end || y == 0 || y == tall + 1;
                BlockState s = y == 0 ? a <= 1 ? Kit.of("polished_blackstone") : this.tile.at(x, y, z) : solid ? y == tall + 1 ? this.tile.at(x, y, z) : this.wall.at(x, y, z) : Kit.AIR;
                if (a == 4 && y > 7 && y < 12 && z % 4 == 1) s = Kit.of("red_stained_glass");
                if (a == 11 && y > 1 && y < 5 && z % 4 == 1) s = Kit.of("red_stained_glass_pane");
                this.b.set(x, y, z, s);
            }
            if (a == 11 && z % 3 == 0) for (int q = tall + 2; q <= tall + 4; q++) this.b.set(x, q, z, "polished_blackstone_brick_wall");
            if (a <= 4) this.b.set(x, 15 + (4 - a) / 2, z, "deepslate_tiles");
            if (a <= 3) this.b.set(x, 14, z, a > 1 ? this.tile.at(x, 14, z) : this.tile.at(x, 14, z));
        }
        // the mouth of the hall and the portal
        for (int z = z0 - 1; z <= z0 + 2; z++) for (int x = -3; x <= 3; x++) for (int y = 1; y <= 11; y++) if (y <= Cathedral.arch(x, 3, 6)) this.b.air(x, y, z);
        for (int x = -6; x <= 6; x++) for (int z = z1; z <= z1 + 1; z++) for (int y = 0; y <= 20; y++) {
            int a = Math.abs(x), gable = 20 - a * 2;
            if (y > gable) continue;
            boolean open = y > 0 && y <= Cathedral.arch(x, z == z1 ? 2 : 3, 4);
            this.b.set(x, y, z, open ? z == z1 && y > 3 ? Kit.of("red_stained_glass") : z == z1 && (a == 2 || y == 3) ? Kit.of("polished_blackstone") : Kit.AIR : y == gable ? Kit.of("red_nether_bricks") : this.wall.at(x, y, z));
        }
        for (int x = -1; x <= 1; x++) this.b.door(x, 1, z1, "crimson_door", Kit.S, x < 0);
        // an eye over the door, and horns
        for (int x = -2; x <= 2; x++) for (int y = 11; y <= 13; y++) if (Math.abs(x) + Math.abs(y - 12) * 2 <= 2) this.b.set(x, y, z1 + 1, x == 0 ? "crying_obsidian" : "shroomlight");
        for (int side = -1; side <= 1; side += 2) {
            this.b.line(side * 6, 0, z1 + 1, side * 7, 9, z1 + 2, 0.6, this.wall);
            this.b.line(side * 7, 9, z1 + 2, side * 9, 16, z1 + 1, 0.3, this.wall);
            this.b.line(side * 9, 16, z1 + 1, side * 7, 22, z1, 0, (_, _, _) -> Kit.of("bone_block"));
        }
        for (int x = -4; x <= 4; x++) for (int z = z1 + 2; z < DEEP; z++) this.b.set(x, 0, z, this.tile.at(x, 0, z));
        // the cells
        for (int side = -1; side <= 1; side += 2) {
            Room room = new Room(this.site, Style.SATANIC, this.lot, 1, 6);
            int lo = HALF + Math.min(side * 5, side * 10), hi = HALF + Math.max(side * 5, side * 10);
            for (int x = lo; x <= hi; x++) for (int z = z0 + 1; z < z1; z++) if (this.lot.brush().free(x, 1, z)) room.open(x, z);
            int dz = z0 + 8;
            this.b.door(side * 4, 1, dz, "crimson_door", side > 0 ? Kit.W : Kit.E, false);
            room.keep(HALF + side * 5, dz);
            for (int i = 0; i < 4; i++) room.bed(false, side > 0);
            room.shelves(3);
            room.shelves(3);
            room.barrels("temple_satanic");
            room.table(false);
            room.rug(1, 2);
            room.torches(3);
        }
    }

    private void put(int x, int y, int z, String role, Direction front) {
        this.b.set(x, y, z, Holy.block(Faith.SATANIC, role, front, Race.HUMAN));
    }

    private void fittings() {
        int house = this.lot.house(), back = MID - R + 2;
        this.put(0, 1, MID, "pentagram", Kit.S);
        for (int step = 0; step < 2; step++) for (int x = -4 + step; x <= 4 - step; x++) for (int z = back - 1; z <= back + 4 - step; z++) {
            if (z == back + 4 - step) this.b.stairs(x, 1 + step, z, "polished_blackstone_bricks", Kit.N, false);
            else this.b.set(x, 1 + step, z, x == 0 ? "red_wool" : "polished_blackstone");
        }
        this.put(0, 3, back + 1, "altar", Kit.S);
        this.put(0, 3, back - 1, "crucifix", Kit.S);
        for (int side = -1; side <= 1; side += 2) {
            this.put(side * 2, 3, back, "candelabra", Kit.S);
            this.put(side * 3, 3, back - 1, "statue", Kit.S);
            this.put(side * 8, 1, MID + 8, "brazier", Kit.S);
            this.put(side * 8, 1, MID - 8, "brazier", Kit.S);
            this.put(side * 14, 1, MID, "statue", side > 0 ? Kit.W : Kit.E);
            this.put(side * 14, 1, MID + 5, "candelabra", side > 0 ? Kit.W : Kit.E);
            this.put(side * 14, 1, MID - 5, "candelabra", side > 0 ? Kit.W : Kit.E);
            this.put(side * 3, 1, DEEP - 3, "brazier", Kit.S);
            for (int z = MID + R + 3; z < DEEP - 7; z += 5) this.put(side * 3, 1, z, "candelabra", side > 0 ? Kit.W : Kit.E);
        }
        this.put(-5, 1, back + 5, "pulpit", Kit.S);
        for (int z = MID + 8; z < DEEP - 6; z++) if (this.b.free(0, 1, z)) this.b.set(0, 1, z, "red_carpet");
        for (int z = MID + R + 2; z < DEEP - 7; z += 5) this.b.lamp(0, 13, z, "soul_lantern", 5);
        this.b.store(-2, 3, back - 1, "chest", Kit.S, "temple_satanic");
        this.b.store(2, 3, back - 1, "chest", Kit.S, "vault");
        // embers in the floor and in the walls: it is never quite dark
        for (int z = MID + R + 1; z < DEEP - 7; z += 3) for (int side = -1; side <= 1; side += 2) this.b.set(side * 3, 0, z, "shroomlight");
        for (int x = -HALF; x <= HALF; x++) for (int dz = -HALF; dz <= HALF; dz++) {
            double f = far(x, dz);
            if (f <= R - 0.9 && f > R - 1.9 && Math.floorMod(x * 2 + dz, 5) == 0 && this.b.free(x, 1, MID + dz)) this.b.set(x, 0, MID + dz, "shroomlight");
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 12), z = MID + (int) Math.round(Math.sin(a) * 12);
            for (int y : new int[]{2, 13}) this.b.set(x, y, z, "shroomlight");
        }
        for (Direction f : Kit.SIDES) this.b.set(f.getStepX() * 2, 0, MID + f.getStepZ() * 2, "shroomlight");
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + 0.26;
            int x = (int) Math.round(Math.cos(a) * 14.6), z = MID + (int) Math.round(Math.sin(a) * 14.6);
            if (this.b.free(x, 1, z) && Math.abs(x) > 3) this.b.set(x, 0, z, "shroomlight");
        }
        this.site.post(this.b.pos(0, 1, back + 6), Job.PRIEST, 0, house);
        this.site.post(this.b.pos(-5, 1, back + 7), Job.PRIEST, 5, house);
        this.site.post(this.b.pos(-3, 1, MID + 10), Job.KNIGHT, 1, house);
        this.site.post(this.b.pos(3, 1, MID + 10), Job.KNIGHT, 1, house);
        this.site.post(this.b.pos(-4, 1, DEEP - 2), Job.KNIGHT, 1, house);
        this.site.post(this.b.pos(4, 1, DEEP - 2), Job.KNIGHT, 1, house);
    }
}
