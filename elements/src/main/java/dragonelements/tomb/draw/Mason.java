package dragonelements.tomb.draw;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What the seven mausoleums have in common, however different they look: rooms are cut out of a mass and lined on all sides with
 * the masonry of their element, which cannot be broken; the only way in is a gate with a lock; inside there are as many cages, chests
 * and pieces of a dragon forge as in the mausoleum of ice.
 */
final class Mason {
    static final int CAGES = 13, CHESTS = 17;
    private static final int[][] SIDES = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    private static final String[] NAMES = {"east", "south", "west", "north"};

    final Sketch s;
    final Dice dice;
    final Sketch.Paint wall, floor;
    final String carved, bars, element;
    private final int side, tall;
    private final boolean[] inside;
    private final List<Runnable> last = new ArrayList<>();
    /** where people walk through: nothing stands there */
    private final List<int[]> ways = new ArrayList<>();
    private boolean closed;

    Mason(Sketch s, String element) {
        this.s = s;
        this.dice = s.dice;
        this.element = element;
        String own = "iceandfire:mausoleum_" + element, hard = "[unbreakable=true]";
        String bricks = own + "_bricks" + hard, cracked = own + "_cracked_bricks" + hard, tiles = own + "_tiles" + hard;
        this.wall = (x, y, z) -> s.noise(x * 0.4 + 50, y * 0.4, z * 0.4) * 0.6 + s.noise(x * 1.7, y * 1.7, z * 1.7) * 0.4 > 0.53 ? cracked : bricks;
        this.floor = Sketch.plain(tiles);
        this.carved = own + "_carved" + hard;
        this.bars = "iceandfire:mausoleum_bars" + hard;
        this.side = s.radius * 2 + 1;
        this.tall = s.down + s.up + 1;
        this.inside = new boolean[this.side * this.side * this.tall];
    }

    private int index(int x, int y, int z) {
        int r = this.s.radius;
        return Math.abs(x) > r || Math.abs(z) > r || y < -this.s.down || y > this.s.up ? -1 : ((x + r) * this.side + z + r) * this.tall + y + this.s.down;
    }

    boolean in(int x, int y, int z) {
        int i = this.index(x, y, z);
        return i >= 0 && this.inside[i];
    }

    // ---- rooms

    interface Shape {
        boolean has(double x, double z);
    }

    void cut(int x, int y, int z) {
        int i = this.index(x, y, z);
        if (i < 0) throw new IllegalStateException(this.element + ": a room reaches out of the drawing");
        this.inside[i] = true;
        this.s.set(x, y, z, Sketch.AIR);
    }

