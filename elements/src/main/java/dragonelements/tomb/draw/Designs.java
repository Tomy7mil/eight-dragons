package dragonelements.tomb.draw;

/**
 * The seven mausoleums. Each is built its own way: a mountain that burns, a dome among obelisks, a well in the sea, a barrow under
 * a tree, a block of rock left standing in a pit, a hall on arches, and a sphere with its rings. The gate looks to the south, and
 * the ground is at height 0.
 */
public final class Designs {
    private Designs() {
    }

    private static double oct(double x, double z) {
        return Math.max(Math.max(Math.abs(x), Math.abs(z)), (Math.abs(x) + Math.abs(z)) * 0.7071);
    }

    /** A cone of black rock with embers in its cracks and a crater that smokes; inside, two round floors about a shaft of lava behind glass. */
    public static Sketch fire(long seed) {
        Sketch s = new Sketch(19, 4, 20, seed);
        Mason m = new Mason(s, "fire");
        Sketch.Paint rock = s.mix("blackstone", "blackstone", "smooth_basalt", "basalt[axis=y]", "blackstone", "smooth_basalt");
        double[] veins = new double[8];
        for (int i = 0; i < veins.length; i++) veins[i] = i * 45 + s.dice.roll(-14, 14);
        for (int y = -4; y <= 17; y++) for (int x = -19; x <= 19; x++) for (int z = -19; z <= 19; z++) {
            double a = Mason.angle(x, z), d = Math.hypot(x, z), r = 17.6 - Math.max(y, 0) * 0.7 + s.noise(x * 0.35, y * 0.3, z * 0.35) * 2 - 1 + 0.9 * Math.cos(Math.toRadians(a * 7));
            if (y >= 14 && d < 3.6 || d > r) continue;
            boolean ember = false;
            for (int i = 0; i < veins.length; i++) {
                double at = veins[i] + 13 * Math.sin(y * 0.45 + i * 2.1);
                double off = Math.abs((a - at + 540 + 360) % 360 - 180) * Math.PI / 180 * d;
                ember |= off < 0.75 && y >= 2 + i % 3 && s.noise(x * 0.8, y * 0.5, z * 0.8) > 0.3;
            }
            s.set(x, y, z, ember && d > r - 1.6 ? "magma_block" : rock.at(x, y, z));
        }
        // the crater
        s.drum(0, 0, 0, 3.3, 13, 13, s.mix("magma_block", "magma_block", "blackstone"));
        for (int[] p : new int[][]{{0, 0}, {2, -1}, {-1, 2}}) s.set(p[0], 14, p[1], "campfire[signal_fire=true]");
        m.room(1, 5, (x, z) -> Math.hypot(x, z) < 11.4);
        m.room(7, 10, (x, z) -> Math.hypot(x, z) < 7.9);
        m.flight(3, 1, 5, 2, 6, 2, "polished_blackstone_brick_stairs");
        m.room(-1, 1, 11, 1, 3, 13);
        m.close();
        // a shaft of lava that goes up to the crater
        for (int y = 0; y <= 12; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            int d = Math.abs(x) + Math.abs(z);
            if (d <= 1) s.set(x, y, z, y == 0 || y > 10 ? m.carved : "lava");
            else if (d == 2) s.set(x, y, z, y == 0 || y == 6 || y > 10 ? m.carved : "orange_stained_glass");
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.abs(x) + Math.abs(z) == 3) for (int y = 1; y <= 10; y++) s.set(x, y, z, y == 6 ? m.carved : "polished_blackstone_wall");
        m.ring(7, 1, 5, 135, 225, 0);
        for (double a : new double[]{60, 120, 180, 240, 300}) m.spoke(a, 7.6, 12, 1, 5, a == 180 ? 0 : 8.8, a == 180 ? 0 : 10.4);
        // the way in: a cleft with a frame of polished stone
        porch(s, m, 14, 19, "polished_blackstone_bricks", "polished_blackstone");
        for (int side : new int[]{-3, 3}) {
            s.box(side, 0, 18, side, 5, 18, "polished_blackstone_bricks");
            s.set(side, 6, 18, "magma_block");
            s.set(side, 7, 18, "campfire");
        }
        m.gate(0, 1, 13);
        m.forge(0, 7, -5);
        for (int[] p : new int[][]{{5, 5}, {-5, 5}, {5, -5}, {-5, -5}}) m.pillar(p[0], 7, p[1], m.carved, "polished_basalt[axis=y]");
        m.rail(7, "polished_blackstone_brick_wall");
        m.hang(1, 6, 1, "iron_chain[axis=y]", "lantern[hanging=true]");
        m.people(1, 7);
        return s;
    }

    /** a passage from the open to the gate, with a lintel over it */
    private static void porch(Sketch s, Mason m, int from, int to, String frame, String lintel) {
        for (int z = from; z <= to; z++) {
            s.box(-1, 1, z, 1, 3, z, Sketch.AIR);
            s.box(-2, 0, z, 2, 0, z, m.floor);
            if (z == to) continue;
            s.box(-2, 1, z, -2, 3, z, frame);
            s.box(2, 1, z, 2, 3, z, frame);
            s.box(-2, 4, z, 2, 4, z, lintel);
        }
    }

