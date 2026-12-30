package dragonelements.tomb.draw;

/** Where shapes are drawn. Blocks are named as in commands: tuff, oak_wood[axis=x], iceandfire:ash. */
public interface Pen {
    /** @param block null leaves the place as it is */
    void set(int x, int y, int z, String block);

    /** only where nothing is */
    void put(int x, int y, int z, String block);

    static int floor(double v) {
        return (int) Math.floor(v);
    }

    static double sq(double v) {
        return v * v;
    }

    default void box(int x0, int y0, int z0, int x1, int y1, int z1, String block) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) this.set(x, y, z, block);
    }

    /** A round beam from one point to another, only where nothing is; pillars (names that end with _stem, _column, _pillar or _block of bone) lie along it. */
    default void beam(double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1, String block) {
        double ax = Math.abs(x1 - x0), ay = Math.abs(y1 - y0), az = Math.abs(z1 - z0), len = Math.sqrt(sq(ax) + sq(ay) + sq(az));
        String name = pillar(block) ? block + "[axis=" + (ay >= ax && ay >= az ? "y" : ax >= az ? "x" : "z") + "]" : block;
        int n = Math.max(1, (int) Math.ceil(len * 1.5));
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, x = x0 + (x1 - x0) * t, y = y0 + (y1 - y0) * t, z = z0 + (z1 - z0) * t, r = r0 + (r1 - r0) * t;
            int w = (int) Math.ceil(r);
            for (int a = -w; a <= w; a++) for (int b = -w; b <= w; b++) for (int c = -w; c <= w; c++) if (a * a + b * b + c * c <= r * r + 0.3) this.put(floor(x + a), floor(y + b), floor(z + c), name);
        }
    }

    static boolean pillar(String block) {
        return !block.contains("[") && (block.endsWith("_stem") || block.endsWith("_hyphae") || block.endsWith("_column") || block.endsWith("_pillar") || block.endsWith("_wood") || block.endsWith("_log") || block.equals("bone_block"));
    }
}
