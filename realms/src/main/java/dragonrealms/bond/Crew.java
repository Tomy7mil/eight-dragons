package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonrealms.people.Act;
import dragonrealms.roam.Parties;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A piece of work that several of the band do together, so that no two are at the same thing: the wood of a whole stretch of land, a quarry, or a tunnel. What all of them have to
 * know is in here; the pick swings in {@link Chores}, and what may not be touched is in {@link Rock}.
 */
abstract class Crew {
    /** how far from the player they work before they give it up and come after them */
    static final int FAR = 96;

    final ServerLevel level;
    final UUID player;
    final Chores.Task task;
    final List<Companion> hands = new ArrayList<>();
    boolean over;
    /** what is done once for all of them has been done at this time */
    private long seen = -1;

    Crew(ServerPlayer player, Chores.Task task) {
        this.level = player.level();
        this.player = player.getUUID();
        this.task = task;
    }

    void begin(List<Companion> who) {
        for (Companion c : who) {
            c.battle.order(null);
            c.chores.join(this);
            this.hands.add(c);
        }
    }

    /** One tick of one of them. */
    abstract void work(Companion who);

    /** The number that is seen beside the name. */
    abstract int got();

    /** Whether the player is too far away for them to go on. */
    boolean far(ServerPlayer lead, Companion who) {
        return lead.distanceToSqr(who) > FAR * FAR;
    }

    /** What is taken along of what comes out of a block; the rest is left behind, and does not lie around. */
    boolean keeps(Companion who, net.minecraft.world.item.ItemStack drop, BlockState from) {
        return true;
    }

    /** Whether a block has to stay because somebody walks on it. */
    boolean holds(BlockPos at) {
        return false;
    }

    /** Somebody has been called away, has fallen or has gone. */
    void leave(Companion who) {
        this.hands.remove(who);
        if (this.hands.isEmpty()) this.over = true;
    }

    /** Once in a tick for all of them. */
    final boolean first() {
        if (this.seen == this.level.getGameTime()) return false;
        this.seen = this.level.getGameTime();
        return true;
    }

    /** What has come of it, for the player to read wherever they are. */
    abstract Component sum(boolean done);

    /** One of them cannot go on: the others can do without, if there are any. */
    void quits(Companion who, String why) {
        if (this.hands.size() > 1) {
            who.mutter("work." + why);
            who.chores.stop();
        } else this.end(who, why, false);
    }

    /** It is over: one says so, and all of them go back to the player. @param why see the texts "work.": what somebody says */
    void end(Companion who, String why, boolean done) {
        if (this.over) return;
        this.over = true;
        Component sum = this.sum(done);
        for (Companion c : List.copyOf(this.hands)) {
            c.chores.stop();
            c.stride.stop();
            c.act(Act.IDLE);
        }
        who.mutter(why.equals("done") ? "work.ready" : "work." + why);
        if (this.level.getServer().getPlayerList().getPlayer(this.player) instanceof ServerPlayer p) {
            Band.tell(p, Band.text("work.sum", who.bond() == null ? who.getName() : who.bond().title(), sum, done ? Component.empty() : Component.literal(" ").append(Band.text("work.why." + why))));
            Chimes.tell(p, Chimes.WHISTLE);
        }
    }

    // =================================================================== rock

    /**
     * A tunnel, straight on: everybody has a line of blocks of their own beside the others, and nobody gets more than a step ahead. A quarry is the same, only broader, and it goes on until
     * there is as much stone as was asked for; into flat ground it goes down in steps until there is rock overhead.
     */
    static final class Tunnel extends Crew {
        /** blocks between them and anything that somebody has built */
        private static final int NEAR = 3;

        /** @param side   which one from the left; k: the next block of its length */
        private static final class Lane {
            final int side;
            int k, waited, stood;
            Companion who;
            /** ore that shows in the wall */
            final Deque<BlockPos> ores = new ArrayDeque<>();
            boolean looked;
            /** where to stand for the first block */
            @Nullable
            BlockPos start;

            Lane(int side, Companion who) {
                this.side = side;
                this.who = who;
            }
        }

        private final Direction dir, right;
        private final BlockPos base;
        private final int wide, high, most, near, want;
        private final boolean quarry, stairs;
        private final List<Lane> lanes = new ArrayList<>();
        /** where there is no floor yet */
        private final List<BlockPos> gaps = new ArrayList<>();
        /** how much lower each block of the length lies than the first one */
        private final List<Integer> drops = new ArrayList<>(), laid = new ArrayList<>();
        private boolean flat, caved, dark, closing;
        /** from here on nobody digs, and why */
        private int limit = Integer.MAX_VALUE;
        private String why = "built";
        private int solid, stones, ores, rested, last, still, asides;
        private final Map<Companion, BlockPos> aside = new HashMap<>();

