package dragonrealms.build;

import dragonrealms.build.Mark.Arm;
import dragonrealms.build.Mark.Sort;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Shows the way: looks at a finished place and says where signs, signposts and boards go. It never changes the drawing, so that
 * places that were built before there were any signs get them too.
 */
final class Signs {
    /** what the arms of the signposts lead to, the most wanted first */
    private static final List<String> WANTED = List.of("tavern", "temple", "market", "smithy", "gate", "mage_tower", "palace", "town_hall", "food_shop", "barracks", "guardhouse", "hunt_shop", "cloth_shop", "stables", "mage_shop", "mill", "mine", "lumber", "keep", "envoys", "market_hall", "training_yard", "caravan_yard", "granary", "warehouse", "hostel");
    /** the same in a capital, where there is more to see */
    private static final List<String> SIGHTS = List.of("tavern", "temple", "market", "palace", "gate", "university", "arena", "baths", "theatre", "smithy", "mage_tower", "town_hall", "food_shop", "hunt_shop", "cloth_shop", "mage_shop", "stables", "barracks", "guardhouse", "mill", "lumber", "envoys", "market_hall", "training_yard", "caravan_yard", "warehouse", "hostel");
    /** buildings with a sign over their door */
    private static final Set<String> NAMED = Set.of("tavern", "temple", "smithy", "mage_tower", "palace", "university", "arena", "theatre", "baths", "town_hall", "food_shop", "barracks", "guardhouse", "hunt_shop", "cloth_shop", "stables", "mage_shop", "mill", "mine", "lumber", "cloister", "envoys", "market_hall", "granary", "warehouse", "hostel");

    private final Site site;
    private final Guide guide;
    private final Plan plan;
    private final Land land;
    private final int r, side;
    private final List<Mark> marks = new ArrayList<>();
    private final Set<BlockPos> used = new HashSet<>();
    private final boolean[] walk;
    /** for everything that one may look for: how far it is from every column of the streets */
    private final Map<String, float[]> far = new LinkedHashMap<>();
    private int group;
    /** how much bigger this is than a city */
    private final int shift;
    /** from here the main gate is always straight ahead */
    private final BlockPos base;
    /** a hamlet or less: there is little to point at */
    private final boolean tiny;

    private Signs(Site site, Guide guide) {
        this.site = site;
        this.guide = guide;
        this.plan = site.plan;
        this.land = site.land;
        this.r = this.land.radius;
        this.side = this.r * 2 + 1;
        Outline walls = Outline.of(site.kind, site.plan.seed);
        this.shift = walls != null ? walls.gates.getFirst().out() - CityShape.WALL : CityShape.shift(site.kind);
        this.base = walls != null ? walls.plan(walls.gates.getFirst().side(), 0, 0) : BlockPos.ZERO;
        this.tiny = site.kind.rank() <= 0;
        this.walk = new boolean[this.side * this.side];
    }

    static List<Mark> of(Site site, Guide guide) {
        Signs signs = new Signs(site, guide);
        signs.doors();
        if (!site.drowned) {
            signs.streets();
            if (site.kind.walled()) signs.gate();
            signs.square();
            signs.crossings();
            signs.rim();
            // always the last ones: the others keep their numbers in places that have been there for long
            signs.sales();
        }
        return List.copyOf(signs.marks);
    }

    private void add(Sort sort, BlockPos at, Direction facing, String text, List<Arm> arms) {
        this.marks.add(new Mark(sort, this.group, at.immutable(), facing, text, arms));
    }

    // ---- over the doors

    private String picture(String id) {
        return id.equals("temple") ? "temple_" + this.site.faith.id() : id;
    }

    private void doors() {
        for (Guide.Lodge l : this.guide.lodges) {
            if (NAMED.contains(l.id()) && l.door() != null) {
                this.group++;
                BlockPos old = null;
                for (BlockPos p : this.plan.signs.keySet()) if (this.within(l, p) && (old == null || p.compareTo(old) < 0)) old = p;
                if (old != null) this.hang(Sort.TRADE, old, l.front(), this.picture(l.id()));
                else this.over(l);
                if (l.id().equals("tavern")) this.great(l);
            }
            if (!l.id().equals("house")) this.limits(l);
        }
    }

