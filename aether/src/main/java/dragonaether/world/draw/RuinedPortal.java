package dragonaether.world.draw;

/** A ruin as it was up to version 26, of snow: only for those that were half made when a world was closed. The others are in {@link Ruins}. */
final class RuinedPortal {
    static void draw(Sketch s) {
        Sketch.Paint ground = s.mix("aetherrack", "aetherrack", "minecraft:snow_block", "aetherrack", "minecraft:packed_ice");
        // the cold has crept out of it into the ground
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            double r = Math.hypot(x, z) + s.noise(x * 0.5, 1, z * 0.5) * 3.4;
            if (r < 6.6) for (int y = -1; y >= -4; y--) if (r < 6.6 + y * 0.9) s.set(x, y, z, ground.at(x, y, z));
            if (r < 5.4) for (int y = 0; y <= 7; y++) s.set(x, y, z, Sketch.AIR);
            if (r < 6 && s.dice.one(9) && s.get(x, -1, z) != null) s.put(x, 0, z, s.dice.of("minecraft:snow[layers=3]", "minecraft:snow[layers=2]", "minecraft:packed_ice"));
        }
        // the frame, inside of it two by three or a little more; it broke from the top, and what fell lies in front
        int wide = s.dice.between(4, 5), high = s.dice.between(5, 6), left = -wide / 2, right = left + wide - 1, a = s.dice.between(2, high), b = s.dice.between(1, high - 1);
        if (s.dice.one(2)) {
            int c = a;
            a = b;
            b = c;
        }
        for (int i = left; i <= right; i++) s.set(i, 0, 0, snow(s));
        for (int y = 1; y < a; y++) s.set(left, y, 0, snow(s));
        for (int y = 1; y < b; y++) s.set(right, y, 0, snow(s));
        if (a == high) for (int i = left + 1, n = left + s.dice.between(1, wide - 2); i <= n; i++) s.set(i, high - 1, 0, snow(s));
        if (b == high) for (int i = right - 1, n = right - s.dice.between(1, wide - 2); i >= n; i--) s.set(i, high - 1, 0, snow(s));
        for (int i = 0, n = s.dice.between(2, 4); i < n; i++) {
            int x = s.dice.between(left - 1, right + 1), z = s.dice.between(1, 4);
            if (s.get(x, -1, z) != null) s.put(x, 0, z, snow(s));
        }
        // two pillars and a step of aether brick
        for (int way = -1; way <= 1; way += 2) {
            int x = way > 0 ? left + wide + 1 : left - 2, n = s.dice.between(1, 5);
            for (int y = 0; y < n; y++) s.set(x, y, 0, s.dice.one(3) ? "cracked_aether_bricks" : "aether_bricks");
            s.set(x, n, 0, n > 3 ? "aether_lantern" : "aether_brick_wall");
            s.put(x, 0, 1, "aether_brick_slab[type=bottom]");
        }
        for (int i = -1; i <= wide; i++) if (!s.dice.one(4)) s.put(left + i, 0, 2, s.dice.one(3) ? "aether_brick_slab[type=bottom]" : null);
        if (s.dice.one(2)) s.put(left + wide / 2, 0, -2, "iceandfire:silver_block");
        int side = s.dice.of(-1, 1);
        s.set(side * 4, -1, 3, "aether_bricks");
        s.mark(side * 4, 0, 3, "chest:ruined_portal");
    }

    private static String snow(Sketch s) {
        return s.dice.one(9) ? "weeping_snow" : "minecraft:snow_block";
    }
}
