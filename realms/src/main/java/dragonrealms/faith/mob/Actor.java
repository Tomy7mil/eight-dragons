package dragonrealms.faith.mob;

import dragonrealms.faith.Grace;
import dragonrealms.faith.rig.Animator;
import dragonrealms.faith.rig.Rig;
import dragonrealms.realm.Faith;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/** Somebody drawn with a {@link Rig} who fights by {@link Act}s. The server tells the clients the number of the move that starts. */
public abstract class Actor extends PathfinderMob {
    /** how many moves were started (upper bits) and which one is the last (lower 8 bits, 0 for none) */
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Actor.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Actor.class, EntityDataSerializers.INT);
    /** key of the text over its head, or empty */
    private static final EntityDataAccessor<String> SPEECH = SynchedEntityData.defineId(Actor.class, EntityDataSerializers.STRING);

    public final Rig rig;
    public final Faith faith;
    public final Animator animator = new Animator();
    private final List<Act> acts = new ArrayList<>();
    private int seen, calm, speechLeft;
    @Nullable
    protected Act act;
    protected int time;
    @Nullable
    private UUID master;
    /** ticks that a called one lives, or -1 */
    private int life = -1;

    protected Actor(EntityType<? extends Actor> type, Level level, String rig, Faith faith) {
        super(type, level);
        this.rig = Rig.get(rig);
        this.faith = faith;
        this.calm = this.random.nextInt(12);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, 0).define(LOOK, 0).define(SPEECH, "");
    }

    protected Act act(String move) {
        Act act = new Act(move, this.rig.move(move));
        this.acts.add(act);
        return act;
    }

    // ---- what is seen of it

    /** Starts a move, or stops the one of now with null. */
    public void play(@Nullable String move) {
        int number = move == null ? 0 : this.rig.names.indexOf(move) + 1;
        if (move != null && number == 0) throw new IllegalArgumentException(move + " of " + this.rig.name);
        this.entityData.set(MOVE, ((this.entityData.get(MOVE) >> 8) + 1 & 0xFFFF) << 8 | number);
    }

    /** which of the shapes of its kind it has */
    public int look() {
        return this.entityData.get(LOOK);
    }

    public void setLook(int look) {
        this.entityData.set(LOOK, look);
    }

    /** bones that are not drawn */
    public List<String> hidden() {
        return List.of();
    }

    /** colour of what shines in it */
    public int glow() {
        return -1;
    }

    /** Ticks of the walk for every block that it walks. */
    protected float stride() {
        return 16 / Math.max(1, this.getBbHeight() * 0.7F);
    }

    public void say(String key) {
        this.entityData.set(SPEECH, key);
        this.speechLeft = 70;
    }

    @Nullable
    public Component speech() {
        String key = this.entityData.get(SPEECH);
        return key.isEmpty() ? null : Component.translatable(key);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (this.speechLeft > 0 && --this.speechLeft == 0) this.entityData.set(SPEECH, "");
            if (this.life > 0 && --this.life == 0 && this.isAlive()) this.fade();
            return;
        }
        int move = this.entityData.get(MOVE);
        if (move != this.seen) {
            this.seen = move;
            int number = move & 255;
            this.animator.play(number == 0 ? null : this.rig.move(this.rig.names.get(number - 1)));
        }
        this.animator.tick(1, Math.min((float) Mth.length(this.getX() - this.xo, 0, this.getZ() - this.zo), 1), this.stride());
    }

    /** Goes back where it was called from. */
    protected void fade() {
        this.discard();
    }

    // ---- whom it serves

    /** Called by somebody for a while: gives nothing, and hurts whom its master hurts. */
    public void serve(LivingEntity master, int ticks) {
        this.master = master.getUUID();
        this.life = ticks;
        this.xpReward = 0;
        this.setPersistenceRequired();
        if (master instanceof net.minecraft.world.entity.Mob mob) this.setTarget(mob.getTarget());
    }

    @Nullable
    public LivingEntity master() {
        return this.master != null && this.level() instanceof ServerLevel level && level.getEntity(this.master) instanceof LivingEntity e && e.isAlive() ? e : null;
    }

    public boolean serves() {
        return this.master != null;
    }

    /** Whether it may be hurt by this one. */
    public boolean foe(LivingEntity other) {
        return other == this.getTarget() || other instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == this;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return this.master == null && super.shouldDropLoot(level);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("look", this.look());
        output.putInt("life", this.life);
        if (this.master != null) output.store("master", UUIDUtil.CODEC, this.master);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setLook(input.getIntOr("look", 0));
        this.life = input.getIntOr("life", -1);
        this.master = input.read("master", UUIDUtil.CODEC).orElse(null);
    }

    // ---- the fight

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

    protected void interrupt() {
        if (this.act == null) return;
        this.stopAct();
        this.play(null);
    }

    protected final class Fight extends Goal {
        private int path;

        public Fight() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return Actor.this.act != null || Actor.this.getTarget() != null && Actor.this.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            Actor.this.getNavigation().stop();
        }

        @Override
        public void tick() {
            Actor me = Actor.this;
            LivingEntity prey = me.getTarget();
            Act act = me.act;
            if (act != null) {
                if (prey != null && me.time < act.aim) me.face(prey, 24);
                else me.setYHeadRot(me.yBodyRot);
                if (!act.walks) me.getNavigation().stop();
                else if (prey != null) this.walk(prey);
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
                    me.getNavigation().stop();
                    me.start(next);
                    return;
                }
            }
            this.walk(prey);
        }

        private void walk(LivingEntity prey) {
            if (--this.path > 0) return;
            this.path = 6;
            Actor me = Actor.this;
            if (me.far(prey) > me.near() * 0.75) me.getNavigation().moveTo(prey, 1.15);
            else me.getNavigation().stop();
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
        this.setXRot((float) -Math.toDegrees(Math.atan2(prey.getEyeY() - this.getEyeY(), to.horizontalDistance())));
    }

    /** During an act the whole body turns with the head, since blows go where the body looks. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                if (Actor.this.level().isClientSide() ? Actor.this.animator.move != null : Actor.this.act != null) Actor.this.yBodyRot = Mth.approachDegrees(Actor.this.yBodyRot, Actor.this.yHeadRot, 24);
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

    protected float damage(double factor) {
        return (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * factor);
    }

    protected boolean hit(LivingEntity e, double factor, double push, double up) {
        return Grace.hit(this.faith, this, this, e, this.damage(factor), push, up);
    }

    /** Hurts everybody in front. @param wide cosine of half the angle */
    protected List<LivingEntity> cut(double reach, double wide, double factor, double push) {
        double r = reach * this.getScale();
        Vec3 f = this.forward();
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.25F / Math.max(0.6F, this.getBbHeight() * 0.6F));
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : Grace.near(this, this.level(), this.position(), r, this.getBbHeight() + 0.8)) {
            Vec3 to = e.position().subtract(this.position()).multiply(1, 0, 1);
            if (to.length() > this.getBbWidth() * 0.7 + 0.3 && to.normalize().dot(f) < wide) continue;
            if (this.hit(e, factor, push, 0.12)) out.add(e);
        }
        return out;
    }

    protected void dash(double speed, double up) {
        this.setDeltaMovement(this.forward().scale(speed).add(0, up, 0));
        this.syncVelocity = true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof Actor other && other != this && other.faith == this.faith) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected void tickDeath() {
        if (this.deathTime == 0 && !this.level().isClientSide()) this.play("death");
        this.deathTime++;
        if (this.deathTime < this.rig.move("death").length || !(this.level() instanceof ServerLevel) || this.isRemoved()) return;
        this.fade();
        if (!this.isRemoved()) this.remove(RemovalReason.KILLED);
    }
}
