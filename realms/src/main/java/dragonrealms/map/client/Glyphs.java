package dragonrealms.map.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The little drawings of the map, cut out of one picture. Knows nothing of the game, so that the painter can be tried without it. */
final class Glyphs {
    static final int SIZE = 40, ROW = 10, FOOT = 36;

    private final int[] pixels;
    private final int width;
    private final Map<String, Integer> places = new HashMap<>();

    /** @param pixels ARGB, row by row */
    Glyphs(int[] pixels, int width, List<String> names) {
        this.pixels = pixels;
        this.width = width;
        for (int i = 0; i < names.size(); i++) this.places.put(names.get(i), i);
    }

    /** Puts one on a picture, standing on a point. */
    void put(int[] to, int w, int h, String name, int x, int foot, float alpha) {
        Integer place = this.places.get(name);
        if (place == null) return;
        int sx = place % ROW * SIZE, sy = place / ROW * SIZE;
        for (int j = 0; j < SIZE; j++) {
            int py = foot - FOOT + j;
            if (py < 0 || py >= h) continue;
            for (int i = 0; i < SIZE; i++) {
                int px = x - SIZE / 2 + i;
                if (px < 0 || px >= w) continue;
                int c = this.pixels[(sy + j) * this.width + sx + i], a = Math.round((c >>> 24) * alpha);
                if (a > 0) to[py * w + px] = Ink.over(to[py * w + px], c, a);
            }
        }
    }
}
