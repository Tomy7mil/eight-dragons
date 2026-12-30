package dragonrealms.faith.mob;

import dragonrealms.faith.Grace;
import dragonrealms.realm.Faith;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Small, winged and mean. It fights beside whoever has called it, for a while; one that nobody called goes for the players. */
public class Imp extends Actor implements Enemy {
    public Imp(EntityType<? extends Imp> type, Level level) {
        super(type, level, "imp", Faith.SATANIC);
        this.xpReward = 5;
        this.moveControl = new FlyingMoveControl<>(this, 20, true);
        this.navigation = new FlyingPathNavigation(this, level);
        this.setNoGravity(true);
        if (!level.isClientSide()) this.act("attack").reach(1.7).calm(12).at(8, () -> this.cut(2, 0.1, 1, 0.3).forEach(e -> e.igniteForSeconds(2)));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new Fight());
        this.goalSelector.addGoal(6, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal(this, 0.8));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Actor.class));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (e, _) -> !this.serves()));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.tickCount % 10 != 0 || !this.serves()) return;
        LivingEntity master = this.master(), prey = this.getTarget();
        if (prey != null && prey.isAlive()) return;
        this.setTarget(master instanceof net.minecraft.world.entity.Mob mob ? mob.getTarget() : master != null ? wanted(level, master) : null);
        if (this.getTarget() == null && master != null && this.distanceToSqr(master) > 36) this.getNavigation().moveTo(master.getX(), master.getY() + 1.5, master.getZ(), 1.2);
    }

    /** Whom its master fights, or the closest one that comes for them. */
    @Nullable
    private static LivingEntity wanted(ServerLevel level, LivingEntity master) {
        LivingEntity last = master.getLastHurtMob();
        if (last != null && last.isAlive() && last.distanceToSqr(master) < 400 && Grace.canHit(master, last)) return last;
        return Grace.near(master, level, master.position(), 12, 5).stream().filter(e -> e instanceof Enemy).min(java.util.Comparator.comparingDouble(master::distanceToSqr)).orElse(null);
    }

    @Override
    public boolean foe(LivingEntity other) {
        LivingEntity master = this.master();
        if (other == master || other instanceof Imp) return false;
        return super.foe(other) || !this.serves() && other instanceof Player || master instanceof Actor actor && actor.foe(other);
    }

    @Override
    protected void fade() {
        if (this.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 0.5, this.getZ(), 10, 0.2, 0.3, 0.2, 0.02);
        super.fade();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.onGround() && this.getDeltaMovement().y < 0) this.setDeltaMovement(this.getDeltaMovement().multiply(1, 0.7, 1));
        if (this.level().isClientSide() && this.random.nextInt(6) == 0) this.level().addParticle(ParticleTypes.SMOKE, this.getRandomX(0.5), this.getRandomY(), this.getRandomZ(0.5), 0, 0, 0);
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !this.isPersistenceRequired();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75F;
    }

    /** Comes out of the floor in a flame. */
    static void call(ServerLevel level, LivingEntity master, Vec3 at, int ticks) {
        Imp imp = dragonrealms.faith.FaithContent.IMP.get().create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if (imp == null) return;
        imp.snapTo(at.x, at.y + 0.4, at.z, master.getYRot(), 0);
        imp.serve(master, ticks);
        level.addFreshEntity(imp);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.5, at.z, 18, 0.25, 0.4, 0.25, 0.04);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, net.minecraft.sounds.SoundSource.HOSTILE, 0.8F, 1.3F);
    }

    /** Three of them around their master. */
    public static void call(ServerLevel level, LivingEntity master, int count, int ticks) {
        for (int i = 0; i < count; i++) call(level, master, Grace.floor(level, master.position().add(new Vec3(1.8, 0.5, 0).yRot((float) (i * Math.PI * 2 / count)))), ticks);
    }
}
