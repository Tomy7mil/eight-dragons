package dragonvoid.mob;

import dragonvoid.Content;
import dragonvoid.DragonVoid;
import dragonvoid.Place;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import olympus.rig.RigMob;
import org.jspecify.annotations.Nullable;

/** A hand that somebody lost in there. It comes out of a crack on its fingers, looks for the nearest warmth and leaps. */
public class Crawler extends RigMob {
    private static final int RISES = 26, LEAPS = 24, FLIES = 9;
    private @Nullable TheVoid owner;
    private int leap = -1, rest = 20;
    private boolean bit;

    public Crawler(EntityType<? extends Crawler> type, Level level) {
        super(type, level, DragonVoid.ID + ":crawler");
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 70).add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 0.3).add(Attributes.STEP_HEIGHT, 1.2);
    }

    static @Nullable Crawler come(TheVoid it, Vec3 at) {
        if (!(it.level() instanceof ServerLevel level)) return null;
        Crawler one = Content.CRAWLER.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (one == null) return null;
        one.snapTo(at.x, at.y, at.z, it.getRandom().nextFloat() * 360, 0);
        one.owner = it;
        one.play("rise");
        level.addFreshEntity(one);
        return one;
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public int shimmer() {
        return 11;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.owner == null || this.owner.isRemoved() || this.getY() < Place.Y - 6) {
            this.discard();
            return;
        }
        // hands do nothing when nobody moves them any more
        if (!this.owner.isAlive()) {
            this.hurtServer(level, this.damageSources().genericKill(), Float.MAX_VALUE);
            return;
        }
        if (this.tickCount < RISES) {
            this.setDeltaMovement(0, 0, 0);
            return;
        }
        if (this.tickCount % 10 == 0 || this.getTarget() == null || !this.getTarget().isAlive()) this.setTarget(this.owner.fight.closest(this.position()));
        LivingEntity prey = this.getTarget();
        if (this.leap >= 0) {
            this.leap(prey);
            return;
        }
        if (prey == null) {
            this.getNavigation().stop();
            return;
        }
        this.rest--;
        double far = this.distanceTo(prey);
        if (this.rest <= 0 && far < 5.5 && this.onGround()) {
            this.leap = 0;
            this.bit = false;
            this.getNavigation().stop();
            this.play("leap");
            this.playSound(Content.SKITTER.get(), 1, 1.2F);
        } else if (this.tickCount % 5 == 0 || this.getNavigation().isDone()) {
            if (!this.getNavigation().moveTo(prey, 1)) this.getMoveControl().setWantedPosition(prey.getX(), prey.getY(), prey.getZ(), 1);
        }
    }

    private void leap(@Nullable LivingEntity prey) {
        this.leap++;
        if (prey != null && this.leap < FLIES) this.lookAt(prey, 40, 40);
        if (this.leap == FLIES) {
            Vec3 way = prey == null ? this.getForward() : prey.position().subtract(this.position());
            way = way.multiply(1, 0, 1);
            way = way.lengthSqr() < 0.01 ? this.getForward() : way.scale(Math.min(1, 7 / way.length()));
            this.setDeltaMovement(way.x * 0.2, 0.38, way.z * 0.2);
            this.syncVelocity = true;
        }
        if (this.leap > FLIES && this.leap < FLIES + 10 && !this.bit) for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.45), e -> this.owner.fight.canHit(e))) {
            this.bit = true;
            this.owner.fight.bitten(e, this.position());
            break;
        }
        if (this.leap >= LEAPS) {
            this.leap = -1;
            this.rest = 14 + this.random.nextInt(22);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return !(source.getEntity() instanceof RigMob) && super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide() && this.isDeadOrDying()) this.play("death");
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    @Override
    protected float stride() {
        return 9;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (this.random.nextInt(3) == 0) this.playSound(Content.SKITTER.get(), 0.35F, 1.3F + this.random.nextFloat() * 0.4F);
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource source) {
        return Content.SKITTER.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return Content.SKITTER.get();
    }

    @Override
    public float getVoicePitch() {
        return 0.8F + this.random.nextFloat() * 0.3F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }
}
