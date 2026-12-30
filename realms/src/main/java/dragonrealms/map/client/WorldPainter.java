package dragonrealms.map.client;

import dragonrealms.map.Ground;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Paints a part of the world as somebody would who has been there: a wash of colour for the land, ink for the coast and little trees and mountains
 * that are always as big, however far away one looks. What nobody has seen stays paper. Works on numbers only, in any thread.
 */
final class WorldPainter {
    /** What it asks for. Cells are 8 blocks, or twice that for every level. */
    interface Land {
        /** {@link Ground#ordinal()} @param level how often two by two cells have been put together */
        int ground(int level, int cx, int cz);

        /** in steps of two blocks */
        int height(int level, int cx, int cz);

        boolean known(int level, int cx, int cz);
    }

    static final int CELL = 8, LEVELS = 5;

    private final Land land;
    private final Glyphs glyphs;

    WorldPainter(Land land, Glyphs glyphs) {
        this.land = land;
        this.glyphs = glyphs;
    }

    /**
     * @param x0    points from the middle of the world to the left edge, @param z0 to the upper one: whole numbers, so that nothing trembles while one drags it
     * @param scale blocks for every point
     * @param clear what has to be left free of trees: x, z in blocks and a radius in points
     */
    int[] paint(int x0, int z0, int w, int h, double scale, List<float[]> clear) {
        int level = 0;
        while (level < LEVELS - 1 && (CELL << level) < scale * 1.5) level++;
        double cell = (CELL << level) / scale;      // points for a cell
        int c0 = (int) Math.floor(x0 / cell) - 2, d0 = (int) Math.floor(z0 / cell) - 2, cw = (int) Math.ceil(w / cell) + 5, ch = (int) Math.ceil(h / cell) + 5;
        byte[] ground = new byte[cw * ch], height = new byte[cw * ch];
        boolean[] known = new boolean[cw * ch], wet = new boolean[cw * ch];
        for (int i = 0; i < cw; i++) for (int j = 0; j < ch; j++) {
            int at = j * cw + i;
            known[at] = this.land.known(level, c0 + i, d0 + j);
            if (!known[at]) continue;
            ground[at] = (byte) this.land.ground(level, c0 + i, d0 + j);
            height[at] = (byte) this.land.height(level, c0 + i, d0 + j);
            wet[at] = Ground.of(ground[at]).water();
        }
        // ground that is not known next to one that is goes on as that, so that no coast is drawn where the paper only ends
        for (int turn = 0; turn < 2; turn++) {
            boolean[] was = known.clone();
            for (int i = 1; i < cw - 1; i++) for (int j = 1; j < ch - 1; j++) {
                int at = j * cw + i;
                if (was[at] || ground[at] != 0) continue;
                for (int d : new int[]{1, -1, cw, -cw, cw + 1, cw - 1, 1 - cw, -1 - cw}) if (was[at + d] || turn == 1 && ground[at + d] != 0) {
                    ground[at] = ground[at + d];
                    height[at] = height[at + d];
                    wet[at] = wet[at + d];
                    break;
                }
            }
        }

        int n = w * h;
        int[] out = new int[n];
        float[] seen = new float[n], rise = new float[n];
        boolean[] water = new boolean[n];
        byte[] what = new byte[n];
        // the hand trembles by less than a cell, and never by more than three points
        float shake = (float) Math.min(cell * 0.42, 3.4), wide = (float) Math.max(3.5, Math.min(cell * 0.8, 12));
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int wx = x0 + x, wz = z0 + y, at = y * w + x;
            float sx = x + (Ink.cloud(wx / wide, wz / wide, 11) - 0.5F) * 2 * shake, sz = y + (Ink.cloud(wx / wide, wz / wide, 12) - 0.5F) * 2 * shake;
            double u = (x0 + sx + 0.5) / cell - 0.5 - c0, v = (z0 + sz + 0.5) / cell - 0.5 - d0;
            int i = Math.clamp((int) Math.floor(u), 0, cw - 2), j = Math.clamp((int) Math.floor(v), 0, ch - 2);
            float a = (float) (u - i), b = (float) (v - j);
            int p = j * cw + i;
            float w00 = (1 - a) * (1 - b), w10 = a * (1 - b), w01 = (1 - a) * b, w11 = a * b;
            water[at] = (wet[p] ? w00 : 0) + (wet[p + 1] ? w10 : 0) + (wet[p + cw] ? w01 : 0) + (wet[p + cw + 1] ? w11 : 0) > 0.5F;
            seen[at] = (known[p] ? w00 : 0) + (known[p + 1] ? w10 : 0) + (known[p + cw] ? w01 : 0) + (known[p + cw + 1] ? w11 : 0);
            rise[at] = (height[p] & 255) * w00 + (height[p + 1] & 255) * w10 + (height[p + cw] & 255) * w01 + (height[p + cw + 1] & 255) * w11;
            // the nearest cell of the same sort as the point: water in water, land on land
            float best = -1;
            for (int k = 0; k < 4; k++) {
                int q = p + (k & 1) + (k >> 1) * cw;
                float much = k == 0 ? w00 : k == 1 ? w10 : k == 2 ? w01 : w11;
                if (wet[q] == water[at] && much > best) {
                    best = much;
                    what[at] = ground[q];
                }
            }
        }
        int[] coast = distance(water, w, h);
        seen = blur(blur(seen, w, h, (int) Math.clamp(20 / scale, 3, 12)), w, h, (int) Math.clamp(14 / scale, 3, 9));
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int at = y * w + x, wx = x0 + x, wz = z0 + y, paper = Ink.paper(wx, wz);
            float edge = seen[at] + (Ink.cloud(wx / 15F, wz / 15F, 21) - 0.5F) * 0.34F + (Ink.cloud(wx / 5F, wz / 5F, 22) - 0.5F) * 0.12F, much = Ink.clamp((edge - 0.4F) / 0.42F);
            if (seen[at] <= 0.02F || much <= 0) {
                out[at] = 0xFF000000 | Ink.mix(paper, 0xB89A66, 0.10F);
                continue;
            }
            int color;
            float d = coast[at] / 3F;
            float wash = 0.8F + (Ink.cloud(wx / 19F, wz / 19F, 31) - 0.5F) * 0.5F;
            if (water[at]) {
                Ground g = Ground.of(what[at]);
                color = Ink.mix(paper, g.color, (g == Ground.DEEP ? 0.66F : 0.56F) * wash);
                // the lines that follow the coast, fainter and fainter
                if (!g.river()) for (int k = 0; k < 3; k++) {
                    float line = 4.2F + k * 4.6F + (Ink.cloud(wx / 8F, wz / 8F, 41 + k) - 0.5F) * 1.4F, off = Math.abs(d - line);
                    if (off < 0.75F) color = Ink.mix(color, 0x2E4E60, (0.42F - k * 0.13F) * (1 - off));
                }
                if (d < 2.2F) color = Ink.mix(color, 0x2E4E60, 0.25F);
            } else {
                Ground g = Ground.of(what[at]);
                color = Ink.mix(paper, g.color, 0.62F * wash);
                // light from the northwest on everything that is steep
                float dx = rise[y * w + Math.min(w - 1, x + 2)] - rise[y * w + Math.max(0, x - 2)], dy = rise[Math.min(h - 1, y + 2) * w + x] - rise[Math.max(0, y - 2) * w + x];
                float light = Math.clamp(-(dx + dy) * (float) (0.05 * Math.min(1.3, Math.sqrt(cell / 4)) * (level > 1 ? 0.6 : 1)), -0.24F, 0.2F);
                color = light > 0 ? Ink.mix(color, 0xFFF6DC, light) : Ink.mix(color, 0x4A3420, -light);
                if (d < 5) color = Ink.mix(color, 0x8A6A3C, 0.20F * (1 - d / 5));
            }
            // the coast itself, now thicker, now thinner
            float pen = 1.05F + (Ink.cloud(wx / 11F, wz / 11F, 51) - 0.5F) * 0.8F;
            if (!water[at] && d <= pen) color = Ink.mix(color, Ink.INK, 0.82F);
            // where the painter has stopped
            if (much < 1) color = Ink.mix(paper, color, much);
            out[at] = 0xFF000000 | color;
        }
        if (this.glyphs != null) this.draw(out, w, h, x0, z0, scale, water, coast, seen, what, rise, clear);
        return out;
    }

    /** The same, as if seen through wet paper. */
    private static float[] blur(float[] of, int w, int h, int r) {
        float[] a = new float[w * h], b = new float[w * h];
        float n = 2 * r + 1;
        for (int y = 0; y < h; y++) {
            float sum = 0;
            for (int x = -r; x <= r; x++) sum += of[y * w + Math.clamp(x, 0, w - 1)];
            for (int x = 0; x < w; x++) {
                a[y * w + x] = sum / n;
                sum += of[y * w + Math.min(w - 1, x + r + 1)] - of[y * w + Math.max(0, x - r)];
            }
        }
        for (int x = 0; x < w; x++) {
            float sum = 0;
            for (int y = -r; y <= r; y++) sum += a[Math.clamp(y, 0, h - 1) * w + x];
            for (int y = 0; y < h; y++) {
                b[y * w + x] = sum / n;
                sum += a[Math.min(h - 1, y + r + 1) * w + x] - a[Math.max(0, y - r) * w + x];
            }
        }
        return b;
    }

    /** To the nearest point of the other sort, in thirds of a point. */
    static int[] distance(boolean[] water, int w, int h) {
        int[] d = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int at = y * w + x;
            boolean me = water[at];
            boolean rim = x > 0 && water[at - 1] != me || x < w - 1 && water[at + 1] != me || y > 0 && water[at - w] != me || y < h - 1 && water[at + w] != me;
            d[at] = rim ? 1 : 9999;
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int at = y * w + x, v = d[at];
            if (x > 0) v = Math.min(v, d[at - 1] + 3);
            if (y > 0) {
                v = Math.min(v, d[at - w] + 3);
                if (x > 0) v = Math.min(v, d[at - w - 1] + 4);
                if (x < w - 1) v = Math.min(v, d[at - w + 1] + 4);
            }
            d[at] = v;
        }
        for (int y = h - 1; y >= 0; y--) for (int x = w - 1; x >= 0; x--) {
            int at = y * w + x, v = d[at];
            if (x < w - 1) v = Math.min(v, d[at + 1] + 3);
            if (y < h - 1) {
                v = Math.min(v, d[at + w] + 3);
                if (x < w - 1) v = Math.min(v, d[at + w + 1] + 4);
                if (x > 0) v = Math.min(v, d[at + w - 1] + 4);
            }
            d[at] = v;
        }
        return d;
    }

    // ---- the drawings

    private record Spot(int x, int y, String name) {
    }

    private void draw(int[] out, int w, int h, int x0, int z0, double scale, boolean[] water, int[] coast, float[] seen, byte[] what, float[] rise, List<float[]> clear) {
        // the net on which they stand belongs to the world; it gets twice as wide when they would step on each other
        double step = 8;
        for (int k = 0; step / scale < 17; k++) step *= k % 2 == 0 ? 1.5 : 4 / 3.0;
        double gap = step / scale;
        List<Spot> all = new ArrayList<>();
        int i0 = (int) Math.floor(x0 / gap) - 2, j0 = (int) Math.floor(z0 / gap) - 2, i1 = (int) Math.ceil((x0 + w) / gap) + 2, j1 = (int) Math.ceil((z0 + h) / gap) + 2;
        int zoom = (int) Math.round(Math.log(step) / Math.log(2) * 2);
        for (int i = i0; i <= i1; i++) for (int j = j0; j <= j1; j++) {
            int dice = Ink.hash(i, j, 100 + zoom);
            double jx = (dice & 255) / 255.0 - 0.5, jz = (dice >> 8 & 255) / 255.0 - 0.5;
            int x = (int) Math.round((i + 0.5 + (j & 1) * 0.5 + jx * 0.5) * gap - x0), y = (int) Math.round((j + 0.5 + jz * 0.5) * gap - z0);
            if (x < 3 || y < 3 || x >= w - 3 || y >= h - 3) continue;
            int at = y * w + x;
            if (seen[at] < 0.78F) continue;
            boolean free = true;
            for (float[] c : clear) free &= Math.hypot(c[0] / scale - x0 - x, c[1] / scale - z0 - y + 6) > c[2];
            if (!free) continue;
            String name = this.choose(Ground.of(what[at]), water[at], coast[at] / 3F, rise, at, w, h, x, y, dice >>> 16);
            if (name != null) all.add(new Spot(x, y, name));
        }
        // those in front over those behind
        all.sort(Comparator.comparingInt(Spot::y));
        for (Spot s : all) this.glyphs.put(out, w, h, s.name, s.x, s.y + 5, s.name.startsWith("wave") || s.name.startsWith("grass") ? 0.6F : 0.94F);
    }

    /** What stands there, or nothing. */
    private String choose(Ground g, boolean water, float coast, float[] rise, int at, int w, int h, int x, int y, int dice) {
        int d100 = dice % 100, two = dice / 100 % 2, three = dice / 100 % 3, four = dice / 100 % 4;
        if (water) {
            if (g.river() || coast < 15) return null;
            if (g == Ground.ICE) return d100 < 45 ? "floe" + two : null;
            if (g == Ground.DEEP && dice % 997 < 7) return "serpent";
            if (dice % 997 > 990) return "ship";
            return d100 < 26 ? "wave" + three : null;
        }
        if (coast < 7) return null;
        float up = rise[at] * 2;
        // how steep the land is around
        float least = 999, most = 0;
        for (int k = 0; k < 8; k++) {
            int px = Math.clamp(x + (int) Math.round(Math.cos(k * 0.785) * 9), 0, w - 1), py = Math.clamp(y + (int) Math.round(Math.sin(k * 0.785) * 9), 0, h - 1);
            float r = rise[py * w + px] * 2;
            least = Math.min(least, r);
            most = Math.max(most, r);
        }
        boolean snow = g == Ground.PEAKS || g == Ground.SNOW || g == Ground.SNOWY_TAIGA || g == Ground.SPIKES;
        if (g == Ground.PEAKS || g == Ground.STONY || up > 150) return d100 < 80 ? (snow ? "peak" : "mountain") + four : snow ? "snowpine" + two : "pine" + three;
        if (up > 118 && g != Ground.BADLANDS && g != Ground.CHERRY && d100 < 45) return (snow ? "peak" : "mountain") + four;
        if ((g == Ground.HILLS || up > 104 || most - least > 30) && g != Ground.BADLANDS && g != Ground.DESERT && d100 < (g == Ground.HILLS ? 34 : 20)) return "hill" + three;
        return switch (g) {
            case FOREST -> d100 < 78 ? "oak" + three : d100 < 88 ? "birch" + two : null;
            case BIRCH -> d100 < 80 ? "birch" + two : null;
            case DARK -> d100 < 90 ? "dark" + two : null;
            case PALE -> d100 < 80 ? "pale" + two : null;
            case CHERRY -> d100 < 74 ? "cherry" + two : d100 < 88 ? "flowers" + two : null;
            case TAIGA -> d100 < 84 ? "pine" + three : null;
            case SNOWY_TAIGA -> d100 < 78 ? "snowpine" + two : null;
            case SNOW -> d100 < 10 ? "snowpine" + two : null;
            case SPIKES -> d100 < 60 ? "spike" + two : null;
            case JUNGLE -> d100 < 50 ? "jungle" + two : d100 < 82 ? "palm" + two : null;
            case SAVANNA -> d100 < 34 ? "acacia" + two : d100 < 62 ? "grass" + three : null;
            case DESERT -> d100 < 32 ? "dune" + two : d100 < 42 ? "cactus0" : null;
            case BADLANDS -> d100 < 55 ? "mesa" + three : null;
            case SWAMP -> d100 < 34 ? "reeds" + two : d100 < 66 ? "mangrove" + two : null;
            case MANGROVE -> d100 < 76 ? "mangrove" + two : null;
            case HILLS -> d100 < 60 ? "pine" + three : null;
            case PLAINS -> d100 < 30 ? "grass" + three : d100 < 36 ? "oak" + three : null;
            case MEADOW -> d100 < 34 ? "flowers" + two : d100 < 56 ? "grass" + three : null;
            case MUSHROOM -> d100 < 60 ? "mushroom" + two : null;
            case SHORE -> d100 < 40 ? "rocks0" : null;
            case BEACH -> null;
            case WASTES -> d100 < 26 ? "flames0" : d100 < 40 ? "rocks0" : null;
            case CRIMSON -> d100 < 70 ? "crimson0" : null;
            case WARPED -> d100 < 70 ? "warped0" : null;
            case SOUL -> d100 < 30 ? "bone0" : null;
            case BASALT -> d100 < 60 ? "basalt0" : null;
            case END -> d100 < 34 ? "chorus0" : d100 < 50 ? "stones0" : null;
            case ISLES -> d100 < 30 ? "stones0" : null;
            case LAMPS -> d100 < 56 ? "mushroom" + two : d100 < 76 ? "warped0" : null;
            case OSSUARY -> d100 < 40 ? "bone0" : d100 < 50 ? "rocks0" : null;
            case HANGING -> d100 < 30 ? "stones0" : d100 < 52 ? "basalt0" : null;
            case CRYSTALS -> d100 < 34 ? "spike" + two : d100 < 58 ? "dune" + two : null;
            case SKY_WASTES -> d100 < 34 ? "stones0" : d100 < 50 ? "rocks0" : null;
            case DAWN -> d100 < 62 ? "mushroom" + two : null;
            case DUSK -> d100 < 62 ? "warped0" : null;
            case ANIMAS -> d100 < 34 ? "bone0" : null;
            case COLUMNS -> d100 < 60 ? "spike" + two : null;
            default -> null;
        };
    }
}
