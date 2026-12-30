package dragonrealms.bond;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The room that those who go along leave around somebody: where each of them walks and stands, that nobody is before the eyes, in a door or in the way, and whether there is any place
 * for them at all. On top of a pillar, on a ladder, in a hole and on a narrow ledge there is none: then they wait where they are.
 */
final class Berth {
    /** blocks to the one they go with: if there is room, while there is work to do, and the least that counts as a place at all */
    static final double WIDE = 3.7, WORK = 5.6, LEAST = 2.5;
    /** and from one to the other */
    private static final double APART = 2.4;
    private static final int LOOK = 9;

    private static final Map<UUID, Berth> ALL = new HashMap<>();

    private final LivingEntity lead;
    private final ServerLevel level;
    private long now = -1, busy;
    private Vec3 was, heads = Vec3.ZERO;
    private double pace;
    private float turned;
    /** ticks without a step, ticks in which the eyes have rested on the same direction, ticks without ground under the feet */
    private int still = 100, gaze, air;
    /** the way that has been walked lately, the last step first */
    private final ArrayDeque<Vec3> crumbs = new ArrayDeque<>();
    @Nullable
    private Survey survey;
    private long surveyed = -1000;
    /** where each one has their place, and until when it is good without asking again */
    private final Map<Companion, Spot> spots = new HashMap<>();

    private record Spot(BlockPos at, long until, boolean mine) {
    }

    private Berth(ServerLevel level, LivingEntity lead) {
        this.level = level;
        this.lead = lead;
        this.was = lead.position();
    }

    static Berth of(ServerLevel level, LivingEntity lead) {
        Berth b = ALL.get(lead.getUUID());
        if (b == null || b.lead != lead || b.level != level) {
            if (ALL.size() > 64) ALL.values().removeIf(o -> o.lead.isRemoved() || o.level.getGameTime() - o.now > 1200);
            ALL.put(lead.getUUID(), b = new Berth(level, lead));
        }
        b.tick();
        return b;
    }

    static void clear() {
        ALL.clear();
    }

    /** The hands of a player are at something: that wants more room. */
    static void works(ServerPlayer player) {
        of(player.level(), player).busy = player.level().getGameTime() + 140;
    }

    private void tick() {
        long t = this.level.getGameTime();
        if (t == this.now) return;
        boolean gap = t - this.now > 40;
        this.now = t;
        Vec3 at = this.lead.position(), way = at.subtract(this.was);
        double moved = way.horizontalDistance();
        this.was = at;
        if (gap || moved > 2.5 || Math.abs(way.y) > 5) {
            this.crumbs.clear();
            this.pace = 0;
            this.survey = null;
            this.spots.clear();
        } else this.pace += (moved - this.pace) * (moved > this.pace ? 0.4 : 0.25);
        if (moved > 0.03 && moved <= 2.5) this.heads = way.horizontal().normalize();
        if (this.lead instanceof ServerPlayer p && (p.fishing != null || p.containerMenu != p.inventoryMenu)) this.busy = Math.max(this.busy, t + 30);
        this.still = moved < 0.02 ? this.still + 1 : 0;
        if (Math.abs(net.minecraft.util.Mth.wrapDegrees(this.lead.getYRot() - this.turned)) > 22) {
            this.turned = this.lead.getYRot();
            this.gaze = 0;
        } else this.gaze++;
        boolean stands = this.lead.onGround() || this.lead.isInWater() || this.lead.isPassenger() && this.lead.getVehicle().onGround();
        this.air = stands && !this.lead.onClimbable() ? 0 : this.air + 1;
        if (this.lead.onGround() && (this.crumbs.isEmpty() || this.crumbs.peekFirst().distanceToSqr(at) > 0.36)) {
            this.crumbs.addFirst(at);
            while (this.crumbs.size() > 48) this.crumbs.removeLast();
        }
        this.spots.keySet().removeIf(c -> c.isRemoved() || c.level() != this.level);
    }

    double pace() {
        return this.pace;
    }

    boolean walks() {
        return this.pace > 0.055;
    }

    boolean busy() {
        return this.now < this.busy;
    }

    /** How far away they would like to be. */
    double wide() {
        return this.busy() ? WORK : WIDE;
    }

    // ---- what the ground is like

