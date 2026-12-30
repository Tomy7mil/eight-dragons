package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The cathedral of a Catholic city: a nave with aisles, a crossing with its arms, a round choir, two towers with bells and a
 * crypt. Its middle line is x 0, its front looks to the south at z {@link #FRONT}, and the choir ends at z 0.
 */
final class Cathedral {
    static final int HALF = 17, DEEP = 62;
    private static final int FRONT = 57, NAVE = 6, AISLE = 11, WALLS = 20, LOW = 10, BAY = 5;
    private static final String TRIM = "polished_calcite_bricks", STONE = "polished_calcite*2,calcite,polished_calcite_bricks*2,smooth_quartz", ROOF = "waxed_oxidized_cut_copper";

    private final Site site;
    private final Brush b;
    private final Paint wall;

    private Cathedral(Site site, Lot lot) {
        this.site = site;
        this.b = lot.brush().at(HALF, 0, 0);
        this.wall = site.mix(STONE);
    }

    static void draw(Site site, Lot lot) {
        Cathedral c = new Cathedral(site, lot);
        c.floors();
        c.nave();
        c.arms();
        c.choir();
        c.front();
        c.crypt();
        c.fittings(lot.house());
        site.building(lot).is("temple").high(9).part(Access.FORBIDDEN, "crypt", HALF - 7, -8, 1, HALF + 7, -1, 15).limit(HALF - 5, 1, 15).limit(HALF + 5, 1, 15).limit(HALF - 11, 1, FRONT - 2).limit(HALF + 11, 1, FRONT - 2);
    }

    /** the height up to which a pointed arch is open. @param u from its middle @param half of its breadth */
    static int arch(double u, double half, int spring) {
        double t = Math.abs(u) / (half + 0.6);
        return t >= 1 ? 0 : spring + (int) Math.round((half + 0.6) * 1.3 * Math.sqrt(1 - t));
    }

    /** colours of a window */
    private static BlockState pane(int u, int y, int salt) {
        String[] c = {"blue", "light_blue", "blue", "red", "yellow", "blue", "purple", "light_blue"};
        return Kit.of((Math.abs(u) + y * 3 + salt) % 7 == 0 ? "yellow_stained_glass" : c[Math.floorMod(u * u + y + salt, c.length)] + "_stained_glass");
    }

    private boolean arm(int x, int z) {
        return z >= 14 && z <= 22 && Math.abs(x) <= 16;
    }

    private void floors() {
        for (int x = -16; x <= 16; x++) for (int z = 0; z <= FRONT + 1; z++) {
            boolean in = z >= 14 && z <= FRONT && Math.abs(x) <= AISLE || this.arm(x, z) || z < 14 && Math.hypot(x, z - 7) <= 7.4 || z >= 7 && z < 14 && Math.abs(x) <= 7;
            if (!in) continue;
            this.b.set(x, 0, z, Math.abs(x) <= 1 ? Kit.of("polished_andesite") : (Math.floorDiv(x, 2) + Math.floorDiv(z, 2) & 1) == 0 ? Kit.of("polished_diorite") : Kit.of("smooth_quartz"));
            for (int y = 1; y <= WALLS + 3; y++) this.b.air(x, y, z);
        }
    }

    private void nave() {
        int z0 = 22, z1 = 50;
        for (int side = -1; side <= 1; side += 2) for (int z = z0; z <= z1 + 1; z++) {
            int k = Math.floorMod(z - z0, BAY);
            // k: 0 is a pier, 1 to 4 the opening between two
            double off = k == 0 ? 9 : k - 2.5;
            int x = side * NAVE;
            for (int y = 1; y <= WALLS; y++) {
                BlockState s;
                if (k == 0) s = Kit.of(y == 1 || y == 9 ? "chiseled_quartz_block" : y < 9 ? "quartz_pillar" : TRIM);
                else if (y <= arch(off, 1.5, 5)) s = Kit.AIR;
                else if (y == 10 || y == 13) s = Kit.of(TRIM);
                else if (y == 11 || y == 12) s = Kit.of(k == 2 || k == 3 ? "polished_calcite_brick_wall" : TRIM);
                else if (y >= 14 && y <= arch(off, 1.5, 15) && y < WALLS) s = pane(k, y, z);
                else s = this.wall.at(x, y, z);
                this.b.set(x, y, z, s);
            }
            if (k == 0) for (Direction f : Kit.SIDES) if (f.getAxis() == Direction.Axis.X || z > z0) {
                int px = x + f.getStepX(), pz = z + f.getStepZ();
                this.b.stairs(px, 1, pz, "smooth_quartz", f.getOpposite(), false);
                this.b.stairs(px, 9, pz, "smooth_quartz", f.getOpposite(), true);
                if (f.getStepX() == -side) for (int y = 10; y <= WALLS - 1; y++) this.b.set(px, y, pz, "quartz_pillar");
            }
            // aisle: outer wall, windows, vault and its roof
            int wx = side * AISLE;
            for (int y = 1; y <= LOW; y++) this.b.set(wx, y, z, k == 0 ? Kit.of(TRIM) : y >= 3 && y <= arch(off, 1.5, 5) ? pane(k, y, z + 3) : this.wall.at(wx, y, z));
            for (int i = 1; i <= 4; i++) this.b.set(side * (NAVE + i), LOW, z, k == 0 ? TRIM : "smooth_quartz");
            for (int i = 0; i <= 6; i++) this.b.slab(side * (AISLE + 1 - i), LOW + 1 + (i - 1 + 2) / 2 - 1, z, i == 0 ? "smooth_quartz" : ROOF, (i & 1) == 0);
            for (int i = 1; i <= 5; i++) for (int y = LOW + 1; y < LOW + 1 + i / 2; y++) this.b.set(side * (AISLE + 1 - i), y, z, "smooth_quartz");
            // buttresses with their flying arches
            if (k == 0) {
                for (int y = 0; y <= 15; y++) for (int i = 1; i <= (y < 9 ? 3 : 2); i++) this.b.set(side * (AISLE + i), y, z, y % 5 == 4 ? Kit.of(TRIM) : this.wall.at(side * (AISLE + i), y, z));
                this.b.set(side * (AISLE + 3), 9, z, Kit.facing(Kit.of("smooth_quartz_stairs"), side > 0 ? Kit.W : Kit.E));
                this.b.set(side * (AISLE + 2), 16, z, TRIM);
                this.b.set(side * (AISLE + 2), 17, z, "polished_calcite_brick_wall");
                this.b.set(side * (AISLE + 2), 18, z, "polished_calcite_brick_wall");
                for (int i = 0; i <= 3; i++) {
                    int px = side * (AISLE - i), py = 15 + (i + 1) / 2;
                    this.b.set(px, py, z, TRIM);
                    this.b.slab(px, py + 1, z, "smooth_quartz", false);
                    if (i < 2) this.b.stairs(px, py - 1, z, "smooth_quartz", side > 0 ? Kit.E : Kit.W, true);
                }
            }
        }
        this.vault(z0, z1, false);
        this.roof(z0 - 4, z1 + 1);
    }

    /** ribs and webs over the nave */
    private void vault(int from, int to, boolean choir) {
        for (int z = from; z <= to; z++) for (int x = -NAVE + 1; x < NAVE; x++) {
            int k = Math.floorMod(z - 22, BAY), y = arch(x, NAVE - 1, WALLS - 3) - (k == 0 ? 1 : 0);
            for (int q = Math.max(y, WALLS - 3); q <= WALLS + 6; q++) if (q <= y + 1) this.b.set(x, q, z, k == 0 || x == 0 ? TRIM : "smooth_quartz");
        }
    }

    /** the steep roof of copper along the nave */
    private void roof(int from, int to) {
        for (int z = from; z <= to; z++) for (int x = -NAVE - 1; x <= NAVE + 1; x++) {
            int r = NAVE + 1 - Math.abs(x), y = WALLS + 1 + r + r / 2;
            Direction up = x < 0 ? Kit.E : Kit.W;
            if (x == 0) {
                this.b.set(x, y, z, ROOF);
                this.b.set(x, y + 1, z, z % 2 == 0 ? "waxed_oxidized_lightning_rod" : "waxed_oxidized_cut_copper_slab");
            } else this.b.stairs(x, y, z, r == 0 ? "smooth_quartz" : ROOF, up, false);
            if (r > 0) for (int q = 1; q <= 1 + (r & 1); q++) this.b.set(x, y - q, z, ROOF);
        }
    }

    /** the arms of the cross, each with a round window */
    private void arms() {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = NAVE; i <= 16; i++) for (int end = 0; end < 2; end++) {
                int x = side * i, z = end == 0 ? 14 : 22;
                if (i == NAVE) {
                    for (int y = 1; y <= WALLS; y++) this.b.set(x, y, z, y == 1 || y == 13 ? "chiseled_quartz_block" : "quartz_pillar");
                    continue;
                }
                double off = i - 11.5;
                // on the side of the nave the aisle opens into it
                boolean aisle = end == 1 && i < AISLE;
                for (int y = 1; y <= WALLS; y++) this.b.set(x, y, z, aisle && y <= arch(i - 8.5, 1.5, 6) ? Kit.AIR : !aisle && Math.abs(off) <= 2 && y >= 4 && y <= arch(off, 2, 13) ? pane(i, y, z) : i == 16 ? Kit.of(TRIM) : this.wall.at(x, y, z));
            }
            for (int z = 14; z <= 22; z++) {
                int x = side * 16;
                for (int y = 1; y <= WALLS + 9; y++) {
                    int gable = WALLS + (5 - Math.abs(z - 18)) * 3 / 2;
                    if (y > gable) continue;
                    double r = Math.hypot(z - 18, y - 14);
                    this.b.set(x, y, z, r <= 3.4 ? rose(z - 18, y - 14, 3.4) : r <= 4.3 ? Kit.of(TRIM) : y < 7 && Math.abs(z - 18) <= 1 && y >= 3 ? pane(z, y, 5) : this.wall.at(x, y, z));
                }
                // the corners rise to a point
                if (z == 14 || z == 22) for (int y = WALLS; y <= WALLS + 5; y++) this.b.set(x, y, z, y > WALLS + 2 ? "polished_calcite_brick_wall" : TRIM);
            }
            for (int i = 1; i <= 16; i++) for (int z = 13; z <= 23; z++) {
                int x = side * i, r = 5 - Math.abs(z - 18), y = WALLS + 1 + r + r / 2;
                if (i <= NAVE + 1 && (NAVE + 1 - i) + (NAVE + 1 - i) / 2 >= r + r / 2) continue;
                if (z == 18) this.b.set(x, y, z, ROOF);
                else this.b.stairs(x, y, z, r == 0 ? "smooth_quartz" : ROOF, z < 18 ? Kit.S : Kit.N, false);
                if (r > 0) for (int q = 1; q <= 1 + (r & 1); q++) this.b.set(x, y - q, z, ROOF);
            }
            for (int i = NAVE; i < 16; i++) for (int z = 15; z <= 21; z++) {
                int y = arch(z - 18, 3, WALLS - 2);
                this.b.set(side * i, y, z, i % 5 == 1 || z == 18 ? TRIM : "smooth_quartz");
                this.b.set(side * i, y + 1, z, "smooth_quartz");
            }
        }
        // four great arches, and a needle over the crossing
        for (int z = 15; z <= 21; z++) for (int x = -5; x <= 5; x++) {
            int y = Math.min(arch(x, 5, WALLS - 1), arch(z - 18, 3, WALLS + 2)) + 1;
            for (int q = y; q <= y + 1; q++) this.b.set(x, q, z, x == 0 || z == 18 ? TRIM : "smooth_quartz");
        }
        int base = WALLS + 10;
        for (int y = 0; y <= 22; y++) {
            double r = 2.4 * (1 - y / 23.0);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.abs(x) + Math.abs(z) <= r * 1.4 && Math.max(Math.abs(x), Math.abs(z)) <= r + 0.4) this.b.set(x, base + y, 18 + z, y < 5 && (x == 0 || z == 0) && y > 1 ? Kit.of("yellow_stained_glass") : y < 6 ? Kit.of(TRIM) : Kit.of(ROOF));
        }
        this.b.set(0, base + 23, 18, "gold_block");
        this.cross(0, base + 24, 18);
    }

    private void cross(int x, int y, int z) {
        for (int q = 0; q <= 3; q++) this.b.set(x, y + q, z, "polished_calcite_brick_wall");
        this.b.set(x - 1, y + 2, z, "polished_calcite_brick_wall");
        this.b.set(x + 1, y + 2, z, "polished_calcite_brick_wall");
    }

    static BlockState rose(int u, int v, double r) {
        double far = Math.hypot(u, v), turn = Math.atan2(v, u) / Math.PI * 4;
        if (far < 0.8) return Kit.of("yellow_stained_glass");
        if (far > r * 0.72) return Kit.of(Math.floorMod((int) Math.floor(turn * 2 + 0.5), 2) == 0 ? "blue_stained_glass" : "purple_stained_glass");
        return Kit.of(Math.floorMod((int) Math.floor(turn + 0.5), 2) == 0 ? "red_stained_glass" : "white_stained_glass");
    }

    /** the round end behind the altar, all glass */
    private void choir() {
        for (int x = -8; x <= 8; x++) for (int z = -1; z <= 13; z++) {
            double far = z >= 7 ? Math.abs(x) : Math.hypot(x, z - 7);
            if (far > 8.4) continue;
            double turn = z >= 7 ? z - 7 : Math.atan2(x, 7 - z) * 6.5;
            boolean pier = Math.floorMod((int) Math.round(turn + 40), 4) == 0;
            for (int y = 1; y <= WALLS; y++) {
                if (far > 7.4) {
                    if (pier) this.b.set(x, y, z, y > 15 ? Kit.AIR : Kit.of(y == 15 ? "smooth_quartz_slab" : TRIM));
                } else if (far > 6.4) this.b.set(x, y, z, pier ? Kit.of(TRIM) : y >= 5 && y <= WALLS - 3 ? pane((int) Math.round(turn), y, 1) : this.wall.at(x, y, z));
            }
            // a cone of copper over it
            double t = Math.max(0, 7.4 - far);
            if (far <= 7.4) {
                int y = WALLS + 1 + (int) Math.round(t * 1.45);
                for (int q = Math.max(WALLS, y - 2); q <= y; q++) this.b.set(x, q, z, t < 1 ? Kit.of("smooth_quartz") : Kit.of(ROOF));
                if (far < 6.4) for (int q = WALLS - 1; q < Math.max(WALLS, y - 2); q++) if (q > WALLS - 1) this.b.air(x, q, z);
            }
        }
        for (int z = 13; z <= 14; z++) for (int x = -NAVE; x <= NAVE; x++) if (Math.abs(x) == NAVE) for (int y = 1; y <= WALLS; y++) this.b.set(x, y, z, TRIM);
    }

    private void front() {
        for (int x = -NAVE; x <= NAVE; x++) for (int z = FRONT - 2; z <= FRONT; z++) for (int y = 0; y <= WALLS + 10; y++) {
            int gable = WALLS + 1 + (NAVE + 1 - Math.abs(x)) * 3 / 2;
            if (y > gable) continue;
            double r = Math.hypot(x, y - 17);
            int door = arch(x, 2 + (z - FRONT + 2) * 0.8, 4 + (z - FRONT + 2) / 2);
            BlockState s = y > 0 && y <= door ? Kit.AIR : r <= 4.4 ? z == FRONT ? Kit.AIR : rose(x, y - 17, 4.4) : r <= 5.4 ? Kit.of("chiseled_quartz_block") : y == 10 || y == 24 ? Kit.of(TRIM) : this.wall.at(x, y, z);
            if (z < FRONT - 1 && r <= 4.4 && y > 10) s = Kit.AIR;
            if (y == 0) s = Kit.of("polished_andesite");
            this.b.set(x, y, z, s);
        }
        // two doors in the inner arch
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 9; y++) if (y <= arch(x, 2, 4)) this.b.set(x, y, FRONT - 2, Math.abs(x) == 2 || y > 2 ? y > 2 ? pane(x, y, 2) : Kit.of(TRIM) : Kit.AIR);
        for (int x = -1; x <= 1; x++) this.b.door(x, 1, FRONT - 2, "spruce_door", Kit.S, x < 0);
        for (int x = -2; x <= 2; x++) this.b.set(x, 3, FRONT - 2, TRIM);
        // rows of kings over the door
        for (int x = -5; x <= 5; x += 2) {
            this.b.set(x, 11, FRONT + 1, "smooth_quartz_slab[type=top]");
            this.b.set(x, 12, FRONT + 1, Holy.block(Faith.CATHOLIC, "statue", Kit.S, Race.HUMAN));
        }
        this.cross(0, WALLS + 12, FRONT);
        for (int side = -1; side <= 1; side += 2) this.tower(side * 10);
        for (int x = -4; x <= 4; x++) for (int z = FRONT + 1; z <= DEEP - 1; z++) this.b.set(x, 0, z, "polished_andesite");
    }

    private void tower(int cx) {
        int cz = FRONT - 3, high = 33;
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = 0; y <= high; y++) {
            int m = Math.abs(x), n = Math.abs(z);
            boolean corner = m == 4 && n == 4, rim = m == 3 && n <= 3 || n == 3 && m <= 3, out = m == 4 || n == 4;
            int px = cx + x, pz = cz + z;
            if (out) {
                // buttresses in the corners, up to a ledge
                if (m >= 3 && n >= 3 && y <= 28) this.b.set(px, y, pz, corner ? y > 24 ? Kit.AIR : this.wall.at(px, y, pz) : this.wall.at(px, y, pz));
                else if (y == 10 || y == 24 || y == high) this.b.set(px, y, pz, "smooth_quartz_slab[type=top]");
                continue;
            }
            int u = m == 3 ? z : x;
            if (y == 0) this.b.set(px, y, pz, "polished_andesite");
            else if (rim) {
                boolean bell = y >= 25 && y <= Math.min(high - 1, arch(u, 1, 30)) && Math.abs(u) <= 1, slit = Math.abs(u) == 0 && (y >= 13 && y <= 21 || y >= 4 && y <= 7);
                this.b.set(px, y, pz, bell ? Kit.AIR : slit ? pane(u, y, 3) : y == 10 || y == 24 ? Kit.of(TRIM) : this.wall.at(px, y, pz));
            } else if (y == 10 || y == 24 || y == high) this.b.set(px, y, pz, "spruce_planks");
            else this.b.air(px, y, pz);
        }
        // from the aisle one gets in
        for (int y = 1; y <= 4; y++) for (int x = -1; x <= 1; x++) if (y < 4 || x == 0) for (int z = -4; z <= -3; z++) this.b.air(cx + x, y, cz + z);
        for (int y = 1; y <= 24; y++) this.b.set(cx + (cx > 0 ? 2 : -2), y, cz + 2, Kit.of("ladder[facing=north]"));
        this.b.set(cx, high - 1, cz, Holy.block(Faith.CATHOLIC, "bell", Kit.S, Race.HUMAN));
        this.b.set(cx, high - 1, cz + 0, "bell[attachment=ceiling]");
        this.b.lamp(cx, 9, cz, "lantern", 2);
        for (int ring = 0; ring <= 4; ring++) for (int x = -4 + ring; x <= 4 - ring; x++) for (int z = -4 + ring; z <= 4 - ring; z++) if (Math.max(Math.abs(x), Math.abs(z)) == 4 - ring) for (int q = 0; q < 3; q++) {
            int y = high + 1 + ring * 3 + q;
            if (ring == 0 && q > 0) continue;
            this.b.set(cx + x, y - (ring > 0 ? 2 : 0), cz + z, ring == 0 ? Kit.of("smooth_quartz_slab") : Kit.of(ROOF));
        }
        for (int x = -4; x <= 4; x += 8) for (int z = -4; z <= 4; z += 8) for (int y = 1; y <= 4; y++) this.b.set(cx + x, high + y, cz + z, y < 3 ? TRIM : "polished_calcite_brick_wall");
        this.b.set(cx, high + 14, cz, "gold_block");
        this.cross(cx, high + 15, cz);
    }

    /** under the choir, with stairs from both arms */
    private void crypt() {
        Paint stone = this.site.mix("stone_bricks*2,mossy_stone_bricks,cracked_stone_bricks,cobblestone");
        for (int x = -7; x <= 7; x++) for (int z = 1; z <= 15; z++) for (int y = -8; y <= -1; y++) {
            boolean in = Math.abs(x) < 7 && z > 1 && z < 15 && y > -8 && y < -2;
            if (in) this.b.air(x, y, z);
            else this.b.set(x, y, z, y == -8 ? Kit.of("polished_andesite") : stone.at(x, y, z));
        }
        for (int x = -3; x <= 3; x += 6) for (int z = 5; z <= 11; z += 3) for (int y = -7; y <= -3; y++) this.b.set(x, y, z, y == -7 || y == -3 ? "chiseled_stone_bricks" : "stone_brick_wall");
        for (int side = -1; side <= 1; side += 2) {
            // the flight goes down along the wall of the choir
            for (int i = 0; i < 7; i++) {
                int z = 14 - i, y = -i, x = side * 5;
                for (int q = y + 1; q <= y + 4; q++) if (q <= 0 || q < 3) this.b.air(x, q, z);
                this.b.stairs(x, y, z, "stone_bricks", Kit.S, false);
                for (int q = -7; q < y; q++) this.b.set(x, q, z, stone.at(x, q, z));
            }
            for (int z = 8; z <= 14; z++) this.b.set(side * 4, 1, z, "polished_calcite_brick_wall");
            this.b.set(side * 6, -6, 4, "wall_torch[facing=" + (side > 0 ? "west" : "east") + "]");
            for (int z = 4; z <= 10; z += 3) {
                this.b.set(side * 1, -7, z, side > 0 ? "smooth_quartz" : "smooth_quartz");
            }
        }
        for (int z = 4; z <= 10; z += 3) {
            this.b.set(0, -7, z, "smooth_quartz");
            this.b.set(0, -6, z, z == 7 ? "candle[lit=true,candles=4]" : "smooth_quartz_slab");
        }
        this.b.store(-1, -7, 2, "chest", Kit.S, "temple_catholic");
        this.b.store(1, -7, 2, "chest", Kit.S, "vault");
        this.b.set(0, -7, 2, "gold_block");
        this.b.set(0, -6, 2, "candle[lit=true,candles=3]");
        this.b.lamp(0, -3, 7, "lantern", 0);
        this.b.lamp(0, -3, 12, "lantern", 0);
    }

    private void put(int x, int y, int z, String role, Direction front) {
        this.b.set(x, y, z, Holy.block(Faith.CATHOLIC, role, front, Race.HUMAN));
    }

    private void fittings(int house) {
        // the altar on three steps
        for (int step = 0; step < 2; step++) for (int x = -3 + step; x <= 3 - step; x++) for (int z = 3; z <= 10 - step; z++) if (Math.hypot(x, Math.min(0, z - 7)) < 5) {
            boolean front = z == 10 - step;
            if (front) this.b.stairs(x, 1 + step, z, "smooth_quartz", Kit.N, false);
            else this.b.set(x, 1 + step, z, step == 1 && x == 0 ? "red_wool" : "smooth_quartz");
        }
        this.put(0, 3, 6, "altar", Kit.S);
        this.put(0, 3, 3, "crucifix", Kit.S);
        for (int side = -1; side <= 1; side += 2) {
            this.put(side * 2, 3, 5, "candelabra", Kit.S);
            this.put(side * 14, 1, 18, "altar", side > 0 ? Kit.W : Kit.E);
            this.put(side * 14, 1, 16, "candelabra", side > 0 ? Kit.W : Kit.E);
            this.put(side * 14, 1, 20, "statue", side > 0 ? Kit.W : Kit.E);
            this.put(side * 9, 1, 48, side > 0 ? "font" : "candelabra", Kit.S);
            for (int z = 29; z <= 45; z += 10) this.put(side * 10, 1, z + (side > 0 ? 0 : 5), side > 0 ? "confessional" : "statue", side > 0 ? Kit.W : Kit.E);
            for (int z = 24; z <= 48; z += 5) this.b.set(side * 5, 7, z - 2, Kit.facing(Kit.of("white_wall_banner"), side > 0 ? Kit.W : Kit.E));
            // benches
            for (int z = 26; z <= 46; z += 2) for (int x = 2; x <= 4; x++) this.b.stairs(side * x, 1, z, "spruce_planks", Kit.S, false);
        }
        this.put(-4, 1, 23, "pulpit", Kit.S);
        this.b.set(4, 1, 23, "lectern[facing=south]");
        for (int z = 11; z <= FRONT - 3; z++) for (int x = 0; x <= 0; x++) if (this.b.free(x, 1, z)) this.b.set(x, 1, z, "red_carpet");
        for (int z = 27; z <= 47; z += 10) for (int side = -1; side <= 1; side += 2) {
            this.b.lamp(side * 3, WALLS - 1 - 1, z, "lantern", 7);
            this.b.lamp(side * 9, LOW - 1, z, "lantern", 2);
        }
        for (int q = 0; q < 9; q++) this.b.set(0, WALLS + 2 - q, 18, "iron_chain");
        for (Direction f : Kit.SIDES) {
            this.b.set(f.getStepX(), WALLS - 7, 18 + f.getStepZ(), "gold_block");
            this.b.set(f.getStepX() * 2, WALLS - 7, 18 + f.getStepZ() * 2, "lantern");
        }
        this.b.set(0, WALLS - 7, 18, "gold_block");
        for (int side = -1; side <= 1; side += 2) {
            this.b.lamp(side * 11, WALLS - 1, 18, "lantern", 6);
            this.b.set(side * 5, 3, 9, Kit.facing(Kit.of("wall_torch"), side > 0 ? Kit.W : Kit.E));
        }
        this.site.post(this.b.pos(0, 1, 12), Job.PRIEST, 0, house);
        this.site.post(this.b.pos(9, 1, 26), Job.PRIEST, 5, house);
        this.site.post(this.b.pos(-3, 1, 12), Job.KNIGHT, 1, house);
        this.site.post(this.b.pos(3, 1, 12), Job.KNIGHT, 1, house);
        this.site.post(this.b.pos(-4, 1, FRONT + 3), Job.KNIGHT, 1, house);
        this.site.post(this.b.pos(4, 1, FRONT + 3), Job.KNIGHT, 1, house);
    }
}
