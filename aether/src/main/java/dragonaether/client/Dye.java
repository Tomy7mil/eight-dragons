package dragonaether.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Other colours for a picture. Each material in it has a scale from dark to light, and the brightness of a pixel says which colour it gets, so the shading of the drawing is kept.
 * tools/aether_art/dyes.py writes the tables, looks after them, and does the same for the sheets.
 */
public record Dye(List<Material> materials) {
    /**
     * Which pixels are its own, by hue, by how strong and how bright their colour is, and by where they are in a tile of sixteen (x0, y0, x1, y1); null for all.
     *
     * @param at     brightness, from 0 to 255, of the colours of the scale; null when the pixels stay as they are
     */
    record Material(double[] hue, double[] sat, double[] val, double[] box, double[] at, int[] colours) {
        boolean has(double h, double s, double v, double x, double y) {
            if (this.hue != null && !(this.hue[0] <= this.hue[1] ? h >= this.hue[0] && h <= this.hue[1] : h >= this.hue[0] || h <= this.hue[1])) return false;
            if (this.sat != null && (s < this.sat[0] || s > this.sat[1]) || this.val != null && (v < this.val[0] || v > this.val[1])) return false;
            return this.box == null || x >= this.box[0] && y >= this.box[1] && x < this.box[2] && y < this.box[3];
        }

        int colour(double light) {
            int last = this.at.length - 1;
            if (light <= this.at[0]) return this.colours[0];
            if (light >= this.at[last]) return this.colours[last];
            int k = 1;
            while (this.at[k] < light) k++;
            double f = (light - this.at[k - 1]) / (this.at[k] - this.at[k - 1]);
            int a = this.colours[k - 1], b = this.colours[k];
            return mix(a >> 16 & 255, b >> 16 & 255, f) << 16 | mix(a >> 8 & 255, b >> 8 & 255, f) << 8 | mix(a & 255, b & 255, f);
        }

        private static int mix(int a, int b, double f) {
            return (int) Math.rint(a + (b - a) * f);
        }
    }

    static Dye read(JsonArray json) {
        List<Material> all = new ArrayList<>();
        for (JsonElement e : json) {
            JsonObject o = e.getAsJsonObject();
            List<JsonElement> stops = o.has("stops") ? o.getAsJsonArray("stops").asList() : null;
            all.add(new Material(numbers(o, "hue"), numbers(o, "sat"), numbers(o, "val"), numbers(o, "box"), stops == null ? null : stops.stream().mapToDouble(s -> s.getAsJsonArray().get(0).getAsDouble()).toArray(),
                    stops == null ? null : stops.stream().mapToInt(s -> Integer.parseInt(s.getAsJsonArray().get(1).getAsString(), 16)).toArray()));
        }
        return new Dye(List.copyOf(all));
    }

    private static double[] numbers(JsonObject o, String key) {
        return o.has(key) ? o.getAsJsonArray(key).asList().stream().mapToDouble(JsonElement::getAsDouble).toArray() : null;
    }

    /** @param argb one pixel @param x and y where it is, in units of a tile of sixteen */
    public int of(int argb, double x, double y) {
        if (argb >>> 24 == 0) return argb;
        int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255, hi = Math.max(r, Math.max(g, b)), lo = Math.min(r, Math.min(g, b));
        double d = Math.max(hi - lo, 1), h = hi == lo ? 0 : 60 * (hi == r ? ((g - b) / d % 6 + 6) % 6 : hi == g ? (b - r) / d + 2 : (r - g) / d + 4), s = hi == 0 ? 0 : (hi - lo) / (double) hi, v = hi / 255.0;
        for (Material m : this.materials) if (m.has(h, s, v, x, y)) return m.at == null ? argb : argb & 0xFF000000 | m.colour((r * 299 + g * 587 + b * 114) / 1000.0);
        return argb;
    }

    /** @param width of the picture, in pixels: a picture of any size, and of any number of frames below one another, is read as tiles */
    public int of(int argb, int x, int y, int width) {
        double k = width / 16.0;
        return this.of(argb, x / k, y / k % 16);
    }
}