    private boolean within(Guide.Lodge l, BlockPos p) {
        int a = l.side(p.getX(), p.getZ()), b = l.deep(p.getX(), p.getZ());
        return a >= 0 && b >= 0 && a < l.w() && b < l.d();
    }

    private void hang(Sort sort, BlockPos at, Direction out, String text) {
        this.add(sort, at, out, text, List.of());
        this.used.add(at);
    }

    private boolean free(BlockPos p) {
        BlockState s = this.plan.get(p.getX(), p.getY(), p.getZ());
        return s == null || s.isAir();
    }

    private boolean solid(BlockPos p) {
        return this.plan.solid(p.getX(), p.getY(), p.getZ());
    }

    /** on the front beside the door, or over it */
    private void over(Guide.Lodge l) {
        Direction out = l.front(), right = out.getCounterClockWise();
        BlockPos best = null;
        double least = 1e9;
        for (int side = -7; side <= 7; side++) for (int up = 2; up <= 5; up++) for (int in = -1; in <= 12; in++) {
            BlockPos p = l.door().relative(right, side).relative(out, -in).above(up);
            if (!this.free(p) || !this.solid(p.relative(out, -1)) || !this.free(p.relative(out))) continue;
            // from the outside in: the first wall is the one that people see
            double score = Math.abs(side) + (side == 0 ? 1.5 : 0) + Math.abs(up - 2.5) * 0.8 + in * 0.9;
            if (score < least && !this.used.contains(p)) {
                least = score;
                best = p;
            }
            break;
        }
        if (best != null) this.hang(Sort.TRADE, best, out, this.picture(l.id()));
    }

    /** the great sign, on the floor over the door */
    private void great(Guide.Lodge l) {
        Direction out = l.front(), right = out.getCounterClockWise();
        record Place(BlockPos at, double score) {
        }
        List<Place> places = new ArrayList<>();
        for (int side = -9; side <= 9; side++) for (int up = 3; up <= 7; up++) for (int in = -1; in <= 12; in++) {
            BlockPos p = l.door().relative(right, side).relative(out, -in).above(up);
            if (!this.solid(p.relative(out, -1))) continue;
            boolean clear = true;
            for (int y = -1; y <= 1; y++) for (int k = 0; k <= 1; k++) clear &= this.free(p.relative(out, k).above(y));
            if (clear) places.add(new Place(p, Math.abs(side) * 0.6 + Math.abs(up - 4) + in * 1.2));
            break;
        }
        places.sort(Comparator.comparingDouble(Place::score));
        this.group++;
        for (int i = 0; i < Math.min(3, places.size()); i++) this.hang(Sort.TAVERN, places.get(i).at, out, "tavern");
    }

    // ---- who may not go on

    /** beside doors that lead from where everybody may be to where not everybody may */
    private void limits(Guide.Lodge l) {
        for (int x = 0; x < l.w(); x++) for (int z = 0; z < l.d(); z++) for (int y = -1; y <= 14; y++) {
            BlockPos p = this.pos(l, x, y, z);
            BlockState s = this.plan.get(p.getX(), p.getY(), p.getZ());
            if (s == null || !(s.getBlock() instanceof DoorBlock) || s.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) continue;
            Direction f = s.getValue(DoorBlock.FACING);
            for (Direction out : new Direction[]{f, f.getOpposite()}) {
                BlockPos here = p.relative(out), there = p.relative(out, -1);
                Access a = this.access(here), b = this.access(there);
                if (a != Access.PUBLIC || b == Access.PUBLIC) continue;
                this.group++;
                String text = b == Access.FORBIDDEN ? "forbidden" : "private";
                for (Direction beside : new Direction[]{out.getClockWise(), out.getCounterClockWise()}) this.plate(here.relative(beside).above(), out, text);
                this.plate(here.above(2), out, text);
                for (Direction beside : new Direction[]{out.getClockWise(), out.getCounterClockWise()}) this.plate(here.relative(beside, 2).above(), out, text);
            }
        }
        if (l.stairs() != null && Building.rules(l.id())[0] == Access.PUBLIC && Building.rules(l.id())[1] != Access.PUBLIC) this.near(l.stairs(), "private");
        for (BlockPos limit : l.limits()) this.near(limit, "forbidden");
    }

