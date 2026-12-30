package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Folks;
import dragonrealms.roam.Parties;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The pick goes where the player looks: straight on, in steps down or up, and round a pillar that stays when it goes straight down or straight up, so that nobody can fall further
 * than one step and everybody can walk there and back. What has been chosen is taken out of the walls with its whole vein; everything else stays in them.
 */
final class Dig extends Crew {
    /** Where it goes. The order is the one of the panel */
    public enum Way {
        FLAT, DOWN, UP, STEPS_DOWN, STEPS_UP;

        /** round a pillar */
        public boolean round() {
            return this == DOWN || this == UP;
        }

        public boolean sinks() {
            return this == DOWN || this == STEPS_DOWN;
        }

        public boolean rises() {
            return this == UP || this == STEPS_UP;
        }

        static Way of(int i) {
            return values()[Math.clamp(i, 0, values().length - 1)];
        }
    }

    /** blocks between them and anything that somebody has built; stones that are kept for shoring up; blocks of one vein */
    private static final int NEAR = 3, STONES = 64, VEIN = 48;
    /** sideways from the player, from here on they give it up */
    static final int WIDE_FAR = 130;

    /** One line of blocks, one beside the other. Round a pillar there is only one. */
    private static final class Lane {
        final int side;
        int k, waited;
        Companion who;
        boolean looked;
        @Nullable
        BlockPos start;

        Lane(int side, Companion who) {
            this.side = side;
            this.who = who;
        }
    }

    /** Ore that belongs together, seen from a slice of the way. */
    private static final class Vein {
        final int k, side;
        final Deque<BlockPos> blocks;
        final List<BlockPos> gone = new ArrayList<>();
        final BlockState kind;
        @Nullable
        Companion who;
        int stood, since;
        boolean there, second;
        /** what could not be got at: once more when the rest is gone and there is more room */
        final List<BlockPos> again = new ArrayList<>();

        Vein(int k, int side, Deque<BlockPos> blocks, BlockState kind) {
            this.k = k;
            this.side = side;
            this.blocks = blocks;
            this.kind = kind;
        }
    }

    final Way way;
    private final Direction dir, right;
    private final BlockPos base;
    private final int wide, high, most;
    private final int near;
    private final Set<Minerals.Kind> wanted;
    private final boolean stone;
    private final List<Lane> lanes = new ArrayList<>();
    private final List<Vein> veins = new ArrayList<>();
    /** what is dug out, what is walked on, and where the feet are, as far as it has been looked at */
    private final LongSet plan = new LongOpenHashSet(), floors = new LongOpenHashSet(), feet = new LongOpenHashSet(), known = new LongOpenHashSet(), laid = new LongOpenHashSet();
    /** where there is no floor yet */
    private final List<BlockPos> gaps = new ArrayList<>();
    private final List<Integer> walls = new ArrayList<>();
    private final Map<Companion, BlockPos> aside = new HashMap<>();
    private final Map<BlockPos, Claim> claims = new HashMap<>();
    private final Map<ItemStack, Integer> got = new LinkedHashMap<>();
    private int seen, limit = Integer.MAX_VALUE, solid, last, still, asides, rested, done, lakes;
    private String why = "built";
    private boolean caved, dark;

    private record Claim(Companion who, long until) {
    }

    /**
     * @param base the first place, on the left if there are several lines: where the feet will be. Round a pillar it is the step before it
     * @param most how many steps; upwards never further than out of the ground
     */
    Dig(ServerPlayer player, List<Companion> who, Way way, BlockPos base, Direction dir, int wide, int high, int most, Set<Minerals.Kind> wanted, boolean stone) {
        super(player, Chores.Task.MINE);
        this.way = way;
        this.base = base;
        this.dir = dir;
        this.right = dir.getClockWise();
        this.wide = way.round() ? 1 : wide;
        this.high = way.round() ? 3 : Math.max(way == Way.FLAT ? 2 : 3, high);
        this.most = way.round() ? most + 1 : most;
        this.wanted = wanted;
        this.stone = stone;
        this.near = Hearths.own(who.getFirst().bond(), this.level, base) ? 1 : NEAR;
        for (int i = 0; i < this.wide; i++) this.lanes.add(new Lane(i, who.get(who.size() >= this.wide ? i : i * who.size() / this.wide)));
        this.begin(who);
    }

    // ---- where

    /** How much lower a step lies than the first one. */
    private int drop(int k) {
        return switch (this.way) {
            case FLAT -> 0;
            case DOWN -> Math.max(0, k);
            case UP -> -Math.max(0, k);
            case STEPS_DOWN -> Math.max(0, k + 1);
            case STEPS_UP -> -Math.max(0, k);
        };
    }

