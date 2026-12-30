package dragonaether.world.draw;

import static dragonaether.world.draw.Places.slab;
import static dragonaether.world.draw.Places.stairs;

/** Where they counted the hours of a land without sun: a round court under a broken dome, open to the south, in it a sphere of rings, and on the floor the figure that calls the Solstice, drawn but not finished. */
final class Observatory {
    private static final String BRICK = "aether_bricks", BLUE = "azure_aether_bricks", SMOOTH = "polished_whitestone";
    private static final int HOURS = 7;
    private static final double STEP = Math.toRadians(34);

    static void draw(Sketch s) {
        Sketch.Paint wall = s.mix(BRICK, BRICK, "cracked_aether_bricks", BRICK), floor = s.mix(SMOOTH, SMOOTH, "polished_whitestone_bricks", SMOOTH);
        // three steps up to it, all around, and a foot in the rock
        for (int x = -23; x <= 23; x++) for (int z = -23; z <= 23; z++) {
            double r = Math.hypot(x, z);
            if (r > 22.4) continue;
            for (int y = 0; y <= 27; y++) if (r < 18.5 || y < 9) s.set(x, y, z, Sketch.AIR);
            for (int k = 0; k < 3; k++) if (r <= 22.4 - k * 1.6) s.set(x, k - 1, z, k == 2 ? floor.at(x, 1, z) : BRICK);
            for (int y = -2; y >= -8; y--) if (r < 22.4 + (y + 1) * 1.1) s.set(x, y, z, y > -4 ? BRICK : "aetherrack");
            if (r <= 19.2 && r > 18.2) s.set(x, 1, z, BLUE);
        }
        // the wall is a row of seven pillars, one for each hour of their day, from one horizon to the other, with an arch lying on top; to the south, where the night would be, it is open. The hours that were lost have fallen
        int lost = s.dice.below(HOURS), other = (lost + 3) % HOURS;
        for (int h = 0; h < HOURS; h++) {
            double a = angle(h);
            int x = (int) Math.round(Math.cos(a) * 16.4), z = (int) Math.round(Math.sin(a) * 16.4), high = h == lost ? 5 : h == other ? 8 : 13;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (Math.abs(i) + Math.abs(j) < 2) for (int y = 2; y <= high; y++) s.set(x + i, y, z + j, y == 2 || y == 12 ? BLUE : "sky_basalt_pillar[axis=y]");
            s.set(x, high > 12 ? 12 : 2, z, "chiseled_aether_bricks");
        }
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            double r = Math.hypot(x, z), a = Math.atan2(x, -z) / STEP + 3;
            if (r > 18 || r < 14.8) continue;
            boolean gone = a < -0.3 || a > HOURS - 0.7 || Math.abs(a - lost) < 0.75 + s.noise(x * 0.4, 0, z * 0.4) * 0.35 || Math.abs(a - other) < 0.45;
            if (gone) continue;
            s.set(x, 14, z, r > 17 || r < 15.6 ? BLUE : wall.at(x, 14, z));
            if (r > 17) s.set(x, 15, z, (x + z & 1) == 0 ? BRICK : slab("aether_brick", false));
        }
        // the ribs of a dome that was never closed, or is no longer: five, the higher the nearer to noon
        for (int h = 0; h < HOURS; h++) {
            if (h == lost || h == other) continue;
            double a = angle(h), end = 1.24 - 0.25 * Math.abs(h - 3) + s.dice.roll(-0.08, 0.08);
            for (double t = 0; t <= end; t += 0.035) {
                double r = 16.2 * Math.cos(t), y = 15 + 13 * Math.sin(t);
                s.put((int) Math.round(Math.cos(a) * r), (int) Math.round(y), (int) Math.round(Math.sin(a) * r), t > end - 0.08 ? "starstone" : BRICK);
            }
        }
        sphere(s);
        figure(s);
        // tables of stone with what they wrote, benches, light
        for (int h = 0; h < 5; h++) {
            double a = h * Math.PI * 2 / 5 + 0.26;
            int x = (int) Math.round(Math.cos(a) * 13), z = (int) Math.round(Math.sin(a) * 13);
            s.set(x, 2, z, "chiseled_polished_whitestone");
            s.set(x, 3, z, "aether_lantern");
        }
        s.set(-6, 2, -11, SMOOTH);
        s.set(-5, 2, -11, slab(SMOOTH, true));
        s.set(-4, 2, -11, SMOOTH);
        s.mark(-5, 2, -13, "chest:observatory");
        s.set(6, 2, -11, SMOOTH);
        s.set(5, 2, -11, stairs(SMOOTH, "east", false));
        s.mark(5, 2, -13, "chest:observatory");
        // way in, to the south
        for (int x = -2; x <= 2; x++) for (int k = 0; k < 3; k++) {
            s.set(x, 1 - k, 20 + k, stairs(SMOOTH, "north", false));
            for (int y = 2 - k; y < 8; y++) s.set(x, y, 20 + k, Sketch.AIR);
        }
        s.mark(-8, 2, 5, "mob:hoar_skeleton");
        s.mark(9, 2, 4, "mob:hoar_skeleton");
        s.mark(0, 2, -14, "mob:hoar_skeleton");
    }

    /** where an hour stands, noon to the north */
    private static double angle(int hour) {
        return (hour - 3) * STEP - Math.PI / 2;
    }

    /** Three rings, one in another, each turned another way, around a star: an old instrument for the sky. */
    private static void sphere(Sketch s) {
        double cy = 13.5;
        // its foot
        s.drum(0, 0, 0, 3.4, 2, 2, Sketch.plain(BLUE));
        s.drum(0, 0, 0, 2.2, 3, 3, Sketch.plain(SMOOTH));
        s.box(0, 4, 0, 0, 5, 0, "sky_basalt_pillar[axis=y]");
        ring(s, cy, 8.2, 0, 0.7, "chiseled_sky_basalt", "smooth_sky_basalt");
        ring(s, cy, 6.6, 1.15, 0.5, "azure_aether_bricks", "azure_aether_bricks");
        ring(s, cy, 5.0, 0.5, 2.2, "polished_whitestone", "iceandfire:silver_block");
        s.ball(0, cy, 0, 1.6, 1.6, 1.6, 0, Sketch.plain("starstone"));
        for (int y = 6; y < 12; y++) s.put(0, y, 0, "aether_brick_wall");
    }

    /** @param tilt how far its axis is turned from the horizontal @param turn around the vertical */
    private static void ring(Sketch s, double cy, double r, double tilt, double turn, String knot, String band) {
        double nx = Math.cos(tilt) * Math.cos(turn), ny = Math.sin(tilt), nz = Math.cos(tilt) * Math.sin(turn);
        double ux = -Math.sin(turn), uz = Math.cos(turn), vx = ny * uz, vy = nz * ux - nx * uz, vz = -ny * ux;
        int n = (int) (r * 14);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, c = Math.cos(a) * r, d = Math.sin(a) * r;
            s.put((int) Math.round(ux * c + vx * d), (int) Math.round(cy + vy * d), (int) Math.round(uz * c + vz * d), i % (n / 7) == 0 ? knot : band);
        }
    }

    /** On the floor in front, lying, what has to stand upright somewhere else: a T of four blocks of the soil of animas, and over it three skulls. Here it is made of other stone, so it calls nobody. */
    private static void figure(Sketch s) {
        for (int x = -2; x <= 2; x++) for (int z = 6; z <= 12; z++) s.set(x, 1, z, SMOOTH);
        for (int x = -1; x <= 1; x++) s.set(x, 1, 9, "anima_soil");
        s.set(0, 1, 10, "anima_soil");
        for (int x = -1; x <= 1; x++) s.set(x, 1, 8, "minecraft:bone_block[axis=z]");
        s.set(-3, 2, 10, "hoar_skull");
    }
}