        /**
         * @param base  the first block on the left, where the feet will be
         * @param high  how high it is wanted; for one block they dig two, and close the upper one again on the way back
         * @param most  how long
         * @param want  how many stones are enough, or 0
         */
        Tunnel(ServerPlayer player, List<Companion> who, BlockPos base, Direction dir, int wide, int high, int most, boolean quarry, boolean stairs, int want) {
            super(player, quarry ? Chores.Task.STONE : Chores.Task.TUNNEL);
            this.base = base;
            this.dir = dir;
            this.right = dir.getClockWise();
            this.wide = wide;
            this.high = high;
            this.most = most;
            this.quarry = quarry;
            this.stairs = stairs;
            this.want = want;
            this.near = Hearths.own(who.getFirst().bond(), this.level, base) ? 1 : NEAR;
            for (int i = 0; i < wide; i++) this.lanes.add(new Lane(i, who.get(i * who.size() / wide)));
            this.begin(who);
        }

        private int tall() {
            return Math.max(2, this.high);
        }

        private int drop(int k) {
            return k < 0 || this.drops.isEmpty() ? 0 : this.drops.get(Math.min(k, this.drops.size() - 1));
        }

        private BlockPos cell(int k, int side, int up) {
            return this.base.offset(this.dir.getStepX() * k + this.right.getStepX() * side, up - this.drop(k), this.dir.getStepZ() * k + this.right.getStepZ() * side);
        }

        /** Whether it will be dug out as well. */
        private boolean room(BlockPos at) {
            int x = at.getX() - this.base.getX(), z = at.getZ() - this.base.getZ(), k = x * this.dir.getStepX() + z * this.dir.getStepZ(), side = x * this.right.getStepX() + z * this.right.getStepZ();
            int up = at.getY() - this.base.getY() + this.drop(k);
            return k >= 0 && k < this.end() && side >= 0 && side < this.wide && up >= 0 && up < this.tall();
        }

        private int end() {
            return Math.min(this.most, Math.max(0, this.limit));
        }

        /** Looks at one slice of the rock ahead, with what is around it: somebody's house, land or ruin ends the tunnel before it. */
        private void look() {
            int k = this.drops.size();
            if (this.stairs && k > 0) {
                boolean rock = true;
                this.drops.add(this.drop(k - 1));
                for (int side = 0; side < this.wide && rock; side++) for (int up = 0; up <= this.tall() && rock; up++) rock = Rock.stone(this.level.getBlockState(this.cell(k, side, up)));
                this.flat |= rock || this.drop(k - 1) > 24;
                if (!this.flat) this.drops.set(k, this.drop(k - 1) + 1);
            } else this.drops.add(this.drop(k - 1));
            BlockPos middle = this.cell(k, this.wide / 2, 0);
            if (!this.level.isLoaded(middle) || middle.getY() <= this.level.getMinY() + 1) {
                this.stops(k - 1, "far");
                this.laid.add(0);
                return;
            }
            String whose = Rock.whose(this.level, this.hands.getFirst().bond(), middle);
            if (whose != null) this.stops(k - 1, whose);
            int laid = 0;
            for (int side = -this.near; side < this.wide + this.near; side++) for (int up = -this.near; up < this.tall() + this.near; up++) {
                BlockPos at = this.cell(k, side, up);
                BlockState state = this.level.getBlockState(at);
                if (Rock.house(state)) this.stops(k - this.near, "built");
                else if (!Rock.litter(state) && Parties.built(this.level, at, state)) laid++;
                if (side < 0 || side >= this.wide || up < 0 || up >= this.tall()) continue;
                if (!Rock.open(this.level, at, state)) {
                    if (k < 12) this.solid++;
                    if (!Rock.wet(state) && !Rock.mine(this.level, at, state)) this.stops(k, state.getDestroySpeed(this.level, at) < 0 ? "hard" : "built");
                }
            }
            this.wall(k, laid);
        }

        /** what somebody has laid of plain stone, slice by slice: here and there one is nothing, but this many are a wall */
        private void wall(int k, int laid) {
            this.laid.add(laid);
            int all = 0;
            for (int i = Math.max(0, k - 2); i <= k; i++) all += this.laid.get(i);
            if (all >= 6) this.stops(k - this.near, "built");
        }

        private void stops(int k, String why) {
            if (k >= this.limit) return;
            this.limit = k;
            this.why = why;
        }