    /** Eight places around the pillar, beginning with the one before it. */
    private static final int[][] RING = {{-1, 0}, {-1, 1}, {0, 1}, {1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}};

    BlockPos cell(int k, int side, int up) {
        int ahead = k, beside = side;
        if (this.way.round() && k > 0) {
            int[] r = RING[k - 1 & 7];
            ahead = 2 + r[0];
            beside = r[1];
        }
        return this.base.offset(this.dir.getStepX() * ahead + this.right.getStepX() * beside, up - this.drop(k), this.dir.getStepZ() * ahead + this.right.getStepZ() * beside);
    }

    /** Which way one goes into a step. */
    private Vec3 heading(int k) {
        BlockPos a = this.cell(k - 1, 0, 0), b = this.cell(k, 0, 0);
        return new Vec3(b.getX() - a.getX(), 0, b.getZ() - a.getZ());
    }

    private int end() {
        return Math.min(this.most, Math.max(0, this.limit));
    }

    private void stops(int k, String why) {
        if (k >= this.limit) return;
        this.limit = k;
        this.why = why;
    }

    /** They are not to be dug away: somebody walks on them. */
    boolean holds(BlockPos at) {
        return this.floors.contains(at.asLong());
    }

    @Override
    boolean far(ServerPlayer lead, Companion who) {
        return lead.position().subtract(who.position()).horizontalDistance() > WIDE_FAR;
    }