    void room(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = y0; y <= y1; y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) this.cut(x, y, z);
    }

    void room(int y0, int y1, Shape shape) {
        int r = this.s.radius;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (shape.has(x, z)) for (int y = y0; y <= y1; y++) this.cut(x, y, z);
    }

    /** Masonry around all that was cut: nobody gets in but through the gate. */
    void close() {
        int r = this.s.radius;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = -this.s.down; y <= this.s.up; y++) {
            if (this.in(x, y, z)) continue;
            boolean near = false;
            for (int a = -1; a <= 1 && !near; a++) for (int b = -1; b <= 1 && !near; b++) for (int c = -1; c <= 1 && !near; c++) near = this.in(x + a, y + b, z + c);
            if (near) this.s.set(x, y, z, (this.in(x, y + 1, z) ? this.floor : this.wall).at(x, y, z));
        }
        this.closed = true;
        this.last.forEach(Runnable::run);
    }

    // ---- what divides them

    void wall(int x0, int y0, int z0, int x1, int y1, int z1) {
        this.s.box(x0, y0, z0, x1, y1, z1, this.wall);
    }

    /** an opening in what divides two rooms */
    void door(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
            for (int y = y0; y <= y1; y++) if (this.in(x, y, z)) this.s.set(x, y, z, Sketch.AIR);
            this.way(x, y0, z);
        }
    }

    void way(int x, int y, int z) {
        this.ways.add(new int[]{x, y, z});
    }

    private static double turn(double a) {
        a %= 360;
        return a > 180 ? a - 360 : a < -180 ? a + 360 : a;
    }

    /** 0 is south, 90 is east */
    static double angle(double x, double z) {
        return Math.toDegrees(Math.atan2(x, z));
    }

    /** A round wall with openings at some angles, each about three wide. */
    void ring(double r, int y0, int y1, double... doors) {
        int n = this.s.radius;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            double d = Math.hypot(x, z), a = angle(x, z);
            if (Math.abs(d - r) > 0.71 || !this.in(x, y0, z)) continue;
            boolean open = false;
            for (double door : doors) open |= Math.abs(turn(a - door)) * Math.PI / 180 * r < 1.6;
            for (int y = y0; y <= y1; y++) if (this.in(x, y, z) && !(open && y < y0 + 3)) this.s.set(x, y, z, this.wall.at(x, y, z));
            if (open) this.way(x, y0, z);
        }
    }

    /** A wall outwards from the middle, with an opening of two or three between those distances (none when they are equal). */
    void spoke(double angle, double r0, double r1, int y0, int y1, double from, double to) {
        double sx = Math.sin(Math.toRadians(angle)), cz = Math.cos(Math.toRadians(angle));
        int n = this.s.radius;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            double along = x * sx + z * cz, off = Math.abs(x * cz - z * sx);
            if (along < r0 || along > r1 || off > 0.71 || !this.in(x, y0, z)) continue;
            boolean open = from < to && along >= from && along <= to;
            for (int y = y0; y <= y1; y++) if (this.in(x, y, z) && !(open && y < y0 + 3)) this.s.set(x, y, z, this.wall.at(x, y, z));
            if (open) this.way(x, y0, z);
        }
    }

    // ---- stairs

    /** Steps up from the floor under (x, y, z), of some width to the right hand; the way over them is cut too. */
    void flight(int x, int y, int z, int dir, int steps, int wide, String stairs) {
        int dx = SIDES[dir][0], dz = SIDES[dir][1], ex = -dz, ez = dx;
        for (int i = -1; i <= steps; i++) for (int w = 0; w < wide; w++) {
            int px = x + dx * i + ex * w, pz = z + dz * i + ez * w, h = y + Math.clamp(i, -1, steps - 1);
            for (int k = i < 0 || i == steps ? 1 : 0; k <= 3; k++) this.cut(px, h + k, pz);
            this.way(px, i < 0 ? y : y + steps, pz);
        }
        this.last.add(() -> {
            for (int i = 0; i < steps; i++) for (int w = 0; w < wide; w++) {
                int px = x + dx * i + ex * w, pz = z + dz * i + ez * w;
                this.s.set(px, y + i, pz, stairs + "[facing=" + NAMES[dir] + "]");
                for (int k = y; k < y + i; k++) this.s.set(px, k, pz, this.wall.at(px, k, pz));
            }
        });
    }

    /** the holes of the stairs, seen from the floor above, get a low wall around them, but where one steps out */
    void rail(int y, String wall) {
        int n = this.s.radius;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            if (!this.in(x, y, z) || !this.s.open(x, y, z) || this.s.open(x, y - 1, z)) continue;
            boolean edge = false, out = false;
            for (int[] d : SIDES) edge |= this.s.open(x + d[0], y, z + d[1]) && this.s.open(x + d[0], y - 1, z + d[1]) && this.s.open(x + d[0], y - 2, z + d[1]);
            for (int[] w : this.ways) out |= w[0] == x && w[1] == y && w[2] == z;
            if (edge && !out) this.s.set(x, y, z, wall);
        }
    }

    // ---- the gate, the forge, and those who keep it

    /** Three by three, in a wall that looks north or south; the lock is in the middle. */
    void gate(int x, int y, int z) {
        for (int a = -2; a <= 2; a++) for (int b = 0; b <= 3; b++) this.s.set(x + a, y + b, z, Math.abs(a) == 2 || b == 3 ? this.carved : this.bars);
        this.s.set(x, y + 1, z, "iceandfire:mausoleum_lock");
        for (int a = -1; a <= 1; a++) for (int b = -3; b <= 3; b++) this.way(x + a, y, z + b);
    }

    /** What is left of a dragon forge: as many pieces, and as they lie, as in the mausoleum of ice. */
    void forge(int x, int y, int z) {
        String brick = "iceandfire:dragonforge_" + this.element + "_brick", bone = "iceandfire:dragon_bone_block[axis=y]";
        this.s.box(x - 2, y - 1, z - 2, x + 2, y - 1, z + 2, Sketch.plain(this.carved));
        int[][] bricks = {{0, 0, -1}, {0, 0, 0}, {1, 0, 0}, {-1, 1, -1}, {1, 1, -1}, {-1, 1, 1}, {1, 2, -1}}, bones = {{-1, 0, -1}, {1, 0, -1}, {-1, 0, 1}, {1, 0, 1}};
        for (int[] p : bricks) this.s.set(x + p[0], y + p[1], z + p[2], brick);
        for (int[] p : bones) this.s.set(x + p[0], y + p[1], z + p[2], bone);
        this.s.set(x + 1, y + 1, z, "iceandfire:dragonforge_" + this.element + "_input");
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) this.way(x + a, y, z + b);
    }

    private boolean floor(int x, int y, int z) {
        return this.in(x, y, z) && this.s.open(x, y, z) && this.s.open(x, y + 1, z) && !this.s.open(x, y - 1, z) && !this.s.get(x, y - 1, z).contains("stairs");
    }

    /** whether what is around this place stays in one piece when something stands on it */
    private boolean spare(int x, int y, int z) {
        int[][] around = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
        int changes = 0;
        for (int i = 0; i < 8; i++) if (this.floor(x + around[i][0], y, z + around[i][1]) != this.floor(x + around[(i + 1) % 8][0], y, z + around[(i + 1) % 8][1])) changes++;
        return changes <= 2;
    }

    private double wayFrom(int x, int y, int z) {
        double best = 99;
        for (int[] w : this.ways) if (Math.abs(w[1] - y) < 2) best = Math.min(best, Math.hypot(w[0] - x, w[2] - z));
        return best;
    }

    /** a side with a wall behind and room in front, or -1 */
    private int back(int x, int y, int z) {
        for (int i = 0; i < 4; i++) {
            int dx = SIDES[i][0], dz = SIDES[i][1];
            if (!this.s.open(x - dx, y, z - dz) && !this.s.get(x - dx, y, z - dz).contains("spawner") && this.floor(x + dx, y, z + dz)) return i;
        }
        return -1;
    }

    /** Cages along the walls, as far from each other as they can be, most of them with a chest beside; on each floor its part. */
    void people(int... heights) {
        List<int[]> free = new ArrayList<>();
        int n = this.s.radius;
        int[] room = new int[heights.length];
        for (int h = 0; h < heights.length; h++) for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            if (!this.floor(x, heights[h], z)) continue;
            room[h]++;
            if (this.back(x, heights[h], z) >= 0 && this.wayFrom(x, heights[h], z) > 1.5) free.add(new int[]{x, heights[h], z, h});
        }
        int all = 0;
        for (int r : room) all += r;
        int[] left = new int[heights.length];
        int given = 0;
        for (int h = 0; h < heights.length; h++) given += left[h] = h == heights.length - 1 ? CAGES - given : Math.round((float) CAGES * room[h] / all);
        List<int[]> put = new ArrayList<>();
        int chests = 0;
        for (int i = 0; i < CAGES; i++) {
            int[] best = free.stream().filter(p -> left[p[3]] > 0 && this.floor(p[0], p[1], p[2]) && this.spare(p[0], p[1], p[2])).max(Comparator.comparingDouble(p -> this.far(put, p) + this.s.noise(p[0] * 5.1, p[1], p[2] * 5.1))).orElseThrow(() -> new IllegalStateException(this.element + ": no room for a cage"));
            left[best[3]]--;
            this.s.set(best[0], best[1], best[2], "spawner");
            this.s.mark(best[0], best[1], best[2], "cage");
            put.add(best);
            if (this.beside(best)) chests++;
        }
        for (; chests < CHESTS; chests++) {
            int[] best = free.stream().filter(p -> this.floor(p[0], p[1], p[2]) && this.back(p[0], p[1], p[2]) >= 0 && this.spare(p[0], p[1], p[2])).max(Comparator.comparingDouble(p -> this.far(put, p) + this.s.noise(p[0] * 5.1, p[1], p[2] * 5.1))).orElseThrow(() -> new IllegalStateException(this.element + ": no room for a chest"));
            this.chest(best[0], best[1], best[2]);
            put.add(best);
        }
    }

    private double far(List<int[]> put, int[] p) {
        double best = 12;
        for (int[] q : put) best = Math.min(best, Math.hypot(p[0] - q[0], p[2] - q[2]) + Math.abs(p[1] - q[1]) * 2);
        return best;
    }

    private boolean beside(int[] p) {
        int from = this.dice.below(4);
        for (int i = 0; i < 4; i++) {
            int[] d = SIDES[(i + from) % 4];
            int x = p[0] + d[0], z = p[2] + d[1];
            if (this.floor(x, p[1], z) && this.back(x, p[1], z) >= 0 && this.spare(x, p[1], z) && this.wayFrom(x, p[1], z) > 1) {
                this.chest(x, p[1], z);
                return true;
            }
        }
        return false;
    }

    private void chest(int x, int y, int z) {
        this.s.set(x, y, z, "chest[facing=" + NAMES[this.back(x, y, z)] + "]");
        this.s.mark(x, y, z, "chest");
    }

    /** hangs something under the ceiling, every so many blocks */
    void hang(int y, int every, int chain, String links, String light) {
        int n = this.s.radius;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            if (Math.floorMod(x, every) != every / 2 || Math.floorMod(z + (Math.floorDiv(x, every) & 1) * every / 2, every) != 0) continue;
            int top = y;
            while (this.in(x, top + 1, z) && this.s.open(x, top + 1, z)) top++;
            if (!this.in(x, top, z) || !this.s.open(x, top, z) || this.s.open(x, top + 1, z) || top - chain < y + 2) continue;
            boolean clear = true;
            for (int i = 0; i <= chain; i++) clear &= this.s.open(x, top - i, z);
            if (!clear) continue;
            for (int i = 0; i < chain; i++) this.s.set(x, top - i, z, links);
            this.s.set(x, top - chain, z, light);
        }
    }

    /** a pillar from the floor to the ceiling */
    void pillar(int x, int y, int z, String foot, String shaft) {
        for (int k = y; this.in(x, k, z); k++) this.s.set(x, k, z, k == y || !this.in(x, k + 1, z) ? foot : shaft);
    }

    boolean closed() {
        return this.closed;
    }
}
