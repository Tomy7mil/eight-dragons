package dragonrealms.map.client;

import dragonrealms.map.Ground;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The sheets that have come from the server, 512 blocks each, and what they look like from farther and farther away. */
final class Sheets implements WorldPainter.Land {
    private static final int CELLS = 64;

    private static final class Sheet {
        /** dry: what there would be without rivers */
        final byte[][] ground = new byte[WorldPainter.LEVELS][], dry = new byte[WorldPainter.LEVELS][], height = new byte[WorldPainter.LEVELS][];
        final boolean[][] known = new boolean[WorldPainter.LEVELS][];
    }

    private final Map<Long, Sheet> all = new ConcurrentHashMap<>();

    private static long key(int rx, int rz) {
        return (long) rx << 32 | rz & 0xFFFFFFFFL;
    }

    /** @param land as from the surveyor @param seen a bit for each of 32 by 32 chunks, x first */
    void put(int rx, int rz, byte[] land, long[] seen) {
        Sheet s = new Sheet();
        int n = CELLS;
        s.ground[0] = new byte[n * n];
        s.height[0] = new byte[n * n];
        s.dry[0] = new byte[n * n];
        s.known[0] = new boolean[n * n];
        System.arraycopy(land, 0, s.ground[0], 0, n * n);
        System.arraycopy(land, n * n, s.height[0], 0, n * n);
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            int bit = (i >> 1) * 32 + (j >> 1);
            if (!Ground.of(s.ground[0][i * n + j]).river()) s.dry[0][i * n + j] = s.ground[0][i * n + j];
            s.known[0][i * n + j] = (seen[bit >> 6] >>> (bit & 63) & 1) != 0;
        }
        for (int level = 1; level < WorldPainter.LEVELS; level++) {
            int m = n >> level;
            s.ground[level] = new byte[m * m];
            s.height[level] = new byte[m * m];
            s.dry[level] = new byte[m * m];
            s.known[level] = new boolean[m * m];
            for (int i = 0; i < m; i++) for (int j = 0; j < m; j++) this.join(s, level, m, i, j);
        }
        this.all.put(key(rx, rz), s);
    }

    /** Four cells as one: what most of them are. Rivers are thin, and still wanted for a while. */
    private void join(Sheet s, int level, int m, int i, int j) {
        int up = 0, seen = 0, river = 0, rivers = 0, best = 0, most = 0;
        int[] four = new int[4];
        for (int k = 0; k < 4; k++) {
            int at = (i * 2 + (k & 1)) * m * 2 + j * 2 + (k >> 1), g = s.ground[level - 1][at];
            four[k] = s.dry[level - 1][at];
            up += s.height[level - 1][at] & 255;
            if (s.known[level - 1][at]) seen++;
            if (Ground.of(g).river()) {
                river = g;
                rivers++;
            }
        }
        for (int a : four) {
            int many = 0;
            for (int b : four) if (a == b && a != 0) many++;
            if (many > most) {
                most = many;
                best = a;
            }
        }
        int at = i * m + j;
        s.dry[level][at] = (byte) best;
        s.ground[level][at] = (byte) (best == 0 || rivers >= 2 && level <= 2 ? river : best);
        s.height[level][at] = (byte) (up / 4);
        s.known[level][at] = seen >= 2;
    }

    void clear() {
        this.all.clear();
    }

    boolean isEmpty() {
        return this.all.isEmpty();
    }

    private Sheet of(int level, int cx, int cz) {
        int n = CELLS >> level;
        return this.all.get(key(Math.floorDiv(cx, n), Math.floorDiv(cz, n)));
    }

    private static int at(int level, int cx, int cz) {
        int n = CELLS >> level;
        return Math.floorMod(cx, n) * n + Math.floorMod(cz, n);
    }

    @Override
    public int ground(int level, int cx, int cz) {
        Sheet s = this.of(level, cx, cz);
        return s == null ? 0 : s.ground[level][at(level, cx, cz)];
    }

    @Override
    public int height(int level, int cx, int cz) {
        Sheet s = this.of(level, cx, cz);
        return s == null ? 32 : s.height[level][at(level, cx, cz)] & 255;
    }

    @Override
    public boolean known(int level, int cx, int cz) {
        Sheet s = this.of(level, cx, cz);
        return s != null && s.known[level][at(level, cx, cz)];
    }
}
