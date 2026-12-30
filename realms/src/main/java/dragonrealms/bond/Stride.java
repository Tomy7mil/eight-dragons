package dragonrealms.bond;

import dragonrealms.people.Swim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/** How a companion gets from one place to another: as fast as the player, over holes, up ladders, through doors and water. */
public final class Stride {
    /** blocks in a tick */
    public static final double WALK = 0.2159, RUN = 0.2806, DASH = 0.36;

    private final Companion who;
    private final Set<BlockPos> opened = new HashSet<>();
    @Nullable
    private Vec3 goal;
    /** through open water, without looking for a way */
    @Nullable
    private Vec3 straight;
    /** how fast they would like to go: in the water it says how much they hurry */
    private double wish = WALK;
    private int again, leaping, hopping, banks;
    /** what the hands do where the feet find no way */
    public final Scramble hands;
    /** speed of the player lately, and where they were */
    private double pace;
    private Vec3 was = Vec3.ZERO;
    /** where it was a moment ago, to know whether it moves at all */
    private Vec3 here = Vec3.ZERO;
    private int checked;
    /** since when it does not get any closer */
    private int stuck;
    private double best;

    Stride(Companion who) {
        this.who = who;
        this.hands = new Scramble(who);
    }

    // ---- going

    /** Whoever has been told to wait does not go further than two steps from there, whatever comes into their mind. @return the place that they wait at, or null */
    @Nullable
    Vec3 post() {
        Soul s = this.who.bond();
        return s == null || s.life != Soul.Life.BAND || s.order != Soul.Order.WAIT || s.post == null || this.who.battle != null && this.who.battle.sallies() || !(this.who.level() instanceof ServerLevel level) || House.lives(level.getServer(), s) || !s.post.dimension().equals(this.who.level().dimension()) || this.who.chores.busy() ? null : Vec3.atBottomCenterOf(s.post.pos());
    }

    private Vec3 kept(Vec3 at) {
        Vec3 post = this.post(), off = post == null ? Vec3.ZERO : at.subtract(post).horizontal();
        return off.lengthSqr() < 3.6 ? at : post.add(off.normalize().scale(1.7));
    }

    /** Goes there, at so many blocks in a tick. Call it as often as you like: the way is looked for now and then. */
    public void go(Vec3 at, double blocks, int reach) {
        at = this.kept(at);
        double mod = Feet.push(blocks) / this.who.getAttributeValue(Attributes.MOVEMENT_SPEED);
        this.who.getNavigation().setSpeedModifier(mod);
        this.wish = blocks;
        // open water between them: nobody has to look for a way
        if (Swim.deep(this.who) && this.who.level() instanceof ServerLevel level) {
            if (this.straight != null && this.who.tickCount % 7 != 0 && this.straight.distanceToSqr(at) < 9 || Swim.wet(level, at) && Swim.open(level, this.who, at)) {
                this.straight = at;
                if (!this.who.getNavigation().isDone()) this.who.getNavigation().stop();
                return;
            }
        }
        this.straight = null;
        boolean far = this.goal == null || this.goal.distanceToSqr(at) > (this.goal.distanceToSqr(this.who.position()) > 144 ? 9 : 1.4);
        boolean climbs = this.who.onClimbable() && !this.who.onGround() && !this.who.getNavigation().isDone();
        if (climbs && this.goal != null && this.goal.distanceToSqr(at) < 16 || this.leaping > 0 || this.who.tickCount < this.again && (!far || this.who.tickCount < this.again - 6)) return;
        if (!far && !this.who.getNavigation().isDone()) {
            this.again = this.who.tickCount + 10;
            return;
        }
        this.goal = at;
        this.again = this.who.tickCount + 9 + this.who.getRandom().nextInt(4);
        // the way is worked out from scratch: that to a place next to the old one would be the old one
        this.who.getNavigation().moveTo(this.who.getNavigation().createPath(BlockPos.containing(at.x, at.y + 0.3, at.z), reach), mod);
    }

    public void stop() {
        this.goal = this.straight = null;
        this.stuck = 0;
        this.best = Double.MAX_VALUE;
        this.who.getNavigation().stop();
    }

