package dragonaether.world.draw;

import static dragonaether.world.draw.Pen.floor;

/** The trees of the two groves. Those of dawn are wide: roofs one over the other, whose rims hang down. Those of dusk are high and narrow: two sheets that wind around a stem and end in a point. */
public final class Trees {
    private Trees() {
    }

    /** @param y the block on which it stands @param height from 8 to 26 */
    public static void dawn(Pen pen, Dice dice, int x, int y, int z, int height) {
        double lean = dice.roll(0, height * 0.12), way = dice.roll(0, Math.PI * 2), thick = height > 19 ? 1.35 : height > 13 ? 0.9 : 0.2;
        int tiers = height > 18 ? 4 : height > 11 ? 3 : 2;
        // roots that hold on to the ground
        if (thick > 0.8) for (int i = 0; i < 4; i++) {
            double a = way + i * Math.PI / 2 + 0.4;
            pen.beam(x + 0.5, y + 2, z + 0.5, x + 0.5 + Math.cos(a) * (thick + 1.7), y - 0.5, z + 0.5 + Math.sin(a) * (thick + 1.7), 0.5, 0.3, "dawn_stem");
        }
        pen.beam(x + 0.5, y + 0.5, z + 0.5, x + 0.5 + Math.cos(way) * lean, y + height, z + 0.5 + Math.sin(way) * lean, thick, thick * 0.6, "dawn_stem");
        double wide = Math.min(8.4, 2.6 + height * 0.27);
        for (int i = 0; i < tiers; i++) {
            double t = tiers == 1 ? 1 : i / (double) (tiers - 1), at = height * (0.5 + 0.5 * t), r = wide * (1 - 0.52 * t * t) * dice.roll(0.92, 1.06);
            roof(pen, dice, x + 0.5 + Math.cos(way) * lean * at / height, y + floor(at), z + 0.5 + Math.sin(way) * lean * at / height, r, i == tiers - 1);
        }
    }

    /** One roof: flat in the middle, falling towards its rim, with a hem that hangs in points. */
    private static void roof(Pen pen, Dice dice, double cx, int y, double cz, double r, boolean top) {
        int w = (int) Math.ceil(r), points = 5 + dice.below(4);
        double turn = dice.roll(0, 6.28), drop = Math.max(1.4, r * 0.42);
        for (int a = -w; a <= w; a++) for (int c = -w; c <= w; c++) {
            double d = Math.hypot(a, c), an = Math.atan2(c, a), rim = r * (0.93 + 0.07 * Math.cos(points * an + turn));
            if (d > rim) continue;
            double q = d / r;
            int px = floor(cx + a), pz = floor(cz + c), high = y + (top && d < 1.2 ? 1 : 0) - floor(q * q * q * drop + 0.2), hem = q < 0.74 ? q > 0.5 ? 1 : 0 : (int) Math.round((q - 0.7) * 3.3 * drop * (0.55 + 0.45 * Math.cos(points * an + turn)) * dice.roll(0.75, 1.1));
            for (int k = 0; k <= hem; k++) pen.put(px, high - k, pz, "dawn_frond");
            // light below the roof, near the stem, and threads that hang from its rim
            if (q > 0.2 && q < 0.6 && dice.one(11)) pen.put(px, high - 1, pz, "dawn_fanal");
            else if (q > 0.35 && dice.one(9)) hang(pen, px, high - hem - 1, pz, 1 + dice.below(Math.max(2, (int) r)));
        }
    }

    static void hang(Pen pen, int x, int y, int z, int length) {
        for (int k = 0; k < length; k++) pen.put(x, y - k, z, k == length - 1 ? "dawn_fringe" : "dawn_fringe_plant");
    }

    /** @param height from 9 to 32 */
    public static void dusk(Pen pen, Dice dice, int x, int y, int z, int height) {
        double thick = height > 22 ? 1.2 : height > 14 ? 0.8 : 0.2, turn = dice.roll(0, 6.28), wind = (dice.one(2) ? 1 : -1) * dice.roll(0.26, 0.36), wide = Math.min(4.6, 1.5 + height * 0.115);
        if (thick > 0.7) for (int i = 0; i < 3; i++) {
            double a = turn + i * 2.09;
            pen.beam(x + 0.5, y + 1.6, z + 0.5, x + 0.5 + Math.cos(a) * (thick + 1.4), y - 0.5, z + 0.5 + Math.sin(a) * (thick + 1.4), 0.4, 0.2, "dusk_stem");
        }
        pen.beam(x + 0.5, y + 0.5, z + 0.5, x + 0.5, y + height * 0.8, z + 0.5, thick, 0.2, "dusk_stem");
        int from = 2 + height / 6;
        for (int k = from; k <= height + 3; k++) {
            double t = (k - from) / (double) (height + 3 - from), r = wide * Math.pow(Math.sin(Math.PI * Math.min(1, 0.16 + t * 0.84)), 0.75), an0 = turn + k * wind;
            int w = (int) Math.ceil(r + 1);
            for (int a = -w; a <= w; a++) for (int c = -w; c <= w; c++) {
                double d = Math.hypot(a, c), an = Math.atan2(c, a), sheet = Math.cos(2 * (an - an0)), out = r * (0.62 + 0.5 * Math.max(-0.4, sheet));
                if (d > out + 0.25) continue;
                // the groove between the sheets shows the light within
                boolean groove = sheet < -0.55 && d > out - 0.9 && t > 0.08 && t < 0.86;
                pen.put(x + a, y + k, z + c, groove && dice.one(7) ? "dusk_fanal" : "dusk_frond");
            }
        }
        pen.put(x, y + height + 4, z, "dusk_frond");
        pen.put(x, y + height + 5, z, "dusk_fanal");
    }
}
