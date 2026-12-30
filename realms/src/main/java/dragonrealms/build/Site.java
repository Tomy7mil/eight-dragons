package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** A place while it is being drawn: its ground, its plan, who sleeps and who works where. */
final class Site {
    /** somewhere to work; the lower its number, the sooner it gets somebody */
    record Post(BlockPos at, Job job, int rank, int house) {
    }

    /** the foot of a bed */
    record Bed(BlockPos at, int house, boolean barracks) {
    }

    /** a plot that has been given to a building: a brush whose zero is its back left corner, and the number of the house */
    record Lot(Brush brush, int w, int d, int house, RandomSource dice) {
    }

    /** how much one likes a plot; the least wins */
    @FunctionalInterface
    interface Taste {
        /** @param x middle of the plot @param out where the door looks */
        double of(int x, int z, Direction out, int walk);
    }

    final Kind kind;
    final Race race;
    final Faith faith;
    final Style style;
    final Plan plan;
    final Land land;
    /** how it has grown, or null if it is of the time when all places grew alike */
    final Design design;
    final RandomSource dice;
    final List<Bed> beds = new ArrayList<>();
    final List<Post> posts = new ArrayList<>();
    /** every way in of a house, just outside: from here one has to be able to reach the square */
    final List<BlockPos> doors = new ArrayList<>();
    int houses;
    /** what stands where, by the number of the house */
    final java.util.Map<Integer, Building> buildings = new java.util.LinkedHashMap<>();
    /** it lies under water: the ground stays as it is, and the sea too */
    boolean drowned;
    /** where one comes in, if not from anywhere */
    BlockPos entry;
    /** the way in of those who do not want to be seen, outside the walls */
    BlockPos burrow, burrow2;
    /** the foot of the ivy outside, the middle of the hall of the thieves, the vault of the palace, and the sand of the arena */
    BlockPos ivy, guild, vault, arena;
    /** where people train, where parties leave, and where envoys are received, if there is a place for that */
    BlockPos yard, caravan, envoys;
    /** the middles of the squares besides the main one */
    final List<BlockPos> squares = new ArrayList<>();
    /**
     * A house that is still being built.
     *
     * @param whole what will stand in every block of its plot, as far as that is something else than now
     */
    record Half(Lot lot, java.util.Map<BlockPos, BlockState> whole, java.util.Map<BlockPos, String> loot, List<BlockPos> beds, List<Plan.Spot> people) {
    }

    final List<Half> halves = new ArrayList<>();
    /** the place has prospered: what was half built is finished */
    boolean grown;
    /** who lives here besides the lineage of the place, one of this many */
    int strangers = 6;

    Site(Kind kind, Race race, Faith faith, Style style, long seed, int down, int up, int sea, Land.Ground ground, int cx, int cy, int cz) {
        this.kind = kind;
        this.race = race;
        this.faith = faith;
        this.style = style;
        this.plan = new Plan(Places.reach(kind), down, up, seed);
        this.design = Design.of(seed);
        this.dice = this.plan.dice;
        this.land = new Land(Places.reach(kind), switch (kind) {
            case HAMLET -> 11;
            case TOWN -> 14;
            case CITY, KINGDOM -> 24;
            case BIG_HAMLET -> 12;
            case INN -> 11;
        }, sea, ground, cx, cy, cz);
    }

    /** something small that belongs to no place */
    Site(int radius, int blend, Race race, Faith faith, Style style, long seed, int down, int up, int sea, Land.Ground ground, int cx, int cy, int cz) {
        this.kind = Kind.HAMLET;
        this.race = race;
        this.faith = faith;
        this.style = style;
        this.plan = new Plan(radius, down, up, seed);
        this.design = null;
        this.dice = this.plan.dice;
        this.land = new Land(radius, blend, sea, ground, cx, cy, cz);
    }

    /** the side that it looks to: its main gate, downhill, or the water */
    Direction front() {
        return CityShape.gate(this.plan.seed);
    }

    private Paint foot;

    /** what holds the earth back */
    Paint foot() {
        if (this.foot == null) this.foot = this.mix(this.style.foot);
        return this.foot;
    }

    Paint mix(String text) {
        return this.plan.mix(text);
    }

