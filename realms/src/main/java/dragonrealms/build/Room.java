package dragonrealms.build;

import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * The inside of a room of any outline. Furniture goes against its walls or in the middle, and never where it would cut off
 * a door, a stair or another piece of furniture.
 */
final class Room {
    /** a free piece of wall: where it starts and where its front looks */
    record Slot(int x, int z, Direction front) {
        /** @param side along the wall @param out away from it */
        int x(int side, int out) {
            return this.x + this.front.getClockWise().getStepX() * side + this.front.getStepX() * out;
        }

        int z(int side, int out) {
            return this.z + this.front.getClockWise().getStepZ() * side + this.front.getStepZ() * out;
        }
    }

    final Site site;
    final Brush b;
    final Style s;
    final RandomSource dice;
    /** where one stands, and how much air there is */
    final int y, high, house;
    private final int w, d;
    /** nothing with its front to this side for the moment, or null */
    Direction shun;
    private final boolean[][] cell, taken, keep;

    Room(Site site, Style style, Site.Lot lot, int y, int high) {
        this.site = site;
        this.b = lot.brush();
        this.s = style;
        this.dice = lot.dice();
        this.house = lot.house();
        this.y = y;
        this.high = high;
        this.w = lot.w();
        this.d = lot.d();
        this.cell = new boolean[this.w][this.d];
        this.taken = new boolean[this.w][this.d];
        this.keep = new boolean[this.w][this.d];
    }

    private Room(Site site, Brush b, Style s, RandomSource dice, int y, int high, int house, int w, int d) {
        this.site = site;
        this.b = b;
        this.s = s;
        this.dice = dice;
        this.y = y;
        this.high = high;
        this.house = house;
        this.w = w;
        this.d = d;
        this.cell = new boolean[w][d];
        this.taken = new boolean[w][d];
        this.keep = new boolean[w][d];
    }

    private boolean in(int x, int z) {
        return x >= 0 && z >= 0 && x < this.w && z < this.d;
    }

    /** adds a block of floor */
    void open(int x, int z) {
        if (this.in(x, z)) this.cell[x][z] = true;
    }