    /** Only the feet: whoever has thought of it still wants to get there. */
    void halt() {
        this.goal = this.straight = null;
        this.again = 0;
        this.who.getNavigation().stop();
    }

    /** In a boat of their own: whether it goes nowhere although they row. */
    void rowed(boolean held) {
        this.stuck = held ? this.stuck + 1 : Math.max(0, this.stuck - 2);
    }

    /** Looks for the way again, from here. */
    void afresh() {
        this.halt();
        this.stuck = 0;
        this.best = Double.MAX_VALUE;
    }

    public boolean idle() {
        return this.who.getNavigation().isDone() && this.leaping == 0 && this.straight == null;
    }

    /** Ticks without getting any closer to the player. */
    public int stuck() {
        return this.stuck;
    }

    // ---- with the player

    /** How fast the player is lately. */
    double pace() {
        return this.pace;
    }

    private Vec3 heads = Vec3.ZERO;

    /** Which way the player goes, and how far in a tick. */
    Vec3 heads() {
        return this.heads;
    }

    /** Looks at how the player moves, once in every tick. */
    public void watch(LivingEntity lead) {
        double moved = lead.position().subtract(this.was).horizontalDistance();
        this.heads = lead.position().subtract(this.was).horizontal();
        this.was = lead.position();
        if (moved < 2.5) this.pace += (moved - this.pace) * (moved > this.pace ? 0.35 : 0.12);
    }

    /** the place that they go to while the player stands still, and whether they wait because there is no room where the player is */
    @Nullable
    private Vec3 place;
    private boolean waits;
    private int turns;
    /** for how long the player has had an eye on them */
    private int wanted;

    /** Where the player is there is no room for them: they stay where they are, and do not come after. */
    public boolean waits() {
        return this.waits;
    }

    /** With somebody: behind them and to the sides while they walk, around them at some distance while they stand, never in the way. See {@link Berth}. */
    public void follow(ServerLevel level, LivingEntity lead, int slot) {
        if (this.hands.busy()) return;
        Berth berth = Berth.of(level, lead);
        this.waits = !berth.room(slot);
        if (this.waits) {
            this.stuck = 0;
            this.wait(berth, lead);
            return;
        }
        double far = lead.position().subtract(this.who.position()).horizontalDistance(), up = Math.abs(lead.getY() - this.who.getY());
        // whoever is walked up to with the eyes on them is wanted for something: they stay and turn round, unless one walks on through them
        this.wanted = berth.wants(this.who) ? Math.min(this.wanted + 1, 160) : Math.max(0, Math.min(this.wanted, 24) - 3);
        if (this.wanted > 4 && this.wanted < 140 && far > 1.6 && up < 2.5) {
            if (!this.idle()) this.stop();
            this.place = null;
            this.stuck = 0;
            berth.forget(this.who);
            this.who.getLookControl().setLookAt(lead, 40, 40);
            return;
        }
        // whoever is about to be walked into goes first of all
        Vec3 aside = berth.aside(this.who);
        if (aside != null) {
            if (!this.idle()) this.stop();
            this.place = null;
            berth.forget(this.who);
            this.who.feet.step(aside, Math.clamp(berth.pace() * 1.35, WALK, 0.34));
            this.turns = this.who.tickCount + 12;
            return;
        }
        // nobody treads water while the others wait on the shore
        if (Swim.deep(this.who) && lead.onGround() && !lead.isInWater() && far > 1.3 && !berth.walks()) {
            Vec3 dry = berth.arrive(this.who, slot);
            this.go(dry == null || far > 9 ? lead.position() : dry, WALK, 0);
            this.nears(far, up, 1.3);
            return;
        }
        if (berth.walks() || far > 11 || up > 3.2) {
            this.place = null;
            berth.forget(this.who);
            boolean near = far < 13 && up < 3.2;
            Vec3 to = near ? berth.march(this.who) : lead.position();
            double off = to.subtract(this.who.position()).horizontalDistance();
            // to the other side only when the player has gone by, and not again and again for half a step
            if (near && (off < 0.7 || this.who.tickCount < this.turns || berth.crosses(this.who, to) && far < 6)) {
                if (!this.idle()) this.stop();
                this.nears(far, up, far);
                return;
            }
            // ahead of the place already: the player will come by
            Vec3 h = berth.heads(), way = to.subtract(this.who.position());
            if (near && berth.walks() && way.x * h.x + way.z * h.z < -0.6 && far < 8) {
                if (!this.idle()) this.stop();
                this.nears(far, up, far);
                return;
            }
            this.nears(far, up, 4.5);
            // no way there, or none that leads anywhere: with the hands, then
            if (this.stuck > 16 && this.stuck % 6 == 0 && (this.who.getNavigation().isDone() || this.who.getDeltaMovement().horizontalDistanceSqr() < 4.0E-4) && far + up > 4 && this.leaping == 0) {
                Path path = this.who.getNavigation().createPath(lead.blockPosition(), 2);
                if (path == null || !path.canReach()) {
                    if (this.hands.begin(level, lead)) return;
                } else if (this.stuck % 24 == 0) {
                    // there is a way after all: along it, and nothing else
                    this.goal = lead.position();
                    this.again = this.who.tickCount + 20;
                    this.who.getNavigation().moveTo(path, Feet.push(RUN) / this.who.getAttributeValue(Attributes.MOVEMENT_SPEED));
                    return;
                }
            }
            double v = Math.clamp(berth.pace() * 1.02 + Math.max(0, off - 0.6) * (far > 7 ? 0.045 : 0.03), 0.12, far > 14 ? 0.52 : far > 9 ? 0.46 : 0.4);
            if (far > 10) v = Math.max(v, RUN);
            this.hurries = far > 11 && v >= RUN;
            Vec3 by = near ? berth.around(this.who, to) : to;
            if (by != null) to = by;
            this.apart = berth.apart(this.who);
            if (!near || !this.glide(level, to, v)) this.go(to, v, near ? 0 : 1);
            return;
        }
        // the player stands: each one has a place around, and stays there
        this.stuck = 0;
        Vec3 to = berth.stand(this.who);
        if (to == null) {
            if (!this.idle()) this.stop();
            return;
        }
        Vec3 by = berth.around(this.who, to);
        if (by != null) this.settle(by, far > 8 ? RUN : WALK);
        else if (!this.idle()) this.stop();
    }