    /** Looks at one slice of the rock ahead, with what is around it. */
    private void look() {
        int k = this.seen++;
        BlockPos middle = this.cell(k, this.wide / 2, 0);
        if (!this.level.isLoaded(middle)) {
            this.stops(k - 1, "far");
            return;
        }
        if (this.way.sinks() && middle.getY() <= this.level.getMinY() + 5 || this.way.rises() && middle.getY() >= this.level.getMaxY() - 4) this.stops(k, "bottom");
        String whose = Rock.whose(this.level, this.hands.getFirst().bond(), middle);
        if (whose != null) this.stops(k - 1, whose);
        // nobody builds steps into the open air: under the sky it is over
        if (this.way.rises() && k > 1 && this.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, middle.getX(), middle.getZ()) <= middle.getY()) this.stops(k, this.solid == 0 ? "air" : "out");
        int count = 0;
        for (int side = -this.near; side < this.wide + this.near; side++) for (int up = -this.near; up < this.high + this.near; up++) for (int along = this.way.round() ? -this.near : 0; along <= (this.way.round() ? this.near : 0); along++) {
            BlockPos at = this.way.round() ? middle.offset(side, up, along) : this.cell(k, side, up);
            BlockState state = this.level.getBlockState(at);
            if (state.isAir()) continue;
            if (Rock.house(state)) this.stops(this.way.round() ? k - 1 : k - this.near, "built");
            else if (!Rock.litter(state) && Parties.built(this.level, at, state) && this.laid.add(at.asLong())) count++;
        }
        // here and there a stone that somebody has laid is nothing, but this many are a wall
        this.walls.add(count);
        int all = 0;
        for (int i = Math.max(0, k - (this.way.round() ? 8 : 2)); i <= k; i++) all += this.walls.get(i);
        if (all >= (this.way.round() ? 9 : 6)) this.stops(k - this.near, "built");
        int lava = 0;
        for (int side = 0; side < this.wide; side++) for (int up = 0; up < this.high; up++) {
            BlockPos at = this.cell(k, side, up);
            BlockState state = this.level.getBlockState(at);
            this.plan.add(at.asLong());
            if (up == 0) {
                this.feet.add(at.asLong());
                this.floors.add(at.below().asLong());
            }
            if (state.getFluidState().is(FluidTags.LAVA)) lava++;
            if (Rock.open(this.level, at, state)) continue;
            if (k < 12) this.solid++;
            if (!Rock.wet(state) && !Rock.mine(this.level, at, state)) this.stops(k, state.getDestroySpeed(this.level, at) < 0 ? "hard" : "built");
        }
        // a lake of it is no place to go through: a pool is stopped up block by block
        this.lakes = lava > 0 ? this.lakes + 1 : 0;
        if (this.lakes > 3 || this.way.sinks() && lava > this.wide) this.stops(k - this.lakes, "lake");
        if (this.way != Way.UP && this.abyss(this.cell(k, this.wide / 2, -1))) this.stops(k - 1, "void");
    }

    /** Nothing at all under it, down to the end of the world. */
    private boolean abyss(BlockPos under) {
        if (this.level.dimension() == Level.OVERWORLD || this.level.dimension() == Level.NETHER) return false;
        BlockPos.MutableBlockPos p = under.mutable();
        for (; p.getY() >= this.level.getMinY(); p.move(0, -1, 0)) if (!this.level.getBlockState(p).isAir()) return false;
        return true;
    }

    // ---- who does what

    @Override
    void leave(Companion who) {
        super.leave(who);
        this.aside.remove(who);
        for (Vein v : this.veins) if (v.who == who) v.who = null;
        if (this.hands.isEmpty()) return;
        // the others take over what is left of the line: first of all those who have none
        List<Companion> free = new ArrayList<>(this.hands);
        free.removeIf(c -> this.lanes.stream().anyMatch(l -> l.who == c));
        int i = 0;
        for (Lane l : this.lanes) if (l.who == who) {
            l.who = free.isEmpty() ? this.hands.get(i++ % this.hands.size()) : free.removeFirst();
            l.waited = 0;
        }
    }

    private boolean finished(Lane l) {
        return l.k >= this.end();
    }

    @Nullable
    private Lane lane(Companion who) {
        Lane best = null;
        for (Lane l : this.lanes) if (l.who == who && !this.finished(l) && (best == null || l.k < best.k || l.k == best.k && this.cell(l.k, l.side, 0).distToCenterSqr(who.position()) < this.cell(best.k, best.side, 0).distToCenterSqr(who.position()) - 0.5)) best = l;
        return best;
    }

    /** the ones without a line of their own, in their order */
    private int helper(Companion who) {
        int n = 0;
        for (Companion c : this.hands) {
            boolean lane = false;
            for (Lane l : this.lanes) lane |= l.who == c;
            if (c == who) return lane ? -1 : n;
            if (!lane) n++;
        }
        return -1;
    }

    private int front() {
        int k = 0;
        for (Lane l : this.lanes) k = Math.max(k, l.k);
        return k;
    }

    private int back() {
        int k = Integer.MAX_VALUE;
        for (Lane l : this.lanes) if (!this.finished(l)) k = Math.min(k, l.k);
        return k == Integer.MAX_VALUE ? this.end() : k;
    }

    @Override
    void work(Companion who) {
        int front = this.front();
        boolean ahead = this.seen < Math.min(this.most, front + this.near + 2) && this.limit == Integer.MAX_VALUE;
        if (this.first()) {
            if (ahead) this.look();
            // whatever it may be that they wait for: not without end
            int now = this.lanes.stream().mapToInt(l -> l.k).sum() * 1000 + this.done + this.seen * 7;
            if (now != this.last) this.still = 0;
            this.last = now;
            if (++this.still > 900) {
                this.end(who, "way", false);
                return;
            }
            if (this.level.getGameTime() % 40 == 0) this.claims.values().removeIf(c -> c.until < this.level.getGameTime());
        }
        if (ahead && this.seen <= this.near + 1) return;
        if (this.way == Way.FLAT && this.solid == 0) {
            // nobody bridges the air before there is any rock to be seen
            if (this.seen >= Math.min(12, this.most)) this.end(who, "air", false);
            else if (ahead) this.look();
            if (this.solid == 0) return;
        }
        if (this.limit < 1) {
            this.end(who, this.why, false);
            return;
        }
        if (this.steps(who)) return;
        // ore first: whoever has no line of their own goes for it, or the one who has found it
        Vein vein = this.vein(who);
        if (vein != null) {
            this.take(who, vein);
            return;
        }
        Lane l = this.lane(who);
        if (l == null) {
            if (this.lanes.stream().allMatch(this::finished) && this.veins.isEmpty()) this.finish(who);
            else if (this.helper(who) < 0 || !this.helps(who)) this.rest(who, null);
            return;
        }
        if (l.k > this.back() + 1 || l.k + this.near >= this.seen && ahead) {
            this.rest(who, l);
            return;
        }
        this.cut(who, l);
    }

    private void finish(Companion who) {
        boolean all = this.end() >= this.most || this.why.equals("out");
        this.end(who, all ? "done" : this.why, all);
    }

    /** Whoever stands on what somebody else has to dig away goes back a little. @return whether they are at it */
    private boolean steps(Companion who) {
        BlockPos to = this.aside.get(who);
        if (to == null) return false;
        Vec3 way = Vec3.atBottomCenterOf(to).subtract(who.position());
        if (way.horizontalDistance() < 0.4 && Math.abs(way.y) < 1 || ++this.asides > 60) {
            this.aside.remove(who);
            this.asides = 0;
            return false;
        }
        who.chores.lower();
        if (way.horizontalDistance() > 2.5 || Math.abs(way.y) > 1.2) who.stride.go(Vec3.atBottomCenterOf(to), Stride.WALK, 0);
        else {
            if (!who.stride.idle()) who.stride.stop();
            who.feet.step(way, Stride.WALK);
        }
        return true;
    }

    /** Somebody stands on the block: one of them is sent back, and anybody else is asked. */
    private void asks(Companion who, int k, BlockPos at) {
        for (Companion c : this.hands) if (c != who && c.getBoundingBox().inflate(0.05).intersects(new AABB(at).expandTowards(0, 1.2, 0))) {
            BlockPos free = null;
            for (int back = 2; back < 6 && free == null; back++) for (int side = 0; side < this.wide && free == null; side++) {
                BlockPos p = this.cell(k - back, side, 0);
                if (!p.equals(at.above()) && Ground.stands(this.level, p)) free = p;
            }
            if (free == null) for (BlockPos p : Ground.around(this.level, c.blockPosition(), 5, 60)) if (!this.plan.contains(p.asLong()) && !this.floors.contains(p.below().asLong()) && !this.plan.contains(p.below().asLong())) {
                free = p;
                break;
            }
            if (free != null) this.aside.put(c, free);
            return;
        }
        if (++this.rested % 160 == 20) who.mutter("work.aside");
    }

    /** Which slice of the way somebody is at. */
    private int slice(Companion who) {
        int best = 0;
        double least = Double.MAX_VALUE;
        for (int k = Math.max(0, this.front() + 1); k >= 0; k--) {
            double d = this.cell(k, this.wide / 2, 0).distToCenterSqr(who.position());
            if (d < least) {
                least = d;
                best = k;
            }
        }
        return least > 64 ? -1 : best;
    }

    /** Along the way that has been dug, some steps at a time: no path is looked for through a hundred steps at once. @return whether they are close to that slice */
    private boolean walk(Companion who, int k, int side) {
        BlockPos to = this.cell(k, side, 0);
        if (to.distToCenterSqr(who.position()) < 20) return true;
        int at = this.slice(who);
        BlockPos next = at < 0 || Math.abs(at - k) <= 14 ? to : this.cell(at + (k > at ? 12 : -12), side, 0);
        who.act(Act.IDLE);
        who.stride.go(Vec3.atBottomCenterOf(next), Stride.WALK * 1.25, 0);
        // out of a hole that a vein has left: some hands of climbing that nobody has to see
        int[] g = this.going.computeIfAbsent(who, _ -> new int[2]);
        if (g[0] != at) {
            g[0] = at;
            g[1] = 0;
        } else if (++g[1] > (Folks.unseen(this.level, who.position()) ? 90 : 220)) {
            g[1] = 0;
            BlockPos on = this.cell(Math.max(0, at), side, 0);
            if (Ground.stands(this.level, on)) {
                who.stride.afresh();
                who.snapTo(on.getX() + 0.5, on.getY(), on.getZ() + 0.5);
            }
        }
        return false;
    }

    /** which slice each one has got to on such a walk, and for how long they are there already */
    private final Map<Companion, int[]> going = new HashMap<>();

    /** Nothing to do for a moment: in one's own line, or some steps behind those who dig, with the eyes on them. */
    private void rest(Companion who, @Nullable Lane l) {
        int k = l != null ? l.k - 1 : Math.max(-2, Math.min(this.back(), this.end()) - 2 - Math.max(0, this.helper(who)) * 2);
        BlockPos own = this.cell(k, l != null ? l.side : this.wide / 2, 0);
        who.chores.lower();
        if (k > 0 && !this.walk(who, k, l != null ? l.side : this.wide / 2)) return;
        Vec3 way = Vec3.atBottomCenterOf(own).subtract(who.position());
        if (Ground.stands(this.level, own) && (way.horizontalDistance() > 0.9 || Math.abs(way.y) > 0.8)) {
            if (way.horizontalDistance() < 1.6 && Math.abs(way.y) < 0.6) {
                if (!who.stride.idle()) who.stride.stop();
                who.feet.step(way, Stride.WALK);
            } else who.stride.go(Vec3.atBottomCenterOf(own), Stride.WALK, 0);
            return;
        }
        if (!who.stride.idle()) who.stride.stop();
        who.act(Act.IDLE);
        if (this.rested++ % 30 == 0) who.getLookControl().setLookAt(Vec3.atCenterOf(this.cell(Math.max(k + 2, 0), 0, 1)));
    }

    // ---- the pick

    /** @return whether they stand right before a slice already */
    private boolean there(Companion who, Lane l, int k) {
        BlockPos stand = this.cell(k - 1, l.side, 0);
        if (!Ground.stands(this.level, stand)) {
            stand = null;
            for (int back = 0; back < 2 && stand == null; back++) for (int by : new int[]{-1, 1}) {
                BlockPos p = this.cell(k - back, l.side + by, 0);
                if (k - back >= 0 && l.side + by >= 0 && l.side + by < this.wide && Ground.stands(this.level, p)) stand = p;
            }
            if (stand == null && k <= 0) {
                if (l.start == null && l.waited % 20 == 0) {
                    Rock.Spot spot = Rock.spot(this.level, who, Ground.around(this.level, who.blockPosition(), 14, 320), this.cell(k, l.side, Math.min(1, this.high - 1)));
                    if (spot != null) l.start = spot.at();
                }
                stand = l.start;
            }
        }
        if (stand != null) {
            Vec3 to = Vec3.atBottomCenterOf(stand), way = to.subtract(who.position());
            boolean own = stand.equals(this.cell(k - 1, l.side, 0));
            Vec3 h = this.heading(k);
            // not on the block that is to go, nor with the nose at it
            double ahead = -(way.x * h.x + way.z * h.z), aside = Math.abs(way.x * h.z - way.z * h.x);
            if (own ? ahead < 0.32 && ahead > -0.75 && aside < 0.6 && Math.abs(way.y) < 0.7 : way.horizontalDistance() < 0.6 && Math.abs(way.y) < 1.1) {
                if (!who.stride.idle()) who.stride.stop();
                l.waited = 0;
                return true;
            }
            if (way.horizontalDistance() < 1.3 && way.y > -1.3 && way.y < 0.6) {
                if (!who.stride.idle()) who.stride.stop();
                who.feet.step(way, Math.min(Stride.WALK, 0.08 + way.horizontalDistance() * 0.3));
            } else who.stride.go(to, Stride.WALK * 1.2, 0);
        }
        who.act(Act.IDLE);
        l.waited++;
        if (l.waited % 150 == 149) who.stride.afresh();
        if (l.waited > 320) {
            if (stand != null && Folks.unseen(this.level, who.position())) {
                who.snapTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
                l.waited = 0;
            } else this.quits(who, "way");
        }
        return false;
    }

    private boolean claimed(BlockPos at, Companion who) {
        Claim c = this.claims.get(at);
        return c != null && c.who != who && c.until >= this.level.getGameTime() && !c.who.isRemoved();
    }

    private void claim(BlockPos at, Companion who) {
        this.claims.put(at.immutable(), new Claim(who, this.level.getGameTime() + 6));
    }

    private void cut(Companion who, Lane l) {
        boolean shared = false;
        // from above to below, so that nothing comes down on anybody
        for (int up = this.high - 1; up >= 0; up--) {
            BlockPos at = this.cell(l.k, l.side, up);
            BlockState state = this.level.getBlockState(at);
            if (Rock.open(this.level, at, state)) continue;
            if (this.claimed(at, who)) {
                shared = true;
                continue;
            }
            if (!this.there(who, l, l.k) || who.chores.rests()) return;
            this.hew(who, l.k, at, state);
            return;
        }
        if (shared) {
            this.there(who, l, l.k);
            return;
        }
        if (!this.floor(who, l)) return;
        if (!l.looked) {
            l.looked = true;
            this.watch(l);
            if (!this.veins.isEmpty() && this.veins.getLast().k == l.k) return;
        }
        if (l.side == 0 && l.k % (this.way.round() ? 6 : 8) == 2) this.torch(who, l);
        l.k++;
        l.looked = false;
        l.waited = 0;
    }

    /** One tick at a block of the way. */
    private void hew(Companion who, int k, BlockPos at, BlockState state) {
        if (Rock.carries(this.level, at, who)) {
            this.asks(who, k, at);
            return;
        }
        if (!this.sealed(who, at)) return;
        if (Rock.wet(state)) {
            this.stop(who, Rock.fill(this.level, who, at), state.getFluidState().is(FluidTags.LAVA) ? "lava" : "water");
            return;
        }
        if (!Rock.mine(this.level, at, state)) {
            this.stops(k, "built");
            return;
        }
        this.claim(at, who);
        switch (who.chores.strike(this.level, at)) {
            case DONE -> this.count(who);
            case HARD -> this.stops(k, "hard");
            case TOOL -> this.quits(who, "pick");
            case GOES -> {
            }
        }
    }

    /** Without a line of one's own: the uppermost block that can be seen over the shoulder of the one in front. @return whether there is something to do */
    private boolean helps(Companion who) {
        if (this.helper(who) >= (this.way.round() ? 1 : 2) || !this.way.round() && this.wide > 1) return false;
        Lane l = this.lanes.getFirst();
        if (this.finished(l) || l.k < 2 || l.waited > 0) return false;
        BlockPos stand = this.cell(l.k - 2, l.side, 0);
        Vec3 way = Vec3.atBottomCenterOf(stand).subtract(who.position());
        if (way.horizontalDistance() > 0.7 || Math.abs(way.y) > 0.8) return false;
        for (int up = this.high - 1; up >= 0; up--) {
            BlockPos at = this.cell(l.k, l.side, up);
            BlockState state = this.level.getBlockState(at);
            if (Rock.open(this.level, at, state) || Rock.wet(state) || this.claimed(at, who)) continue;
            if (Vec3.atCenterOf(at).distanceTo(who.getEyePosition()) > Rock.REACH || !Rock.first(this.level, who, who.getEyePosition(), at).equals(at)) continue;
            if (who.chores.rests()) return true;
            this.hew(who, l.k, at, state);
            return true;
        }
        return false;
    }

    /** A floor to walk on, that does not run away, and something at the sides where one could fall. @return whether all of it is as it should be */
    private boolean floor(Companion who, Lane l) {
        BlockPos under = this.cell(l.k, l.side, -1);
        BlockState floor = this.level.getBlockState(under);
        boolean loose = floor.getBlock() instanceof FallingBlock && this.hollow(under.below());
        if (loose || (Rock.open(this.level, under, floor) || Rock.wet(floor)) && !floor.isFaceSturdy(this.level, under, Direction.UP)) {
            if (!this.there(who, l, l.k) || who.chores.rests()) return false;
            if (!this.caved && !loose && !Rock.wet(floor)) {
                this.caved = true;
                who.mutter("work.cave");
            }
            if (this.put(who, under)) {
                if (loose) who.chores.keep(new ItemStack(floor.getBlock()));
                who.chores.breathe(6);
                return false;
            }
            // out on the slope there is no stone yet: that is made good as soon as there is some
            if (this.way != Way.FLAT || this.gaps.size() >= this.wide * 4) {
                this.end(who, "gap", false);
                return false;
            }
            if (!this.gaps.contains(under)) this.gaps.add(under);
        }
        // a rail of stone where a cave opens at the side
        for (Direction d : Direction.Plane.HORIZONTAL) for (int up = 0; up < (this.way.round() ? 2 : 1); up++) {
            BlockPos side = this.cell(l.k, l.side, up).relative(d);
            if (this.plan.contains(side.asLong()) || !this.hollow(side) || !this.deep(this.cell(l.k, l.side, 0).relative(d))) continue;
            if (l.k == 0 || !this.there(who, l, l.k) || who.chores.rests()) return l.k == 0;
            if (this.put(who, side)) {
                who.chores.breathe(5);
                return false;
            }
            if (this.way == Way.FLAT) return true;
            this.end(who, "gap", false);
            return false;
        }
        return true;
    }

    private boolean hollow(BlockPos at) {
        return this.level.getBlockState(at).getCollisionShape(this.level, at).isEmpty();
    }

    /** Whether one would fall more than a step there. */
    private boolean deep(BlockPos feet) {
        for (int down = 1; down <= 2; down++) if (!this.hollow(feet.below(down)) || this.plan.contains(feet.below(down).asLong()) && this.floors.contains(feet.below(down + 1).asLong())) return false;
        return true;
    }

    private boolean stones() {
        for (Companion c : this.hands) if (Rock.filler(c.bond()) >= 0) return true;
        return false;
    }

    /** A stone out of the pack of whoever has one. */
    private boolean put(Companion who, BlockPos at) {
        if (Rock.filler(who.bond()) < 0) for (Companion c : this.hands) {
            int i = Rock.filler(c.bond());
            if (c == who || i < 0) continue;
            // handed over: half of what the other one has
            ItemStack stack = c.bond().pack.getItem(i);
            who.bond().pack.addItem(stack.split(Math.max(1, stack.getCount() / 2)));
            break;
        }
        return Rock.fill(this.level, who, at);
    }

    private void stop(Companion who, boolean went, String why) {
        if (went) who.chores.breathe(6);
        else this.end(who, why, false);
    }

    /** Whether nothing can run in or come down any more when this block goes. */
    private boolean sealed(Companion who, BlockPos at) {
        String what = Rock.seal(this.level, who, at, p -> this.plan.contains(p.asLong()));
        if (what == null) return true;
        if (!what.isEmpty() && Rock.filler(who.bond()) < 0) for (Companion c : this.hands) if (Rock.filler(c.bond()) >= 0) {
            ItemStack stack = c.bond().pack.getItem(Rock.filler(c.bond()));
            who.bond().pack.addItem(stack.split(Math.max(1, stack.getCount() / 2)));
            return false;
        }
        this.stop(who, what.isEmpty(), what);
        return false;
    }

    private void count(Companion who) {
        this.done++;
        this.gaps.removeIf(p -> !this.level.getBlockState(p).getCollisionShape(this.level, p).isEmpty() || p.closerToCenterThan(who.position(), 7) && Rock.fill(this.level, who, p));
        who.chores.breathe(5);
    }

    /** What goes into the pack. Ore always does; plain stone only if it was asked for, or a stack of it to shore up with. */
    @Override
    boolean keeps(Companion who, ItemStack drop, BlockState from) {
        Minerals.Kind kind = Minerals.of(from);
        if (kind != null || Rock.ore(from)) {
            for (var e : this.got.entrySet()) if (ItemStack.isSameItem(e.getKey(), drop)) {
                e.setValue(e.getValue() + drop.getCount());
                return true;
            }
            this.got.put(drop.copyWithCount(1), drop.getCount());
            return true;
        }
        if (this.stone || !Rock.rubbish(drop)) return true;
        int all = 0, kinds = 0;
        boolean same = false;
        var pack = who.bond().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) if (Rock.plain(pack.getItem(i))) {
            all += pack.getItem(i).getCount();
            kinds++;
            same |= ItemStack.isSameItem(pack.getItem(i), drop);
        }
        // sand is worth something as long as there is no stone: it can be pressed into some
        if (drop.is(net.minecraft.world.item.Items.SAND) || drop.is(net.minecraft.world.item.Items.RED_SAND)) return all < 12 && pack.countItem(drop.getItem()) < 40;
        return Rock.plain(drop) && all < STONES && (same || kinds < 3);
    }

    // ---- ore

    /** Looks at what has just been laid open: walls, floor and ceiling, and what sounds different when one knocks: one block behind them. */
    private void watch(Lane l) {
        if (this.wanted.isEmpty()) return;
        for (int up = 0; up < this.high; up++) {
            BlockPos cell = this.cell(l.k, l.side, up);
            for (int far = 1; far <= 2; far++) for (int x = -far; x <= far; x++) for (int y = -far; y <= far; y++) for (int z = -far; z <= far; z++) {
                if (Math.abs(x) + Math.abs(y) + Math.abs(z) != far) continue;
                BlockPos at = cell.offset(x, y, z);
                if (this.plan.contains(at.asLong()) || this.known.contains(at.asLong())) continue;
                BlockState state = this.level.getBlockState(at);
                Minerals.Kind kind = Minerals.of(state);
                if (kind != null && this.wanted.contains(kind)) this.found(l, at, state, kind);
            }
        }
    }

    private void found(Lane l, BlockPos at, BlockState state, Minerals.Kind kind) {
        Deque<BlockPos> next = new ArrayDeque<>(List.of(at)), blocks = new ArrayDeque<>();
        this.known.add(at.asLong());
        while (!next.isEmpty() && blocks.size() < VEIN) {
            BlockPos o = next.poll();
            if (Rock.mine(this.level, o, this.level.getBlockState(o)) && !this.homes(o)) blocks.add(o);
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-1, -1, -1), o.offset(1, 1, 1))) if (!this.known.contains(p.asLong()) && !this.plan.contains(p.asLong()) && kind.blocks().contains(this.level.getBlockState(p).getBlock()) && p.distSqr(at) < 110) {
                this.known.add(p.asLong());
                next.add(p.immutable());
            }
        }
        if (blocks.isEmpty()) return;
        List<BlockPos> sorted = new ArrayList<>(blocks);
        BlockPos from = this.cell(l.k, l.side, 1);
        sorted.sort(Comparator.comparingDouble(p -> p.distSqr(from)));
        this.veins.add(new Vein(l.k, l.side, new ArrayDeque<>(sorted), state));
    }

    private boolean homes(BlockPos at) {
        for (Direction d : Direction.values()) if (Rock.house(this.level.getBlockState(at.relative(d)))) return true;
        return false;
    }

    @Nullable
    private Vein vein(Companion who) {
        for (Vein v : this.veins) if (v.who == who) return v;
        boolean helper = this.helper(who) >= 0, others = this.helper(this.hands.getLast()) >= 0 || this.hands.stream().anyMatch(c -> this.helper(c) >= 0);
        for (Vein v : this.veins) if (v.who == null) {
            Lane l = this.lanes.get(Math.min(v.side, this.lanes.size() - 1));
            // the one who has found it, if nobody has the hands free
            boolean mine = helper || !others && l.who == who || others && this.level.getGameTime() - v.since > 100 && v.since > 0 && l.who == who;
            if (v.since == 0) v.since = (int) this.level.getGameTime();
            if (!mine) continue;
            v.who = who;
            v.there = false;
            who.chores.lower();
            return v;
        }
        return null;
    }

    private void take(Companion who, Vein v) {
        BlockPos at = v.blocks.peek();
        if (at == null && !v.second && !v.again.isEmpty()) {
            v.second = true;
            v.blocks.addAll(v.again);
            return;
        }
        if (at == null) {
            this.closes(who, v);
            return;
        }
        // first of all down to where it is
        if (!v.there) {
            v.there = this.walk(who, v.k, v.side) || ++v.stood > 700;
            if (!v.there) return;
            v.stood = 0;
            if (!who.stride.idle()) who.stride.stop();
        }
        BlockState state = this.level.getBlockState(at);
        boolean floor = this.floors.contains(at.asLong());
        if (state.isAir() || Minerals.of(state) == null || !Rock.mine(this.level, at, state) || floor && !this.stones()) {
            v.blocks.poll();
            return;
        }
        if (Rock.carries(this.level, at, who) || this.stoodOn(at, who)) {
            // somebody stands on it: a moment, and then it stays where it is
            if (++v.stood > 40) {
                v.stood = 0;
                v.again.add(v.blocks.poll());
            } else if (!who.stride.idle()) who.stride.stop();
            return;
        }
        if (who.chores.fetch(this.level, at)) return;
        v.blocks.poll();
        if (!this.level.getBlockState(at).is(state.getBlock())) {
            v.gone.add(at);
            this.done++;
            if (floor) this.put(who, at);
        } else v.again.add(at);
        who.chores.breathe(4);
    }

    /** They themselves stand on it, and there is nothing below. */
    private boolean stoodOn(BlockPos at, Companion who) {
        return who.blockPosition().below().equals(at) && this.hollow(at.below());
    }

    /** What is left of a vein: no hole beside the way into which somebody could step. */
    private void closes(Companion who, Vein v) {
        for (BlockPos p : v.gone) {
            if (!this.hollow(p) || !this.hollow(p.below())) continue;
            boolean beside = this.floors.contains(p.asLong());
            for (Direction d : Direction.Plane.HORIZONTAL) beside |= this.feet.contains(p.relative(d).asLong());
            if (!beside || p.distToCenterSqr(who.position()) > 49) continue;
            if (this.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(p)).isEmpty() && this.put(who, p)) return;
        }
        this.veins.remove(v);
    }

    /** One at the wall, now and then. */
    private void torch(Companion who, Lane l) {
        BlockPos at = this.cell(l.k, l.side, 1);
        if (!this.level.getBlockState(at).isAir() || this.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, at) > 9) return;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            // on the wall at the side, not in the way ahead nor behind
            if (this.plan.contains(at.relative(d).asLong())) continue;
            BlockState torch = Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, d.getOpposite());
            if (!torch.canSurvive(this.level, at)) continue;
            for (Companion c : this.hands) if (c.chores.torch()) {
                this.level.setBlock(at, torch, Block.UPDATE_ALL);
                Parties.shore(this.level, at);
                torch.getSounds(this.level).placeSound().ifPresent(h -> this.level.playSound(null, at, h.value(), SoundSource.BLOCKS, 0.8F, 1));
                who.swingForAttack(net.minecraft.world.InteractionHand.MAIN_HAND);
                return;
            }
            if (!this.dark) who.mutter("work.torches");
            this.dark = true;
            return;
        }
    }

    // ---- what comes of it

    @Override
    int got() {
        return Math.max(0, Math.min(this.back(), this.end()) - (this.way.round() ? 1 : 0));
    }

    @Override
    Component sum(boolean done) {
        String key = this.way == Way.FLAT ? "flat" : this.way.sinks() ? "down" : "up";
        MutableComponent line = Component.empty().append(Band.text("work.sum.mine." + key, this.got(), this.cell(Math.max(0, Math.min(this.back(), this.end()) - 1), 0, 0).getY()));
        if (this.got.isEmpty()) return line;
        MutableComponent all = Component.empty();
        int i = 0;
        for (var e : this.got.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(6).toList()) all.append(i++ == 0 ? "" : ", ").append(e.getValue() + " × ").append(e.getKey().getHoverName());
        return line.append(" ").append(Band.text("work.sum.found", all));
    }
}