    void open(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) this.open(x, z);
    }

    boolean has(int x, int z) {
        return this.in(x, z) && this.cell[x][z];
    }

    boolean free(int x, int z) {
        return this.has(x, z) && !this.taken[x][z];
    }

    void take(int x, int z) {
        if (this.in(x, z)) this.taken[x][z] = true;
    }

    void release(int x, int z) {
        if (this.in(x, z)) this.taken[x][z] = false;
    }

    boolean kept(int x, int z) {
        return this.in(x, z) && this.keep[x][z];
    }

    /** nothing may be put here */
    void keep(int x, int z) {
        if (this.in(x, z)) this.keep[x][z] = true;
    }

    int area() {
        int n = 0;
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.cell[x][z]) n++;
        return n;
    }

    /** all that is free can be walked from any other free block, corners not counted */
    boolean whole() {
        int total = 0, sx = -1, sz = -1;
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.free(x, z)) {
            total++;
            if (sx < 0 || this.keep[x][z]) {
                sx = x;
                sz = z;
            }
        }
        if (sx < 0) return false;
        boolean[][] seen = new boolean[this.w][this.d];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        open.add(new int[]{sx, sz});
        seen[sx][sz] = true;
        int n = 0;
        while (!open.isEmpty()) {
            int[] c = open.poll();
            n++;
            for (Direction f : Kit.SIDES) {
                int x = c[0] + f.getStepX(), z = c[1] + f.getStepZ();
                if (!this.free(x, z) || seen[x][z]) continue;
                seen[x][z] = true;
                open.add(new int[]{x, z});
            }
        }
        return n == total;
    }

    /**
     * A free piece of wall, already taken.
     *
     * @param length along the wall
     * @param deep   away from it
     * @param tall   covers the wall: no windows behind
     * @param front  whether one has to be able to stand before it
     */
    Slot wall(int length, int deep, boolean tall, boolean front) {
        List<Slot> all = new ArrayList<>();
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.free(x, z)) for (Direction f : Kit.SIDES) all.add(new Slot(x, z, f));
        java.util.Collections.shuffle(all, new java.util.Random(this.dice.nextLong()));
        Slot best = null;
        int most = -1;
        for (Slot slot : all) {
            if (slot.front == this.shun) continue;
            boolean fits = true;
            int snug = 0;
            for (int i = 0; i < length && fits; i++) {
                int bx = slot.x(i, -1), bz = slot.z(i, -1);
                if (this.has(bx, bz) || !this.backed(bx, bz, tall)) fits = false;
                for (int o = 0; o < deep && fits; o++) if (!this.free(slot.x(i, o), slot.z(i, o)) || this.keep[slot.x(i, o)][slot.z(i, o)]) fits = false;
                if (fits && front && !this.free(slot.x(i, deep), slot.z(i, deep))) fits = false;
            }
            if (!fits) continue;
            for (int o = 0; o < deep; o++) {
                if (!this.free(slot.x(-1, o), slot.z(-1, o))) snug++;
                if (!this.free(slot.x(length, o), slot.z(length, o))) snug++;
            }
            if (snug <= most) continue;
            for (int i = 0; i < length; i++) for (int o = 0; o < deep; o++) this.taken[slot.x(i, o)][slot.z(i, o)] = true;
            if (this.whole()) {
                best = slot;
                most = snug;
            }
            for (int i = 0; i < length; i++) for (int o = 0; o < deep; o++) this.taken[slot.x(i, o)][slot.z(i, o)] = false;
            if (most >= 2 * deep) break;
        }
        if (best == null) return null;
        for (int i = 0; i < length; i++) {
            for (int o = 0; o < deep; o++) this.taken[best.x(i, o)][best.z(i, o)] = true;
            if (front) this.keep[best.x(i, deep)][best.z(i, deep)] = true;
        }
        return best;
    }

    private boolean backed(int x, int z, boolean tall) {
        if (!this.b.solid(x, this.y, z)) return false;
        return !tall || this.b.solid(x, this.y + 1, z);
    }

    /** a free piece in the middle with free floor all around */
    int[] middle(int wide, int deep) {
        int[] best = null;
        double close = 1e9, mx = 0, mz = 0, n = 0;
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.cell[x][z]) {
            mx += x;
            mz += z;
            n++;
        }
        mx = mx / n - (wide - 1) / 2.0;
        mz = mz / n - (deep - 1) / 2.0;
        for (int x = 1; x < this.w; x++) for (int z = 1; z < this.d; z++) {
            boolean fits = true;
            for (int i = -1; i <= wide && fits; i++) for (int j = -1; j <= deep && fits; j++) {
                boolean rim = i < 0 || j < 0 || i == wide || j == deep;
                if (!this.free(x + i, z + j) || !rim && this.keep[x + i][z + j]) fits = false;
            }
            double far = Math.hypot(x - mx, z - mz) + this.dice.nextDouble() * 0.5;
            if (fits && far < close) {
                close = far;
                best = new int[]{x, z};
            }
        }
        if (best != null) for (int i = 0; i < wide; i++) for (int j = 0; j < deep; j++) this.taken[best[0] + i][best[1] + j] = true;
        return best;
    }

    /** a free block where somebody can stand, the closest to that one; it stays free */
    BlockPos stand(int x, int z) {
        int bx = -1, bz = -1;
        double close = 1e9;
        for (int i = 0; i < this.w; i++) for (int j = 0; j < this.d; j++) {
            double far = Math.hypot(i - x, j - z);
            if (!this.free(i, j) || far >= close || !this.b.free(i, this.y + 1, j)) continue;
            close = far;
            bx = i;
            bz = j;
        }
        if (bx < 0) return null;
        this.keep[bx][bz] = true;
        this.b.air(bx, this.y, bz);
        this.taken[bx][bz] = false;
        return this.b.pos(bx, this.y, bz);
    }

    void work(Job job, int rank, int x, int z) {
        BlockPos at = this.stand(x, z);
        if (at != null) this.site.post(at, job, rank, this.house);
    }

    void work(Job job, int rank, Slot slot) {
        if (slot == null) this.work(job, rank, this.w / 2, this.d / 2);
        else this.work(job, rank, slot.x(0, 1), slot.z(0, 1));
    }

    /**
     * Puts a wall with a door across this room, close to that line, and gives the two halves.
     *
     * @param across whether the line is a value of x
     * @return this room alone if there is no place for a wall
     */
    List<Room> split(boolean across, int line, String wall, String door) {
        for (int off = 0; off < 6; off++) {
            int at = line + (off % 2 == 0 ? off / 2 : -(off + 1) / 2);
            List<int[]> row = new ArrayList<>(), doors = new ArrayList<>();
            boolean fits = true;
            int before = 0, after = 0, least = 999, most = -999;
            for (int i = 0; i < Math.max(this.w, this.d); i++) {
                int x = across ? at : i, z = across ? i : at;
                if (!this.has(x, z)) continue;
                if (this.taken[x][z]) fits = false;
                boolean kept = this.keep[x][z];
                int ax = across ? x - 1 : x, az = across ? z : z - 1, bx = across ? x + 1 : x, bz = across ? z : z + 1;
                if (this.free(ax, az) && this.free(bx, bz)) doors.add(new int[]{x, z, kept ? 1 : 0});
                else if (kept) fits = false;
                row.add(new int[]{x, z, kept ? 1 : 0});
            }
            for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.cell[x][z]) {
                int v = across ? x : z;
                least = Math.min(least, v);
                most = Math.max(most, v);
                if (v < at) before++;
                else after++;
            }
            int kept = (int) row.stream().filter(c -> c[2] == 1).count();
            if (!fits || doors.isEmpty() || kept > 1 || before < 9 || after - row.size() < 9 || at - least < 3 || most - at < 3) continue;
            if (!this.sound(across, at, false) || !this.sound(across, at, true)) continue;
            int[] gate = doors.get(this.dice.nextInt(doors.size()));
            for (int[] c : doors) if (c[2] == 1) gate = c;
            var paint = this.site.mix(wall);
            for (int[] c : row) for (int q = this.y; q < this.y + this.high + 12 && this.b.free(c[0], q, c[1]); q++) this.b.set(c[0], q, c[1], paint.at(c[0], q, c[1]));
            this.b.door(gate[0], this.y, gate[1], door, across ? Kit.E : Kit.S, this.dice.nextBoolean());
            List<Room> halves = new ArrayList<>();
            for (int half = 0; half < 2; half++) {
                Room room = new Room(this.site, this.b, this.s, this.dice, this.y, this.high, this.house, this.w, this.d);
                for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.cell[x][z] && (half == 0 ? (across ? x : z) < at : (across ? x : z) > at)) {
                    room.cell[x][z] = true;
                    room.taken[x][z] = this.taken[x][z];
                    room.keep[x][z] = this.keep[x][z];
                }
                room.keep(gate[0] + (across ? half * 2 - 1 : 0), gate[1] + (across ? 0 : half * 2 - 1));
                halves.add(room);
            }
            return halves;
        }
        return List.of(this);
    }

    /** one side of that line can be walked without crossing it */
    private boolean sound(boolean across, int at, boolean after) {
        boolean[][] was = new boolean[this.w][];
        for (int x = 0; x < this.w; x++) {
            was[x] = this.taken[x].clone();
            for (int z = 0; z < this.d; z++) if (after ? (across ? x : z) <= at : (across ? x : z) >= at) this.taken[x][z] = true;
        }
        boolean whole = this.whole();
        System.arraycopy(was, 0, this.taken, 0, this.w);
        return whole;
    }

    /** things of every day until the room does not look empty */
    void fill(String loot) {
        for (int i = 0; i < Math.min(6, this.area() / 12); i++) switch (this.dice.nextInt(6)) {
            case 0 -> this.plant();
            case 1 -> this.barrels(loot);
            case 2 -> this.shelves(1 + this.dice.nextInt(2));
            case 3 -> this.table(false);
            case 4 -> this.thing(this.dice.nextBoolean() ? "loom" : "cartography_table", false);
            default -> this.wardrobe();
        }
        this.rug(this.area() > 30 ? 2 : 1, this.area() > 45 ? 2 : 1);
    }

    /** two doors of wood over planks */
    boolean wardrobe() {
        Slot at = this.wall(2, 1, true, true);
        if (at == null) return false;
        for (int i = 0; i < 2; i++) for (int q = 0; q < 2; q++) this.b.set(at.x(i, 0), this.y + q, at.z(i, 0), q == 0 && i == 0 ? Kit.facing(Kit.of("barrel"), at.front) : Kit.with(Kit.of("stripped_" + this.log()), "axis", "y"));
        this.b.store(at.x(0, 0), this.y, at.z(0, 0), "barrel", at.front, "house");
        return true;
    }

    private String log() {
        return this.s.wood + (this.s.wood.equals("crimson") || this.s.wood.equals("warped") ? "_stem" : "_log");
    }

    // ---- furniture

    private void set(Slot s, int side, int out, int up, String text) {
        this.b.set(s.x(side, out), this.y + up, s.z(side, out), text);
    }

    private void face(Slot s, int side, int out, int up, String text) {
        this.b.set(s.x(side, out), this.y + up, s.z(side, out), Kit.facing(Kit.of(text), s.front));
    }

    private void stair(Slot s, int side, int out, int up, String family, Direction to, boolean hanging) {
        this.b.stairs(s.x(side, out), this.y + up, s.z(side, out), family, to, hanging);
    }

    /** @return whether there was room for it */
    boolean bed(boolean two, boolean barracks) {
        Slot at = this.wall(two ? 2 : 1, 2, false, false);
        boolean along = false;
        if (at == null && !two) {
            at = this.wall(2, 1, false, true);
            along = true;
        }
        if (at == null) return false;
        // from its foot or from its side one has to get out
        int broad = along || two ? 2 : 1, deep = along ? 1 : 2;
        int[] step = null;
        for (int o = deep; o >= 0 && step == null; o--) for (int side = o == deep ? 0 : -1; side <= broad && step == null; side += o == deep ? 1 : broad + 1)
            if ((o < deep || side < broad) && this.free(at.x(side, o), at.z(side, o))) step = new int[]{at.x(side, o), at.z(side, o)};
        if (step == null) {
            for (int side = 0; side < broad; side++) for (int o = 0; o < deep; o++) this.release(at.x(side, o), at.z(side, o));
            return false;
        }
        this.keep(step[0], step[1]);
        String color = this.site.any(this.s.beds);
        for (int i = 0; i < (two ? 2 : 1); i++) {
            BlockPos foot;
            if (along) foot = this.b.bed(at.x(0, 0), this.y, at.z(0, 0), color, at.front.getClockWise());
            else foot = this.b.bed(at.x(i, 1), this.y, at.z(i, 1), color, at.front.getOpposite());
            this.site.beds.add(new Site.Bed(foot, this.house, barracks));
        }
        if (this.dice.nextInt(3) > 0 && !barracks) {
            for (int side : new int[]{-1, two ? 2 : 1}) if (!along && this.free(at.x(side, 0), at.z(side, 0)) && !this.keep[at.x(side, 0)][at.z(side, 0)]) {
                this.taken[at.x(side, 0)][at.z(side, 0)] = true;
                if (!this.whole()) {
                    this.taken[at.x(side, 0)][at.z(side, 0)] = false;
                    continue;
                }
                this.set(at, side, 0, 0, this.s.wood + "_slab[type=top]");
                this.set(at, side, 0, 1, this.dice.nextBoolean() ? "candle[lit=true,candles=2]" : this.pot());
                break;
            }
        }
        return true;
    }

    String pot() {
        String flower = this.site.any(this.s.flowers);
        return switch (flower) {
            case "short_dry_grass", "moss_carpet" -> "potted_dead_bush";
            default -> "potted_" + flower;
        };
    }

    boolean chest(String loot) {
        Slot at = this.wall(1, 1, false, true);
        if (at == null) return false;
        this.b.store(at.x, this.y, at.z, "chest", at.front, loot);
        return true;
    }

    /** some barrels one over another */
    boolean barrels(String loot) {
        Slot at = this.wall(1 + this.dice.nextInt(2), 1, true, true);
        if (at == null) return false;
        for (int i = 0; i < 2; i++) {
            if (!(i == 0 || this.taken(at, i))) continue;
            this.b.set(at.x(i, 0), this.y, at.z(i, 0), "barrel[facing=up]");
            if (this.dice.nextBoolean()) this.b.set(at.x(i, 0), this.y + 1, at.z(i, 0), Kit.facing(Kit.of("barrel"), at.front));
        }
        this.b.store(at.x, this.y, at.z, "barrel", at.front, loot);
        return true;
    }

    private boolean taken(Slot s, int side) {
        int x = s.x(side, 0), z = s.z(side, 0);
        return this.has(x, z) && this.taken[x][z] && this.b.free(x, this.y, z);
    }

    boolean shelves(int length) {
        Slot at = this.wall(length, 1, true, false);
        if (at == null) return false;
        for (int i = 0; i < length; i++) for (int q = 0; q < Math.min(3, this.high); q++)
            if (q > 0 && this.dice.nextInt(6) == 0) this.b.set(at.x(i, 0), this.y + q, at.z(i, 0), Kit.facing(Kit.of("chiseled_bookshelf[slot_0_occupied=true,slot_1_occupied=true,slot_3_occupied=true,slot_4_occupied=" + this.dice.nextBoolean() + "]"), at.front));
            else this.set(at, i, 0, q, "bookshelf");
        return true;
    }

    /** a single thing against the wall that looks into the room */
    Slot thing(String text, boolean tall) {
        Slot at = this.wall(1, 1, tall, true);
        if (at != null) this.face(at, 0, 0, 0, text);
        return at;
    }

    /** a table with chairs, or with benches */
    boolean table(boolean big) {
        int wide = big ? 3 : 1;
        for (int t = 0; t < 2; t++) {
            boolean turn = t == 0 == this.dice.nextBoolean();
            // the chairs count as part of it
            int[] at = this.middle(turn ? 3 : wide, turn ? wide : 3);
            if (at == null) continue;
            for (int i = 0; i < wide; i++) {
                int x = at[0] + (turn ? 1 : i), z = at[1] + (turn ? i : 1);
                this.b.set(x, this.y, z, this.s.dark + "_slab[type=top]");
                if (i == wide / 2) this.b.set(x, this.y + 1, z, this.dice.nextInt(3) == 0 ? this.pot() : "candle[lit=true,candles=3]");
                else if (this.dice.nextInt(3) == 0) this.b.set(x, this.y + 1, z, "cake");
                for (int side = -1; side <= 1; side += 2) this.b.stairs(turn ? x + side : x, this.y, turn ? z : z + side, this.s.wood + "_planks", Direction.fromAxisAndDirection(turn ? Direction.Axis.X : Direction.Axis.Z, side > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE), false);
            }
            return true;
        }
        return false;
    }

    /** stove, cauldron, worktop and a shelf over them */
    Slot kitchen() {
        for (int length = 4; length > 1; length--) {
            Slot at = this.wall(length, 1, false, true);
            if (at == null) continue;
            for (int i = 0; i < length; i++) {
                if (i == 1) this.face(at, i, 0, 0, "smoker[lit=true]");
                else if (i == 2) this.set(at, i, 0, 0, "water_cauldron[level=3]");
                else if (i == 0) this.b.store(at.x(i, 0), this.y, at.z(i, 0), "barrel", at.front, "house_food");
                else this.set(at, i, 0, 0, this.s.dark + "_slab[type=top]");
                if (i != 1 && this.b.solid(at.x(i, -1), this.y + 2, at.z(i, -1)) && this.b.solid(at.x(i, -1), this.y + 1, at.z(i, -1))) this.shelf(at, i, 2);
            }
            return at;
        }
        return null;
    }

    private void shelf(Slot at, int side, int up) {
        this.face(at, side, 0, up, this.s.wood + "_shelf");
    }

    /** a hearth of stone with the fire in it; the chimney is of the house */
    Slot hearth(String stone) {
        Slot at = this.wall(3, 1, true, true);
        if (at == null) return null;
        for (int i = 0; i < 3; i++) {
            this.set(at, i, 0, 0, i == 1 ? "campfire[lit=true]" : stone);
            if (i == 1) this.stair(at, i, 0, 2, stone, at.front.getOpposite(), true);
            else {
                this.set(at, i, 0, 1, stone);
                this.stair(at, i, 0, 2, stone, at.front.getOpposite(), true);
            }
        }
        return at;
    }

    boolean plant() {
        Slot at = this.wall(1, 1, false, false);
        if (at == null) return false;
        this.set(at, 0, 0, 0, this.dice.nextBoolean() ? "decorated_pot" : this.pot());
        return true;
    }

    /** a rug on what is free around the middle; it lies under people, not under things */
    void rug(int rx, int rz) {
        double mx = 0, mz = 0, n = 0;
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.cell[x][z]) {
            mx += x;
            mz += z;
            n++;
        }
        if (n == 0) return;
        int cx = (int) Math.round(mx / n), cz = (int) Math.round(mz / n);
        String a = this.site.any(this.s.rugs), c = this.site.any(this.s.rugs);
        for (int x = cx - rx; x <= cx + rx; x++) for (int z = cz - rz; z <= cz + rz; z++) if (this.free(x, z) && this.b.free(x, this.y, z)) this.b.set(x, this.y, z, (Math.abs(x - cx) == rx || Math.abs(z - cz) == rz ? a : c) + "_carpet");
    }

    /** lamps under the ceiling, or on the walls if it is too high */
    void lamps(int count) {
        for (int i = 0; i < count; i++) {
            List<int[]> all = new ArrayList<>();
            for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.cell[x][z] && !this.keep[x][z] && this.b.free(x, this.y + this.high - 1, z) && this.b.free(x, this.y + this.high - 2, z) && this.b.solid(x, this.y + this.high, z)) all.add(new int[]{x, z});
            if (all.isEmpty()) break;
            double mx = 0, mz = 0;
            for (int[] c : all) {
                mx += c[0] / (double) all.size();
                mz += c[1] / (double) all.size();
            }
            int[] best = all.getFirst();
            for (int[] c : all) if (count == 1 ? Math.hypot(c[0] - mx, c[1] - mz) < Math.hypot(best[0] - mx, best[1] - mz) : this.dice.nextInt(4) == 0) best = c;
            if (this.high >= 3) this.b.set(best[0], this.y + this.high - 1, best[1], Kit.with(Kit.of(this.s.lamp), "hanging", "true"));
        }
    }

    /** torches on the walls, for rooms without a ceiling to hang anything from */
    void torches(int count) {
        String torch = this.s.lamp.startsWith("soul") ? "soul_wall_torch" : "wall_torch";
        List<Slot> all = new ArrayList<>();
        for (int x = 0; x < this.w; x++) for (int z = 0; z < this.d; z++) if (this.cell[x][z] && this.b.free(x, this.y + 2, z)) for (Direction f : Kit.SIDES)
            if (!this.has(x - f.getStepX(), z - f.getStepZ()) && this.b.solid(x - f.getStepX(), this.y + 2, z - f.getStepZ())) all.add(new Slot(x, z, f));
        for (int i = 0; i < count && !all.isEmpty(); i++) {
            Slot at = all.remove(this.dice.nextInt(all.size()));
            this.b.set(at.x, this.y + 2, at.z, Kit.facing(Kit.of(torch), at.front));
            all.removeIf(o -> Math.abs(o.x - at.x) + Math.abs(o.z - at.z) < 4);
        }
    }

    // ---- whole rooms

    /** @param beds how many should fit @return how many did */
    int bedroom(int beds) {
        int n = 0;
        while (n < beds) {
            boolean two = beds - n >= 2 && this.area() > 14 && this.dice.nextBoolean();
            if (this.bed(two, false)) n += two ? 2 : 1;
            else if (!two || !this.bed(false, false)) break;
            else n++;
        }
        this.chest("house");
        if (this.area() > 12 && this.dice.nextBoolean()) this.shelves(1);
        if (this.area() > 14 && this.dice.nextBoolean()) this.wardrobe();
        if (this.area() > 16) this.plant();
        if (this.area() > 40) this.fill("house");
        else this.rug(1, 1);
        this.torches(this.area() > 30 ? 2 : 1);
        return n;
    }

    void living(boolean cook) {
        if (cook) this.kitchen();
        this.table(this.area() > 34);
        if (this.dice.nextInt(3) > 0) this.barrels("house_food");
        if (this.dice.nextInt(3) == 0) this.shelves(1 + this.dice.nextInt(2));
        Slot at = this.dice.nextInt(3) == 0 ? this.thing("loom", false) : this.dice.nextBoolean() ? this.thing("crafting_table", false) : null;
        if (this.area() > 24) this.plant();
        if (at == null && this.dice.nextBoolean()) this.chest("house");
    }
}