    private Vec3 apart = Vec3.ZERO;
    private boolean straightOn;
    private int looked;

    /** Over open ground nobody has to look for a way: the feet go there, as those of a player do. @return whether that can be done */
    private boolean glide(ServerLevel level, Vec3 to, double v) {
        if (!this.who.onGround() || this.who.isInWater() || this.leaping > 0 || this.hopping > 0) return this.straightOn && !this.who.onGround() && !this.who.isInWater() && this.leaping == 0 && this.hopping == 0 && this.push(to, v);
        if (this.who.tickCount >= this.looked) {
            this.looked = this.who.tickCount + 3;
            this.straightOn = level(level, this.who, to);
        }
        return this.straightOn && this.push(to, v);
    }

    private boolean push(Vec3 to, double v) {
        if (!this.who.getNavigation().isDone()) this.who.getNavigation().stop();
        this.goal = this.straight = null;
        this.who.turn(to, 24);
        this.who.feet.step(to.subtract(this.who.position()).horizontal().normalize().add(this.apart), v);
        return true;
    }

    /** Ground without a step in it, and nothing in the way. */
    private static boolean level(ServerLevel level, Companion who, Vec3 to) {
        Vec3 way = to.subtract(who.position()).horizontal();
        double far = way.length(), y = who.getY();
        if (far > 9 || far < 0.2 || !Ground.clear(level, who, to)) return false;
        for (double d = 0.5; d < far; d += 0.5) {
            Vec3 floor = Ground.floor(level, who.position().add(way.scale(d / far)).with(net.minecraft.core.Direction.Axis.Y, y), 1);
            if (floor == null || Math.abs(floor.y - y) > 0.55) return false;
            y = floor.y;
        }
        return true;
    }

    /** Goes to a place and stands there. */
    private void settle(Vec3 to, double fast) {
        Vec3 way = to.subtract(this.who.position());
        double off = way.horizontalDistance();
        boolean there = this.place != null && this.place.distanceToSqr(to) < 0.01;
        if (off < (there ? 0.75 : 0.3) && Math.abs(way.y) < 1.2) {
            this.place = to;
            if (!this.idle()) this.stop();
            return;
        }
        if (off < 0.35) this.place = to;
        this.go(to, fast, 0);
    }