        @Override
        void leave(Companion who) {
            super.leave(who);
            this.aside.remove(who);
            if (this.hands.isEmpty()) return;
            // the others take over what is left of the line
            int i = 0;
            for (Lane l : this.lanes) if (l.who == who) {
                l.who = this.hands.get(i++ % this.hands.size());
                l.waited = 0;
            }
        }

        private boolean finished(Lane l) {
            return this.closing ? l.k < 0 : l.k >= this.end();
        }

        @Nullable
        private Lane lane(Companion who) {
            Lane best = null;
            for (Lane l : this.lanes) if (l.who == who && !this.finished(l) && (best == null || (this.closing ? l.k > best.k : l.k < best.k) || l.k == best.k && this.cell(l.k, l.side, 0).distToCenterSqr(who.position()) < this.cell(best.k, best.side, 0).distToCenterSqr(who.position()) - 0.5)) best = l;
            return best;
        }

        @Override
        void work(Companion who) {
            int front = this.lanes.stream().mapToInt(l -> l.k).max().orElse(0);
            boolean ahead = !this.closing && this.drops.size() <= Math.min(this.most - 1, front + 1) + this.near;
            if (this.first()) {
                if (ahead) this.look();
                // whatever it may be that they wait for: not without end
                int now = this.lanes.stream().mapToInt(l -> l.k).sum() * 1000 + this.stones + this.drops.size();
                if (now != this.last) this.still = 0;
                this.last = now;
                if (++this.still > 700) {
                    this.end(who, "way", false);
                    return;
                }
            }
            if (this.drops.size() <= this.near + 1 && ahead) return;
            if (!this.quarry && this.solid == 0 && this.drops.size() >= Math.min(12, this.most)) {
                this.end(who, "air", false);
                return;
            }
            // nobody bridges the air before there is any rock to be seen
            if (!this.quarry && this.solid == 0 && ahead) return;
            if (this.want > 0 && this.stones >= this.want) {
                this.end(who, "done", true);
                return;
            }
            if (this.steps(who)) return;
            Lane l = this.lane(who);
            if (l == null) {
                if (this.lanes.stream().allMatch(this::finished)) this.finish(who);
                else this.rest(who, null);
                return;
            }
            if (this.closing) {
                this.close(who, l);
                return;
            }
            // side by side
            int last = this.lanes.stream().filter(o -> !this.finished(o)).mapToInt(o -> o.k).min().orElse(l.k);
            if (l.k > last + 1 || l.k + this.near >= this.drops.size() && ahead) {
                this.rest(who, l);
                return;
            }
            this.cut(who, l);
        }

        private void finish(Companion who) {
            if (this.high == 1 && !this.closing && this.end() > 0) {
                this.closing = true;
                for (Lane l : this.lanes) {
                    l.k = this.end() - 1;
                    l.waited = 0;
                }
                return;
            }
            boolean all = this.end() >= this.most;
            this.end(who, all ? this.quarry && this.want > 0 ? "deep" : "done" : this.why, all && !(this.quarry && this.want > 0));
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
            if (!who.stride.idle()) who.stride.stop();
            who.feet.step(way, Stride.WALK);
            return true;
        }

        /** Somebody stands on the block: one of them is sent back, and anybody else is asked. */
        private void asks(Companion who, BlockPos at) {
            for (Companion c : this.hands) if (c != who && Rock.carries(this.level, at, who) && c.getBoundingBox().inflate(0.05).intersects(new net.minecraft.world.phys.AABB(at).expandTowards(0, 1.2, 0))) {
                BlockPos free = null;
                for (int side = 0; side < this.wide && free == null; side++) for (int back = 1; back < 4 && free == null; back++) {
                    Lane l = this.lanes.get(side);
                    BlockPos p = this.cell(l.k - back, side, 0);
                    if (l.k >= back && !p.equals(at.above()) && p.closerThan(c.blockPosition(), 4) && Ground.stands(this.level, p)) free = p;
                }
                this.aside.put(c, free != null ? free : at.relative(this.dir, -2).above());
                return;
            }
            if (++this.rested % 160 == 20) who.mutter("work.aside");
        }

        /** Nothing to do for a moment: the eyes on those who still dig, and in one's own line, not in that of somebody else. */
        private void rest(Companion who, @Nullable Lane l) {
            if (l != null) {
                BlockPos own = this.cell(l.k - 1, l.side, 0);
                Vec3 way = Vec3.atBottomCenterOf(own).subtract(who.position());
                if ((way.horizontalDistance() > 0.8 || Math.abs(way.y) > 0.7) && way.horizontalDistance() < 2.5 && Math.abs(way.y) < 1.3 && Ground.stands(this.level, own)) {
                    if (!who.stride.idle()) who.stride.stop();
                    who.chores.lower();
                    who.feet.step(way, Stride.WALK);
                    return;
                }
            }
            if (!who.stride.idle()) who.stride.stop();
            who.act(Act.IDLE);
            who.chores.lower();
            if (this.rested++ % 30 == 0) who.getLookControl().setLookAt(who.position().add(this.dir.getStepX() * 3, 1.2, this.dir.getStepZ() * 3));
        }