    /** at the doors of the houses that are for sale */
    private void sales() {
        for (Dwelling home : this.guide.homes) {
            this.group++;
            BlockPos door = home.door();
            for (Direction out : Kit.SIDES) {
                BlockState s = this.plan.get(door.getX() - out.getStepX(), door.getY(), door.getZ() - out.getStepZ());
                boolean close = s != null && s.getBlock() instanceof DoorBlock;
                for (int in = 0; in <= 4 && !close; in++) {
                    BlockPos p = door.relative(out, -in);
                    BlockState q = this.plan.get(p.getX(), p.getY(), p.getZ());
                    close = q != null && q.getBlock() instanceof DoorBlock;
                    if (close) door = p.relative(out);
                }
                if (!close) continue;
                for (int side : new int[]{1, -1, 2, -2}) for (int up : new int[]{1, 0}) this.plate(door.relative(out.getClockWise(), side).above(up), out, "sale:" + home.index());
                this.plate(door.above(2), out, "sale:" + home.index());
                break;
            }
        }
    }

    private Access access(BlockPos p) {
        return this.guide.zone(p.getX(), p.getY(), p.getZ()).access();
    }

    private void plate(BlockPos at, Direction out, String text) {
        if (this.free(at) && this.solid(at.relative(out, -1)) && !this.used.contains(at)) this.hang(Sort.PLATE, at, out, text);
    }