    /** Below a pillar, before a hole or a narrow bridge: spread out, and the eyes on the one who is up there. */
    private void wait(Berth berth, LivingEntity lead) {
        Vec3 to = berth.stand(this.who);
        if (to != null && !Swim.deep(this.who)) this.settle(to, WALK);
        else if (!this.idle()) this.stop();
        if (this.idle() && this.who.tickCount % 4 == 0 && lead.distanceToSqr(this.who) < 40 * 40) {
            this.who.getLookControl().setLookAt(lead.getX(), lead.getEyeY(), lead.getZ(), 30, 60);
            if (Math.abs(net.minecraft.util.Mth.wrapDegrees(this.who.yawTo(lead.position()) - this.who.yBodyRot)) > 50) this.who.turn(lead.position(), 30);
        }
    }

    /** Counts for how long they have not come any closer. */
    private void nears(double far, double up, double near) {
        if (far + up < this.best - 0.5 || far < near + 0.5 && up < 2) {
            this.best = far + up;
            this.stuck = 0;
            this.hands.fresh();
        } else this.stuck++;
        this.best += 0.004;
        // running behind somebody who runs as well: no closer, and yet not stuck
        if (this.who.tickCount - this.checked >= 30) {
            if (this.here.subtract(this.who.position()).horizontalDistanceSqr() > 9) this.stuck = 0;
            this.here = this.who.position();
            this.checked = this.who.tickCount;
        }
    }

    // ---- every tick

    void tick(ServerLevel level) {
        this.hands.clean(level);
        this.hands.fall(level);
        boolean hurries = this.hurries;
        this.hurries = false;
        if (this.hands.tick(level)) {
            // what stands before the first step is walked to as ever
            if (!this.who.getNavigation().isDone()) this.doors(level);
            return;
        }
        this.doors(level);
        if (this.hopping > 0) {
            Path way = this.who.getNavigation().getPath();
            if (way == null || way.isDone() || this.who.onGround() && this.hopping < 9 || this.who.isInWater()) this.hopping = 0;
            else {
                this.hopping--;
                // a run with jumps in it keeps its speed, as that of a player does
                Vec3 to = Vec3.atBottomCenterOf(way.getNodePos(Math.min(way.getNodeCount() - 1, way.getNextNodeIndex() + 1))).subtract(this.who.position()).horizontal(), now = this.who.getDeltaMovement();
                if (to.lengthSqr() > 0.05) {
                    to = to.normalize().scale(Math.clamp(this.wish, RUN, 0.46));
                    this.who.setDeltaMovement(now.x + (to.x - now.x) * 0.6, now.y, now.z + (to.z - now.z) * 0.6);
                }
                return;
            }
        }
        if (this.leaping > 0) {
            this.who.getMoveControl().setWait();
            if (this.who.onGround() && this.leaping < 18 || this.who.isInWater()) this.leaping = 0;
            else this.leaping--;
            return;
        }
        Path path = this.who.getNavigation().getPath();
        if (this.straight != null && (!Swim.deep(this.who) || this.straight.subtract(this.who.position()).horizontalDistanceSqr() < 1)) this.straight = null;
        if (this.straight != null) {
            this.who.turn(this.straight, 14);
            this.swim(this.straight);
            return;
        }
        if (path == null || path.isDone()) {
            if (this.who.isInWater()) this.swim(null);
            return;
        }
        Node next = path.getNextNode();
        // over the edge of the bank: a push forwards while the pull lasts, or they fall back in
        if (this.who.isInWater()) this.banks = this.who.horizontalCollision ? 16 : Math.max(0, this.banks - 1);
        else if (this.banks > 0) {
            this.banks = this.who.onGround() ? 0 : this.banks - 1;
            Vec3 on = Vec3.atBottomCenterOf(next.asBlockPos()).subtract(this.who.position()), now = this.who.getDeltaMovement();
            if (this.banks > 0 && on.y < 0.9 && on.horizontalDistanceSqr() > 0.01) {
                on = on.horizontal().normalize().scale(0.16);
                // the arms do the rest
                boolean heaves = now.y < 0.06 && next.y - this.who.getY() > 0.02 && next.y - this.who.getY() < 0.8;
                this.who.setDeltaMovement(on.x, heaves ? 0.32 : now.y, on.z);
                return;
            }
        }
        if (this.who.isInWater()) {
            this.swim(Vec3.atBottomCenterOf(next.asBlockPos()));
            if (Swim.deep(this.who)) return;
        }
        this.climb(next);
        if (path.getNextNodeIndex() > 0) this.leap(path.getNode(path.getNextNodeIndex() - 1), next);
        if (hurries && this.leaping == 0) this.hop(level, path);
    }