        /** Where one stands to work on a slice: right before it. */
        @Nullable
        private BlockPos stand(Companion who, Lane l, int k) {
            for (int dy : new int[]{0, 1, -1}) {
                BlockPos p = this.cell(k - 1, l.side, dy);
                if (Ground.stands(this.level, p)) return p;
            }
            // out of the line of somebody beside, who has come further or has better ground
            for (int back = 0; back < 2; back++) for (int by : new int[]{-1, 1}) {
                BlockPos p = this.cell(k - back, l.side + by, 0);
                if (k - back >= 0 && l.side + by >= 0 && l.side + by < this.wide && Ground.stands(this.level, p)) return p;
            }
            if (k > 0) return null;
            if (l.start == null && l.waited % 20 == 0) {
                Rock.Spot spot = Rock.spot(this.level, who, Ground.around(this.level, who.blockPosition(), 14, 320), this.cell(0, l.side, Math.min(1, this.tall() - 1)));
                if (spot != null) l.start = spot.at();
            }
            return l.start;
        }

        /** @return whether they are there already */
        private boolean there(Companion who, Lane l, int k) {
            BlockPos stand = this.stand(who, l, k);
            if (stand != null && (k == 0 || !stand.equals(this.cell(k - 1, l.side, stand.getY() - this.cell(k - 1, l.side, 0).getY())))) {
                // not right before it: close to that place is enough
                Vec3 to = Vec3.atBottomCenterOf(stand);
                if (to.subtract(who.position()).horizontalDistance() < 0.6 && Math.abs(to.y - who.getY()) < 1.1) {
                    if (!who.stride.idle()) who.stride.stop();
                    l.waited = 0;
                    return true;
                }
                who.stride.go(to, Stride.WALK * 1.2, 0);
            } else if (stand != null) {
                Vec3 to = Vec3.atBottomCenterOf(stand);
                Vec3 way = to.subtract(who.position());
                // not on the block that is to go, nor with the nose at it
                double ahead = -(way.x * this.dir.getStepX() + way.z * this.dir.getStepZ()), aside = Math.abs(way.x * this.right.getStepX() + way.z * this.right.getStepZ());
                if (ahead < 0.32 && ahead > -0.9 && aside < 0.6 && Math.abs(way.y) < 0.7) {
                    if (!who.stride.idle()) who.stride.stop();
                    l.waited = 0;
                    return true;
                }
                if (way.horizontalDistance() < 1.3 && Math.abs(way.y) < 1.3 && way.y < 0.6) {
                    // the last step, and down from it again
                    if (!who.stride.idle()) who.stride.stop();
                    who.feet.step(way, Math.min(Stride.WALK, 0.08 + way.horizontalDistance() * 0.3));
                } else who.stride.go(to, Stride.WALK * 1.2, 0);
            }
            who.act(Act.IDLE);
            l.waited++;
            if (l.waited == 150) who.stride.afresh();
            if (l.waited > 320) {
                if (stand != null && k > 0 && dragonrealms.people.Folks.unseen(this.level, who.position())) {
                    who.snapTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
                    l.waited = 0;
                } else this.quits(who, "way");
            }
            return false;
        }

