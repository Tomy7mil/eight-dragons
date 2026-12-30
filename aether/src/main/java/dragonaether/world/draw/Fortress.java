package dragonaether.world.draw;

import static dragonaether.world.draw.Places.slab;
import static dragonaether.world.draw.Places.stairs;

/** The twin of the fortress of the Nether: bridges on high arches that meet at a keep. Ice blazes breathe on two of its ends, frost wart grows at the third, and the dead walk between them. */
final class Fortress {
    private static final String BRICK = "aether_bricks", FENCE = "aether_brick_fence";
    /** where the ends of the bridges begin */
    private static final int END = 45;

    private final Sketch s;
    private final Sketch.Paint wall, floor;

    private Fortress(Sketch s) {
        this.s = s;
        this.wall = s.mix(BRICK, BRICK, BRICK, "cracked_aether_bricks");
        this.floor = s.mix(BRICK, BRICK, "cracked_aether_bricks", BRICK, BRICK);
    }

    static void draw(Sketch s) {
        Fortress f = new Fortress(s);
        // which end is which changes from one fortress to the next
        int turn = s.dice.below(4);
        for (int side = 0; side < 4; side++) f.bridge(side, 9, END + 1, s.dice.one(2));
        f.keep();
        for (int side = 0; side < 4; side++) switch (side + turn & 3) {
            case 0, 2 -> f.cage(side);
            case 1 -> f.garden(side);
            default -> f.tower(side);
        }
    }

    /** from a place along a bridge to a place in the drawing; side 0 goes to the south, 1 to the east */
    private int x(int side, int along, int across) {
        return side == 0 ? across : side == 1 ? along : side == 2 ? -across : -along;
    }

    private int z(int side, int along, int across) {
        return side == 0 ? along : side == 1 ? -across : side == 2 ? -along : across;
    }

    private void at(int side, int along, int y, int across, String block) {
        this.s.set(this.x(side, along, across), y, this.z(side, along, across), block);
    }

    private String wall(int side, int along, int y, int across) {
        return this.wall.at(this.x(side, along, across), y, this.z(side, along, across));
    }

    private void mark(int side, int along, int y, int across, String what) {
        this.s.mark(this.x(side, along, across), y, this.z(side, along, across), what);
    }

    /** a direction as it is seen from the bridge: 0 away from the keep, 1 towards positive across, 2 back, 3 towards negative across */
    private String look(int side, int way) {
        int dx = this.x(side, way == 0 ? 1 : way == 2 ? -1 : 0, way == 1 ? 1 : way == 3 ? -1 : 0), dz = this.z(side, way == 0 ? 1 : way == 2 ? -1 : 0, way == 1 ? 1 : way == 3 ? -1 : 0);
        return dx > 0 ? "east" : dx < 0 ? "west" : dz > 0 ? "south" : "north";
    }

    /** a stair whose high side is towards the middle of the bridge, or towards its rim */
    private String lean(int side, int across, boolean in, boolean hanging) {
        return stairs("aether_brick", this.look(side, across > 0 == in ? 3 : 1), hanging);
    }

    private void bridge(int side, int from, int to, boolean covered) {
        for (int a = from; a <= to; a++) for (int c = -3; c <= 3; c++) {
            boolean post = (a - from) % 8 == 4, rim = Math.abs(c) == 3;
            this.at(side, a, 0, c, this.floor.at(this.x(side, a, c), 0, this.z(side, a, c)));
            this.at(side, a, -1, c, rim ? this.lean(side, c, true, true) : BRICK);
            for (int y = 1; y <= 5; y++) this.at(side, a, y, c, Sketch.AIR);
            if (rim) {
                this.at(side, a, 1, c, BRICK);
                if (covered) {
                    for (int y = 2; y <= 4; y++) this.at(side, a, y, c, (a - from) % 4 == 2 && y < 4 ? FENCE : this.wall(side, a, y, c));
                    this.at(side, a, 5, c, this.lean(side, c, true, false));
                } else {
                    this.at(side, a, 2, c, post ? "aether_brick_wall" : FENCE);
                    if (post) this.at(side, a, 3, c, "aether_lantern");
                }
            } else if (covered) {
                this.at(side, a, 5, c, BRICK);
                if (Math.abs(c) == 2) this.at(side, a, 4, c, this.lean(side, c, false, true));
                if (c == 0) this.at(side, a, 6, c, slab("azure_aether_brick", false));
                if (c == 0 && post) this.at(side, a, 4, c, "aether_lantern[hanging=true]");
            }
        }
        // legs that go down as far as they must, and bows between them
        for (int a = from + 4; a + 2 < to; a += 12) for (int c = -2; c <= 2; c++) {
            for (int d = 0; d <= 2; d++) for (int y = -14; y <= -2; y++) this.at(side, a + d, y, c, this.wall(side, a + d, y, c));
            for (int b = 1; b <= 5; b++) for (int e : new int[]{a - b, a + 2 + b}) if (e > from && e <= to) for (int y = -2; y >= -8 + (int) Math.round(7 - 7 * Math.sqrt(1 - Pen.sq((b) / 5.5))) + b / 2; y--) this.at(side, e, y, c, BRICK);
        }
        for (int i = 0; i < 2; i++) this.mark(side, this.s.dice.between(from + 4, to - 4), 1, 0, "mob:hoar_skeleton");
        if (covered) this.mark(side, to - 5, 1, 2, "chest:fortress");
    }

