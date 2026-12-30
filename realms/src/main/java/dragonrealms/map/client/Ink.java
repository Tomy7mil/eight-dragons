package dragonrealms.map.client;

/** Colours and the trembling of a hand. */
final class Ink {
    static final int PAPER = 0xE4D2A4, PAPER_DARK = 0xCDB480, INK = 0x3E2A18;

    private Ink() {
    }

    static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), l = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | l;
    }

    /** @param a 0 to 255 */
    static int over(int below, int c, int a) {
        int n = 255 - a;
        return 0xFF000000 | ((below >> 16 & 255) * n + (c >> 16 & 255) * a) / 255 << 16 | ((below >> 8 & 255) * n + (c >> 8 & 255) * a) / 255 << 8 | ((below & 255) * n + (c & 255) * a) / 255;
    }

    static int hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return h ^ h >>> 16;
    }

    /** 0 to 1, for a whole point */
    static float grain(int x, int y, int seed) {
        return (hash(x, y, seed) >>> 8 & 0xFFFF) / 65535F;
    }

    /** soft, 0 to 1 */
    static float cloud(float x, float y, int seed) {
        int i = (int) Math.floor(x), j = (int) Math.floor(y);
        float u = x - i, v = y - j;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        return (grain(i, j, seed) * (1 - u) + grain(i + 1, j, seed) * u) * (1 - v) + (grain(i, j + 1, seed) * (1 - u) + grain(i + 1, j + 1, seed) * u) * v;
    }

    /** Old paper: large stains, fibres and dust. */
    static int paper(int x, int y) {
        float stain = cloud(x / 90F, y / 90F, 1) * 0.55F + cloud(x / 27F, y / 27F, 2) * 0.25F;
        int c = mix(PAPER, PAPER_DARK, stain * 0.7F);
        return mix(c, 0xFFFFFF, 0.04F + (grain(x, y, 3) - 0.5F) * 0.07F + (cloud(x / 2.2F, y / 9F, 4) - 0.5F) * 0.05F);
    }

    static float clamp(float v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }
}