        private void cut(Companion who, Lane l) {
            // from above to below, so that nothing comes down on anybody
            for (int up = this.tall() - 1; up >= 0; up--) {
                BlockPos at = this.cell(l.k, l.side, up);
                BlockState state = this.level.getBlockState(at);
                if (Rock.open(this.level, at, state)) continue;
                if (!this.there(who, l, l.k) || who.chores.rests()) return;
                if (Rock.carries(this.level, at, who)) {
                    this.asks(who, at);
                    return;
                }
                if (!this.sealed(who, at)) return;
                if (Rock.wet(state)) {
                    this.stop(who, Rock.fill(this.level, who, at), state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) ? "lava" : "water");
                    return;
                }
                if (!Rock.mine(this.level, at, state)) {
                    this.stops(l.k, "built");
                    return;
                }
                switch (who.chores.strike(this.level, at)) {
                    case DONE -> this.count(who, state);
                    case HARD -> this.stops(l.k, "hard");
                    case TOOL -> this.quits(who, "pick");
                    case GOES -> {
                    }
                }
                return;
            }
            // a floor to walk on
            BlockPos under = this.cell(l.k, l.side, -1);
            BlockState floor = this.level.getBlockState(under);
            if ((Rock.open(this.level, under, floor) || Rock.wet(floor)) && !floor.isFaceSturdy(this.level, under, Direction.UP)) {
                if (!this.there(who, l, l.k) || who.chores.rests()) return;
                if (!this.caved && !Rock.wet(floor)) {
                    this.caved = true;
                    who.mutter("work.cave");
                }
                if (Rock.fill(this.level, who, under)) {
                    who.chores.breathe(6);
                    return;
                }
                // out on the slope there is no stone yet: that is made good as soon as there is some
                if (this.gaps.size() >= this.wide * 4) {
                    this.end(who, "gap", false);
                    return;
                }
                if (!this.gaps.contains(under)) this.gaps.add(under);
            }
            if (!l.looked) {
                l.looked = true;
                this.shows(l, this.cell(l.k, l.side, this.tall()));
                this.shows(l, under);
                for (int up = 0; up < this.tall(); up++) {
                    if (l.side == 0) this.shows(l, this.cell(l.k, -1, up));
                    if (l.side == this.wide - 1) this.shows(l, this.cell(l.k, this.wide, up));
                }
            }
            if (!l.ores.isEmpty()) {
                this.take(who, l, under);
                return;
            }
            if (l.side == 0 && l.k % 9 == 2 && this.high > 1) this.torch(who, l);
            l.k++;
            l.looked = false;
            l.waited = 0;
        }

        private void stop(Companion who, boolean went, String why) {
            if (went) who.chores.breathe(6);
            else this.end(who, why, false);
        }

        /** Whether nothing can run in or come down any more when this block goes. */
        private boolean sealed(Companion who, BlockPos at) {
            String what = Rock.seal(this.level, who, at, this::room);
            if (what == null) return true;
            this.stop(who, what.isEmpty(), what);
            return false;
        }

        private void count(Companion who, BlockState was) {
            if (Rock.ore(was)) this.ores++;
            this.stones += who.chores.haul();
            this.gaps.removeIf(p -> !this.level.getBlockState(p).getCollisionShape(this.level, p).isEmpty() || p.closerToCenterThan(who.position(), 7) && Rock.fill(this.level, who, p));
            who.chores.breathe(5);
        }

        /** Ore that can be seen in the wall now, with what belongs to it. */
        private void shows(Lane l, BlockPos at) {
            if (!Rock.ore(this.level.getBlockState(at)) || l.ores.contains(at)) return;
            Block kind = this.level.getBlockState(at).getBlock();
            Set<BlockPos> found = new HashSet<>(Set.of(at));
            Deque<BlockPos> next = new ArrayDeque<>(found);
            while (!next.isEmpty() && l.ores.size() < 14) {
                BlockPos o = next.poll();
                l.ores.add(o);
                for (BlockPos p : BlockPos.betweenClosed(o.offset(-1, -1, -1), o.offset(1, 1, 1))) if (this.level.getBlockState(p).is(kind) && p.distSqr(at) < 12 && !this.room(p) && found.add(p.immutable())) next.add(p.immutable());
            }
        }

        private void take(Companion who, Lane l, BlockPos under) {
            BlockPos at = l.ores.peek();
            BlockState state = this.level.getBlockState(at);
            // a hole in the floor is closed again
            if (!Rock.ore(state) || Vec3.atCenterOf(at).distanceTo(Vec3.atBottomCenterOf(this.cell(l.k, l.side, 0)).add(0, 1.6, 0)) > Rock.REACH || !Rock.mine(this.level, at, state)) {
                l.ores.poll();
                if (at.getY() < under.getY() + 1 && this.level.getBlockState(under).isAir()) Rock.fill(this.level, who, under);
                return;
            }
            if (!at.equals(under) && Rock.carries(this.level, at, who)) {
                // somebody stands on it: a moment, and then it stays where it is
                if (++l.stood > 30) {
                    l.stood = 0;
                    l.ores.poll();
                }
                return;
            }
            if (!this.there(who, l, l.k + 1) || who.chores.rests()) return;
            if (!this.sealed(who, at)) return;
            switch (who.chores.strike(this.level, at)) {
                case DONE -> {
                    this.count(who, state);
                    l.ores.poll();
                    if (at.equals(under)) Rock.fill(this.level, who, under);
                }
                case HARD -> {
                    l.ores.poll();
                    if (who.getRandom().nextInt(3) == 0) who.mutter("work.hard");
                }
                case TOOL -> this.quits(who, "pick");
                case GOES -> {
                }
            }
        }

