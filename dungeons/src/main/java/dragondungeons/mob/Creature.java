package dragondungeons.mob;

import dragondungeons.DragonDungeons;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;
import olympus.net.Payloads;
import olympus.rig.RigMob;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * A creature of the dungeons. It goes to its prey, or keeps away from it, and picks one of its acts that fits.
 * Its size and its strength are changed from outside, so everything here is measured with its attributes.
 */
public abstract class Creature extends RigMob {
    /** What it sounds like. */
    public record Voice(SoundEvent ambient, SoundEvent hurt, SoundEvent death, float pitch) {
    }

    private final List<Act> acts = new ArrayList<>();
    public final Theme theme;
    private final Voice voice;
    private final boolean flies;
    /** how far it likes to be from its prey, 0 for those who fight hand to hand */
    protected double keep, hover;
    @Nullable
    protected Act act;
    protected int time;
    private int calm, still;
    @Nullable
    private UUID summoner;

    protected Creature(EntityType<? extends Creature> type, Level level, String id, Theme theme, Voice voice, boolean flies) {
        // those of other mods bring the name of theirs along
        super(type, level, id.indexOf(':') < 0 ? DragonDungeons.ID + ":" + id : id);
        this.theme = theme;
        this.voice = voice;
        this.flies = flies;
        this.calm = this.random.nextInt(12);
        if (flies) {
            this.moveControl = new FlyingMoveControl<>(this, 20, true);
            this.navigation = new FlyingPathNavigation(this, level);
            this.setNoGravity(true);
        }
    }

    protected Act act(String move) {
        Act act = new Act(move, this.rig.move(move));
        this.acts.add(act);
        return act;
    }

    // ---- what it does

    @Override
    protected void registerGoals() {
        if (!this.swims()) this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new Fight());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Creature.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** It is at home under water, and does not go up to breathe. */
    protected boolean swims() {
        return false;
    }

    /** It is busy with something that nobody may stop: rises from the floor, lies in pieces, waits like a statue. */
    protected void still(int ticks) {
        this.still = ticks;
        this.getNavigation().stop();
    }