    /** on the closest wall at the height of the eyes */
    private void near(BlockPos feet, String text) {
        this.group++;
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-2, 1, -2), feet.offset(2, 1, 2))) all.add(p.immutable());
        all.sort(Comparator.comparingDouble(p -> p.distSqr(feet.above())));
        int n = 0;
        for (BlockPos p : all) {
            if (!this.free(p) || this.plan.get(p.getX(), p.getY(), p.getZ()) == null || this.site.design != null && this.doorway(p)) continue;
            for (Direction out : Kit.SIDES) if (n < 3 && this.solid(p.relative(out, -1)) && this.free(p.relative(out)) && !this.used.contains(p)) {
                this.hang(Sort.PLATE, p, out, text);
                n++;
            }
        }
    }

    /** right behind or before a door */
    private boolean doorway(BlockPos p) {
        for (Direction f : Kit.SIDES) {
            BlockState s = this.plan.get(p.getX() + f.getStepX(), p.getY(), p.getZ() + f.getStepZ());
            if (s != null && s.getBlock() instanceof DoorBlock) return true;
        }
        return false;
    }

    private BlockPos pos(Guide.Lodge l, int x, int y, int z) {
        return switch (l.turn()) {
            case NONE -> new BlockPos(l.x() + x, l.y() + y, l.z() + z);
            case CLOCKWISE_90 -> new BlockPos(l.x() - z, l.y() + y, l.z() + x);
            case CLOCKWISE_180 -> new BlockPos(l.x() - x, l.y() + y, l.z() - z);
            case COUNTERCLOCKWISE_90 -> new BlockPos(l.x() + z, l.y() + y, l.z() - x);
        };
    }

    // ---- the streets

    private int index(int x, int z) {
        return (x + this.r) * this.side + z + this.r;
    }

    private boolean walk(int x, int z) {
        return Math.abs(x) <= this.r && Math.abs(z) <= this.r && this.walk[this.index(x, z)];
    }

    private void streets() {
        for (int x = -this.r; x <= this.r; x++) for (int z = -this.r; z <= this.r; z++) {
            byte use = this.land.use(x, z);
            int y = this.land.level(x, z);
            this.walk[this.index(x, z)] = (use == Land.STREET || use == Land.PLAZA || use == Land.WALL && this.site.kind.walled() && this.guide.zone(x, y + 1, z).building().equals("gate")) && this.low(x, y + 1, z) && this.plan.free(x, y + 2, z);
        }
        List<String> wanted = this.site.kind == Kind.KINGDOM ? SIGHTS : WANTED;
        Map<String, List<BlockPos>> goals = new LinkedHashMap<>();
        for (String id : wanted) for (Guide.Lodge l : this.guide.lodges) if (l.id().equals(id) && l.door() != null) goals.computeIfAbsent(id, _ -> new ArrayList<>()).add(l.door());
        if (!this.tiny) goals.put("market", List.of(new BlockPos(0, 1, 0)));
        if (this.site.kind.walled()) {
            Direction out = CityShape.gate(this.plan.seed);
            goals.put("gate", List.of(this.base.relative(out, 84 + this.shift)));
        }
        for (String id : wanted) if (goals.containsKey(id)) this.far.put(id, this.spread(goals.get(id)));
        // where there is little to see it is good to know at least where the roads go
        if (this.tiny) for (Site.End e : this.site.ends) {
            BlockPos end = new BlockPos((int) Math.round(e.x()), 1, (int) Math.round(e.z()));
            this.far.putIfAbsent("road_" + Direction.getApproximateNearest(e.x(), 0, e.z()).getSerializedName(), this.spread(List.of(end)));
        }
    }

    /** nothing higher than a slab */
    private boolean low(int x, int y, int z) {
        BlockState s = this.plan.get(x, y, z);
        return s == null || s.isAir() || !s.isSolidRender() && Kit.get(s, "type").equals("bottom") || s.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock;
    }

    /** the length of the way along the streets from everywhere to the closest of these */
    private float[] spread(List<BlockPos> goals) {
        float[] far = new float[this.walk.length];
        Arrays.fill(far, 1e9F);
        record Step(int x, int z, float far) {
        }
        PriorityQueue<Step> open = new PriorityQueue<>((a, b) -> Float.compare(a.far, b.far));
        for (BlockPos goal : goals) {
            BlockPos start = null;
            double best = 1e9;
            int reach = goal.getX() == 0 && goal.getZ() == 0 ? 9 : 6;
            for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) if (this.walk(goal.getX() + x, goal.getZ() + z) && x * x + z * z < best) {
                best = x * x + z * z;
                start = goal.offset(x, 0, z);
            }
            if (start != null) open.add(new Step(start.getX(), start.getZ(), (float) Math.sqrt(best)));
        }
        while (!open.isEmpty()) {
            Step s = open.poll();
            int i = this.index(s.x, s.z);
            if (far[i] <= s.far) continue;
            far[i] = s.far;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                int x = s.x + a, z = s.z + b;
                if (a == 0 && b == 0 || !this.walk(x, z) || Math.abs(this.land.level(x, z) - this.land.level(s.x, s.z)) > 1) continue;
                if (a != 0 && b != 0 && (!this.walk(s.x + a, s.z) || !this.walk(s.x, s.z + b))) continue;
                float next = s.far + (a != 0 && b != 0 ? 1.414F : 1);
                if (next < far[this.index(x, z)]) open.add(new Step(x, z, next));
            }
        }
        return far;
    }

    /** the arms of a post at some column of the streets */
    private List<Arm> arms(int x, int z, int most) {
        List<Arm> arms = new ArrayList<>();
        boolean mage = false, guard = false;
        for (Map.Entry<String, float[]> goal : this.far.entrySet()) {
            float[] far = goal.getValue();
            float whole = far[this.index(x, z)];
            // what one stands before needs no arm
            if (whole > 1e8 || whole < (this.tiny ? 4 : 7) || arms.size() >= most) continue;
            String id = goal.getKey();
            if (id.equals("mage_shop") && mage || id.equals("guardhouse") && guard) continue;
            mage |= id.equals("mage_tower");
            guard |= id.equals("barracks");
            int px = x, pz = z;
            for (int step = 0; step < 40 && Math.hypot(px - x, pz - z) < 9; step++) {
                int bx = px, bz = pz;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (this.walk(px + a, pz + b) && far[this.index(px + a, pz + b)] < far[this.index(bx, bz)]
                        && (a == 0 || b == 0 || this.walk(px + a, pz) && this.walk(px, pz + b))) {
                    bx = px + a;
                    bz = pz + b;
                }
                if (bx == px && bz == pz) break;
                px = bx;
                pz = bz;
            }
            if (Math.hypot(px - x, pz - z) < 2.5) continue;
            float turn = Math.round((float) Math.toDegrees(Math.atan2(-(px - x), pz - z)) / 15) * 15;
            // three to one side are enough: who goes there will find the next post
            if (arms.stream().filter(a -> Math.abs(Mth.wrapDegrees(a.turn() - turn)) <= 20).count() >= 3) continue;
            arms.add(new Arm(this.picture(id), turn));
        }
        return arms;
    }

    // ---- posts and boards

    private boolean plant(int x, int y, int z) {
        BlockState s = this.plan.get(x, y, z);
        return s == null || s.isAir() || s.canBeReplaced() || s.getBlock() instanceof net.minecraft.world.level.block.VegetationBlock;
    }

    /** something may stand on this column that is so high, and nobody will miss the room */
    private boolean room(int x, int z, int high) {
        byte use = this.land.use(x, z);
        if (use != Land.FREE && use != Land.YARD && use != Land.PLAZA || this.land.near(x, z) > 2) return false;
        int y = this.land.level(x, z);
        if (y <= this.land.sea) return false;
        BlockState ground = this.plan.get(x, y, z);
        if (ground != null && !ground.isSolidRender()) return false;
        for (int q = 1; q <= high; q++) if (!this.plant(x, y + q, z) || this.used.contains(new BlockPos(x, y + q, z))) return false;
        for (BlockPos d : this.site.doors) if (Math.abs(d.getX() - x) + Math.abs(d.getZ() - z) < 4) return false;
        for (Guide.Lodge l : this.guide.lodges) if (l.door() != null && Math.abs(l.door().getX() - x) + Math.abs(l.door().getZ() - z) < 4) return false;
        for (Plan.Spot s : this.plan.spots) if (Math.abs(s.at().getX() - x) + Math.abs(s.at().getZ() - z) < 3 && Math.abs(s.at().getY() - y) < 4) return false;
        return true;
    }

    private void take(int x, int z, int high) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) for (int q = 1; q <= high; q++) this.used.add(new BlockPos(x + a, this.land.level(x, z) + q, z + b));
    }

    /** the closest column of the streets */
    private BlockPos street(int x, int z, int reach) {
        BlockPos best = null;
        double least = 1e9;
        for (int a = -reach; a <= reach; a++) for (int b = -reach; b <= reach; b++) if (this.walk(x + a, z + b) && a * a + b * b < least) {
            least = a * a + b * b;
            best = new BlockPos(x + a, 0, z + b);
        }
        return best;
    }

    /** A post close to a crossing. @return whether there was a place for it */
    private boolean post(int cx, int cz, int reach, int most, boolean square) {
        record Place(int x, int z, double score) {
        }
        List<Place> places = new ArrayList<>();
        for (int x = cx - reach; x <= cx + reach; x++) for (int z = cz - reach; z <= cz + reach; z++) {
            if (!this.room(x, z, 3) || Math.abs(this.land.level(x, z) - this.land.level(cx, cz)) > 1) continue;
            boolean plaza = this.land.use(x, z) == Land.PLAZA;
            if (plaza != square && plaza) continue;
            BlockPos way = this.street(x, z, 2);
            if (way == null) continue;
            // the arms need air
            int tight = 0, y = this.land.level(x, z);
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) for (int q = 2; q <= 3; q++) if (!this.plan.free(x + a, y + q, z + b)) tight++;
            // and in the square people need to pass
            if (plaza) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (!this.walk(x + a, z + b)) tight += 2;
            if (tight > 9) continue;
            places.add(new Place(x, z, Math.hypot(x - cx, z - cz) + tight * 0.8 + (this.land.use(x, z) == Land.YARD ? 0.6 : 0)));
        }
        places.sort(Comparator.comparingDouble(Place::score));
        this.group++;
        int n = 0;
        for (Place p : places) {
            BlockPos way = this.street(p.x, p.z, 2);
            List<Arm> arms = this.arms(way.getX(), way.getZ(), most);
            if (arms.isEmpty()) continue;
            this.add(Sort.POST, new BlockPos(p.x, this.land.level(p.x, p.z) + 1, p.z), Direction.SOUTH, "", arms);
            if (n == 0) this.take(p.x, p.z, 3);
            if (++n == 3) break;
        }
        return n > 0;
    }

    /** a board three blocks broad around a point, that looks to one side; several places are tried */
    private boolean board(Sort sort, int cx, int cz, int reach, Direction facing, String text, Taste taste) {
        Direction right = facing.getCounterClockWise();
        record Place(int x, int z, Direction facing, double score) {
        }
        List<Place> places = new ArrayList<>();
        for (int x = cx - reach; x <= cx + reach; x++) for (int z = cz - reach; z <= cz + reach; z++) {
            int y = this.land.level(x, z);
            boolean fits = true;
            int hidden = 0;
            for (int k = -1; k <= 1 && fits; k++) {
                int px = x + right.getStepX() * k, pz = z + right.getStepZ() * k;
                fits = this.room(px, pz, 2) && this.land.level(px, pz) == y;
                for (int d = 1; d <= 5; d++) {
                    int qx = px + facing.getStepX() * d, qz = pz + facing.getStepZ() * d;
                    if (!this.plant(qx, y + 2, qz) || this.land.level(qx, qz) > y) hidden++;
                }
            }
            if (!fits || hidden > (sort == Sort.WELCOME ? 15 : 9)) continue;
            double t = taste.of(x, z);
            if (t < 1e8) places.add(new Place(x, z, facing, t + hidden * 1.5));
        }
        places.sort(Comparator.comparingDouble(Place::score));
        this.group++;
        for (int i = 0; i < Math.min(4, places.size()); i++) {
            Place p = places.get(i);
            this.add(sort, new BlockPos(p.x, this.land.level(p.x, p.z) + 1, p.z), facing, text, List.of());
            if (i == 0) for (int k = -1; k <= 1; k++) this.take(p.x + right.getStepX() * k, p.z + right.getStepZ() * k, 2);
        }
        return !places.isEmpty();
    }

    @FunctionalInterface
    private interface Taste {
        /** the least wins; 1e9 for never */
        double of(int x, int z);
    }

    /** far enough from the street not to stand in it, and close enough to be read */
    private double beside(int x, int z) {
        if (this.walk(x, z)) return 1e9;
        BlockPos way = this.street(x, z, 4);
        return way == null ? 1e9 : Math.max(0, Math.hypot(way.getX() - x, way.getZ() - z) - 2);
    }

    private void gate() {
        Direction out = CityShape.gate(this.plan.seed), right = out.getClockWise();
        BlockPos before = this.base.relative(out, 104 + this.shift), behind = this.base.relative(out, 78 + this.shift);
        this.board(Sort.WELCOME, before.getX(), before.getZ(), 12, out, "city_out", (x, z) -> this.off(before, right, x, z) < 3 ? 1e9 : this.beside(x, z) + this.off(before, right, x, z) * 0.5);
        boolean done = false;
        for (int side : new int[]{1, -1}) {
            int cx = behind.getX() + right.getStepX() * side * 7, cz = behind.getZ() + right.getStepZ() * side * 7;
            Taste taste = (x, z) -> this.beside(x, z) + this.off(behind, right, x, z) * 0.6 + Math.abs((x - this.base.getX()) * out.getStepX() + (z - this.base.getZ()) * out.getStepZ() - 78 - this.shift) * 0.3;
            if (!done) done = this.board(Sort.WELCOME, cx, cz, 6, out, "city_in", taste);
            else this.board(Sort.BOARD, cx, cz, 6, out, "", taste);
        }
        BlockPos post = this.base.relative(out, 80 + this.shift);
        this.post(post.getX(), post.getZ(), 7, 8, false);
    }

    private double off(BlockPos middle, Direction right, int x, int z) {
        return Math.abs((x - middle.getX()) * right.getStepX() + (z - middle.getZ()) * right.getStepZ());
    }

    private void square() {
        boolean small = this.tiny;
        int rim = this.site.kind == Kind.KINGDOM ? 21 : this.site.kind == Kind.CITY ? 16 : small ? 9 : 13;
        // the board looks to the middle
        if (!small) {
            Direction first = this.site.kind.walled() ? CityShape.gate(this.plan.seed) : Direction.from2DDataValue((int) Math.floorMod(this.plan.seed >> 7, 4L));
            for (Direction f : new Direction[]{first, first.getClockWise(), first.getCounterClockWise(), first.getOpposite()}) {
                BlockPos c = BlockPos.ZERO.relative(f, rim);
                if (this.board(Sort.BOARD, c.getX(), c.getZ(), 6, f.getOpposite(), "", (x, z) -> {
                    double far = Math.hypot(x, z);
                    return far < rim - 4 || this.across(x, z, f) ? 1e9 : Math.abs(far - rim) + Math.abs(this.off(BlockPos.ZERO, f.getClockWise(), x, z) - 5) * 0.4;
                })) break;
            }
        }
        List<BlockPos> done = new ArrayList<>();
        for (int i = 0; i < 16 && done.size() < (small ? 1 : 2); i++) {
            double a = (Math.floorMod(this.plan.seed >> 9, 16L) + i * 5) * Math.PI / 8;
            BlockPos p = new BlockPos((int) Math.round(Math.cos(a) * rim), 0, (int) Math.round(Math.sin(a) * rim));
            if (done.stream().anyMatch(o -> o.distSqr(p) < rim * rim * 2)) continue;
            if (this.post(p.getX(), p.getZ(), 4, small ? 6 : 8, true)) done.add(p);
        }
        for (BlockPos p : done) this.taken.add(p);
    }

    /** a street comes into the square just here */
    private boolean across(int x, int z, Direction out) {
        for (int k = 2; k <= 5; k++) if (this.land.use(x + out.getStepX() * k, z + out.getStepZ() * k) == Land.STREET) return true;
        return false;
    }

    private final List<BlockPos> taken = new ArrayList<>();

    private void crossings() {
        if (this.tiny) return;
        record Crossing(int x, int z, double score) {
        }
        List<Crossing> all = new ArrayList<>();
        int limit = this.site.kind.walled() ? 84 + CityShape.shift(this.site.kind) : this.site.kind == Kind.BIG_HAMLET ? 62 : 92;
        for (int x = -limit; x <= limit; x++) for (int z = -limit; z <= limit; z++) {
            if (this.land.use(x, z) != Land.STREET || !this.walk(x, z) || Math.hypot(x, z) > limit + 6) continue;
            // how many ways lead away from here
            int ways = 0, open = 0;
            boolean last = this.open(x, z, 31);
            for (int i = 0; i < 32; i++) {
                boolean now = this.open(x, z, i);
                if (now && !last) ways++;
                if (now) open++;
                last = now;
            }
            if (ways >= 3) all.add(new Crossing(x, z, ways * 10 - open * 0.4 - Math.hypot(x, z) * 0.02));
        }
        all.sort(Comparator.comparingDouble(c -> -c.score));
        int most = this.site.kind == Kind.KINGDOM ? 34 : this.site.kind == Kind.CITY ? 14 : this.site.kind == Kind.BIG_HAMLET ? 5 : 9, n = 0;
        Set<BlockPos> tried = new HashSet<>(this.taken);
        for (Crossing c : all) {
            if (n >= most) break;
            BlockPos p = new BlockPos(c.x, 0, c.z);
            if (tried.stream().anyMatch(o -> o.distSqr(p) < 21 * 21)) continue;
            if (this.post(c.x, c.z, 6, 8, false)) {
                n++;
                tried.add(p);
            }
        }
    }

    /** one can go so far in this direction without leaving the street */
    private boolean open(int x, int z, int i) {
        double a = i * Math.PI / 16;
        for (int k = 1; k <= 8; k++) if (!this.walk((int) Math.round(x + Math.cos(a) * k), (int) Math.round(z + Math.sin(a) * k))) return false;
        return true;
    }

    /** the name of the place where its roads come in */
    private void rim() {
        if (this.site.kind.walled()) return;
        int n = 0;
        for (Site.End e : this.site.ends) {
            if (n >= (this.tiny ? 1 : this.site.kind == Kind.BIG_HAMLET ? 3 : 4)) break;
            Direction out = Direction.getApproximateNearest(e.dx(), 0, e.dz());
            if (this.board(Sort.WELCOME, (int) Math.round(e.x() - e.dx() * 6), (int) Math.round(e.z() - e.dz() * 6), 7, out, "open", this::beside)) n++;
        }
    }
}