        /** One on the left wall, now and then. */
        private void torch(Companion who, Lane l) {
            BlockPos at = this.cell(l.k, 0, 1);
            BlockState torch = Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, this.right);
            if (!this.level.getBlockState(at).isAir() || !torch.canSurvive(this.level, at)) return;
            for (Companion c : this.hands) if (c.chores.torch()) {
                this.level.setBlock(at, torch, Block.UPDATE_ALL);
                Parties.shore(this.level, at);
                torch.getSounds(this.level).placeSound().ifPresent(h -> this.level.playSound(null, at, h.value(), SoundSource.BLOCKS, 0.8F, 1));
                who.swingForAttack(net.minecraft.world.InteractionHand.MAIN_HAND);
                return;
            }
            if (!this.dark) who.mutter("work.torches");
            this.dark = true;
        }

        /** A tunnel of one block: the upper half is closed again on the way back. */
        private void close(Companion who, Lane l) {
            BlockPos at = this.cell(l.k, l.side, 1);
            if (!this.level.getBlockState(at).isAir()) {
                l.k--;
                return;
            }
            if (!this.there(who, l, l.k) || who.chores.rests()) return;
            if (Rock.fill(this.level, who, at)) {
                who.getLookControl().setLookAt(Vec3.atCenterOf(at));
                who.chores.breathe(5);
                l.k--;
            } else this.end(who, "gap", false);
        }

        /** Whether one of them stands in there. */
        @Override
        int got() {
            return this.quarry ? this.stones : this.lanes.stream().mapToInt(l -> l.k).min().orElse(0);
        }

        @Override
        Component sum(boolean done) {
            var line = this.quarry ? Band.text("work.sum.stone", this.stones) : done ? Band.text("work.sum.tunnel", this.end(), this.high, this.wide) : Band.text("work.sum.part", Math.max(0, this.closing ? this.end() : this.got()), this.most);
            return this.ores == 0 ? line : Component.empty().append(line).append(" ").append(Band.text("work.sum.ores", this.ores));
        }

        /** For the trials. */
        BlockPos at(int k, int side, int up) {
            return this.cell(k, side, up);
        }
    }

    // =================================================================== wood

    /** All the trees around a place, one for each of them at a time. */
    static final class Wood extends Crew {
        private static final int MOST = 220;

        private static final class Felling {
            final BlockPos base;
            final Block kind;
            final List<BlockPos> logs, feet = new ArrayList<>();
            int still;
            double near = 1000;
            /** where one stands to fell it */
            @Nullable
            BlockPos stand;
            boolean begun;

            Felling(BlockPos base, List<BlockPos> logs, Block kind) {
                this.base = base;
                this.logs = logs;
                this.kind = kind;
                for (BlockPos p : logs) if (p.getY() == base.getY()) this.feet.add(p);
            }
        }

        private final BlockPos centre;
        private final int wide;
        /** the columns around, the closest first */
        private final List<int[]> around = new ArrayList<>();
        private int looked, logs, trees;
        private final List<BlockPos> found = new ArrayList<>();
        /** those that somebody has not got to: once more at the end, from another side */
        private final List<BlockPos> later = new ArrayList<>();
        private final Map<BlockPos, Integer> tries = new HashMap<>();
        private int missed;
        private boolean warned;
        /** wood that somebody is at, or that nobody wants */
        private final LongSet taken = new LongOpenHashSet();
        private final Map<Companion, Felling> at = new HashMap<>();
        /** who has just felled one looks for what has come down, until then */
        private final Map<Companion, Integer> picks = new HashMap<>();
        private final Deque<BlockPos> leaves = new ArrayDeque<>();

        /** only trees of this wood, or null */
        @Nullable
        private final Block only;

        Wood(ServerPlayer player, List<Companion> who, BlockPos centre, int wide, @Nullable Block only) {
            super(player, Chores.Task.WOOD);
            this.only = only;
            this.centre = centre;
            this.wide = wide;
            for (int x = -wide; x <= wide; x++) for (int z = -wide; z <= wide; z++) if (x * x + z * z <= wide * wide) this.around.add(new int[]{x, z});
            this.around.sort(Comparator.comparingInt(c -> c[0] * c[0] + c[1] * c[1]));
            this.begin(who);
        }

        /** The eye goes over the tops of the trees: a trunk under each of them. */
        private void look() {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int n = 0; n < 90 && this.looked < this.around.size(); n++, this.looked++) {
                int x = this.centre.getX() + this.around.get(this.looked)[0], z = this.centre.getZ() + this.around.get(this.looked)[1];
                if (!this.level.isLoaded(p.set(x, 0, z))) continue;
                p.setY(this.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1);
                if (!this.level.getBlockState(p).is(BlockTags.LOGS)) continue;
                if (this.only != null && !this.level.getBlockState(p).is(this.only)) continue;
                while (this.level.getBlockState(p).is(BlockTags.LOGS)) p.move(0, -1, 0);
                BlockState earth = this.level.getBlockState(p);
                if (!Ground.earth(earth) || Math.abs(p.getY() - this.centre.getY()) > 30) continue;
                this.found.add(p.above().immutable());
            }
        }

        /** All the wood of a tree, from the foot up; nothing if somebody has built with it, or if nobody can say that it grew by itself. */
        private List<BlockPos> tree(BlockPos base) {
            Block kind = this.level.getBlockState(base).getBlock();
            if (!this.level.getBlockState(base).is(BlockTags.LOGS) || this.taken.contains(base.asLong())) return List.of();
            LongSet seen = new LongOpenHashSet(new long[]{base.asLong()});
            Deque<BlockPos> next = new ArrayDeque<>(List.of(base));
            List<BlockPos> logs = new ArrayList<>();
            int leaves = 0;
            boolean built = false;
            while (!next.isEmpty()) {
                BlockPos o = next.poll();
                logs.add(o);
                if (logs.size() > MOST || Math.abs(o.getX() - base.getX()) > 9 || Math.abs(o.getZ() - base.getZ()) > 9) built = true;
                if (built) break;
                for (BlockPos p : BlockPos.betweenClosed(o.offset(-1, -1, -1), o.offset(1, 1, 1))) {
                    BlockState state = this.level.getBlockState(p);
                    if (state.isAir()) continue;
                    if (state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT)) leaves++;
                    built |= Rock.house(state) && !(state.getBlock() instanceof net.minecraft.world.level.block.BeehiveBlock);
                    if (!state.is(kind) || !seen.add(p.asLong())) continue;
                    built |= Parties.built(this.level, p, state);
                    next.add(p.immutable());
                }
            }
            this.taken.addAll(seen);
            if (built || leaves < 5) return List.of();
            logs.sort(Comparator.comparingInt(BlockPos::getY));
            return logs;
        }

        @Override
        void leave(Companion who) {
            Felling f = this.at.remove(who);
            // the next one takes over what is left of it
            if (f != null && !f.logs.isEmpty()) {
                for (BlockPos p : f.logs) this.taken.remove(p.asLong());
                this.found.add(f.logs.getFirst());
            }
            super.leave(who);
        }

        @Override
        void work(Companion who) {
            if (this.first()) {
                if (this.looked < this.around.size()) this.look();
                for (int i = 0; i < 5 && !this.leaves.isEmpty(); i++) {
                    BlockPos p = this.leaves.poll();
                    // what hangs in the air without a trunk does not hang there for long
                    if (this.level.isLoaded(p) && this.level.getBlockState(p) instanceof BlockState s && s.getBlock() instanceof LeavesBlock) s.randomTick(this.level, p, this.level.getRandom());
                }
            }
            Felling f = this.at.get(who);
            if (f != null) {
                if (!this.fell(who, f)) this.at.remove(who);
                return;
            }
            Integer until = this.picks.get(who);
            if (until != null) {
                if (who.tickCount < until && who.chores.pick(this.level, who.lead(), 7, true)) return;
                this.picks.remove(who);
            }
            if (this.found.isEmpty() && this.looked >= this.around.size() && !this.later.isEmpty()) {
                this.found.addAll(this.later);
                this.later.clear();
            }
            BlockPos next = this.found.stream().min(Comparator.comparingDouble(t -> t.distToCenterSqr(who.position()))).orElse(null);
            if (next == null) {
                if (this.looked < this.around.size() || !this.at.isEmpty() || !this.leaves.isEmpty() && this.trees > 0 && this.leaves.size() > 40) {
                    if (!who.stride.idle()) who.stride.stop();
                    who.act(Act.IDLE);
                    who.chores.lower();
                } else this.end(who, this.trees > 0 ? "done" : "nothing", this.trees > 0);
                return;
            }
            // not every tick a new one: some are none
            this.found.remove(next);
            String whose = Rock.whose(this.level, who.bond(), next);
            if (whose != null) {
                if (!this.warned) who.mutter("work." + whose);
                this.warned = true;
                return;
            }
            List<BlockPos> logs = this.tree(next);
            if (!logs.isEmpty()) this.at.put(who, new Felling(next, logs, this.level.getBlockState(next).getBlock()));
        }

        /** The best place at the foot of a tree: on the ground, and close to whoever comes. */
        @Nullable
        private BlockPos beside(BlockPos base, Companion who) {
            BlockPos best = null;
            double least = Double.MAX_VALUE;
            for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) for (int dy = 2; dy >= -3; dy--) {
                BlockPos p = base.offset(dx, dy, dz);
                int far = dx * dx + dz * dz;
                if (far == 0 || far > 26 || !Ground.stands(this.level, p)) continue;
                double worth = (far > 6 ? far * 40 : 0) + p.distToCenterSqr(who.position()) + Math.abs(dy) * 6;
                if (worth < least) {
                    least = worth;
                    best = p;
                }
                break;
            }
            return best;
        }

        /** @return whether there is still something to do about this one */
        private boolean fell(Companion who, Felling f) {
            f.logs.removeIf(p -> !this.level.getBlockState(p).is(f.kind));
            Vec3 foot = Vec3.atBottomCenterOf(f.base);
            double far = foot.subtract(who.position()).horizontalDistance();
            if (!f.begun) {
                // as close as one gets: under low branches that may be some steps away
                boolean here = f.stand != null && Vec3.atBottomCenterOf(f.stand).distanceTo(who.position()) < 0.8;
                if (!here && far > 2.7 || Math.abs(foot.y - who.getY()) > 4) {
                    who.act(Act.IDLE);
                    if (f.stand == null || f.still % 50 == 49) f.stand = this.beside(f.base, who);
                    Vec3 to = f.stand == null ? foot : Vec3.atBottomCenterOf(f.stand);
                    who.stride.go(to, Stride.WALK * 1.25, f.stand == null ? 1 : 0);
                    double left = to.distanceTo(who.position());
                    if (left < f.near - 0.5) {
                        f.near = left;
                        f.still = 0;
                    } else if (++f.still % 70 == 69) who.stride.afresh();
                    if (f.still <= 220) return true;
                    if (f.stand != null && dragonrealms.people.Folks.unseen(this.level, who.position()) && dragonrealms.people.Folks.unseen(this.level, to)) {
                        who.snapTo(to.x, to.y, to.z);
                        f.still = 0;
                        return true;
                    }
                    // no way there
                    for (BlockPos p : f.logs) this.taken.remove(p.asLong());
                    if (this.tries.merge(f.base, 1, Integer::sum) < 2) this.later.add(f.base);
                    else this.missed++;
                    return false;
                }
                f.begun = true;
                who.stride.stop();
            }
            if (who.chores.rests()) return true;
            for (BlockPos p : f.logs) if (Vec3.atCenterOf(p).distanceTo(who.getEyePosition()) < 7.5) {
                // branches that hang down before the foot of the trunk go first
                if (p.getY() <= f.base.getY() + 1) {
                    BlockPos before = Rock.first(this.level, who, who.getEyePosition(), p);
                    if (!before.equals(p) && this.level.getBlockState(before) instanceof BlockState s && s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT) && who.chores.strike(this.level, before) != Chores.Hit.HARD) return true;
                }
                switch (who.chores.strike(this.level, p)) {
                    case DONE -> {
                        this.logs++;
                        // the whole tree at one stroke, for a master of the axe
                        if (f.logs.size() > 2 && who.battle.repertoire.timber()) for (BlockPos rest : List.copyOf(f.logs)) if (!rest.equals(p)) {
                            who.chores.drop(this.level, rest);
                            this.logs++;
                        }
                        who.chores.plant(this.level, p);
                        who.chores.breathe(2);
                    }
                    case HARD, TOOL -> f.logs.remove(p);
                    case GOES -> {
                    }
                }
                return true;
            }
            // the rest comes down by itself
            if (!f.logs.isEmpty()) {
                if (who.tickCount % 3 == 0) {
                    who.chores.drop(this.level, f.logs.removeFirst());
                    this.logs++;
                }
                return true;
            }
            this.trees++;
            for (BlockPos p : BlockPos.betweenClosed(f.base.offset(-6, 1, -6), f.base.offset(6, 16, 6))) if (this.leaves.size() < 4000 && this.level.getBlockState(p).getBlock() instanceof LeavesBlock) this.leaves.add(p.immutable());
            for (BlockPos p : f.feet) who.chores.plant(this.level, p);
            this.picks.put(who, who.tickCount + 90);
            return false;
        }

        @Override
        int got() {
            return this.logs;
        }

        @Override
        Component sum(boolean done) {
            var line = Band.text("work.sum.wood", this.logs, this.trees);
            return this.missed == 0 ? line : Component.empty().append(line).append(" ").append(Band.text("work.sum.missed", this.missed));
        }
    }
}