    /** One place on the floor. @param drops sides where one could fall, floors: how many of the eight around can be stood on, narrow: a wall at both sides, door: right before one, steps: how far one walks to get there */
    private record Cell(BlockPos at, int drops, int floors, boolean narrow, boolean door, int steps) {
        /** neither a pillar nor a ledge nor a bridge for one */
        boolean firm() {
            return this.drops == 0 || this.floors >= 4;
        }
    }

    private record Survey(List<Cell> cells, Set<BlockPos> doors) {
    }

    private static int level(ServerLevel level, BlockPos side) {
        for (int dy : new int[]{0, 1, -1, -2}) if (Ground.stands(level, side.above(dy))) return dy;
        return Integer.MIN_VALUE;
    }

    private static boolean open(ServerLevel level, BlockPos at) {
        return level.getBlockState(at).getCollisionShape(level, at).isEmpty();
    }

    private static Cell cell(ServerLevel level, BlockPos at, Set<BlockPos> doors, int steps) {
        int drops = 0, floors = 0;
        boolean[] shut = new boolean[4];
        boolean door = level.getBlockState(at).is(BlockTags.PORTALS);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0) continue;
            BlockPos side = at.offset(dx, 0, dz);
            int dy = level(level, side);
            if (dy > Integer.MIN_VALUE) floors++;
            if (dx != 0 && dz != 0) continue;
            var block = level.getBlockState(side).getBlock();
            if (block instanceof DoorBlock || block instanceof FenceGateBlock || level.getBlockState(side).is(BlockTags.PORTALS)) {
                door = true;
                doors.add(side);
            }
            boolean free = open(level, side) && open(level, side.above());
            if (dy == Integer.MIN_VALUE && free) drops++;
            shut[dx < 0 ? 0 : dx > 0 ? 1 : dz < 0 ? 2 : 3] = dy == Integer.MIN_VALUE && !free;
        }
        return new Cell(at, drops, floors, shut[0] && shut[1] || shut[2] && shut[3], door, steps);
    }

    /** What can be walked on from there without opening a door. */
    private static Survey look(ServerLevel level, BlockPos from, int radius, int most) {
        Set<BlockPos> doors = new HashSet<>();
        List<Cell> cells = new ArrayList<>();
        BlockPos start = null;
        for (int d = 0; d <= 3 && start == null; d++) {
            if (Ground.stands(level, from.below(d))) start = from.below(d);
            else if (d < 2 && Ground.stands(level, from.above(d))) start = from.above(d);
        }
        if (start == null) return new Survey(cells, doors);
        Map<BlockPos, Integer> steps = new HashMap<>(Map.of(start, 0));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(steps.keySet());
        while (!next.isEmpty() && cells.size() < most) {
            BlockPos at = next.poll();
            int n = steps.get(at);
            cells.add(cell(level, at, doors, n));
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = at.relative(d);
                if (Math.abs(side.getX() - from.getX()) > radius || Math.abs(side.getZ() - from.getZ()) > radius || level.getBlockState(side).getBlock() instanceof DoorBlock) continue;
                for (int dy : new int[]{0, 1, -1, -2}) {
                    BlockPos to = side.above(dy);
                    if (!Ground.stands(level, to)) continue;
                    if (steps.putIfAbsent(to, n + 1) == null) next.add(to);
                    break;
                }
            }
        }
        return new Survey(cells, doors);
    }

    private Survey here() {
        if (this.survey == null || this.now - this.surveyed > (this.walks() ? 15 : 30) || this.now - this.surveyed > 4 && !this.lead.blockPosition().equals(this.stood)) {
            this.surveyed = this.now;
            this.stood = this.lead.blockPosition();
            this.survey = look(this.level, this.lead.blockPosition(), LOOK, 280);
        }
        return this.survey;
    }

    @Nullable
    private BlockPos stood;

    /** Whether somebody could put their feet there: not on a ledge, not in a door, and not next to the lead. */
    private boolean place(Cell c, double least) {
        return c.firm() && !c.door && flat(c.at, this.lead.position()) >= least;
    }

    private static double flat(BlockPos at, Vec3 to) {
        double x = at.getX() + 0.5 - to.x, z = at.getZ() + 0.5 - to.z;
        return Math.sqrt(x * x + z * z);
    }

    /** For how many of them there is a place around the one who leads: 0 on a pillar, on a ladder, in a hole, on a narrow bridge, in the air. */
    int room() {
        if (this.lead.onClimbable() || this.air > 14 || this.lead.isFallFlying()) return 0;
        // who swims or wades has all the room of the sea
        if (this.lead.isInWater()) return 16;
        if (this.now == this.counted) return this.count;
        this.counted = this.now;
        List<BlockPos> all = new ArrayList<>();
        List<Cell> cells = this.here().cells;
        // on a ledge, a bridge for one or a stone in the lava nobody comes after, whatever there is around
        if (cells.isEmpty() || !cells.getFirst().firm()) return this.count = 0;
        for (Cell c : cells) {
            if (all.size() >= 8) break;
            if (this.place(c, this.busy() ? 4 : LEAST) && all.stream().noneMatch(o -> o.distSqr(c.at) < 2.5)) all.add(c.at);
        }
        return this.count = all.size();
    }

    private long counted = -1;
    private int count;

    /** Whether this one can come: the first ones of the band take the first places. */
    boolean room(int slot) {
        return this.room() > slot;
    }

    // ---- where to stand

    /** Out of the line in which the eyes look. */
    private double sight(Vec3 to) {
        Vec3 way = to.subtract(this.lead.position()).horizontal();
        return way.lengthSqr() < 0.01 ? 1 : way.normalize().dot(Vec3.directionFromRotation(0, this.lead.getYRot()));
    }

    /** What speaks against a place for somebody: the less the better. */
    private double cost(Cell c, Companion who, List<LivingEntity> others, Set<BlockPos> doors, boolean mine) {
        Vec3 at = Vec3.atBottomCenterOf(c.at), lead = this.lead.position();
        double d = flat(c.at, lead), want = this.wide() + who.slot % 3 * 0.3, cost = c.at.distManhattan(who.blockPosition()) * 0.3;
        if (d < want) cost += (want - d) * (want - d) * 5 + (d < LEAST ? 30 : 0);
        else cost += (d - want) * 2.4;
        double dot = this.sight(at), dy = Math.abs(at.y - lead.y);
        if ((!mine || this.busy()) && dot > 0.4 && d < 10) cost += 6 + (dot - 0.4) * (this.busy() ? 220 : 40);
        cost += dy > 1.5 ? dy * 2 : 0;
        // what lies close and is a long way round is not close
        cost += Math.max(0, c.steps - d * 1.5) * 1.6;
        if (c.door) cost += 45;
        if (c.narrow) cost += 5;
        cost += c.drops * 5 + (c.firm() ? 0 : 25);
        // between the lead and a door that is close is the way that they will take
        for (BlockPos door : doors) if (flat(door, lead) < 7 && off(at, lead, Vec3.atBottomCenterOf(door)) < 1.1) cost += 14;
        for (LivingEntity o : others) {
            if (o == who || o == this.lead) continue;
            Vec3 there = o instanceof Companion mate && this.spots.get(mate) instanceof Spot s ? Vec3.atBottomCenterOf(s.at) : o.position();
            double a = there.subtract(at).horizontalDistance();
            if (Math.abs(o.getY() - at.y) > 2) continue;
            if (o instanceof Companion) cost += a < 1.5 ? 60 : a < APART ? (APART - a) * 14 : 0;
            else if (o instanceof Player) cost += a < WIDE ? (WIDE - a) * 10 : 0;
            else if (a < 0.9) cost += 20;
        }
        return cost;
    }

    /** How far a point is from the straight way between two others. */
    private static double off(Vec3 at, Vec3 a, Vec3 b) {
        double x = b.x - a.x, z = b.z - a.z, long_ = x * x + z * z;
        double t = long_ < 0.01 ? 0 : Math.clamp(((at.x - a.x) * x + (at.z - a.z) * z) / long_, 0, 1);
        return Math.hypot(at.x - a.x - x * t, at.z - a.z - z * t);
    }

    private List<LivingEntity> others() {
        if (this.now != this.asked) {
            this.asked = this.now;
            this.near = this.level.getEntitiesOfClass(LivingEntity.class, this.lead.getBoundingBox().inflate(14, 6, 14), e -> e.isAlive() && !(e instanceof Player p && p.isSpectator()));
        }
        return this.near;
    }

    private long asked = -1;
    private List<LivingEntity> near = List.of();

    /** The place of somebody while the lead stands still. Where they stand already is good enough unless something speaks against it. */
    @Nullable
    Vec3 stand(Companion who) {
        Spot old = this.spots.get(who);
        if (old != null && this.now < old.until) return Vec3.atBottomCenterOf(old.at);
        boolean in = this.room(who.slot);
        Survey s = in ? this.here() : null;
        BlockPos feet = who.blockPosition();
        // whoever is not in the same room, or has no place in it, looks around where they are
        if (s == null || in && !this.reaches(s, feet) && flat(feet, this.lead.position()) < 7 && !this.fits(s, who)) s = look(this.level, feet, 7, 170);
        List<LivingEntity> others = this.others();
        Cell best = null, own = null;
        double least = Double.MAX_VALUE, now = Double.MAX_VALUE;
        for (Cell c : s.cells) {
            boolean mine = c.at.equals(feet);
            // nobody looks at them on purpose for so long unless they want something of them
            boolean looked = mine && (this.gaze < 30 || this.sight(who.position()) > 0.975 || this.sight(who.position()) < 0.7 || who.distanceToSqr(this.lead) > 49);
            if (!c.firm() && !mine) continue;
            double cost = this.cost(c, who, others, s.doors, looked);
            if (mine) {
                own = c;
                now = cost;
            }
            if (cost < least) {
                least = cost;
                best = c;
            }
        }
        if (best == null) return null;
        if (own != null && now < least + 7) best = own;
        this.spots.put(who, new Spot(best.at.immutable(), this.now + 12 + who.getId() % 5, best == own));
        return Vec3.atBottomCenterOf(best.at);
    }

    private boolean reaches(Survey s, BlockPos feet) {
        for (Cell c : s.cells) if (c.at.distManhattan(feet) <= 1) return true;
        return false;
    }

    /** Whether there is still a good place for one more in there: a small room is full with two or three. */
    private boolean fits(Survey s, Companion who) {
        int free = 0;
        List<BlockPos> all = new ArrayList<>();
        for (Cell c : s.cells) if (this.place(c, LEAST) && all.stream().noneMatch(o -> o.distSqr(c.at) < 3.5)) all.add(c.at);
        for (BlockPos p : all) {
            boolean taken = false;
            for (var e : this.spots.entrySet()) taken |= e.getKey() != who && e.getValue().at.distSqr(p) < 3.5;
            if (!taken) free++;
        }
        return free > 0;
    }

    /** Whether they stand where they have their place, so that there is time for something of their own. */
    boolean placed(Companion who) {
        Spot s = this.spots.get(who);
        return s != null && Vec3.atBottomCenterOf(s.at).subtract(who.position()).horizontalDistance() < 1 && this.now - s.until < 40;
    }

    /** Whether they sit or stand right before the eyes of somebody who does not look at them on purpose. */
    boolean bothers(Companion who) {
        double dot = this.sight(who.position()), d = who.position().subtract(this.lead.position()).horizontalDistance();
        return this.gaze > 50 && dot > 0.82 && dot < 0.98 && d < 5.5 || d < 2.2 && this.room() > who.slot + 2;
    }

    /** Away from the others that are too close: a push to add to one's own way, or nothing. */
    Vec3 apart(Companion who) {
        Vec3 push = Vec3.ZERO;
        for (LivingEntity o : this.others()) {
            if (o == who || !(o instanceof Companion mate) || !mate.awake() || Math.abs(o.getY() - who.getY()) > 1.5) continue;
            Vec3 off = who.position().subtract(o.position()).horizontal();
            double d = off.length();
            if (d > 1.5) continue;
            off = d < 0.05 ? Vec3.directionFromRotation(0, who.slot * 90) : off.scale(1 / d);
            // the one further back gives way
            push = push.add(off.scale((1.5 - d) * (who.slot > mate.slot ? 1 : 0.4)));
        }
        return push;
    }

    void forget(Companion who) {
        this.spots.remove(who);
    }

    /** Whether a place for a pastime is far enough from everything. */
    boolean fine(Companion who, Vec3 at) {
        double d = at.subtract(this.lead.position()).horizontalDistance();
        if (d < this.wide() - 0.2 && !(this.room() < 3 && d > LEAST) || d > 10) return false;
        if (this.sight(at) > 0.7 && d < 7) return false;
        for (LivingEntity o : this.others()) if (o != who && o != this.lead && o.position().distanceToSqr(at) < (o instanceof Companion ? 3.2 : 0.8)) return false;
        return true;
    }

    // ---- where to walk

    /** One's place behind somebody who walks: two and two behind them at the sides, and one after the other where the way is narrow. */
    Vec3 march(Companion who) {
        return this.march(who, 9);
    }

    /** @param ahead where it will be in so many ticks: whoever goes to where it is now is always late */
    private Vec3 march(Companion who, int ahead) {
        int row = who.slot / 2, side = who.slot % 2 == 0 ? -1 : 1;
        Vec3 h = this.heads, right = new Vec3(-h.z, 0, h.x), lead = this.lead.position().add(h.scale(Math.min(0.4, this.pace) * ahead));
        double back = 3.7 + row * 2.6, out = row % 2 == 0 ? 2.5 : 1.4;
        if (this.lead.isInWater() && !this.lead.onGround()) return lead.subtract(h.scale(back)).add(right.scale(side * out));
        Vec3 to = lead.subtract(h.scale(back)).add(right.scale(side * out)), floor = Ground.floor(this.level, to, 1);
        if (floor != null && Ground.clear(this.level, this.lead, floor) && cell(this.level, BlockPos.containing(floor.x, floor.y + 0.2, floor.z), new HashSet<>(), 0).firm()) return floor;
        return ahead > 0 && this.pace > 0.1 && !this.free(who, h.scale(1.2)) ? this.crumb(2.6 + who.slot * 2.2) : this.crumb(Math.max(1, 2.8 + who.slot * 2.2 - this.pace * ahead));
    }

    /** A step of the way that has just been walked, so far back. */
    private Vec3 crumb(double back) {
        Vec3 last = this.lead.position();
        double far = 0;
        for (Vec3 c : this.crumbs) {
            double d = c.distanceTo(last);
            if (d > 3) break;
            far += d;
            last = c;
            // nobody stops in the middle of a narrow bridge
            if (far >= back && cell(this.level, BlockPos.containing(c.x, c.y + 0.2, c.z), new HashSet<>(), 0).firm()) break;
        }
        return last;
    }

    /** Whether somebody stands where the lead is about to pass. @return a step out of the way, or null if they are not in it */
    @Nullable
    Vec3 aside(Companion who) {
        Vec3 way = who.position().subtract(this.lead.position()).horizontal();
        double far = way.horizontalDistance();
        if (far > 6.5 || Math.abs(who.getY() - this.lead.getY()) > 2) return null;
        Vec3 h = this.heads;
        double along = way.x * h.x + way.z * h.z, across = way.x * -h.z + way.z * h.x;
        if (!this.walks() || along < -0.2 || Math.abs(across) > 1.7) {
            // nobody stands inside somebody else
            return far < 1.6 && this.still < 200 ? way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, this.lead.getYRot() + 130 + who.slot * 50) : way.normalize() : null;
        }
        Vec3 right = new Vec3(-h.z, 0, h.x);
        int first = Math.abs(across) < 0.25 ? who.slot % 2 == 0 ? -1 : 1 : across > 0 ? 1 : -1;
        for (int side : new int[]{first, -first}) for (double lean : new double[]{0.35, 0, -0.7}) {
            Vec3 step = right.scale(side).add(h.scale(lean)).normalize();
            if (this.free(who, step.scale(1.2)) && this.free(who, step.scale(1.9))) return step;
        }
        // no room at the sides: on before them, as long as they are not too close, and otherwise past them
        return far > 1.7 && this.free(who, h.scale(1.2)) ? h : null;
    }

    /** Whether the player goes up to them on purpose, or stands before them: the eyes are on them, and nobody runs. */
    boolean wants(Companion who) {
        if (this.pace() > 0.24 || who.distanceToSqr(this.lead) > 49) return false;
        Vec3 eye = this.lead.getEyePosition();
        return who.getBoundingBox().inflate(0.2).clip(eye, eye.add(this.lead.getLookAngle().scale(8))).isPresent();
    }

    private boolean free(Companion who, Vec3 step) {
        Vec3 to = who.position().add(step);
        return Ground.floor(this.level, to, 1) != null && Ground.clear(this.level, who, to);
    }

    /** The way to a place on the other side of the lead goes around them, not through them: null if there is no other way. */
    @Nullable
    Vec3 around(Companion who, Vec3 to) {
        Vec3 lead = this.lead.position(), at = who.position();
        if (off(lead, at, to) > 2 || at.subtract(lead).horizontalDistance() > 9 || to.subtract(lead).horizontalDistance() < 2.2) return to;
        Vec3 way = to.subtract(at).horizontal();
        if (way.length() < 1.5) return to;
        way = way.normalize();
        Vec3 right = new Vec3(-way.z, 0, way.x), off = at.subtract(lead);
        int first = off.x * right.x + off.z * right.z >= 0 ? 1 : -1;
        // in a small room it is only as far as the wall
        for (double wide : new double[]{3.3, 2.5, 1.9}) for (int side : new int[]{first, -first}) {
            Vec3 by = Ground.floor(this.level, lead.add(right.scale(side * wide)), 1);
            if (by != null && Ground.clear(this.level, who, by)) return by.distanceToSqr(at) < 1 ? to : by;
        }
        return off(lead, at, to) < 1.1 && at.subtract(lead).horizontalDistance() > 1.5 ? null : to;
    }

    /** Whether the way to a place leads right past the one who leads: then one lets them go by first. */
    boolean crosses(Companion who, Vec3 to) {
        Vec3 lead = this.lead.position(), at = who.position();
        if (at.subtract(lead).horizontalDistance() > 8 || at.subtract(to).horizontalDistance() < 1.5) return false;
        return off(lead, at, to) < 1.7 && at.subtract(lead).horizontalDistance() > 1.2;
    }

    // ---- where to appear

    /** A free place for somebody who comes from far away: behind the back, not too close, not on a ledge; or null if there is none. */
    @Nullable
    Vec3 arrive(@Nullable Companion who, int slot) {
        if (!this.room(slot)) return null;
        if (this.lead.isInWater() && this.afloat(slot) instanceof Vec3 wet) return wet;
        if (this.now != this.arrivals) this.arrived.clear();
        List<LivingEntity> others = this.others();
        Cell best = null;
        double least = Double.MAX_VALUE;
        for (Cell c : this.here().cells) {
            if (!this.place(c, this.busy() ? 4 : LEAST)) continue;
            Vec3 at = Vec3.atBottomCenterOf(c.at);
            double d = flat(c.at, this.lead.position()), cost = Math.abs(d - this.wide() - 1) * 2 + (this.sight(at) + 1) * 9 + c.drops * 4 + (c.narrow ? 3 : 0) + (c.at.getX() * 7 + c.at.getZ() * 13 + slot * 5 & 3) * 0.4;
            boolean taken = false;
            for (Vec3 o : this.arrived) taken |= o.distanceToSqr(at) < 3;
            for (LivingEntity o : others) if (o != who && o != this.lead) {
                double a = o.position().distanceToSqr(at);
                taken |= a < 1.4;
                if (o instanceof Companion && a < APART * APART) cost += 12;
            }
            if (taken || cost >= least) continue;
            least = cost;
            best = c;
        }
        if (best == null) return null;
        // the next one comes in the same moment, and must not stand on top of this one
        if (this.now != this.arrivals) this.arrived.clear();
        this.arrivals = this.now;
        this.arrived.add(Vec3.atBottomCenterOf(best.at));
        Vec3 at = Ground.floor(this.level, Vec3.atBottomCenterOf(best.at), 0);
        return at == null ? Vec3.atBottomCenterOf(best.at) : at;
    }

    private final List<Vec3> arrived = new ArrayList<>();
    private long arrivals = -1;

    @Nullable
    private Vec3 afloat(int slot) {
        Vec3 look = Vec3.directionFromRotation(0, this.lead.getYRot()), right = new Vec3(-look.z, 0, look.x);
        for (int i = 0; i < 6; i++) {
            Vec3 to = this.lead.position().subtract(look.scale(3 + slot / 2 * 2)).add(right.scale((slot % 2 == 0 ? -1 : 1) * (2 + i * 0.8)));
            BlockPos at = BlockPos.containing(to);
            if (this.level.isLoaded(at) && open(this.level, at) && open(this.level, at.above()) && !Ground.hurts(this.level.getBlockState(at)) && this.level.getFluidState(at).is(net.minecraft.tags.FluidTags.WATER) && this.level.getEntitiesOfClass(Companion.class, new AABB(at)).isEmpty()) return to;
        }
        return null;
    }

    /** How long the lead has not moved a foot. */
    int still() {
        return this.still;
    }

    /** Which way they go. */
    Vec3 heads() {
        return this.heads;
    }
}