    <T> T any(List<T> all) {
        return all.get(this.dice.nextInt(all.size()));
    }

    Building building(Lot lot) {
        return this.buildings.computeIfAbsent(lot.house, _ -> new Building(lot));
    }

    void post(BlockPos at, Job job, int rank, int house) {
        this.posts.add(new Post(at, job, rank, house));
    }

    // ---- streets

    /** The way that costs least over the hills, in steps of three blocks. @param fresh keeps away from the streets that there are */
    List<double[]> way(double x0, double z0, double x1, double z1, double hills, double wander, boolean fresh) {
        int n = this.land.radius / STEP, gx = Math.clamp((int) Math.round(x1 / STEP), -n, n) * STEP, gz = Math.clamp((int) Math.round(z1 / STEP), -n, n) * STEP;
        return this.seek(x0, z0, (x, z) -> x == gx && z == gz, (_, _) -> false, hills, wander, fresh);
    }

    private static final int STEP = 3;

    /** columns, from the centre */
    interface Area {
        boolean has(int x, int z);
    }

    private List<double[]> seek(double x0, double z0, Area goal, Area shut, double hills, double wander, boolean fresh) {
        int step = STEP, n = this.land.radius / step, side = n * 2 + 1;
        double[] cost = new double[side * side];
        int[] from = new int[side * side];
        java.util.Arrays.fill(cost, 1e18);
        int start = (Math.clamp((int) Math.round(x0 / step), -n, n) + n) * side + Math.clamp((int) Math.round(z0 / step), -n, n) + n, end = -1;
        record Node(int at, double cost) {
        }
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::cost));
        cost[start] = 0;
        from[start] = -1;
        open.add(new Node(start, 0));
        while (!open.isEmpty()) {
            Node node = open.poll();
            if (node.cost > cost[node.at]) continue;
            int i = node.at / side, j = node.at % side;
            if (goal.has((i - n) * step, (j - n) * step)) {
                end = node.at;
                break;
            }
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                int p = i + a, q = j + b;
                if (a == 0 && b == 0 || p < 0 || q < 0 || p >= side || q >= side) continue;
                int x = (p - n) * step, z = (q - n) * step, next = p * side + q;
                byte use = this.land.use(x, z);
                if (use == Land.HOUSE || use == Land.WALL || use == Land.KEEP || use == Land.PROP || shut.has(x, z)) continue;
                double length = Math.hypot(a, b), rise = (this.land.soft(x, z) - this.land.soft((i - n) * step, (j - n) * step)) / (length * step);
                double c = node.cost + length * (1 + hills * (rise * rise * 40 + Math.max(0, Math.abs(rise) - 0.4) * 60) + wander * this.plan.noise(x * 0.06 + 40, 3, z * 0.06) + (this.land.wet(x, z) ? 2 : 0)) * (use == Land.PLAZA && fresh ? 9 : use == Land.STREET ? fresh ? 2.5 : 0.45 : 1);
                if (c >= cost[next]) continue;
                cost[next] = c;
                from[next] = node.at;
                open.add(new Node(next, c));
            }
        }
        List<double[]> way = new ArrayList<>();
        if (end < 0) return way;
        for (int at = end; at >= 0; at = from[at]) way.addFirst(new double[]{(at / side - n) * step, (at % side - n) * step});
        for (int k = 0; k < 2; k++) {
            List<double[]> soft = new ArrayList<>();
            soft.add(way.getFirst());
            for (int i = 0; i + 1 < way.size(); i++) {
                double[] a = way.get(i), b = way.get(i + 1);
                soft.add(new double[]{a[0] * 0.75 + b[0] * 0.25, a[1] * 0.75 + b[1] * 0.25});
                soft.add(new double[]{a[0] * 0.25 + b[0] * 0.75, a[1] * 0.25 + b[1] * 0.75});
            }
            soft.add(way.getLast());
            way = soft;
        }
        return way;
    }

    void street(List<double[]> way, double half) {
        for (int i = 0; i + 1 < way.size(); i++) {
            double[] a = way.get(i), b = way.get(i + 1);
            int n = (int) (Math.hypot(b[0] - a[0], b[1] - a[1]) * 2) + 1;
            for (int k = 0; k <= n; k++) this.dab(Mth.lerp(k / (double) n, a[0], b[0]), Mth.lerp(k / (double) n, a[1], b[1]), half);
        }
    }

    /** where the roads end: the place, where they lead to, and half of their breadth */
    record End(double x, double z, double dx, double dz, double half) {
    }

    final List<End> ends = new ArrayList<>();

    private void end(double[] from, double[] to, double half) {
        double far = Math.max(0.01, Math.hypot(to[0] - from[0], to[1] - from[1]));
        this.ends.add(new End(to[0], to[1], (to[0] - from[0]) / far, (to[1] - from[1]) / far, half));
    }

    /** a street that ends in the fields */
    void lane(List<double[]> way, double half) {
        this.street(way, half);
        if (way.size() > 6) this.end(way.get(way.size() - 5), way.getLast(), half);
    }

    /**
     * A road that begins at a known height and climbs as gently as streets do until it is on the ground of the world. Where it
     * cannot get there it ends before the hill.
     */
    void road(double x0, double z0, double height, double half, Area goal, Area shut) {
        List<double[]> way = this.seek(x0, z0, goal, shut, 1, 0.6, false);
        if (way.isEmpty()) return;
        way.addFirst(new double[]{x0, z0});
        // one point for every block: x, z and height
        List<double[]> all = new ArrayList<>();
        double h = height;
        int good = 0;
        for (int i = 0; i + 1 < way.size(); i++) {
            double[] a = way.get(i), b = way.get(i + 1);
            int n = Math.max(1, (int) Math.round(Math.hypot(b[0] - a[0], b[1] - a[1])));
            double by = Math.hypot(b[0] - a[0], b[1] - a[1]) / n * 0.42;
            for (int k = i == 0 ? 0 : 1; k <= n; k++) {
                double x = Mth.lerp(k / (double) n, a[0], b[0]), z = Mth.lerp(k / (double) n, a[1], b[1]), want = this.land.soft((int) Math.round(x), (int) Math.round(z));
                if (!all.isEmpty()) h = Math.clamp(want, h - by, h + by);
                all.add(new double[]{x, z, h});
                if (Math.abs(want - h) < 1.2) good = all.size();
            }
        }
        if (good < all.size()) all = all.subList(0, Math.max(good, Math.min(all.size(), 9)));
        java.util.Map<Long, double[]> cells = new java.util.HashMap<>();
        for (double[] p : all) for (int x = Mth.floor(p[0] - half); x <= p[0] + half + 1; x++) for (int z = Mth.floor(p[1] - half); z <= p[1] + half + 1; z++) {
            double far = Math.hypot(x - p[0], z - p[1]);
            if (far > half + 0.2 || this.land.use(x, z) != Land.FREE) continue;
            cells.merge((long) x << 32 | z & 0xffffffffL, new double[]{far, p[2]}, (a, b) -> a[0] <= b[0] ? a : b);
        }
        cells.forEach((k, v) -> {
            int x = (int) (k >> 32), z = (int) (long) k;
            this.land.use(x, z, Land.STREET);
            this.land.soft[this.land.index(x, z)] = (float) v[1];
        });
        this.end(all.get(Math.max(0, all.size() - 5)), all.getLast(), half);
    }

    void street(double x0, double z0, double x1, double z1, double half) {
        this.street(List.of(new double[]{x0, z0}, new double[]{x1, z1}), half);
    }

    private void dab(double x, double z, double half) {
        for (int px = Mth.floor(x - half); px <= x + half + 1; px++) for (int pz = Mth.floor(z - half); pz <= z + half + 1; pz++)
            if (Math.hypot(px - x, pz - z) <= half + 0.2 && this.land.use(px, pz) == Land.FREE) this.land.use(px, pz, Land.STREET);
    }

    /** a square of any outline, all at the same height */
    void plaza(double cx, double cz, double r, double bumps, int height) {
        this.land.flatten(cx, cz, r + 2, height, 14);
        for (int x = Mth.floor(cx - r * 1.4); x <= cx + r * 1.4; x++) for (int z = Mth.floor(cz - r * 1.4); z <= cz + r * 1.4; z++) {
            double a = Math.atan2(z - cz, x - cx), far = r * (1 + bumps * (this.plan.noise(Math.cos(a) * 1.3 + 7, 1, Math.sin(a) * 1.3) - 0.5));
            if (Math.hypot(x - cx, z - cz) <= far && this.land.use(x, z) == Land.FREE) this.land.pad(x, z, height, Land.PLAZA);
        }
    }

    // ---- plots

    private static int turnX(Rotation t, int x, int z) {
        return switch (t) {
            case NONE -> x;
            case CLOCKWISE_90 -> -z;
            case CLOCKWISE_180 -> -x;
            case COUNTERCLOCKWISE_90 -> z;
        };
    }

    private static int turnZ(Rotation t, int x, int z) {
        return switch (t) {
            case NONE -> z;
            case CLOCKWISE_90 -> x;
            case CLOCKWISE_180 -> -z;
            case COUNTERCLOCKWISE_90 -> -x;
        };
    }

    Lot lot(int w, int d, int door, int gap, double steep, Taste taste) {
        Lot lot = this.lot(w, d, door, gap, steep, 3, taste);
        // on bad ground one has to dig more
        return lot != null ? lot : this.lot(w, d, door, gap, steep + 3, 5, taste);
    }

    /**
     * Looks for the best place along the streets for a building, and takes it.
     *
     * @param door  where on the front the door is
     * @param gap   how much must stay free at both sides and behind
     * @param steep how much the ground may rise or fall under it
     * @param walk  how far from the street at most
     * @return null if there is none
     */
    Lot lot(int w, int d, int door, int gap, double steep, int walk, Taste taste) {
        this.land.count();
        double best = 1e18;
        int bx = 0, bz = 0, bWalk = 0, bPad = 0;
        Rotation bTurn = null;
        int r = this.land.radius;
        for (Rotation turn : Rotation.values()) {
            int ox = turnX(turn, 0, 1), oz = turnZ(turn, 0, 1);
            Direction out = turn.rotate(Direction.SOUTH);
            for (int way : this.land.ways) {
                int sx = way / this.land.side - r, sz = way % this.land.side - r;
                if (this.land.use(sx - ox, sz - oz) != Land.FREE) continue;
                // no pillar in front of a door
                int up = Math.floorDiv(this.land.halves(sx, sz), 2);
                if (this.design != null && (!this.plan.free(sx, up + 1, sz) || !this.plan.free(sx + ox, up + 1, sz + oz))) continue;
                for (int k = 1; k <= walk; k++) {
                    if (this.land.use(sx - ox * k, sz - oz * k) != Land.FREE) break;
                    if (this.design != null && !this.plan.free(sx - ox * k, up + 1, sz - oz * k)) break;
                    int fx = sx - ox * (k + 1), fz = sz - oz * (k + 1);   // the door
                    int x = fx - turnX(turn, door, d - 1), z = fz - turnZ(turn, door, d - 1);
                    int ax = x + turnX(turn, -gap, -gap), az = z + turnZ(turn, -gap, -gap), cx = x + turnX(turn, w - 1 + gap, d - 1), cz = z + turnZ(turn, w - 1 + gap, d - 1);
                    if (!this.land.room(Math.min(ax, cx), Math.min(az, cz), Math.max(ax, cx), Math.max(az, cz))) continue;
                    int mx = x + turnX(turn, w / 2, d / 2), mz = z + turnZ(turn, w / 2, d / 2);
                    double score = taste.of(mx, mz, out, k) + (this.plan.hash(sx, k, sz) & 255) / 255.0 * 3 + k * 0.7;
                    if (score >= best) continue;
                    int at = Math.floorDiv(this.land.halves(sx, sz), 2);
                    // too deep down a mountain to be drawn
                    if (at < 8 - Places.DOWN || at > Places.up(this.kind) - 34) break;
                    float mean = 0, low = 1e9F, high = -1e9F;
                    for (int i = 0; i < 9; i++) {
                        int lx = i % 3 * (w - 1) / 2, lz = i / 3 * (d - 1) / 2;
                        float h = this.land.soft(x + turnX(turn, lx, lz), z + turnZ(turn, lx, lz));
                        mean += h / 9;
                        low = Math.min(low, h);
                        high = Math.max(high, h);
                    }
                    int pad = Math.clamp(Math.round(mean), at - k + 1, at + k - 1);
                    score += Math.max(high - pad, pad - low) * 1.5;
                    if (Math.max(high - pad, pad - low) > steep || score >= best) continue;
                    best = score;
                    bx = x;
                    bz = z;
                    bWalk = k;
                    bPad = pad;
                    bTurn = turn;
                }
            }
        }
        if (bTurn == null) return null;
        return this.take(bx, bz, bTurn, w, d, door, bPad, bWalk);
    }

    /** Takes a plot that is known to be free. @param walk length of the way from its door to the street */
    Lot take(int x, int z, Rotation turn, int w, int d, int door, int pad, int walk) {
        for (int i = 0; i < w; i++) for (int j = 0; j < d; j++) this.land.pad(x + turnX(turn, i, j), z + turnZ(turn, i, j), pad, Land.HOUSE);
        int ex = x + turnX(turn, door, d + walk), ez = z + turnZ(turn, door, d + walk), end = Math.floorDiv(this.land.halves(ex, ez), 2);
        int before = pad;
        for (int k = 0; k < walk; k++) {
            int px = x + turnX(turn, door, d + k), pz = z + turnZ(turn, door, d + k), h = pad + Math.clamp(end - pad, -k, k);
            this.land.pad(px, pz, h, Land.STREET);
            if (k > 0 && h > before) this.plan.set(x + turnX(turn, door, d + k - 1), before + 1, z + turnZ(turn, door, d + k - 1), k == 1 ? Kit.AIR : this.step(turn.rotate(Direction.SOUTH)));
            if (k > 0 && h < before) this.plan.set(px, h + 1, pz, this.step(turn.rotate(Direction.NORTH)));
            before = h;
        }
        for (int i = 0; i < w; i++) for (int k = 0; k < 3; k++) {
            int px = x + turnX(turn, i, d + k), pz = z + turnZ(turn, i, d + k);
            if (this.land.use(px, pz) == Land.STREET && i == door) continue;
            if (this.land.use(px, pz) != Land.FREE) break;
            this.land.use(px, pz, Land.YARD);
        }
        this.doors.add(new BlockPos(x + turnX(turn, door, d), pad + 1, z + turnZ(turn, door, d)));
        Lot lot = new Lot(new Brush(this.plan, x, pad, z, turn), w, d, this.houses++, this.dice);
        this.building(lot).door = this.doors.getLast();
        return lot;
    }

    /**
     * The last ground that is levelled may move a street after a plot has been taken beside it: where a door has ended up two or more
     * over or under the street, steps are laid. To be called when the streets are paved.
     */
    void thresholds() {
        Paint foot = this.mix(this.style.foot);
        for (Building house : this.buildings.values()) {
            if (house.door == null) continue;
            Direction out = house.lot.brush().turn.rotate(Direction.SOUTH);
            int x = house.door.getX(), z = house.door.getZ(), floor = house.door.getY() - 1, dx = out.getStepX(), dz = out.getStepZ(), k = 0;
            while (k < 7 && !this.paved(x + dx * k, z + dz * k)) k++;
            // the street that it led to is gone: then to the end of its own path
            if (k == 7) for (k = 1; k < 7 && this.land.use(x + dx * k, z + dz * k) == Land.STREET; ) k++;
            // is there a leap on the way?
            boolean leap = false;
            for (int j = 0, before = floor; j <= k && k < 7; j++) {
                int y = this.land.level(x + dx * j, z + dz * j);
                leap |= Math.abs(y - before) > 1;
                before = y;
            }
            if (!leap) {
                // where one stands before the door: a step higher or lower than it
                int here = this.land.level(x, z);
                if (here != floor) {
                    BlockPos at = new BlockPos(x, here + 1, z);
                    this.doors.replaceAll(d -> d.equals(house.door) ? at : d);
                    house.door = at;
                }
                continue;
            }
            // from the sill outwards, always one step after the other
            int high = floor;
            boolean stair = false;
            for (int j = 0; j < 11; j++) {
                int px = x + dx * j, pz = z + dz * j, y = this.land.level(px, pz);
                if (j == 0 && y > floor) {
                    // dug free before the door
                    this.plan.set(px, floor, pz, foot.at(px, floor, pz));
                    for (int q = floor + 1; q <= y + 2; q++) this.plan.set(px, q, pz, Kit.AIR);
                    continue;
                }
                // the last step of a stair down needs ground right under it
                if (Math.abs(y - high) <= 1 && !(stair && y < high)) {
                    high = y;
                    stair = false;
                    if (j >= k) break;
                    continue;
                }
                byte use = this.land.use(px, pz);
                if (use != Land.STREET && use != Land.PLAZA && use != Land.YARD && use != Land.FREE && !(use == Land.PROP && this.plan.free(px, y + 1, pz))) break;
                boolean down = y < high;
                int at = down ? high : high + 1;
                for (int q = Math.min(y, at - 1); q < at; q++) this.plan.set(px, q, pz, foot.at(px, q, pz));
                this.plan.set(px, at, pz, this.step(down ? out.getOpposite() : out));
                for (int q = at + 1; q <= Math.max(at + 3, y + 2); q++) this.plan.set(px, q, pz, Kit.AIR);
                high = down ? high - 1 : high + 1;
                stair = down;
            }
        }
    }

    private boolean paved(int x, int z) {
        byte use = this.land.use(x, z);
        return (use == Land.STREET || use == Land.PLAZA) && this.land.pad(x, z) == Short.MIN_VALUE;
    }

    private BlockState step(Direction up) {
        return Kit.facing(Kit.of(this.style.step + "_stairs"), up);
    }

    // ---- once all is standing

    /** Paves streets and squares, and puts gardens in front of the houses. */
    void pave() {
        this.land.settle();
        Paving own = this.design == null ? null : new Paving(this);
        Paint path = own == null ? this.mix(this.style.path) : (x, _, z) -> own.street(x, z), square = own == null ? this.mix(this.style.square) : (x, _, z) -> own.square(x, z);
        BlockState slab = Kit.of(this.style.step + "_slab");
        int r = this.land.radius;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            byte use = this.land.use(x, z);
            int y = this.land.level(x, z);
            if (use == Land.STREET || use == Land.PLAZA) {
                if (this.plan.get(x, y, z) == null) this.plan.set(x, y, z, use == Land.PLAZA ? square.at(x, y, z) : path.at(x, y, z));
                for (int q = 1; q <= 3; q++) if (this.plan.get(x, y + q, z) == null) this.plan.set(x, y + q, z, Kit.AIR);
                if (use == Land.STREET && this.land.pad(x, z) == Short.MIN_VALUE && (this.land.halves(x, z) & 1) != 0 && this.plan.free(x, y + 1, z) && this.plan.free(x, y + 2, z)) this.plan.set(x, y + 1, z, slab);
            }
        }
        if (this.design != null) this.thresholds();
        this.posts();
    }

    /** two posts with lamps where a road leaves; and a small shrine behind them if a hill stands in the way */
    void posts() {
        for (End e : this.ends) {
            int x = (int) Math.round(e.x), z = (int) Math.round(e.z), y = this.land.level(x, z);
            for (int side = -1; side <= 1; side += 2) {
                int px = (int) Math.round(e.x - e.dz * side * (e.half + 1.6)), pz = (int) Math.round(e.z + e.dx * side * (e.half + 1.6)), py = this.land.level(px, pz);
                if (this.land.use(px, pz) != Land.FREE || Math.abs(py - y) > 2 || py <= this.land.sea || this.plan.get(px, py + 1, pz) != null) continue;
                for (int q = -1; q <= 3; q++) this.plan.set(px, py + q, pz, q < 2 ? this.foot().at(px, q, pz) : Kit.of(q == 2 ? this.style.rail : this.style.lamp));
                this.land.use(px, pz, Land.PROP);
            }
            int ahead = this.land.level((int) Math.round(e.x + e.dx * 6), (int) Math.round(e.z + e.dz * 6));
            if (ahead - y < 4) continue;
            boolean along = Math.abs(e.dz) >= Math.abs(e.dx);
            Direction back = along ? e.dz > 0 ? Direction.NORTH : Direction.SOUTH : e.dx > 0 ? Direction.WEST : Direction.EAST;
            int sx = x - back.getStepX() * 2, sz = z - back.getStepZ() * 2;
            for (int a = -1; a <= 1; a++) for (int d = 0; d <= 1; d++) {
                int px = sx + (along ? a : 0) - back.getStepX() * d, pz = sz + (along ? 0 : a) - back.getStepZ() * d;
                for (int q = 0; q <= 4; q++) {
                    boolean niche = a == 0 && d == 0 && (q == 2 || q == 3);
                    this.plan.set(px, y + q, pz, q == 4 ? Kit.of(this.style.step + "_slab") : niche ? q == 2 ? Kit.of("candle[lit=true,candles=3]") : Kit.AIR : this.foot().at(px, q, pz));
                }
                if (d == 0 && a != 0) this.plan.set(px + back.getStepX(), y + 1, pz + back.getStepZ(), Kit.of(this.any(this.style.flowers)));
            }
        }
    }

    /** nothing stands here: the ground is free and so is the air over it */
    boolean open(int x, int z) {
        if (this.land.use(x, z) != Land.FREE && this.land.use(x, z) != Land.YARD) return false;
        int y = this.land.level(x, z);
        return this.plan.free(x, y + 1, z) && this.plan.free(x, y + 2, z) && this.plan.get(x, y, z) == null;
    }

    /** not a nook that nobody gets out of */
    private boolean broad(int x, int y, int z) {
        int open = 0;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            byte use = this.land.use(x + i, z + j);
            if ((use == Land.STREET || use == Land.PLAZA) && Math.abs(this.land.level(x + i, z + j) + 1 - y) <= 1 && this.plan.free(x + i, y + 1, z + j)) open++;
        }
        return open >= 6;
    }

    /** a free block of the streets or the square, at some distance from the centre, that is not in front of a door */
    BlockPos corner(double from, double to) {
        for (int t = 0; t < 200; t++) {
            double a = this.dice.nextDouble() * Math.PI * 2, r = from + (to - from) * this.dice.nextDouble();
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r), y = this.land.level(x, z) + 1;
            byte use = this.land.use(x, z);
            if (use != Land.STREET && use != Land.PLAZA || !this.plan.free(x, y, z) || !this.plan.free(x, y + 1, z)) continue;
            BlockState under = this.plan.get(x, y - 1, z);
            if (under != null && (under.isAir() || !under.getFluidState().isEmpty())) continue;
            if (this.design != null && !this.broad(x, y, z)) continue;
            boolean busy = false;
            for (Post p : this.posts) busy |= p.at.distSqr(new BlockPos(x, y, z)) < 9;
            for (BlockPos p : this.doors) busy |= p.distSqr(new BlockPos(x, y, z)) < 4;
            if (!busy) return new BlockPos(x, y, z);
        }
        return null;
    }

    /** guards along the streets */
    void patrol(int count, double from, double to, int rank) {
        for (int i = 0; i < count; i++) {
            BlockPos at = this.corner(from, to);
            if (at != null) this.post(at, Job.GUARD, rank + i, -1);
        }
    }

    /** those who have nothing else to do are about in the streets */
    Post idle(double far) {
        BlockPos at = this.corner(3, far);
        if (at == null) return null;
        Job[] jobs = {Job.FARMER, Job.FARMER, Job.MERCHANT, Job.HUNTER, Job.MINER, Job.TAMER, Job.COOK, Job.SMITH, Job.FARMER, Job.MAGE};
        return new Post(at, jobs[this.dice.nextInt(jobs.length)], 90, -1);
    }

    /** Gives everybody a bed and a job. @param most how many people at most */
    void settle(int most, java.util.function.Supplier<Post> more) {
        List<Bed> free = new ArrayList<>(this.beds);
        if (Places.modern(this.plan.seed)) {
            java.util.Set<Integer> empty = Dwelling.reserve(this);
            free.removeIf(bed -> empty.contains(bed.house));
        }
        this.posts.sort(Comparator.comparingInt(Post::rank));
        List<Post> todo = new ArrayList<>(this.posts);
        while (todo.size() < Math.min(most, free.size())) {
            Post post = more.get();
            if (post == null) break;
            todo.add(post);
        }
        int count = 0;
        // first those who live where they work
        for (boolean own : new boolean[]{true, false}) for (var it = todo.iterator(); it.hasNext() && count < most; ) {
            Post post = it.next();
            Bed best = null;
            double far = 1e18;
            for (Bed bed : free) {
                boolean guard = post.job.fights;
                if (own ? bed.house != post.house : bed.barracks != guard && !(guard && this.beds.stream().noneMatch(Bed::barracks))) continue;
                double d = bed.at.distSqr(post.at);
                if (d < far) {
                    far = d;
                    best = bed;
                }
            }
            if (best == null) continue;
            free.remove(best);
            it.remove();
            count++;
            Race race = this.dice.nextInt(this.strangers) == 0 ? Race.values()[this.dice.nextInt(Race.values().length)] : this.race;
            this.plan.spots.add(new Plan.Spot(post.at, post.job, race, best.at));
        }
    }

    /** Who moves into the houses that are still being built: one for every bed, out in the streets by day. To be called last. */
    void later() {
        // the parapet of a canal or the wall of a terrace may stand before a door: then one waits closer to it
        for (Building house : this.buildings.values()) {
            BlockPos door = house.door;
            if (door == null || this.plan.free(door.getX(), door.getY(), door.getZ()) && this.plan.free(door.getX(), door.getY() + 1, door.getZ())) continue;
            Direction in = house.lot.brush().turn.rotate(Direction.NORTH);
            for (int j = 1; j <= 3; j++) {
                BlockPos at = door.relative(in, j).atY(house.lot.brush().oy + 1);
                if (!this.plan.free(at.getX(), at.getY(), at.getZ()) || !this.plan.free(at.getX(), at.getY() + 1, at.getZ()) || !this.plan.solid(at.getX(), at.getY() - 1, at.getZ())) continue;
                this.doors.replaceAll(d -> d.equals(door) ? at : d);
                house.door = at;
                break;
            }
        }
        // what came later stands where somebody belongs: a step aside
        for (int i = 0; i < this.plan.spots.size(); i++) {
            Plan.Spot s = this.plan.spots.get(i);
            if (this.plan.free(s.at().getX(), s.at().getY(), s.at().getZ()) && this.plan.free(s.at().getX(), s.at().getY() + 1, s.at().getZ())) continue;
            BlockPos aside = null;
            for (BlockPos p : BlockPos.betweenClosed(s.at().offset(-2, -1, -2), s.at().offset(2, 1, 2))) {
                if (!this.plan.free(p.getX(), p.getY(), p.getZ()) || !this.plan.free(p.getX(), p.getY() + 1, p.getZ()) || !this.plan.solid(p.getX(), p.getY() - 1, p.getZ())) continue;
                BlockPos q = p.immutable();
                if (this.plan.spots.stream().anyMatch(o -> o.at().equals(q))) continue;
                if (aside == null || q.distSqr(s.at()) < aside.distSqr(s.at())) aside = q;
            }
            if (aside != null) this.plan.spots.set(i, new Plan.Spot(aside, s.job(), s.race(), s.home()));
        }
        RandomSource own = new net.minecraft.world.level.levelgen.LegacyRandomSource(this.plan.seed + 20);
        Job[] jobs = {Job.FARMER, Job.MERCHANT, Job.HUNTER, Job.MINER, Job.SMITH, Job.COOK, Job.TAMER, Job.MAGE};
        for (Half half : this.halves) for (BlockPos bed : half.beds) {
            BlockPos door = this.building(half.lot).door;
            BlockPos at = null;
            for (int t = 0; t < 60 && at == null; t++) {
                int x = door.getX() + own.nextInt(17) - 8, z = door.getZ() + own.nextInt(17) - 8, y = this.land.level(x, z) + 1;
                BlockPos p = new BlockPos(x, y, z);
                if (this.land.use(x, z) != Land.STREET && this.land.use(x, z) != Land.PLAZA || !this.plan.free(x, y, z) || !this.plan.free(x, y + 1, z) || !this.plan.solid(x, y - 1, z)) continue;
                boolean busy = half.people.stream().anyMatch(s -> s.at().distSqr(p) < 2);
                for (Plan.Spot s : this.plan.spots) busy |= s.at().distSqr(p) < 2;
                if (!busy) at = p;
            }
            if (at != null) half.people.add(new Plan.Spot(at, jobs[own.nextInt(jobs.length)], this.race, bed));
        }
        if (this.grown) for (Half half : this.halves) this.plan.spots.addAll(half.people);
    }
}