    protected boolean isStill() {
        return this.still > 0;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.isStill();
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.still > 0) this.still--;
    }

    /** Comes out of the floor, if it knows how to. */
    public void rise() {
        if (!this.rig.has("rise")) return;
        this.play("rise");
        this.still(Math.round(this.rig.move("rise").length));
    }

    protected void start(Act act) {
        this.act = act;
        this.time = 0;
        act.ready = this.level().getGameTime() + act.rest + act.length;
        this.play(act.name);
        act.tick(0);
    }

    protected void stopAct() {
        if (this.act == null) return;
        this.calm = this.act.calm + this.random.nextInt(8);
        this.act = null;
    }

    /** Something broke what it was doing. */
    protected void interrupt() {
        this.stopAct();
        this.play(null);
    }

    private final class Fight extends Goal {
        private int path;

        Fight() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return Creature.this.act != null || Creature.this.getTarget() != null && Creature.this.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            Creature.this.getNavigation().stop();
        }

        @Override
        public void tick() {
            Creature me = Creature.this;
            LivingEntity prey = me.getTarget();
            Act act = me.act;
            if (act != null) {
                if (prey != null && me.time < act.aim) me.face(prey, 24);
                else me.setYHeadRot(me.yBodyRot);
                if (!act.walks && !me.flies) me.getNavigation().stop();
                else if (act.walks && prey != null) this.walk(prey);
                act.tick(++me.time);
                if (me.act == act && me.time >= act.length) me.stopAct();
                return;
            }
            if (prey == null) return;
            me.getLookControl().setLookAt(prey, 30, 30);
            if (me.calm > 0) me.calm--;
            else if (me.hasLineOfSight(prey)) {
                Act next = me.choose(prey);
                if (next != null) {
                    if (!me.flies) me.getNavigation().stop();
                    me.start(next);
                    return;
                }
            }
            this.walk(prey);
        }

        private void walk(LivingEntity prey) {
            if (--this.path > 0) return;
            this.path = 7;
            Creature me = Creature.this;
            double far = me.far(prey);
            if (me.keep == 0) {
                if (far > me.near() * 0.75) me.getNavigation().moveTo(prey.getX(), prey.getY() + me.hover, prey.getZ(), 1.1);
                else me.getNavigation().stop();
            } else if (far < me.keep * 0.6) {
                Vec3 away = me.flies ? me.position().add(me.position().subtract(prey.position()).multiply(1, 0, 1).normalize().scale(4)).add(0, prey.getY() + me.hover - me.getY(), 0) : DefaultRandomPos.getPosAway(me, 9, 3, prey.position());
                if (away != null) me.getNavigation().moveTo(away.x, away.y, away.z, 1.2);
            } else if (far > me.keep * 1.3 || !me.hasLineOfSight(prey)) me.getNavigation().moveTo(prey.getX(), prey.getY() + me.hover, prey.getZ(), 1);
            else if (me.flies || me.random.nextInt(4) == 0) {
                // round about it, so that it is not a target that waits
                Vec3 out = me.position().subtract(prey.position()).multiply(1, 0, 1).yRot((me.getId() % 2 == 0 ? 0.5F : -0.5F));
                Vec3 to = prey.position().add(out);
                me.getNavigation().moveTo(to.x, prey.getY() + me.hover, to.z, 0.8);
            }
        }
    }

    @Nullable
    private Act choose(LivingEntity prey) {
        double far = this.far(prey);
        long now = this.level().getGameTime();
        List<Act> fit = this.acts.stream().filter(a -> a.weight > 0 && a.fits(far, this.getScale(), now)).toList();
        int all = fit.stream().mapToInt(a -> a.weight).sum(), pick = all == 0 ? 0 : this.random.nextInt(all);
        for (Act a : fit) if ((pick -= a.weight) < 0) return a;
        return null;
    }

    /** The reach of its shortest blow. */
    private double near() {
        return this.acts.stream().filter(a -> a.grows).mapToDouble(a -> a.to).min().orElse(2) * this.getScale();
    }

    protected double far(Entity prey) {
        return Math.max(0, this.distanceTo(prey) - prey.getBbWidth() / 2);
    }

    protected void face(Entity prey, float most) {
        Vec3 to = prey.position().subtract(this.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, most));
        this.setYHeadRot(this.getYRot());
        this.yBodyRot = this.getYRot();
        double dy = prey.getEyeY() - this.getEyeY();
        this.setXRot((float) -Math.toDegrees(Math.atan2(dy, to.horizontalDistance())));
    }

    private boolean acting() {
        return this.level().isClientSide() ? this.animator.move != null : this.act != null;
    }

    /** During an act the whole body turns with the head, since blows go where the body looks. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                if (Creature.this.acting()) Creature.this.yBodyRot = Mth.approachDegrees(Creature.this.yBodyRot, Creature.this.yHeadRot, 24);
                else super.clientTick();
            }
        };
    }

    // ---- blows

    protected ServerLevel world() {
        return (ServerLevel) this.level();
    }

    protected Vec3 forward() {
        return Vec3.directionFromRotation(0, this.yBodyRot);
    }

    /** A point of its body: forward, to its left and up, in blocks for its normal size. */
    protected Vec3 spot(double forward, double left, double up) {
        Vec3 f = this.forward();
        return this.position().add(f.scale(forward).add(f.z * left, up, -f.x * left).scale(this.getScale()));
    }

    /** Towards the middle of its prey, or to the front if there is none. */
    protected Vec3 aim(Vec3 from) {
        LivingEntity prey = this.getTarget();
        return prey == null ? this.forward() : prey.getBoundingBox().getCenter().subtract(from).normalize();
    }

    protected float damage(double factor) {
        return (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * factor);
    }

    protected boolean hit(LivingEntity e, double factor, double push, double up) {
        return Wrath.hit(this.theme, this, this, e, this.damage(factor), push, up);
    }

    /**
     * Hurts everybody in front.
     *
     * @param wide cosine of half the angle
     * @param way  how the trail of the weapon goes, see {@link FxKind#SLASH}, or -1 without one
     */
    protected List<LivingEntity> cut(double reach, double wide, double factor, double push, int way) {
        double r = reach * this.getScale();
        Vec3 f = this.forward();
        if (way >= 0) Payloads.fx(this.world(), FxKind.SLASH, this.theme, this.position().add(0, this.getBbHeight() * 0.55, 0), f, (float) r, way, 7, this.getId());
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.25F / Math.max(0.6F, this.getBbHeight() * 0.6F));
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : Wrath.near(this, this.level(), this.position(), r, this.getBbHeight() + 0.8)) {
            Vec3 to = e.position().subtract(this.position()).multiply(1, 0, 1);
            if (to.length() > this.getBbWidth() * 0.7 + 0.3 && to.normalize().dot(f) < wide) continue;
            if (this.hit(e, factor, push, 0.15)) out.add(e);
        }
        return out;
    }

    /** Everybody in a strip in front of it. */
    protected List<LivingEntity> lane(double length, double half) {
        Vec3 f = this.forward();
        return Wrath.near(this, this.level(), this.position(), length, this.getBbHeight() + 0.8).stream().filter(e -> {
            Vec3 to = e.position().subtract(this.position());
            return to.dot(f) > -0.3 && Math.abs(to.x * f.z - to.z * f.x) < half + e.getBbWidth() / 2;
        }).toList();
    }

    protected void dash(double speed, double up) {
        this.setDeltaMovement(this.forward().scale(speed).add(0, up, 0));
        this.syncVelocity = true;
    }

    /** Jumps so that it comes down where its prey is. */
    protected void pounce(double most, double up) {
        LivingEntity prey = this.getTarget();
        Vec3 to = prey == null ? this.forward().scale(3) : prey.position().subtract(this.position()).multiply(1, 0, 1);
        this.setDeltaMovement(to.normalize().scale(Math.min(most, 0.2 + to.length() * 0.14)).add(0, up, 0));
        this.syncVelocity = true;
    }

    /** With its body: only the first one is hurt. @return whom */
    @Nullable
    protected LivingEntity bump(double factor, double push) {
        for (LivingEntity e : Wrath.near(this, this.level(), this.position(), this.getBbWidth() * 0.5 + 0.45, this.getBbHeight()))
            if (this.hit(e, factor, push, 0.25)) return e;
        return null;
    }

    /** The speed with which something heavy that is thrown from a point falls on another. */
    protected static Vec3 lob(Vec3 from, Vec3 to, double gravity, double speed) {
        Vec3 d = to.subtract(from);
        double ticks = Math.clamp(d.horizontalDistance() / speed, 8, 30);
        return new Vec3(d.x / ticks, d.y / ticks + gravity * ticks / 2, d.z / ticks);
    }

    // ---- effects

    protected void fx(FxKind kind, Vec3 at, double size, int life) {
        Payloads.fx(this.world(), kind, this.theme, at, (float) size, life);
    }

    protected void warnCircle(Vec3 at, double radius, int life) {
        this.fx(FxKind.TELL_CIRCLE, at, radius, life);
    }

    protected void warnLane(double length, double half, int life) {
        Payloads.fx(this.world(), FxKind.TELL_LANE, this.theme, this.position(), this.forward(), (float) length, (float) half, life, -1);
    }

    // ---- places

    /** @return the place there where it can stand and that can be seen from here, or null */
    @Nullable
    protected Vec3 footing(Vec3 at) {
        HitResult down = this.level().clip(new ClipContext(at.add(0, 2, 0), at.add(0, -2.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 floor = down.getLocation();
        if (down.getType() == HitResult.Type.MISS || !this.level().noCollision(this, this.getDimensions(this.getPose()).makeBoundingBox(floor.add(0, 0.01, 0)))) return null;
        return this.level().clip(new ClipContext(this.getEyePosition(), floor.add(0, this.getBbHeight() * 0.7, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS ? floor : null;
    }

    // ---- those who call and those who are called

    /** Brings a creature out of the floor to help; it is as strong as the floor where its master lives. */
    protected <T extends Creature & Summoned> void call(EntityType<T> type, Vec3 at) {
        T mob = type.create(this.level(), EntitySpawnReason.MOB_SUMMONED);
        if (mob == null) return;
        mob.snapTo(at.x, at.y, at.z, this.random.nextFloat() * 360, 0);
        Creature servant = mob;
        servant.summoner = this.getUUID();
        servant.xpReward = 0;
        for (var attribute : List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ARMOR)) {
            AttributeInstance mine = this.getAttribute(attribute), its = mob.getAttribute(attribute);
            if (mine != null && its != null) mine.getPermanentModifiers().forEach(m -> {
                // what makes a champion or one of the elite is not handed down
                if (!m.is(DragonDungeons.id("champion")) && !m.is(DragonDungeons.id("elite"))) its.addOrReplacePermanentModifier(m);
            });
        }
        mob.setHealth(mob.getMaxHealth());
        if (this.isPersistenceRequired()) mob.setPersistenceRequired();
        mob.setTarget(this.getTarget());
        this.level().addFreshEntity(mob);
        mob.rise();
    }

    protected <T extends Creature & Summoned> long servants(Class<T> kind) {
        return this.level().getEntitiesOfClass(kind, this.getBoundingBox().inflate(32), m -> m.isAlive() && this.getUUID().equals(((Creature) m).summoner)).size();
    }

    @Nullable
    public Mob summoner() {
        return this.summoner != null && this.level().getEntity(this.summoner) instanceof Mob mob && mob.isAlive() ? mob : null;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return this.summoner == null && super.shouldDropLoot(level);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (this.summoner != null) output.store("summoner", UUIDUtil.CODEC, this.summoner);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.summoner = input.read("summoner", UUIDUtil.CODEC).orElse(null);
    }

    // ---- what is done to it

    @Override
    public boolean friendly(Entity other) {
        return super.friendly(other) || other instanceof Enemy && other != this.getTarget();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof RigMob || this.flies && source.is(DamageTypeTags.IS_FALL)) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return !this.flies && super.causeFallDamage(distance - 3, factor, source);
    }

    @Override
    protected void tickDeath() {
        if (this.deathTime == 0 && !this.level().isClientSide()) this.play("death");
        this.deathTime++;
        if (this.deathTime < this.rig.move("death").length || !(this.level() instanceof ServerLevel) || this.isRemoved()) return;
        this.fx(FxKind.IMPACT, this.position().add(0, 0.4, 0), 1.1 * this.getScale(), 14);
        this.remove(RemovalReason.KILLED);
    }

    // ---- sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return this.voice.ambient;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return this.voice.hurt;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.voice.death;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * this.voice.pitch / (float) Math.sqrt(this.getScale());
    }
}
