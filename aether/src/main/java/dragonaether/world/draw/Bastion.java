package dragonaether.world.draw;

import static dragonaether.world.draw.Places.slab;
import static dragonaether.world.draw.Places.stairs;

/** Where the cowlings live: a round corral of whitestone with a gate, stalls along its wall, and in the middle the house of silver, whose treasure is under the eyes of the brutes. */
final class Bastion {
    private static final String STONE = "whitestone", BRICK = "polished_whitestone_bricks", SMOOTH = "polished_whitestone";
    private static final int WALL = 25;

    private final Sketch s;
    private final Sketch.Paint wall, ground;

    private Bastion(Sketch s) {
        this.s = s;
        this.wall = s.mix(BRICK, BRICK, "cracked_polished_whitestone_bricks", BRICK, STONE);
        this.ground = s.mix(STONE, STONE, "aetherrack", SMOOTH, "aetherrack");
    }

    static void draw(Sketch s) {
        Bastion b = new Bastion(s);
        b.ground();
        b.ring();
        b.house();
        b.stalls();
        b.yard();
    }

    /** level ground, with a foot that goes down into the rock, and free air over it */
    private void ground() {
        Sketch s = this.s;
        for (int x = -28; x <= 28; x++) for (int z = -28; z <= 28; z++) {
            double r = Math.hypot(x, z);
            if (r > 27.6) continue;
            int free = r < 24 ? 21 : 13;
            for (int y = 0; y <= free; y++) s.set(x, y, z, Sketch.AIR);
            s.set(x, -1, z, this.ground.at(x, -1, z));
            for (int y = -2; y >= -10; y--) if (r < 27.6 + (y + 2) * 0.8) s.set(x, y, z, y > -4 ? STONE : "aetherrack");
        }
    }

    /** The wall: twenty-four sides, a walk on top of it, buttresses like ribs, and horns over the gate. */
    private void ring() {
        Sketch s = this.s;
        for (int x = -28; x <= 28; x++) for (int z = -28; z <= 28; z++) {
            double r = Math.hypot(x, z), a = Math.atan2(z, x);
            boolean gate = Math.abs(x) <= 3 && z > 0;
            if (r > WALL - 2.4 && r <= WALL + 0.4) {
                boolean broken = s.noise(x * 0.16 + 40, 2, z * 0.16) > 0.72 && !gate;
                int high = broken ? 4 + (int) (s.noise(x * 0.5, 9, z * 0.5) * 4) : 9;
                for (int y = 0; y < high; y++) if (!gate || y > 5) s.set(x, y, z, y == 0 ? SMOOTH : y == 6 && r > WALL - 0.6 ? "silvered_whitestone" : this.wall.at(x, y, z));
                if (!broken && r > WALL - 0.6) s.set(x, 9, z, Math.floorMod((int) Math.round(a * WALL), 4) < 2 ? BRICK : slab("polished_whitestone_brick", false));
            }
            double rib = Math.abs(Math.floorMod((int) Math.round(Math.toDegrees(a) * 10), 300) - 150) / 10.0;
            if (r > WALL && r <= WALL + 2.2 && rib < 2.4 && Math.abs(x) > 4) for (int y = -1; y < 8 - (r - WALL) * 2.4; y++) s.set(x, y, z, "whitestone");
        }
        for (int x : new int[]{-5, -4, 4, 5}) for (int z = WALL - 3; z <= WALL + 1; z++) s.box(x, 0, z, x, 10, z, this.wall);
        // horns of bone that look at who comes
        for (int way = -1; way <= 1; way += 2) {
            s.beam(way * 4.5, 10.5, WALL - 0.5, way * 9, 13, WALL + 0.5, 1.1, 0.9, "minecraft:bone_block");
            s.beam(way * 9, 13, WALL + 0.5, way * 11, 18, WALL + 1.5, 0.9, 0.2, "minecraft:bone_block");
        }
        for (int x = -4; x <= 4; x++) s.set(x, 10, WALL - 1, Math.abs(x) == 4 ? "chiseled_polished_whitestone" : x == 0 ? "iceandfire:silver_block" : BRICK);
        for (int x : new int[]{-2, 2}) {
            s.set(x, 5, WALL - 1, "aether_lantern[hanging=true]");
            s.set(x, 0, WALL + 3, "polished_whitestone_wall");
            s.set(x, 1, WALL + 3, "aether_lantern");
        }
        // two ramps of steps up to the walk
        for (int way = -1; way <= 1; way += 2) for (int k = 0; k < 9; k++) for (int c = 0; c < 2; c++) {
            int x = way * (8 + k), z = (int) Math.round(Math.sqrt(Pen.sq(WALL - 3.4) - x * x)) - c;
            for (int y = 0; y < k; y++) s.set(x, y, z, STONE);
            s.set(x, k, z, stairs("whitestone", way > 0 ? "east" : "west", false));
            s.put(x, k - 1, z - 1, k > 0 ? STONE : null);
        }
        for (int i = 0; i < 4; i++) {
            double a = s.dice.roll(0, Math.PI * 2);
            int x = (int) Math.round(Math.cos(a) * (WALL - 1.6)), z = (int) Math.round(Math.sin(a) * (WALL - 1.6));
            if (s.open(x, 9, z) && !s.open(x, 8, z)) s.mark(x, 9, z, "mob:cowling_archer");
        }
    }