    /** The middle: a hall on strong legs, open on four sides, with a gallery and a roof that ends in a needle. */
    private void keep() {
        Sketch s = this.s;
        s.box(-9, 1, -9, 9, 13, 9, Sketch.plain(Sketch.AIR));
        s.box(-9, -2, -9, 9, 0, 9, this.floor);
        s.walls(-9, 1, -9, 9, 12, 9, this.wall);
        for (int side = 0; side < 4; side++) {
            for (int c = -2; c <= 2; c++) for (int y = 1; y <= 5; y++) this.at(side, 9, y, c, Sketch.AIR);
            for (int c : new int[]{-2, 2}) this.at(side, 9, 5, c, this.lean(side, c, false, true));
            // windows with bars, and the sundial over each door
            for (int c : new int[]{-6, 6}) for (int y = 2; y <= 4; y++) this.at(side, 9, y, c, FENCE);
            for (int c : new int[]{-6, -3, 0, 3, 6}) for (int y = 9; y <= 11; y++) this.at(side, 9, y, c, y == 11 ? "azure_aether_bricks" : FENCE);
            this.at(side, 9, 6, 0, "chiseled_aether_bricks");
            for (int c = -9; c <= 9; c++) {
                if (Math.abs(c) > 3) this.at(side, 10, 0, c, stairs("aether_brick", this.look(side, 2), true));
                this.at(side, 10, 12, c, stairs("aether_brick", this.look(side, 2), true));
                if (Math.abs(c) % 9 != 0 && Math.abs(c) % 3 == 0 && Math.abs(c) > 3) for (int y = 1; y <= 11; y++) this.at(side, 10, y, c, y == 1 || y == 11 ? BRICK : "aether_brick_wall");
            }
        }
        // a gallery all around, and two flights of steps up to it
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
            int d = Math.max(Math.abs(x), Math.abs(z));
            if (d >= 6) s.set(x, 7, z, d == 6 ? "azure_aether_bricks" : this.floor.at(x, 7, z));
            if (d == 6) s.set(x, 8, z, FENCE);
        }
        for (int way = -1; way <= 1; way += 2) {
            for (int k = 0; k < 7; k++) for (int c = 7; c <= 8; c++) {
                int x = way * (4 - k), z = way * c;
                for (int y = 1; y <= 7; y++) s.set(x, y, z, y < 1 + k ? BRICK : y == 1 + k ? stairs("aether_brick", way > 0 ? "west" : "east", false) : Sketch.AIR);
            }
            for (int c = 7; c <= 8; c++) s.set(way * -3, 7, way * c, this.floor.at(way * -3, 7, way * c));
            s.set(way * 5, 8, way * 7, FENCE);
            s.set(way * 5, 8, way * 8, FENCE);
            for (int k = -4; k <= 4; k++) if (k * way > -3) s.set(k, 8, way * 6, FENCE);
        }
        // pillars, and in the middle a fire that is cold
        for (int px : new int[]{-5, 5}) for (int pz : new int[]{-5, 5}) {
            s.box(px, 1, pz, px, 5, pz, "sky_basalt_pillar[axis=y]");
            s.set(px, 6, pz, "chiseled_sky_basalt");
        }
        s.drum(0, 0, 0, 2.2, 0, 0, Sketch.plain("azure_aether_bricks"));
        s.drum(0, 0, 0.9, 1.6, 1, 1, Sketch.plain(slab("azure_aether_brick", false)));
        s.set(0, 0, 0, "aetherrack");
        s.set(0, 1, 0, "white_fire");
        for (int x : new int[]{-2, 2}) for (int z : new int[]{-2, 2}) {
            s.set(x, 13, z, BRICK);
            for (int y = 9; y <= 12; y++) s.set(x, y, z, y == 9 ? "aether_lantern[hanging=true]" : "minecraft:iron_chain");
        }
        // the roof: steps up to a needle with a star
        for (int k = 0; k <= 9; k++) {
            int r = 9 - k;
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
                String way = Math.abs(x) > Math.abs(z) ? x > 0 ? "west" : "east" : z > 0 ? "north" : "south";
                s.set(x, 13 + k, z, BRICK);
                s.set(x, 14 + k, z, Math.abs(x) == Math.abs(z) ? "azure_aether_bricks" : stairs("azure_aether_brick", way, false));
            }
        }
        for (int y = 24; y <= 30; y++) s.set(0, y, 0, y == 28 ? "starstone" : "aether_brick_wall");
        // little towers on the corners, whose feet are the legs of the whole
        for (int cx = -9; cx <= 9; cx += 18) for (int cz = -9; cz <= 9; cz += 18) {
            s.drum(cx, cz, 0, 2.2, -14, 15, (x, y, z) -> Math.abs(x) < 9 && Math.abs(z) < 9 && y > 0 && y < 13 ? s.get(x, y, z) : this.wall.at(x, y, z));
            for (int k = 0; k <= 3; k++) s.drum(cx, cz, 0, 2.2 - k * 0.7, 16 + k, 16 + k, Sketch.plain(k == 3 ? "aether_brick_wall" : "azure_aether_bricks"));
            s.set(cx, 20, cz, "aether_lantern");
        }
        s.mark(-7, 8, 0, "chest:fortress");
        s.mark(7, 8, 0, "chest:fortress");
        for (int i = 0; i < 4; i++) s.mark(s.dice.between(-4, 4), 1, s.dice.of(-4, 4), "mob:hoar_skeleton");
        s.mark(-7, 8, 4, "mob:hoar_skeleton");
    }

    private void platform(int side, int from, int half) {
        for (int a = from; a <= from + half * 2; a++) for (int c = -half; c <= half; c++) {
            boolean rim = Math.abs(c) == half || a == from + half * 2 || a == from && Math.abs(c) > 2;
            for (int y = 1; y <= 8; y++) this.at(side, a, y, c, Sketch.AIR);
            this.at(side, a, 0, c, this.floor.at(this.x(side, a, c), 0, this.z(side, a, c)));
            this.at(side, a, -1, c, rim ? Math.abs(c) == half ? this.lean(side, c, true, true) : stairs("aether_brick", this.look(side, a == from ? 0 : 2), true) : BRICK);
            if (rim) this.at(side, a, 1, c, BRICK);
            if (rim) this.at(side, a, 2, c, FENCE);
            // it narrows below like the root of a tooth
            double r = Math.max(Math.abs(a - from - half), Math.abs(c)) * 0.6 + Math.hypot(a - from - half, c) * 0.4;
            for (int y = -2; y >= -14; y--) if (r < Math.max(2.6, half + 0.6 + y * 0.55)) this.at(side, a, y, c, this.wall(side, a, y, c));
        }
    }

    /** Where the ice blazes come from: one step up to a cage in a ring of fence. */
    private void cage(int side) {
        int half = 5, mid = END + half;
        this.platform(side, END, half);
        for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) {
            boolean rim = Math.max(Math.abs(a), Math.abs(c)) == 2;
            this.at(side, mid + a, 1, c, rim ? "azure_aether_bricks" : BRICK);
            if (rim) this.at(side, mid + a, 2, c, Math.abs(a) == Math.abs(c) ? "aether_brick_wall" : a == -2 && c == 0 ? Sketch.AIR : FENCE);
            if (rim && Math.abs(a) == Math.abs(c)) this.at(side, mid + a, 3, c, "aether_lantern");
        }
        this.at(side, mid - 3, 1, 0, stairs("aether_brick", this.look(side, 0), false));
        this.mark(side, mid, 2, 0, "cage:ice_blaze");
    }

    /** A small hall with sand of the animas on both sides, in which the wart grows. */
    private void garden(int side) {
        int half = 6;
        this.platform(side, END, half);
        for (int a = 0; a <= half * 2; a++) for (int c = -half; c <= half; c++) {
            boolean ends = a == half * 2 || a == 0, rim = Math.abs(c) == half || ends, corner = ends && Math.abs(c) == half;
            if (rim) {
                for (int y = 1; y <= 6; y++) this.at(side, END + a, y, c, a == 0 && Math.abs(c) < 2 && y < 5 ? Sketch.AIR : y > 1 && y < 5 && !corner && Math.floorMod(a + c, 3) == 0 ? FENCE : this.wall(side, END + a, y, c));
                this.at(side, END + a, 7, c, corner ? "aether_brick_wall" : slab("azure_aether_brick", false));
                continue;
            }
            this.at(side, END + a, 7, c, (a + c) % 4 == 0 ? FENCE : BRICK);
            if (Math.abs(c) < 2) continue;
            boolean edge = Math.abs(c) == 2 || a == 1 || a == half * 2 - 1;
            this.at(side, END + a, 1, c, edge ? BRICK : "anima_sand");
            if (!edge && this.s.dice.below(5) > 0) this.at(side, END + a, 2, c, "frost_wart[age=" + this.s.dice.below(4) + "]");
        }
        for (int a : new int[]{3, 9}) this.at(side, END + a, 6, 0, "aether_lantern[hanging=true]");
        this.mark(side, END + half * 2 - 1, 1, 0, "chest:fortress");
    }

    /** A tower with steps that wind up, and at its top what is worth guarding. */
    private void tower(int side) {
        int half = 5, mid = END + half, high = 15;
        this.platform(side, END, half);
        for (int y = 1; y < high; y++) for (int a = -4; a <= 4; a++) for (int c = -4; c <= 4; c++) {
            boolean rim = Math.max(Math.abs(a), Math.abs(c)) == 4, corner = Math.abs(a) == 4 && Math.abs(c) == 4;
            this.at(side, mid + a, y, c, rim ? y % 5 == 3 && (a == 0 || c == 0) ? FENCE : corner ? "azure_aether_bricks" : this.wall(side, mid + a, y, c) : Math.abs(a) < 2 && Math.abs(c) < 2 ? BRICK : Sketch.AIR);
        }
        for (int c = -1; c <= 1; c++) for (int y = 1; y <= 3; y++) this.at(side, mid - 4, y, c, Sketch.AIR);
        for (int a = -5; a <= 5; a++) for (int c = -5; c <= 5; c++) {
            boolean rim = Math.max(Math.abs(a), Math.abs(c)) == 5;
            // room to stand, also where the tower ends inside of the rock
            for (int up = 1; up <= 6; up++) this.at(side, mid + a, high + up, c, Sketch.AIR);
            this.at(side, mid + a, high, c, this.floor.at(this.x(side, mid + a, c), high, this.z(side, mid + a, c)));
            if (!rim) continue;
            this.at(side, mid + a, high - 1, c, Math.abs(c) == 5 ? this.lean(side, c, true, true) : stairs("aether_brick", this.look(side, a > 0 ? 2 : 0), true));
            this.at(side, mid + a, high + 1, c, Math.floorMod(a + c, 2) == 0 ? BRICK : slab("aether_brick", false));
        }
        // round the core, half a block at a time, two wide
        int[][] ring = {{-2, 0}, {-2, -1}, {-2, -2}, {-1, -2}, {0, -2}, {1, -2}, {2, -2}, {2, -1}, {2, 0}, {2, 1}, {2, 2}, {1, 2}, {0, 2}, {-1, 2}, {-2, 2}, {-2, 1}};
        for (int k = 0; k <= high * 2 - 1; k++) {
            int[] q = ring[(k + 1) % ring.length];
            int y = 1 + k / 2;
            for (int[] p : new int[][]{q, {q[0] + Integer.signum(q[0] / 2), q[1]}, {q[0], q[1] + Integer.signum(q[1] / 2)}, {q[0] + Integer.signum(q[0] / 2), q[1] + Integer.signum(q[1] / 2)}}) {
                this.at(side, mid + p[0], y, p[1], slab("aether_brick", k % 2 == 1));
                for (int up = 1; up <= 3; up++) if (y + up <= high) this.at(side, mid + p[0], y + up, p[1], Sketch.AIR);
            }
        }
        this.mark(side, mid + 3, high + 1, 3, "chest:fortress_tower");
        for (int c : new int[]{-3, 3}) this.at(side, mid + 4, high + 1, c, "aether_lantern");
        this.mark(side, mid + 1, high + 1, 0, "mob:hoar_skeleton");
        this.mark(side, mid, high + 1, 1, "mob:hoar_skeleton");
    }
}