    /** far behind: runs as fast as the legs carry */
    private boolean hurries;

    /** Jumps while running, on open ground that is straight and level. */
    private void hop(ServerLevel level, Path path) {
        int i = path.getNextNodeIndex();
        if (!this.who.onGround() || this.who.onClimbable() || this.who.isInWater() || i + 6 >= path.getNodeCount() || this.who.getDeltaMovement().horizontalDistanceSqr() < 0.02) return;
        Node a = path.getNode(i), b = path.getNode(i + 6);
        // six steps in more or less the same direction, one next to the other, with nothing to bump the head on
        if (Math.max(Math.abs(b.x - a.x), Math.abs(b.z - a.z)) < 6 || Math.abs(this.who.getY() - a.y) > 0.6) return;
        for (int k = i; k <= i + 6; k++) {
            Node n = path.getNode(k);
            if (n.y != a.y || k > i && Math.max(Math.abs(n.x - path.getNode(k - 1).x), Math.abs(n.z - path.getNode(k - 1).z)) > 1) return;
            BlockPos at = path.getNodePos(k);
            if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty()) return;
            if (!level.getBlockState(at.above(2)).getCollisionShape(level, at.above(2)).isEmpty() || Ground.hurts(level.getBlockState(at))) return;
        }
        Vec3 way = new Vec3(b.x - a.x, 0, b.z - a.z).normalize().scale(Math.clamp(this.wish, RUN, 0.46));
        this.who.setOnGround(false);
        this.who.setDeltaMovement(way.x, 0.42, way.z);
        this.who.syncVelocity = true;
        this.who.getMoveControl().setWait();
        this.hopping = 12;
    }

    private void climb(Node next) {
        if (!this.who.onClimbable()) return;
        double x = next.x + 0.5 - this.who.getX(), z = next.z + 0.5 - this.who.getZ();
        Vec3 now = this.who.getDeltaMovement();
        this.who.resetFallDistance();
        if (x * x + z * z < 0.5) {
            double up = next.y - this.who.getY();
            this.who.setDeltaMovement(x * 0.25, up > 0.05 ? 0.2 : up < -0.05 ? -0.15 : 0.08, z * 0.25);
            this.who.getMoveControl().setWait();
        } else if (next.y > this.who.getY() - 0.2) this.who.setDeltaMovement(now.x, Math.max(now.y, 0.12), now.z);      // out of it at the top
    }

    /** Over a hole, from the edge of it. */
    private void leap(Node from, Node to) {
        int dx = to.x - from.x, dz = to.z - from.z, gap = Math.max(Math.abs(dx), Math.abs(dz));
        if (gap < 2 || dx != 0 && dz != 0) return;
        if (!this.who.onGround()) return;
        Vec3 way = new Vec3(to.x + 0.5 - this.who.getX(), 0, to.z + 0.5 - this.who.getZ());
        double far = way.horizontalDistance();
        if (far < 1.2 || far > gap + 1) return;
        int time = to.y > from.y ? 9 : to.y < from.y ? 14 : 12;
        double v = far * 0.09 / (1 - Math.pow(0.91, time));
        way = way.normalize();
        this.who.setOnGround(false);
        this.who.setDeltaMovement(way.x * v, to.y > from.y ? 0.5 : 0.42, way.z * v);
        this.who.syncVelocity = true;
        this.who.setYRot(this.who.yawTo(new Vec3(to.x + 0.5, to.y, to.z + 0.5)));
        this.who.getMoveControl().setWait();
        this.leaping = 24;
    }

    /** Not down there if there is little air left. */
    private void swim(@Nullable Vec3 to) {
        LivingEntity lead = this.who.lead();
        boolean gills = this.who.gills(), dives = lead != null && lead.isUnderWater() && (gills || this.who.getAirSupply() > 90) && this.who.distanceToSqr(lead) < 900 && this.who.bond().order == Soul.Order.FOLLOW && !this.who.battle.on() && !this.who.chores.busy();
        if (dives) {
            // behind the player and to one side, never in the face
            Vec3 ahead = Vec3.directionFromRotation(0, lead.getYRot());
            to = lead.position().subtract(ahead.scale(2.8 + this.who.slot / 2 * 2)).add(new Vec3(-ahead.z, 0, ahead.x).scale(this.who.slot % 2 == 0 ? -2.3 : 2.3));
        }
        Vec3 now = this.who.getDeltaMovement(), way = to == null ? Vec3.ZERO : to.subtract(this.who.position());
        double v = Math.max(Math.clamp(this.pace * 1.15 + 0.03, Swim.EASY, 0.32), Math.min(this.wish * 0.75, 0.24)) * (gills ? 1.35 : 1);
        if (dives) {
            Vec3 d = way.length() < 1 || this.who.distanceToSqr(lead) < 9 ? Vec3.ZERO : way.normalize().scale(v);
            this.who.setDeltaMovement(now.lerp(d.add(0, 0.005, 0), 0.25));
            this.who.getMoveControl().setWait();
            return;
        }
        Swim.move(this.who, to, v);
    }

    // ---- doors

    private void hatch(ServerLevel level, BlockPos at, BlockState state, boolean open) {
        level.setBlock(at, state.setValue(TrapDoorBlock.OPEN, open), 10);
        level.playSound(null, at, open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1);
        this.who.swingForAttack(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    private void doors(ServerLevel level) {
        Path path = this.who.getNavigation().getPath();
        if (path != null && !path.isDone()) for (int i = Math.max(0, path.getNextNodeIndex() - 1); i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + 2); i++) {
            BlockPos at = path.getNodePos(i);
            if (at.distToCenterSqr(this.who.position()) > 5) continue;
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof DoorBlock door && DoorBlock.isWoodenDoor(state) && !state.getValue(DoorBlock.OPEN)) {
                door.setOpen(this.who, level, state, at, true);
                this.opened.add(at.immutable());
            } else if (Trail.hatch(state) && !state.getValue(TrapDoorBlock.OPEN)) {
                this.hatch(level, at, state, true);
                this.opened.add(at.immutable());
            } else if (state.getBlock() instanceof FenceGateBlock && !state.getValue(FenceGateBlock.OPEN)) {
                Direction d = state.getValue(FenceGateBlock.FACING);
                Vec3 way = Vec3.atCenterOf(at).subtract(this.who.position());
                if (way.x * d.getStepX() + way.z * d.getStepZ() < 0) d = d.getOpposite();
                level.setBlock(at, state.setValue(FenceGateBlock.OPEN, true).setValue(FenceGateBlock.FACING, d), 10);
                level.playSound(null, at, SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 0.6F, 1);
                this.opened.add(at.immutable());
            }
        }
        if (this.opened.isEmpty() || this.who.tickCount % 5 != 0) return;
        for (Iterator<BlockPos> it = this.opened.iterator(); it.hasNext(); ) {
            BlockPos at = it.next();
            double far = at.distToCenterSqr(this.who.position());
            if (!level.isLoaded(at)) {
                it.remove();
                continue;
            }
            // behind the last one, and never in the face of somebody
            if (far < 5 || far < 400 && !level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at).inflate(2), e -> e.isAlive()).isEmpty()) continue;
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof DoorBlock door && state.getValue(DoorBlock.OPEN)) door.setOpen(this.who, level, state, at, false);
            else if (Trail.hatch(state) && state.getValue(TrapDoorBlock.OPEN)) this.hatch(level, at, state, false);
            else if (state.getBlock() instanceof FenceGateBlock && state.getValue(FenceGateBlock.OPEN)) {
                level.setBlock(at, state.setValue(FenceGateBlock.OPEN, false), 10);
                level.playSound(null, at, SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 0.6F, 1);
            }
            it.remove();
        }
    }
}
