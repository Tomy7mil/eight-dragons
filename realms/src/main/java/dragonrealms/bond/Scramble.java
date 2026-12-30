package dragonrealms.bond;

import dragonrealms.DragonRealms;
import dragonrealms.people.Act;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What a player does where there is no way: some earth under the feet to get out of a hole or over a wall, a bridge of earth over a gorge, and a bucket of water for a long way down.
 * The earth is their own and is always taken back, and all of it only in the wild: never close to anything that somebody has built.
 */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Scramble {
    private enum Way {CLIMB, BRIDGE, DROP}

    /** Something that stands in the world for a moment. */
    private record Put(ServerLevel level, BlockPos at, BlockState was, BlockState now, int since) {
        void undo(boolean seen) {
            if (!this.level.isLoaded(this.at) || !this.level.getBlockState(this.at).is(this.now.getBlock())) return;
            if (seen) this.level.destroyBlock(this.at, false);
            this.level.setBlock(this.at, this.was, Block.UPDATE_ALL);
        }
    }

    /** How to get on from here. @param from where to stand first; at: how many blocks up, or over the gap; dir: over it, or down there */
    private record Plan(Way way, BlockPos from, int many, @Nullable Direction dir, double cost) {
    }

    private static final Set<Scramble> ALL = new HashSet<>();
    private static final int MOST = 10;

    private final Companion who;
    private final List<Put> put = new ArrayList<>();
    @Nullable
    private Plan plan;
    @Nullable
    private Put water;
    private int rest, since, step, pace;
    private boolean there, hop;
    /** how often it has come to nothing, one after the other */
    private int vain;

    Scramble(Companion who) {
        this.who = who;
    }

    /** Has something in hand that takes a moment. */
    public boolean busy() {
        return this.plan != null || this.water != null;
    }

    /** There is no way out of this with the hands. */
    boolean hopeless() {
        return this.plan == null && this.vain > 0;
    }

    void fresh() {
        this.vain = 0;
    }

    private static BlockState earth(ServerLevel level) {
        return (level.dimension() == Level.NETHER ? Blocks.NETHERRACK : level.dimension() == Level.END ? Blocks.END_STONE : Blocks.DIRT).defaultBlockState();
    }

    // ---- finding a way

    private static boolean open(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return state.getCollisionShape(level, at).isEmpty() && state.getFluidState().isEmpty() && !Ground.hurts(state);
    }

    /** Room for the body. */
    private static boolean room(ServerLevel level, BlockPos at) {
        return open(level, at) && open(level, at.above());
    }

    private boolean replaces(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return state.canBeReplaced() && !state.hasBlockEntity() && level.getEntitiesOfClass(LivingEntity.class, new AABB(at), e -> e != this.who).isEmpty();
    }

    private static double left(Vec3 goal, BlockPos at) {
        return Vec3.atBottomCenterOf(at).subtract(goal).horizontalDistance() + Math.abs(at.getY() - goal.y) * 1.3;
    }

    /** There is no way to somebody: looks for one. @return whether there is something to do about it */
    boolean begin(ServerLevel level, LivingEntity to) {
        if (this.plan != null) return true;
        int t = this.who.tickCount;
        if (t < this.rest || !BondConfig.HANDS.get() || !this.who.onGround() || this.who.isInWater() || this.who.isPassenger() || this.who.down()) return false;
        this.rest = t + 40;
        Vec3 goal = to.position();
        BlockPos feet = this.who.blockPosition();
        if (!this.who.wild(level, feet)) {
            this.vain++;
            return false;
        }
        double now = left(goal, feet);
        Plan best = null;
        for (BlockPos from : Ground.around(level, feet, 9, 170)) {
            double way = Math.sqrt(from.distSqr(feet)) * 0.7;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                best = this.better(best, this.climbs(level, from, d, goal, now, way));
                best = this.better(best, this.bridges(level, from, d, goal, now, way));
                best = this.better(best, this.drops(level, from, d, goal, now, way));
            }
        }
        if (best == null) {
            this.vain++;
            return false;
        }
        this.plan = best;
        this.since = t;
        this.step = this.pace = 0;
        this.there = this.hop = false;
        this.who.stride.halt();
        ALL.add(this);
        if (this.who.getRandom().nextInt(4) == 0) Quips.say(this.who, "hands." + best.way.name().toLowerCase(java.util.Locale.ROOT), 1200);
        return true;
    }

    private Plan better(@Nullable Plan best, @Nullable Plan other) {
        return other == null || best != null && best.cost <= other.cost ? best : other;
    }

    /** With earth under the feet until one can step onto something. */
    @Nullable
    private Plan climbs(ServerLevel level, BlockPos from, Direction d, Vec3 goal, double now, double way) {
        for (int h = 1; h <= MOST; h++) {
            BlockPos head = from.above(h + 1);
            if (!open(level, head) || !level.getBlockState(from.above(h - 1)).canBeReplaced()) return null;
            for (int up = 1; up >= 0; up--) {
                BlockPos top = from.above(h + up).relative(d);
                if (h + up < 2 || !Ground.stands(level, top) || up == 1 && !open(level, from.above(h + 2))) continue;
                double after = left(goal, top);
                // over a wall: one does not have to be any nearer for it, but it must not lead away from there
                boolean over = after < now + 2.5 * (h + up) && Vec3.atBottomCenterOf(top).subtract(goal).horizontalDistance() < Vec3.atBottomCenterOf(from).subtract(goal).horizontalDistance() - 0.4;
                if (after > now - 2 && !over) continue;
                return new Plan(Way.CLIMB, from, h, d, way + h * 2.2 + after * 1.5);
            }
        }
        return null;
    }

    private Plan bridges(ServerLevel level, BlockPos from, Direction d, Vec3 goal, double now, double way) {
        BlockPos first = from.relative(d);
        if (!room(level, first) || !level.getBlockState(first.below()).canBeReplaced() || Ground.stands(level, first.below())) return null;
        for (int k = 1; k <= MOST; k++) {
            BlockPos at = from.relative(d, k);
            for (int up = 0; up <= 1; up++) if (k > 1 && Ground.stands(level, at.above(up))) {
                double after = left(goal, at.above(up));
                return after > now - 2 ? null : new Plan(Way.BRIDGE, from, k - 1, d, way + k * 1.8 + after * 1.5);
            }
            if (!room(level, at) || !level.getBlockState(at.below()).canBeReplaced()) return null;
        }
        return null;
    }

    /** Down over the edge: with a bucket in the hand it hardly matters how far. */
    @Nullable
    private Plan drops(ServerLevel level, BlockPos from, Direction d, Vec3 goal, double now, double way) {
        if (goal.y > from.getY() - 2.5) return null;
        BlockPos at = from.relative(d);
        if (!room(level, at)) return null;
        for (int k = 1; k < 48; k++) {
            BlockPos p = at.below(k);
            BlockState state = level.getBlockState(p);
            if (state.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) return k < 4 ? null : this.down(from, d, p, goal, now, way, 0);
            if (state.getCollisionShape(level, p).isEmpty() && !Ground.hurts(state)) continue;
            BlockPos floor = p.above();
            if (k < 5 || !Ground.stands(level, floor)) return null;
            // three hearts are not worth it
            if (k > 9 && !this.pours(level, floor)) return null;
            return this.down(from, d, floor, goal, now, way, k * 0.1);
        }
        return null;
    }

    @Nullable
    private Plan down(BlockPos from, Direction d, BlockPos to, Vec3 goal, double now, double way, double risk) {
        double after = left(goal, to);
        return after > now - 3 ? null : new Plan(Way.DROP, from, 0, d, way + 2 + risk + after * 1.5);
    }

    // ---- doing it

    /** @return whether the feet are taken */
    boolean tick(ServerLevel level) {
        if (this.plan == null) return false;
        int t = this.who.tickCount;
        if (t - this.since > 420 || this.who.isInWater() || this.who.hurtTime > 0 && this.who.battle.on()) {
            this.over(true);
            return false;
        }
        if (this.who.act() != Act.IDLE && this.who.act() != Act.SNEAK) this.who.act(Act.IDLE);
        Vec3 middle = Vec3.atBottomCenterOf(this.plan.from);
        if (!this.there) {
            Vec3 way = middle.subtract(this.who.position());
            if (way.horizontalDistance() > 1.1 || Math.abs(way.y) > 1.2) {
                this.who.stride.go(middle, Stride.RUN, 0);
                if (t - this.since > 130) this.over(true);
                return true;
            }
            this.who.stride.halt();
            if (way.horizontalDistance() > 0.14 && ++this.pace < 40) {
                this.who.feet.step(way, Math.min(Stride.WALK, way.horizontalDistance() * 0.6));
                return true;
            }
            this.there = true;
            this.pace = 0;
            if (this.plan.way != Way.DROP) this.hold(new ItemStack(earth(level).getBlock()));
            else if (level.dimension() != Level.NETHER) this.hold(new ItemStack(Items.WATER_BUCKET));
        }
        switch (this.plan.way) {
            case CLIMB -> this.climb(level, middle);
            case BRIDGE -> this.bridge(level);
            case DROP -> {
                Vec3 out = Vec3.atBottomCenterOf(this.plan.from.relative(this.plan.dir));
                this.who.turn(out, 40);
                if (this.who.onGround() && this.who.getY() > this.plan.from.getY() - 0.6) this.who.feet.step(out.subtract(this.who.position()), Stride.WALK);
                else if (this.who.onGround()) this.over(false);
            }
        }
        return true;
    }

    private void climb(ServerLevel level, Vec3 middle) {
        double up = this.who.getY() - this.plan.from.getY();
        this.who.getLookControl().setLookAt(middle.x, this.who.getY() - 1, middle.z, 60, 80);
        Vec3 way = middle.subtract(this.who.position()).horizontal();
        Vec3 now = this.who.getDeltaMovement();
        if (this.step >= this.plan.many) {
            if (this.who.onGround()) this.over(false);
            return;
        }
        BlockPos next = this.plan.from.above(this.step);
        if (this.hop && up >= this.step + 1) {
            if (!this.replaces(level, next)) {
                this.over(true);
                return;
            }
            this.place(level, next);
            this.step++;
            this.hop = false;
        } else if (!this.hop && this.who.onGround()) {
            this.who.setOnGround(false);
            this.who.setDeltaMovement(way.x * 0.3, 0.42, way.z * 0.3);
            this.hop = true;
            this.pace = 0;
        } else {
            this.who.setDeltaMovement(way.x * 0.3, now.y, way.z * 0.3);
            // the head has hit something
            if (++this.pace > 30) this.over(true);
        }
        this.who.getMoveControl().setWait();
    }

    private void bridge(ServerLevel level) {
        BlockPos from = this.plan.from, next = from.relative(this.plan.dir, this.step + 1), under = next.below();
        Vec3 to = Vec3.atBottomCenterOf(next);
        double far = to.subtract(this.who.position()).horizontalDistance();
        this.who.act(Act.SNEAK);
        this.who.turn(to, 30);
        this.who.getLookControl().setLookAt(to.x, to.y - 1, to.z, 40, 60);
        if (this.who.getY() < from.getY() - 0.8) {
            this.over(true);
            return;
        }
        if (this.step < this.plan.many && level.getBlockState(under).getCollisionShape(level, under).isEmpty()) {
            if (far > 1.25) {
                this.who.feet.step(to.subtract(this.who.position()), Stride.WALK * 0.55);
                return;
            }
            if (++this.pace < 5) return;
            this.pace = 0;
            if (this.replaces(level, under)) this.place(level, under);
            else this.over(true);
            return;
        }
        if (far > 0.35) {
            this.who.feet.step(to.subtract(this.who.position()), Stride.WALK * 0.7);
            if (this.who.horizontalCollision) this.who.getJumpControl().jump();
            return;
        }
        if (++this.step > this.plan.many) this.over(false);
    }

    private void place(ServerLevel level, BlockPos at) {
        Put one = new Put(level, at.immutable(), level.getBlockState(at), earth(level), this.who.tickCount);
        this.put.add(one);
        level.setBlock(at, one.now, Block.UPDATE_ALL);
        this.who.swingForAttack(InteractionHand.MAIN_HAND);
        one.now.getSounds(level).placeSound().ifPresent(h -> level.playSound(null, at, h.value(), SoundSource.BLOCKS, 0.9F, 0.9F));
    }

    private void hold(@Nullable ItemStack stack) {
        this.who.prop = stack;
        this.who.dress();
    }

    private void over(boolean failed) {
        this.plan = null;
        this.vain = failed ? this.vain + 1 : 0;
        this.rest = this.who.tickCount + (failed ? 50 : 14);
        if (this.who.act() == Act.SNEAK) this.who.act(Act.IDLE);
        this.hold(null);
        this.who.stride.afresh();
    }

    /** Something else matters more now: what stands already is taken back all the same. */
    void halt() {
        if (this.plan != null) this.over(true);
    }

    // ---- a long way down

    private boolean pours(ServerLevel level, BlockPos floor) {
        BlockState state = level.getBlockState(floor);
        return level.dimension() != Level.NETHER && BondConfig.HANDS.get() && (state.isAir() || state.is(BlockTags.REPLACEABLE)) && state.getFluidState().isEmpty() && this.who.wild(level, floor);
    }

    /** In every tick, whatever else they do: whoever falls far empties a bucket under the feet, and fills it again. */
    void fall(ServerLevel level) {
        if (this.water != null) {
            this.who.resetFallDistance();
            // before it runs anywhere
            if (this.who.tickCount - this.water.since < 4 && !(this.who.onGround() && this.who.tickCount - this.water.since > 2)) return;
            this.water.undo(false);
            this.water = null;
            level.playSound(null, this.who, SoundEvents.BUCKET_FILL, SoundSource.NEUTRAL, 0.8F, 1);
            if (this.plan == null) this.hold(null);
            if (this.who.getRandom().nextInt(3) == 0) Quips.say(this.who, "hands.bucket", 900);
            return;
        }
        if (this.who.onGround() || this.who.fallDistance < 3.2 || this.who.isInWater() || this.who.onClimbable()) return;
        double fast = -this.who.getDeltaMovement().y;
        BlockPos.MutableBlockPos p = this.who.blockPosition().mutable();
        for (int k = 0; k < 5; k++, p.move(0, -1, 0)) {
            if (!level.getFluidState(p).isEmpty()) return;
            if (level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) continue;
            if (this.who.getY() - p.getY() > fast * 1.5 + 0.6 || !this.pours(level, p)) return;
            this.hold(new ItemStack(Items.WATER_BUCKET));
            this.water = new Put(level, p.immutable(), level.getBlockState(p), Blocks.WATER.defaultBlockState(), this.who.tickCount);
            ALL.add(this);
            level.setBlock(p, this.water.now, Block.UPDATE_ALL);
            level.playSound(null, p, SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 1, 1);
            this.who.swingForAttack(InteractionHand.MAIN_HAND);
            return;
        }
    }

    // ---- something of theirs that stands for longer

    private static final List<Put> LENT = new ArrayList<>();

    /** A fire for the night, for example: it is there until {@link #back}, and never when the world is put away. */
    static void lend(ServerLevel level, BlockPos at, BlockState was, BlockState now) {
        LENT.add(new Put(level, at.immutable(), was, now, 0));
        level.setBlock(at, now, Block.UPDATE_ALL);
    }

    /** What stands there for a while and is theirs: it does not make the place somebody's home. */
    public static it.unimi.dsi.fastutil.longs.LongSet lent(ServerLevel level) {
        if (LENT.isEmpty()) return it.unimi.dsi.fastutil.longs.LongSets.EMPTY_SET;
        var all = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        for (Put p : LENT) if (p.level == level) all.add(p.at.asLong());
        return all;
    }

    static void back(ServerLevel level, BlockPos at) {
        for (Put p : List.copyOf(LENT)) if (p.level == level && p.at.equals(at)) {
            LENT.remove(p);
            p.undo(true);
        }
    }

    // ---- nothing stays behind

    /** Now and then: takes the last block back that nobody needs any more. */
    void clean(ServerLevel level) {
        if (this.put.isEmpty() || this.plan != null && this.step < this.plan.many) return;
        int t = this.who.tickCount;
        if (t % 4 != 0) return;
        for (int i = this.put.size() - 1; i >= 0; i--) {
            Put one = this.put.get(i);
            int age = t - one.since;
            if (age < 60) return;
            double far = one.at.distToCenterSqr(this.who.position());
            if (far < 3.2 && age < 500) continue;
            // somebody stands on it, or is about to come over it
            if (age < 900 && !level.getEntitiesOfClass(LivingEntity.class, new AABB(one.at).inflate(0.7, 0, 0.7).expandTowards(0, 2.4, 0), LivingEntity::isAlive).isEmpty()) continue;
            this.put.remove(i);
            if (far < 36) {
                this.who.getLookControl().setLookAt(Vec3.atCenterOf(one.at));
                if (!this.who.battle.on()) this.who.swingForAttack(InteractionHand.MAIN_HAND);
            }
            one.undo(true);
            break;
        }
        if (this.put.isEmpty() && this.plan == null && this.water == null) ALL.remove(this);
    }

    /** Whether some of their earth still stands around there: nobody strolls over it, for it will be gone in a moment. */
    static boolean near(Companion who) {
        for (Scramble one : ALL) for (Put p : one.put) if (p.level == who.level() && p.at.distToCenterSqr(who.position()) < 18 * 18) return true;
        return false;
    }

    /** All of it, at once. */
    void clear() {
        for (Put one : this.put) one.undo(false);
        this.put.clear();
        if (this.water != null) this.water.undo(false);
        this.water = null;
        this.plan = null;
        ALL.remove(this);
    }

    @SubscribeEvent
    static void onStop(ServerStoppingEvent event) {
        for (Scramble one : List.copyOf(ALL)) one.clear();
        Ideas.stopping();
        for (Put p : LENT) p.undo(false);
        LENT.clear();
    }

    @SubscribeEvent
    static void onStopped(ServerStoppedEvent event) {
        ALL.clear();
        LENT.clear();
    }

    /** Their earth is theirs: whoever breaks it gets nothing for it, and the place is as it was. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onBreak(BreakBlockEvent event) {
        if (event.isCanceled() || ALL.isEmpty() && LENT.isEmpty()) return;
        for (Put p : LENT) if (p.level == event.getLevel() && p.at.equals(event.getPos())) {
            event.setCanceled(true);
            LENT.remove(p);
            p.undo(true);
            return;
        }
        for (Scramble one : ALL) for (Put p : one.put) if (p.level == event.getLevel() && p.at.equals(event.getPos())) {
            event.setCanceled(true);
            one.put.remove(p);
            p.undo(true);
            return;
        }
    }
}