    /** Eight obelisks that call the storm around an eight-sided hall with a dome of green copper; the dead lie under it. */
    public static Sketch lightning(long seed) {
        Sketch s = new Sketch(18, 11, 23, seed);
        Mason m = new Mason(s, "lightning");
        Sketch.Paint stone = s.mix("polished_tuff", "tuff_bricks", "tuff_bricks", "polished_tuff");
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            double o = oct(x, z);
            if (o <= 17.2) s.set(x, -1, z, stone.at(x, -1, z));
            if (o <= 15.6) s.set(x, 0, z, o > 14.6 ? "waxed_weathered_cut_copper" : o > 11.6 && ((int) Math.round(o)) % 2 == 0 ? "waxed_exposed_cut_copper" : stone.at(x, 0, z));
            if (o <= 17.2 && o > 15.6) s.set(x, 0, z, "polished_tuff_slab[type=bottom]");
            for (int y = 1; y <= 8; y++) if (o <= 11.5) s.set(x, y, z, y == 8 || y == 1 ? "waxed_weathered_cut_copper" : stone.at(x, y, z));
            for (int y = 9; y <= 18; y++) if (Pen.sq(x / 12.1) + Pen.sq(z / 12.1) + Pen.sq((y - 8) / 10.4) <= 1) {
                boolean rib = Math.abs((Mason.angle(x, z) + 360 + 22.5) % 45 - 22.5) * Math.PI / 180 * Math.hypot(x, z) < 0.8;
                s.set(x, y, z, rib ? "waxed_weathered_copper" : "waxed_oxidized_cut_copper");
            }
        }
        // the corners stand out of the walls
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45 + 22.5);
            int x = (int) Math.round(Math.sin(a) * 12.2), z = (int) Math.round(Math.cos(a) * 12.2);
            s.box(x, 1, z, x, 8, z, "chiseled_tuff_bricks");
            s.set(x, 9, z, "lightning_rod[facing=up]");
            obelisk(s, (int) Math.round(Math.sin(a) * 15.2), (int) Math.round(Math.cos(a) * 15.2), m.carved);
        }
        s.box(0, 18, 0, 0, 20, 0, "waxed_copper_block");
        s.box(-1, 18, -1, 1, 18, 1, "waxed_cut_copper");
        s.set(0, 21, 0, "waxed_lightning_rod[facing=up]");
        m.room(1, 7, (x, z) -> oct(x, z) < 9.4);
        for (int y = 8; y <= 15; y++) {
            int h = y;
            m.room(y, y, (x, z) -> Pen.sq(x / 9.6) + Pen.sq(z / 9.6) + Pen.sq((h - 7) / 8.4) < 1);
        }
        m.room(-9, -4, (x, z) -> oct(x, z) < 7.4);
        m.room(9, -9, -4, 15, -5, 4);
        m.room(-15, -9, -4, -9, -5, 4);
        m.room(-4, -9, 9, 4, -5, 14);
        m.room(8, -9, -1, 8, -7, 1);
        m.room(-8, -9, -1, -8, -7, 1);
        m.room(-1, -9, 8, 1, -7, 8);
        m.flight(-5, -9, -6, 0, 10, 2, "tuff_brick_stairs");
        m.room(-1, 1, 10, 1, 3, 10);
        m.close();
        m.door(8, -9, -1, 8, -7, 1);
        m.door(-8, -9, -1, -8, -7, 1);
        m.door(-1, -9, 8, 1, -7, 8);
        porch(s, m, 12, 13, "chiseled_tuff_bricks", "waxed_weathered_cut_copper");
        s.box(-1, 1, 14, 1, 3, 17, Sketch.AIR);
        m.gate(0, 1, 11);
        // the conductor in the middle of the hall: what the rod on the roof catches ends in the vault
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) s.set(x, 1, z, x == 0 && z == 0 ? "waxed_copper_block" : "waxed_cut_copper_slab[type=bottom]");
        for (int y = 2; m.in(0, y, 0); y++) s.set(0, y, 0, y % 4 == 0 ? "waxed_copper_bulb[lit=true]" : "waxed_copper_block");
        for (int i = 0; i < 8; i += 1) {
            double a = Math.toRadians(i * 45 + 22.5);
            m.pillar((int) Math.round(Math.sin(a) * 7), 1, (int) Math.round(Math.cos(a) * 7), m.carved, "waxed_exposed_copper");
        }
        m.forge(0, -9, 1);
        for (int[] p : new int[][]{{5, 4}, {-5, 4}}) m.pillar(p[0], -9, p[1], m.carved, "waxed_oxidized_copper");
        for (int side : new int[]{-12, 12}) for (int z : new int[]{-2, 2}) m.pillar(side, -9, z, m.carved, "waxed_oxidized_copper");
        m.rail(1, "tuff_brick_wall");
        m.hang(-9, 7, 1, "waxed_copper_chain[axis=y]", "waxed_copper_lantern[hanging=true]");
        m.people(-9, 1);
        return s;
    }

    private static void obelisk(Sketch s, int x, int z, String carved) {
        s.box(x - 1, 0, z - 1, x + 1, 1, z + 1, "chiseled_tuff");
        for (int y = 2; y <= 8; y++) for (int[] d : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (y < 7 || d[0] == 0 && d[1] == 0) s.set(x + d[0], y, z + d[1], y == 4 ? carved : "polished_tuff");
        s.set(x, 7, z, "waxed_copper_bulb[lit=true]");
        s.set(x, 9, z, "waxed_oxidized_cut_copper");
        s.set(x, 10, z, "lightning_rod[facing=up]");
    }

    /** A ring of broken arches on the sea; in the middle one goes down along the wall, beside a fall of water, to a shell of stone on the sea floor. The height 0 is just over the water. */
    public static Sketch water(long seed) {
        Sketch s = new Sketch(17, 21, 11, seed);
        Mason m = new Mason(s, "water");
        Sketch.Paint scales = s.mix("prismarine", "prismarine", "prismarine_bricks", "dark_prismarine"), quay = s.mix("prismarine_bricks", "prismarine_bricks", "dark_prismarine", "prismarine");
        for (int y = -20; y <= 0; y++) for (int x = -17; x <= 17; x++) for (int z = -17; z <= 17; z++) {
            double d = Math.hypot(x, z), a = Mason.angle(x, z), r = y < -4 ? 9.3 + 5.4 * Math.sqrt(Math.max(0, 1 - Pen.sq((y + 20) / 16.5))) : 7.6, off = Math.abs((a + 360 + 18) % 36 - 18) * Math.PI / 180 * d;
            boolean rib = off < 0.75 && y < -4;
            if (d <= (rib ? r + 1.3 : r)) s.set(x, y, z, rib ? "dark_prismarine" : y % 5 == 0 && y < -4 && d > r - 1 ? "prismarine_bricks" : scales.at(x, y, z));
        }
        for (int i = 0; i < 10; i++) {
            double a = Math.toRadians(i * 36 + 18);
            for (int y : new int[]{-17, -11}) s.set((int) Math.round(Math.sin(a) * (y == -17 ? 14.6 : 13.6)), y, (int) Math.round(Math.cos(a) * (y == -17 ? 14.6 : 13.6)), "sea_lantern");
        }
        // the quay, with steps down to the water on four sides
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            double d = Math.hypot(x, z);
            if (d > 11.3) continue;
            s.set(x, 0, z, quay.at(x, 0, z));
            s.set(x, -1, z, d > 9.6 ? "dark_prismarine" : quay.at(x, -1, z));
            if (d > 7.6 && d <= 9.6) s.set(x, -2, z, "dark_prismarine");
        }
        for (int k = -1; k <= 1; k++) {
            s.set(k, 0, 11, "prismarine_brick_stairs[facing=north]");
            s.set(k, 0, -11, "prismarine_brick_stairs[facing=south]");
            s.set(11, 0, k, "prismarine_brick_stairs[facing=west]");
            s.set(-11, 0, k, "prismarine_brick_stairs[facing=east]");
        }
        int gone = s.dice.below(10);
        for (int i = 0; i < 10; i++) {
            double a = Math.toRadians(i * 36 + 18), b = Math.toRadians(i * 36 + 54);
            int x = (int) Math.round(Math.sin(a) * 9), z = (int) Math.round(Math.cos(a) * 9), high = i == gone ? 2 : i == (gone + 1) % 10 ? 4 : 6;
            s.set(x, 1, z, m.carved);
            for (int y = 2; y <= high; y++) s.set(x, y, z, "prismarine_bricks");
            if (high < 6) continue;
            s.set(x, 7, z, m.carved);
            if ((i + 1) % 10 == gone || i == gone) continue;
            for (double t = 0; t <= 1; t += 0.05) {
                double c = a + (b - a) * t;
                int px = (int) Math.round(Math.sin(c) * 9), pz = (int) Math.round(Math.cos(c) * 9);
                s.set(px, t > 0.15 && t < 0.85 ? 7 : 6, pz, t > 0.4 && t < 0.6 ? "dark_prismarine" : "prismarine_bricks");
            }
        }
        // the rooms, on two floors around the well
        m.room(-19, -15, (x, z) -> Math.hypot(x, z) < 12.5 && Math.hypot(x, z) > 7.4);
        m.room(-13, -9, (x, z) -> Math.hypot(x, z) < 11.3 && Math.hypot(x, z) > 7.4);
        m.flight(3, -19, -9, 2, 6, 2, "dark_prismarine_stairs");
        m.close();
        well(s, m);
        for (double a : new double[]{45, 100, 145, 215, 260, 315}) m.spoke(a, 7, 13, -19, -15, a == 215 ? 0 : 8.5, a == 215 ? 0 : 10.7);
        for (double a : new double[]{60, 120, 240, 300}) m.spoke(a, 7, 12, -13, -9, 8, 10.3);
        m.door(-1, -19, 7, 1, -17, 7);
        s.box(-1, -19, 7, 1, -17, 7, Sketch.AIR);
        s.box(-1, -19, 5, 1, -17, 5, Sketch.AIR);
        m.gate(0, -19, 6);
        m.forge(0, -13, 9);
        m.rail(-13, "prismarine_wall");
        m.hang(-19, 6, 0, "iron_chain[axis=y]", "sea_lantern");
        m.hang(-13, 6, 0, "iron_chain[axis=y]", "sea_lantern");
        m.people(-19, -13);
        return s;
    }

    /** the open shaft: a stair of slabs along its wall and a fall of water in the middle, that ends in a basin */
    private static void well(Sketch s, Mason m) {
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
            double d = Math.hypot(x, z);
            if (d > 7.4) continue;
            for (int y = -21; y <= 0; y++) {
                if (d > 5.6) {
                    if (d < 6.6 && !m.in(x, y, z)) s.set(x, y, z, m.wall.at(x, y, z));
                } else s.set(x, y, z, y > -20 ? Sketch.AIR : m.floor.at(x, y, z));
            }
            if (d > 5.6) continue;
            if (d < 2.6) {
                s.set(x, -20, z, "water");
                s.set(x, -19, z, d < 1.6 ? "water" : Sketch.AIR);
                if (d >= 1.6) s.set(x, -19, z, "prismarine_brick_slab[type=bottom,waterlogged=false]");
            }
            if (d > 2.6) {
                // from the quay in the north round and down to the south
                double turns = 1.5, a = (Mason.angle(x, z) + 540) % 360;
                for (int k = 0; k < 2; k++) {
                    double t = (a + k * 360) / (turns * 360);
                    if (t > 1) continue;
                    int half = (int) Math.round((-0.0 - t * 19.5) * 2);
                    int y = Math.floorDiv(half, 2);
                    boolean full = Math.floorMod(half, 2) == 0;
                    if (d < 3.4) continue;
                    s.set(x, full ? y : y + 1, z, full ? "prismarine_bricks" : "prismarine_brick_slab[type=bottom]");
                    if (!full) s.set(x, y, z, "prismarine_bricks");
                }
            }
        }
        s.box(0, 1, -5, 0, 8, -5, "prismarine_bricks");
        for (int z = -5; z <= 1; z++) s.set(0, 8, z, "prismarine_bricks");
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) s.set(d[0], 9, d[1], m.carved);
        s.set(1, 8, 0, "prismarine_bricks");
        s.set(-1, 8, 0, "prismarine_bricks");
        s.set(0, 8, 0, Sketch.AIR);
        s.set(0, 9, 0, "water");
    }

    /** A long barrow with a ring of stones, and a tree on it whose roots hold it together; a passage with chambers on both sides, and a cellar among the roots. */
    public static Sketch plant(long seed) {
        Sketch s = new Sketch(18, 11, 27, seed);
        Mason m = new Mason(s, "plant");
        Sketch.Paint earth = s.mix("dirt", "rooted_dirt", "coarse_dirt", "dirt"), stones = s.mix("mossy_cobblestone", "cobblestone", "mossy_stone_bricks", "stone");
        double[][] top = new double[37][37];
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            double q = 1 - Pen.sq(x / 14.2) - Pen.sq(z / 17.2);
            int high = q <= 0 ? -1 : (int) Math.round(9.4 * Math.pow(q, 0.42) + s.noise(x * 0.3, 0, z * 0.3) * 1.6 - 0.8);
            top[x + 18][z + 18] = high;
            for (int y = -3; y <= high; y++) s.set(x, y, z, y == high ? s.noise(x * 0.25 + 9, 3, z * 0.25) > 0.6 ? "moss_block" : "grass_block" : earth.at(x, y, z));
            if (high > 0) {
                double f = s.dice.roll();
                s.set(x, high + 1, z, f < 0.2 ? "short_grass" : f < 0.26 ? "fern" : f < 0.29 ? "flowering_azalea" : f < 0.33 ? "moss_carpet" : null);
            }
            // the kerb
            double e = Math.sqrt(Pen.sq(x / 15.2) + Pen.sq(z / 18.0));
            if (e > 0.955 && e <= 1.0 && !(z > 8 && Math.abs(x) < 3)) for (int y = -2; y <= (Math.floorMod((int) Math.round(Mason.angle(x, z) / 9), 2) == 0 ? 2 : 0); y++) s.set(x, y, z, stones.at(x, y, z));
        }
        m.room(-1, 1, -5, 1, 4, 10);
        for (int side : new int[]{-1, 1}) {
            m.room(side * 3, 1, 4, side * 8, 4, 8);
            m.room(side * 3, 1, -3, side * 9, 4, 1);
        }
        m.room(-6, 1, -11, 6, 4, -6);
        m.room(-8, -5, (x, z) -> Pen.sq(x / 10.6) + Pen.sq((z + 1) / 11.6) < 1);
        m.flight(4, -8, 2, 3, 9, 2, "mossy_stone_brick_stairs");
        for (int side : new int[]{-2, 2}) {
            m.room(side, 1, 5, side, 3, 7);
            m.room(side, 1, -2, side, 3, 0);
        }
        m.close();
        for (int side : new int[]{-2, 2}) {
            m.door(side, 1, 5, side, 3, 7);
            m.door(side, 1, -2, side, 3, 0);
        }
        // the front: three great stones
        for (int z = 11; z <= 18; z++) {
            s.box(-1, 1, z, 1, 3, z, Sketch.AIR);
            if (z > 13) s.box(-2, 1, z, 2, 10, z, Sketch.AIR);
            if (z < 18) s.box(-1, 0, z, 1, 0, z, m.floor);
            if (z > 14) continue;
            s.box(-2, 1, z, -2, 3, z, stones);
            s.box(2, 1, z, 2, 3, z, stones);
            s.box(-2, 4, z, 2, 4, z, stones);
        }
        for (int side : new int[]{-3, 2}) s.box(side, 0, 14, side + 1, 5, 15, s.mix("mossy_stone_bricks", "stone", "mossy_cobblestone"));
        s.box(-4, 6, 14, 4, 7, 15, s.mix("stone", "mossy_cobblestone", "stone"));
        s.set(0, 5, 15, m.carved);
        for (int x = -1; x <= 1; x++) s.set(x, 5, 14, "mossy_stone_bricks");
        for (int side : new int[]{-1, 1}) {
            s.box(side * 5, 0, 16, side * 5, 3, 16, "mossy_stone_bricks");
            s.box(side * 7, 0, 15, side * 7, 2, 15, "mossy_cobblestone");
        }
        m.gate(0, 1, 11);
        tree(s, top);
        // among the roots
        for (int i = 0; i < 9; i++) {
            double a = Math.toRadians(i * 40 + 12), r = 4.2 + (i % 3) * 1.7;
            int x = (int) Math.round(Math.sin(a) * r), z = -1 + (int) Math.round(Math.cos(a) * r);
            if (Math.abs(x - 4.5) < 2.5 && z < 4 || Math.abs(x) < 4 && Math.abs(z + 1) < 4) continue;
            m.pillar(x, -8, z, "oak_wood[axis=y]", "oak_wood[axis=y]");
        }
        for (int x = -17; x <= 17; x++) for (int z = -17; z <= 17; z++) for (int y : new int[]{4, -5}) if (m.in(x, y, z) && s.open(x, y, z) && !s.open(x, y + 1, z) && s.dice.one(4)) s.set(x, y, z, s.dice.one(5) ? "spore_blossom" : "hanging_roots");
        m.forge(-4, -8, -1);
        for (int[] p : new int[][]{{-5, -10}, {5, -7}, {0, -11}}) s.set(p[0], 4, p[1], "shroomlight");
        for (int[] p : new int[][]{{-8, 6}, {8, 6}, {-9, -1}, {9, -1}}) s.set(p[0], 4, p[1], "shroomlight");
        for (int[] p : new int[][]{{0, 7}, {-7, 3}, {6, 6}, {0, -11}}) if (m.in(p[0], -5, p[1])) s.set(p[0], -5, p[1], "shroomlight");
        m.rail(1, "mossy_stone_brick_wall");
        m.people(1, -8);
        return s;
    }

    private static void tree(Sketch s, double[][] top) {
        String wood = "oak_wood";
        double x = 0, z = -3, y = 8;
        // the trunk leans a little and divides
        s.beam(0, 7, -3, 0.6, 15, -3.4, 1.9, 1.4, wood);
        double[][] ends = {{-6, 20, -7}, {6.5, 20.5, -6}, {1, 23, -3}, {-5, 19.5, 2}, {5.5, 19, 2.5}};
        for (double[] e : ends) s.beam(0.6, 14, -3.4, e[0], e[1], e[2], 1.1, 0.6, wood);
        // the roots run down over the mound and into the ground
        for (int i = 0; i < 9; i++) {
            double a = Math.toRadians(i * 40 + s.dice.roll(-9, 9)), px = 0, pz = -3;
            for (int k = 0; k < 17; k++) {
                px += Math.sin(a);
                pz += Math.cos(a);
                a += s.dice.roll(-0.28, 0.28);
                int ix = (int) Math.round(px), iz = (int) Math.round(pz);
                if (Math.abs(ix) > 17 || Math.abs(iz) > 17 || Math.abs(ix) < 4 && iz > 9) break;
                int h = (int) top[ix + 18][iz + 18] + 1;
                if (h < 0) break;
                String along = Math.abs(Math.sin(a)) > Math.abs(Math.cos(a)) ? "x" : "z";
                s.set(ix, h, iz, wood + "[axis=" + along + "]");
                s.set(ix, h - 1, iz, wood + "[axis=" + along + "]");
                if (k < 5) s.put(ix, h + 1, iz, wood + "[axis=y]");
            }
        }
        for (int i = 0; i < ends.length; i++) {
            double[] e = ends[i];
            double r = i == 2 ? 5.4 : 4.6;
            for (int a = -6; a <= 6; a++) for (int b = -4; b <= 4; b++) for (int c = -6; c <= 6; c++) {
                double q = Pen.sq(a / r) + Pen.sq(b / (r * 0.62)) + Pen.sq(c / r);
                if (q > 1.05 - s.noise((e[0] + a) * 0.7, (e[1] + b) * 0.7, (e[2] + c) * 0.7) * 0.5) continue;
                s.put((int) Math.round(e[0] + a), (int) Math.round(e[1] + b), (int) Math.round(e[2] + c), (s.noise((e[0] + a) * 0.5 + 40, b, (e[2] + c) * 0.5) > 0.62 ? "flowering_azalea_leaves" : "oak_leaves") + "[persistent=true]");
            }
        }
    }

    /** A pit with straight walls, and in it a building of one piece that was never built: the rock around it was taken away. Its roof is where the ground is. */
    public static Sketch earth(long seed) {
        Sketch s = new Sketch(18, 13, 8, seed);
        Mason m = new Mason(s, "earth");
        String[] strata = {"packed_mud", "mud_bricks", "terracotta", "brown_terracotta", "terracotta", "packed_mud", "orange_terracotta", "terracotta", "brown_terracotta", "mud_bricks", "packed_mud", "terracotta", "red_terracotta", "terracotta", "mud_bricks", "packed_mud", "terracotta"};
        Sketch.Paint layers = (x, y, z) -> strata[Math.floorMod(y + 13 + (int) Math.round(s.noise(x * 0.12, 0, z * 0.12) * 1.6), strata.length)];
        s.box(-18, -13, -18, 18, 0, 18, layers);
        // the air of the pit: what lies over it is taken away too
        s.box(-16, 1, -16, 16, 7, 16, Sketch.AIR);
        s.box(-15, -10, -15, 15, 0, 15, Sketch.AIR);
        s.box(-15, -11, -15, 15, -11, 15, s.mix("packed_mud", "mud_bricks", "coarse_dirt", "packed_mud"));
        for (int x = -15; x <= 15; x++) for (int z = -15; z <= 15; z++) if (Math.max(Math.abs(x), Math.abs(z)) == 15) {
            // buttresses along the walls, and a cornice
            if (Math.floorMod(x + z, 6) == 3) s.box(x, -10, z, x, -1, z, "mud_bricks");
            s.set(x, 0, z, "cut_red_sandstone");
        }
        for (int k = -16; k <= 16; k++) for (int side : new int[]{-16, 16}) {
            s.set(k, 0, side, "mud_bricks");
            s.set(side, 0, k, "mud_bricks");
            s.set(k, 1, side, Math.floorMod(k, 4) == 0 ? "mud_bricks" : "mud_brick_wall");
            s.set(side, 1, k, Math.floorMod(k, 4) == 0 ? "mud_bricks" : "mud_brick_wall");
        }
        // the monolith
        int front = 9;
        s.box(-9, -11, -11, 9, 1, front, layers);
        for (int x : new int[]{-9, -5, 5, 9}) s.box(x, -10, front + 1, x, 0, front + 1, "cut_red_sandstone");
        for (int z : new int[]{-11, -6, -1, 4, 9}) for (int side : new int[]{-10, 10}) s.box(side, -10, z, side, 0, z, "cut_red_sandstone");
        for (int x : new int[]{-9, -4, 0, 4, 9}) s.box(x, -10, -12, x, 0, -12, "cut_red_sandstone");
        s.box(-10, 1, -12, 10, 1, front + 1, "smooth_red_sandstone");
        // blind windows
        for (int z : new int[]{-9, -4, 1, 6}) for (int side : new int[]{-9, 9}) for (int y : new int[]{-8, -3}) s.box(side, y, z, side, y + 2, z + 1, "brown_terracotta");
        for (int x : new int[]{-7, 6}) s.box(x, -4, front, x + 1, -1, front, "brown_terracotta");
        // squares in squares on the roof, that one sees from far away
        for (int x = -10; x <= 10; x++) for (int z = -12; z <= front + 1; z++) {
            int q = Math.max(Math.abs(x), Math.abs(z + 1));
            if (q == 9 || q == 6 || q == 3) s.set(x, 2, z, q == 6 ? "cut_red_sandstone_slab[type=bottom]" : "cut_red_sandstone");
            if (Math.abs(x) == 9 && Math.abs(z + 1) == 9) s.box(x, 3, z, x, 4, z, "mud_brick_wall");
        }
        s.set(0, 2, -1, m.carved);
        // steps down along the south side, from the east
        for (int i = 0; i < 11; i++) for (int w = 14; w <= 15; w++) {
            int x = 12 - i;
            s.box(x, -10, w, x, -1 - i, w, layers);
            s.set(x, -i, w, "mud_brick_stairs[facing=east]");
            for (int k = 1; k <= 4; k++) s.set(x, -i + k, w, Sketch.AIR);
        }
        s.box(13, -10, 14, 15, 0, 15, "mud_bricks");
        s.box(13, 1, 14, 16, 4, 15, Sketch.AIR);
        for (int w = 14; w <= 15; w++) s.set(16, 0, w, "mud_bricks");
        s.box(13, 0, 13, 15, 0, 13, "mud_bricks");
        s.box(13, 1, 13, 15, 1, 13, "mud_brick_wall");
        m.room(-7, -10, -9, 7, -6, 7);
        m.room(-7, -4, -9, 7, 0, 7);
        m.flight(6, -10, 2, 3, 6, 2, "mud_brick_stairs");
        m.room(-1, -10, 8, 1, -8, 8);
        m.close();
        m.wall(-7, -10, 2, -3, -6, 2);
        m.wall(3, -10, 2, 5, -6, 2);
        m.wall(-2, -10, 2, 2, -6, 2);
        m.wall(-3, -10, 3, -3, -6, 7);
        m.wall(3, -10, 3, 3, -6, 7);
        m.wall(-2, -10, -4, -7, -6, -4);
        m.wall(4, -10, -9, 4, -6, 1);
        m.door(-3, -10, 4, -3, -8, 5);
        m.door(3, -10, 4, 3, -8, 5);
        m.door(-6, -10, 2, -5, -8, 2);
        m.door(-1, -10, -4, -3, -8, -4);
        m.door(4, -10, -7, 4, -8, -6);
        s.box(-1, -10, 9, 1, -8, 9, Sketch.AIR);
        s.box(-2, -10, 10, -2, -6, 10, "smooth_red_sandstone");
        s.box(2, -10, 10, 2, -6, 10, "smooth_red_sandstone");
        s.box(-2, -6, 10, 2, -6, 10, "smooth_red_sandstone");
        s.set(0, -7, 9, m.carved);
        m.gate(0, -10, 9);
        for (int x : new int[]{-4, 4}) for (int z : new int[]{-6, -1, 4}) m.pillar(x, -4, z, m.carved, "cut_red_sandstone");
        m.forge(0, -4, -5);
        m.rail(-4, "mud_brick_wall");
        m.hang(-10, 5, 1, "iron_chain[axis=y]", "lantern[hanging=true]");
        m.hang(-4, 6, 1, "iron_chain[axis=y]", "lantern[hanging=true]");
        m.people(-10, -4);
        return s;
    }

    /** A white hall on arches with a steep roof, high over the hills; one goes up inside of the tower in front of it, and long streamers show where the wind goes. */
    public static Sketch wind(long seed) {
        Sketch s = new Sketch(18, 5, 33, seed);
        Mason m = new Mason(s, "wind");
        Sketch.Paint white = s.mix("calcite", "polished_diorite", "calcite", "diorite", "calcite");
        // the arches
        for (int x : new int[]{-7, 7}) for (int z : new int[]{-14, -5, 4}) {
            s.box(x - 1, -5, z - 1, x + 1, 13, z + 1, white);
            s.box(x - 1, 9, z - 1, x + 1, 9, z + 1, "polished_diorite");
        }
        for (int x = -8; x <= 8; x++) for (int z = -15; z <= 5; z++) for (int y = 5; y <= 13; y++) {
            if (Math.abs(x) >= 6 && y > 8 && z > -14 && z < 4) {
                int c = z < -5 ? -10 : -1;
                if (Pen.sq((z + (c == -10 ? 9.5 : 0.5)) / 3.7) + Pen.sq((y - 8) / 4.6) > 1) s.put(x, y, z, white.at(x, y, z));
            }
            if ((Math.abs(z + 14) <= 1 || Math.abs(z + 5) <= 1 || Math.abs(z - 4) <= 1) && y > 7 && Pen.sq(x / 6.2) + Pen.sq((y - 7) / 5.4) > 1) s.put(x, y, z, white.at(x, y, z));
        }
        s.box(-9, 13, -16, 9, 13, 6, "polished_diorite");
        s.box(-8, 14, -15, 8, 20, 5, white);
        for (int z = -15; z <= 5; z += 5) for (int side : new int[]{-9, 9}) {
            s.box(side, 14, z, side, 19, z, "quartz_pillar[axis=y]");
            s.set(side, 20, z, "chiseled_quartz_block");
        }
        // the roof
        for (int z = -16; z <= 6; z++) for (int x = -10; x <= 10; x++) {
            int y = 30 - Math.abs(x);
            if (y < 20) continue;
            if (z > -16 && z < 6) for (int k = 20; k < y; k++) if (Math.abs(x) <= 8) s.set(x, k, z, white.at(x, k, z));
            s.set(x, y, z, x == 0 ? "deepslate_tiles" : "deepslate_tile_stairs[facing=" + (x < 0 ? "east" : "west") + "]");
            s.set(x, y - 1, z, "deepslate_tiles");
        }
        // the tower with the stair
        s.box(-4, -5, 7, 4, 21, 15, white);
        for (int x : new int[]{-4, 4}) for (int z : new int[]{7, 15}) s.box(x, 0, z, x, 21, z, "polished_diorite");
        for (int y : new int[]{0, 9, 21}) s.walls(-5, y, 6, 5, y, 16, Sketch.plain("polished_diorite"));
        for (int k = 0; k <= 6; k++) for (int x = -5 + k; x <= 5 - k; x++) for (int z = 6 + k; z <= 16 - k; z++) {
            boolean edge = Math.max(Math.abs(x), Math.abs(z - 11)) == 5 - k;
            if (k < 6) for (int h = 0; h < 2; h++) s.set(x, 22 + k * 2 + h, z, edge && h == 1 ? "deepslate_tiles" : "deepslate_tiles");
        }
        s.box(0, 32, 11, 0, 33, 11, "lightning_rod[facing=up]");
        m.room(-3, 1, 8, 3, 18, 14);
        m.room(-6, 14, -13, 6, 18, 3);
        for (int y = 20; y <= 26; y++) m.room(-Math.min(6, 27 - y), y, -13, Math.min(6, 27 - y), y, 3);
        m.room(-1, 14, 4, 1, 16, 7);
        m.flight(-4, 14, -11, 0, 6, 2, "diorite_stairs");
        m.close();
        for (int z = 16; z <= 17; z++) s.box(-1, 1, z, 1, 3, z, Sketch.AIR);
        s.box(-2, 0, 16, 2, 0, 18, m.floor);
        for (int k = -1; k <= 1; k++) s.set(k, 0, 18, "diorite_stairs[facing=north]");
        for (int side : new int[]{-2, 2}) s.box(side, 1, 16, side, 4, 16, "quartz_pillar[axis=y]");
        s.box(-2, 5, 16, 2, 5, 16, "chiseled_quartz_block");
        m.gate(0, 1, 15);
        helix(s, m, 0, 11, 3, 14, "polished_diorite", "polished_diorite_slab[type=bottom]");
        m.door(-1, 14, 4, 1, 16, 7);
        m.way(0, 14, 8);
        // windows that nobody falls out of
        for (int z : new int[]{-11, -7, -3, 1}) for (int side : new int[]{-8, -7, 7, 8}) s.box(side, 15, z, side, 17, z + 1, m.bars);
        for (int x : new int[]{-3, 2}) for (int z : new int[]{-15, -14}) s.box(x, 15, z, x + 1, 17, z, m.bars);
        for (int y : new int[]{5, 12, 17}) for (int side : new int[]{-4, 4}) s.box(side, y, 11, side, y + 1, 11, m.bars);
        m.wall(-6, 14, -4, -3, 18, -4);
        m.wall(3, 14, -4, 6, 18, -4);
        m.wall(-2, 17, -4, 2, 18, -4);
        for (int z : new int[]{-9, 0}) for (int x : new int[]{-3, 3}) if (!(x == -3 && z == -9)) m.pillar(x, 14, z, m.carved, "quartz_pillar[axis=y]");
        m.forge(0, 20, -1);
        m.rail(20, "diorite_wall");
        m.hang(14, 5, 1, "iron_chain[axis=y]", "lantern[hanging=true]");
        for (int z : new int[]{-10, 2}) {
            s.set(0, 26, z, "iron_chain[axis=y]");
            s.set(0, 25, z, "lantern[hanging=true]");
        }
        // bells under the arches, and streamers
        for (int z : new int[]{-10, -1}) for (int side : new int[]{-7, 7}) s.set(side, s.open(side, 12, z) ? 12 : 11, z, "bell[attachment=ceiling]");
        for (int[] p : new int[][]{{-9, -16}, {9, -16}, {-5, 16}, {5, 16}}) streamer(s, p[0], p[1] < 0 ? 14 : 22, p[1]);
        m.people(14, 20);
        return s;
    }

    private static void streamer(Sketch s, int x, int y, int z) {
        for (int k = 0; k < 9; k++) s.set(x, y + k, z, k == 0 ? "polished_diorite" : "spruce_fence");
        for (int i = 1; i <= 7; i++) {
            int h = y + 8 + (int) Math.round(Math.sin(i * 0.9 + z) * 0.8) - i / 4;
            String wool = i % 3 == 0 ? "light_blue_wool" : "white_wool";
            s.put(x + i, h, z, wool);
            if (i < 5) s.put(x + i, h - 1, z, wool);
        }
    }

    /** a square stair around a post, in steps of half a block, with a floor where it ends */
    private static void helix(Sketch s, Mason m, int cx, int cz, int r, int up, String full, String slab) {
        // counted along the square: from the south, by the east, round
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) <= 1) {
                for (int y = 1; y < 19; y++) s.set(cx + x, y, cz + z, m.wall.at(cx + x, y, cz + z));
                continue;
            }
            double a = (Mason.angle(x, z) + 360 - 28) % 360;
            for (int k = 0; k < 2; k++) {
                double t = (a + k * 360) / 512;
                if (t > 1.0) continue;
                int half = 2 + (int) Math.round(t * (up - 1) * 2);
                boolean whole = half % 2 == 0;
                int y = half / 2;
                if (y - 1 < 1 && whole) continue;
                s.set(cx + x, whole ? y - 1 : y, cz + z, whole ? full : slab);
                if (!whole && y > 1) s.set(cx + x, y - 1, cz + z, full);
                m.way(cx + x, y, cz + z);
            }
        }
    }

    /** A dark sphere on a drum, with stars on it and two rings about it that nothing holds. */
    public static Sketch arcane(long seed) {
        Sketch s = new Sketch(19, 6, 31, seed);
        Mason m = new Mason(s, "arcane");
        Sketch.Paint dark = s.mix("obsidian", "blackstone", "obsidian", "crying_obsidian", "obsidian", "blackstone");
        double cy = 12;
        for (int y = -6; y <= 3; y++) {
            double r = y < 0 ? 9.5 + y * 0.6 : y == 0 ? 11 : 10 - y * 0.9;
            s.drum(0, 0, 0, r, y, y, y == 0 ? Sketch.plain("purpur_block") : s.mix("end_stone_bricks", "purpur_block", "end_stone_bricks"));
        }
        s.ball(0, cy, 0, 11.4, 11.4, 11.4, 0, dark);
        for (int i = 0; i < 46; i++) {
            // spread evenly over the sphere
            double h = 1 - (i + 0.5) / 23, a = i * 2.39996, q = Math.sqrt(Math.max(0, 1 - h * h));
            int x = (int) Math.round(Math.sin(a) * q * 11), y = (int) Math.round(cy + h * 11), z = (int) Math.round(Math.cos(a) * q * 11);
            if (!s.open(x, y, z) && s.dice.roll() < 0.75) s.set(x, y, z, s.dice.one(3) ? "pearlescent_froglight[axis=y]" : "amethyst_block");
        }
        // they cross at the sides: the lower one leaves room over the steps, the other one goes into the ground behind
        for (int k = 0; k < 2; k++) for (double a = 0; a < Math.PI * 2; a += 0.012) for (double w = 0; w < 1.5; w += 0.5) {
            double r = (k == 0 ? 14 : 17) + w, tilt = Math.toRadians(k == 0 ? -13 : 47), px = Math.sin(a) * r, pz = Math.cos(a) * r;
            int x = (int) Math.round(px), z = (int) Math.round(pz * Math.cos(tilt)), h = (int) Math.round(cy + pz * Math.sin(tilt));
            boolean node = Math.floorMod((int) Math.round(a * 12 / Math.PI), 4) == 0;
            if (h > 0) s.put(x, h, z, k == 0 ? node ? "purpur_pillar[axis=y]" : "purpur_block" : node ? "pearlescent_froglight[axis=y]" : "amethyst_block");
        }
        s.box(-3, 5, 9, 3, 9, 11, "purpur_block");
        s.box(-1, 5, 11, 1, 7, 11, Sketch.AIR);
        m.room(5, 9, (x, z) -> Math.hypot(x, z) < 7.6);
        for (int y = 11; y <= 20; y++) {
            int h = y;
            m.room(y, y, (x, z) -> Pen.sq(x) + Pen.sq(h - cy) + Pen.sq(z) < 92);
        }
        for (int y = 6; y <= 9; y++) {
            int h = y;
            m.room(y, y, (x, z) -> Pen.sq(x) + Pen.sq(h - cy) + Pen.sq(z) < 92);
        }
        m.flight(3, 5, -5, 2, 6, 2, "purpur_stairs");
        m.room(-1, 5, 8, 1, 7, 9);
        m.close();
        // steps up to the gate, with low walls: around there is nothing
        for (int z = 11; z <= 18; z++) {
            int y = Math.min(4, 18 - z + 0);
            s.box(-2, Math.max(-4, -2 - (z > 14 ? 0 : 2)), z, 2, y - 1, z, "end_stone_bricks");
            for (int x = -1; x <= 1; x++) s.set(x, y, z, z > 14 ? "purpur_stairs[facing=north]" : "purpur_block");
            for (int side : new int[]{-2, 2}) {
                s.set(side, y, z, "end_stone_bricks");
                s.set(side, y + 1, z, "end_stone_brick_wall");
            }
            s.box(-1, y + 1, z, 1, y + 4, z, Sketch.AIR);
        }
        for (int side : new int[]{-2, 2}) for (int z : new int[]{18, 14}) s.set(side, z == 18 ? 2 : 6, z, "end_rod[facing=up]");
        s.set(0, 8, 11, "end_rod[facing=south]");
        m.gate(0, 5, 10);
        m.ring(4.6, 5, 9, 90, 270);
        m.spoke(0, 0, 0, 5, 9, 0, 0);
        for (double a : new double[]{50, 130, 230, 310}) m.spoke(a, 5.2, 9.6, 5, 9, 6, 8.4);
        m.forge(0, 11, 4);
        for (int[] p : new int[][]{{6, 3}, {-6, 3}, {6, -3}, {-6, -3}}) {
            for (int y = 11; y <= 14; y++) s.set(p[0], y, p[1], y == 11 ? m.carved : "purpur_pillar[axis=y]");
            s.set(p[0], 15, p[1], "end_rod[facing=up]");
        }
        // the sky inside: a small one of the same
        for (double a = 0; a < Math.PI * 2; a += 0.05) s.put((int) Math.round(Math.sin(a) * 4), (int) Math.round(17 + Math.cos(a) * 1.2), (int) Math.round(Math.cos(a) * 4), "amethyst_block");
        s.box(-1, 16, -1, 1, 18, 1, "obsidian");
        for (int[] p : new int[][]{{0, 19, 0}, {0, 15, 0}, {2, 17, 0}, {-2, 17, 0}, {0, 17, 2}, {0, 17, -2}}) s.set(p[0], p[1], p[2], "pearlescent_froglight[axis=y]");
        for (int[] p : new int[][]{{0, -7}, {6, 0}, {-6, 0}, {3, 6}, {-3, 6}, {0, -2}, {2, 2}}) if (m.in(p[0], 9, p[1]) && s.open(p[0], 9, p[1])) s.set(p[0], 9, p[1], "end_rod[facing=down]");
        m.rail(11, "end_stone_brick_wall");
        m.people(5, 11);
        return s;
    }
}