    /** The house of silver: three floors that grow smaller, a bridge up to the second, the treasure below. */
    private void house() {
        Sketch s = this.s;
        for (int k = 0; k < 3; k++) {
            int r = 9 - k * 2, y = k * 6;
            s.walls(-r, y, -r, r, y + 5, r, this.wall);
            s.box(-r, y + 5, -r, r, y + 5, r, Sketch.plain(SMOOTH));
            for (int i = -r; i <= r; i += r * 2) for (int j = -r; j <= r; j += r * 2) s.box(i, y, j, i, y + 6, j, "ice_column[axis=y]");
            for (int c = -r + 1; c < r; c++) {
                s.set(c, y + 6, r, slab("polished_whitestone", false));
                s.set(c, y + 6, -r, slab("polished_whitestone", false));
                s.set(r, y + 6, c, slab("polished_whitestone", false));
                s.set(-r, y + 6, c, slab("polished_whitestone", false));
                if (Math.floorMod(c, 4) == 2) for (int w = 2; w <= 3; w++) {
                    s.set(c, y + w, r, "aether_brick_fence");
                    s.set(c, y + w, -r, "aether_brick_fence");
                    s.set(r, y + w, c, "aether_brick_fence");
                    s.set(-r, y + w, c, "aether_brick_fence");
                }
            }
            s.box(-1, y, r, 1, y + 3, r, Sketch.AIR);
            for (int x : new int[]{-2, 2}) s.set(x, y + 3, r + 1, "aether_brick_wall");
            s.set(0, y + 4, r, "silvered_whitestone");
            // a round hole through all floors shows the silver from above
            if (k > 0) s.drum(0, 0, 0, 2.2, y - 1, y - 1, Sketch.plain(Sketch.AIR));
            if (k > 0) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (Math.max(Math.abs(x), Math.abs(z)) == 3 && !(k == 1 && z == 3 && Math.abs(x) < 1)) s.set(x, y, z, "aether_brick_fence");
            for (int x : new int[]{-r + 2, r - 2}) s.set(x, y + 4, -r + 2, "aether_lantern[hanging=true]");
        }
        // steps along the back wall from floor to floor
        for (int k = 0; k < 6; k++) {
            for (int z = -8; z <= -7; z++) {
                for (int y = 0; y < k; y++) s.set(-5 + k, y, z, STONE);
                s.set(-5 + k, k, z, stairs("polished_whitestone", "east", false));
                for (int y = k + 1; y <= Math.min(k + 4, 5); y++) s.set(-5 + k, y, z, Sketch.AIR);
            }
            s.set(4 - k, 6 + k, -6, stairs("polished_whitestone", "west", false));
            for (int y = 6; y < 6 + k; y++) s.set(4 - k, y, -6, STONE);
            for (int y = 7 + k; y <= Math.min(10 + k, 11); y++) s.set(4 - k, y, -6, Sketch.AIR);
        }
        // the pit of the treasure, one step down, with pale fire around it
        s.box(-3, -2, -3, 3, -2, 3, Sketch.plain(SMOOTH));
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            double r = Math.hypot(x, z);
            if (r < 2.7) s.set(x, -1, z, r < 0.5 ? "iceandfire:silver_block" : s.dice.one(3) ? "iceandfire:silver_block" : "silvered_whitestone");
        }
        s.set(0, 0, 0, "iceandfire:silver_block");
        s.mark(0, 1, 0, "chest:bastion_treasure");
        for (int x : new int[]{-1, 1}) if (s.dice.one(2)) s.set(x, 0, 0, "iceandfire:silver_block");
        for (int x : new int[]{-5, 5}) for (int z : new int[]{-3, 5}) {
            s.set(x, 0, z, "chiseled_polished_whitestone");
            s.set(x, 1, z, "aether_lantern");
        }
        // the roof: a half round of slates with two horns
        s.ball(0, 17.5, 0, 5.6, 5, 5.6, 1.1, s.mix("azure_aether_bricks", "azure_aether_bricks", "aether_bricks"));
        s.box(-4, 17, -4, 4, 17, 4, Sketch.plain(SMOOTH));
        for (int way = -1; way <= 1; way += 2) {
            s.beam(way * 4.5, 20, 0.5, way * 9.5, 21.5, 0.5, 1.0, 0.8, "minecraft:bone_block");
            s.beam(way * 9.5, 21.5, 0.5, way * 11.5, 27, 0.5, 0.8, 0.2, "minecraft:bone_block");
        }
        s.mark(-5, 0, 2, "mob:cowling_brute");
        s.mark(5, 0, 1, "mob:cowling_brute");
        s.mark(4, 6, 3, "mob:cowling_brute");
        s.mark(-4, 6, 1, "chest:bastion");
        s.mark(3, 12, -2, "chest:bastion");
        s.mark(-2, 12, 3, "mob:cowling");
    }

    /** Stalls along the wall: a roof of wood on posts, hay of the groves, and those who live in them. */
    private void stalls() {
        Sketch s = this.s;
        for (int side = -1; side <= 1; side += 2) {
            String wood = side < 0 ? "dawn" : "dusk";
            for (int z = -12; z <= 12; z++) for (int d = 0; d <= 5; d++) {
                int x = side * (21 - d);
                if (Math.hypot(x, z) > WALL - 2.4) continue;
                boolean post = Math.floorMod(z + 12, 6) == 0;
                s.set(x, 4 + (d < 3 ? 1 : 0), z, d == 2 || d == 5 ? stairs(wood, side > 0 ? "east" : "west", false) : wood + "_planks");
                if (d == 5 && post) s.box(x, 0, z, x, 3, z, wood + "_stem[axis=y]");
                else if (post && d < 5) {
                    s.set(x, 0, z, wood + "_fence");
                    if (d < 3) s.set(x, 1, z, wood + "_fence");
                } else if (d < 2 && s.dice.one(3)) s.set(x, 0, z, side < 0 ? "dawn_frond" : "dusk_frond");
                else if (d == 3 && Math.floorMod(z + 12, 6) == 3) s.set(x, 3, z, "aether_lantern[hanging=true]");
            }
            s.mark(side * 18, 0, -9, "mob:cowling");
            s.mark(side * 18, 0, 3, "mob:cowling");
            s.mark(side * 17, 0, 9, side < 0 ? "mob:cowling_calf" : "mob:cowling");
            s.mark(side * 19, 0, -3, side < 0 ? "chest:bastion" : "mob:aurochs");
        }
    }

    private void yard() {
        Sketch s = this.s;
        // the way from the gate, and a trough with liquid aether for the frost wart
        for (int z = 10; z <= 27; z++) for (int x = -1; x <= 1; x++) s.set(x, -1, z, s.dice.one(4) ? "cracked_polished_whitestone_bricks" : BRICK);
        s.box(-12, -1, 13, -8, 0, 15, Sketch.plain(SMOOTH));
        s.box(-11, 0, 14, -9, 0, 14, Sketch.plain("liquid_aether"));
        for (int i = 0; i < 6; i++) {
            int x = s.dice.between(6, 12), z = s.dice.between(12, 17);
            s.set(x, -1, z, "anima_sand");
            if (s.open(x, 0, z)) s.set(x, 0, z, "frost_wart[age=" + s.dice.below(4) + "]");
        }
        // bones of the hunt
        s.beam(9.5, 0.2, -15.5, 14.5, 0.2, -13.5, 0.4, 0.3, "minecraft:bone_block");
        s.mark(4, 0, 17, "mob:cowling");
        s.mark(-5, 0, 18, "mob:cowling");
        s.mark(-10, 0, -15, "mob:aurochs");
        s.mark(11, 0, -17, "chest:bastion");
    }
}
