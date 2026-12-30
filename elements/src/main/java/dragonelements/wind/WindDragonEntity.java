package dragonelements.wind;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import com.iafenvoy.iceandfire.registry.IafSounds;
import dragonelements.GroundBurstEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lives over the meadows, on an island in the sky. The fastest of all: it throws tornadoes, blows its enemies away and turns arrows aside. */
public class WindDragonEntity extends FireDragonEntity {
    private int tornadoCooldown = 100, galeCooldown = 60, wallCooldown, wall;

    public WindDragonEntity(EntityType<? extends WindDragonEntity> type, Level level) {
        super(type, level, WindElement.SET.type);
    }

    @Override
    public double getFlightSpeedModifier() {
        return super.getFlightSpeedModifier() * 1.3;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.isModelDead()) return;
        if (!(this.level() instanceof ServerLevel level)) {
            // gusts that follow it, and a feather now and then
            boolean moving = this.getDeltaMovement().lengthSqr() > 0.01;
            if (!this.isBaby() && this.random.nextInt(this.isSleeping() ? 40 : moving ? 4 : 14) == 0)
                this.level().addParticle(new GustParticleType(0.8F), this.getRandomX(1), this.getY() + this.getBbHeight() * (0.3 + this.random.nextDouble() * 0.7), this.getRandomZ(1), -this.getDeltaMovement().x * 0.4, 0.02, -this.getDeltaMovement().z * 0.4);
            return;
        }
        if (this.tickCount % 100 == 0 && this.getHealth() < this.getMaxHealth() && (this.isFlying() || this.getY() > 140) && level.canSeeSky(this.blockPosition().above((int) this.getBbHeight() + 1))) {
            this.heal(2 * this.getDragonStage());
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY(0.7), this.getZ(), 10, this.getBbWidth() * 0.6, this.getBbHeight() * 0.4, this.getBbWidth() * 0.6, 0);
        }
        if (this.wall > 0) this.turnArrows(level);
        if (this.wallCooldown > 0) this.wallCooldown--;
        if (this.galeCooldown > 0) this.galeCooldown--;
        if (this.tornadoCooldown > 0) this.tornadoCooldown--;
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || this.getControllingPassenger() != null || this.getDragonStage() < 2 || this.isSleeping()) return;
        double distance = this.distanceTo(target);
        if (this.wallCooldown == 0 && this.getHealth() < this.getMaxHealth() * 0.5F) this.raiseWall(level);
        else if (this.galeCooldown == 0 && distance < 4 + this.getDragonStage() * 2.4) this.beatWings(level);
        else if (this.tornadoCooldown == 0 && distance < 45) this.callTornadoes(level, target);
    }

    /** The mothers stay on their hoard until somebody disturbs them. */
    private boolean guardsCave() {
        return this.hasHomePosition && this.homePos != null && !this.isTame() && this.getTarget() == null && !this.isModelDead() && this.getDragonStage() > 3
                && this.homePos.getPosition().distToCenterSqr(this.position()) < 40 * 40;
    }

    @Override
    public boolean isTimeToWake() {
        return !this.guardsCave() && super.isTimeToWake();
    }

    @Override
    public boolean isAllowedToTriggerFlight() {
        return !this.guardsCave() && super.isAllowedToTriggerFlight();
    }

    /** At half of its life it wraps itself in wind for a while: no arrow gets to it. */
    private void raiseWall(ServerLevel level) {
        this.wallCooldown = 700;
        this.wall = 200;
        if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_EPIC_ROAR);
        level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, this.getX(), this.getY(0.5), this.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, this.blockPosition(), SoundEvents.BREEZE_CHARGE, SoundSource.HOSTILE, 5, 0.5F);
    }

    private void turnArrows(ServerLevel level) {
        this.wall--;
        double around = this.getBbWidth() * 1.1 + 1;
        for (int i = 0; i < 4; i++) {
            double a = this.tickCount * 0.35 + i * Math.PI / 2;
            level.sendParticles(new GustParticleType(1.6F), this.getX() + Math.cos(a) * around, this.getY(0.15 + (i * 0.23 + this.tickCount * 0.02) % 0.9), this.getZ() + Math.sin(a) * around, 0, -Math.sin(a), 0.1, Math.cos(a), 0.4);
        }
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, this.getBoundingBox().inflate(3), p -> p.getOwner() != this && !p.onGround())) {
            Vec3 away = projectile.position().subtract(this.getBoundingBox().getCenter()).normalize();
            if (projectile.getDeltaMovement().dot(away) > 0) continue;
            projectile.setDeltaMovement(away.add(-away.z * 0.7, 0.2, away.x * 0.7).normalize().scale(Math.max(0.6, projectile.getDeltaMovement().length() * 0.7)));
            projectile.syncVelocity = true;
            level.playSound(null, projectile.blockPosition(), SoundEvents.BREEZE_DEFLECT, SoundSource.HOSTILE, 1.5F, 1);
        }
    }

    /** One beat of the wings that takes everybody away. */
    private void beatWings(ServerLevel level) {
        int stage = this.getDragonStage();
        this.galeCooldown = 130 + this.random.nextInt(100);
        if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_WINGBLAST);
        double reach = 6 + stage * 2.4;
        level.playSound(null, this.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 4, 0.55F);
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, this.getX(), this.getY(0.4), this.getZ(), 1, 0, 0, 0, 0);
        for (int i = 0; i < 40 + stage * 10; i++) {
            double a = this.random.nextDouble() * Math.PI * 2, r = this.getBbWidth() * 0.6;
            level.sendParticles(new GustParticleType(1.6F), this.getX() + Math.cos(a) * r, this.getY() + 0.4 + this.random.nextDouble() * 2, this.getZ() + Math.sin(a) * r, 0, Math.cos(a), 0.12, Math.sin(a), 0.7 + stage * 0.12);
        }
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach, 3, reach), e -> GroundBurstEntity.canHurt(this, e))) {
            Vec3 away = other.position().subtract(this.position()).multiply(1, 0, 1);
            double left = 1 - Math.max(0, away.length() - this.getBbWidth() / 2) / reach;
            if (left <= 0) continue;
            other.hurtServer(level, WindElement.damage(this), 1.6F * stage);
            other.addEffect(new MobEffectInstance(WindElement.ADRIFT, 100), this);
            WindElement.blow(other, away.normalize().scale((0.9 + stage * 0.2) * (0.4 + 0.6 * left)).add(0, 0.4 + 0.05 * stage, 0));
        }
    }

    /** From one to three tornadoes that go after the enemy from different sides. */
    private void callTornadoes(ServerLevel level, LivingEntity target) {
        int stage = this.getDragonStage(), count = 1 + stage / 2;
        this.tornadoCooldown = 220 + this.random.nextInt(140);
        if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_ROAR);
        double turn = this.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = turn + Math.PI * 2 * i / count;
            WindElement.tornado(level, this, target, target.position().add(Math.cos(a) * 9, 0, Math.sin(a) * 9), 3.5F + stage * 1.1F, 0.9F * stage, 150);
        }
    }

    @Override
    public String getVariantName(int variant) {
        return WindElement.SET.colors.get(Math.clamp(variant, 0, 3)).getName() + "_";
    }

    @Override
    public int getStartMetaForType() {
        return IafRegistries.DRAGON_COLOR.getId(WindElement.SET.colors.getFirst());
    }

    @Override
    public Identifier getDeadLootTable() {
        String kind = this.getDeathStage() >= this.getAgeInDays() / 5 / 2 ? "skeleton" : this.isMale() ? "male" : "female";
        return Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "entities/dragon/wind_dragon_" + kind);
    }

    @Override
    protected Entity newCharge(double x, double y, double z) {
        return new WindChargeEntity(this.level(), this, x, y, z);
    }

    @Override
    protected SoundEvent getBreathSound() {
        return SoundEvents.BREEZE_WHIRL;
    }

    @Override
    public ParticleOptions createBreathParticle() {
        return new GustParticleType(this.getAgeScale());
    }

    @Override
    protected ParticleOptions getDeathParticle() {
        return new GustParticleType(1.2F);
    }

    /** A thin voice, like the wind between the rocks. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.15F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTeen() ? IafSounds.LIGHTNINGDRAGON_TEEN_IDLE.get() : this.isMature() ? IafSounds.LIGHTNINGDRAGON_ADULT_IDLE.get() : IafSounds.LIGHTNINGDRAGON_CHILD_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return this.isTeen() ? IafSounds.LIGHTNINGDRAGON_TEEN_HURT.get() : this.isMature() ? IafSounds.LIGHTNINGDRAGON_ADULT_HURT.get() : IafSounds.LIGHTNINGDRAGON_CHILD_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isTeen() ? IafSounds.LIGHTNINGDRAGON_TEEN_DEATH.get() : this.isMature() ? IafSounds.LIGHTNINGDRAGON_ADULT_DEATH.get() : IafSounds.LIGHTNINGDRAGON_CHILD_DEATH.get();
    }

    @Override
    public SoundEvent getRoarSound() {
        return this.isTeen() ? IafSounds.LIGHTNINGDRAGON_TEEN_ROAR.get() : this.isMature() ? IafSounds.LIGHTNINGDRAGON_ADULT_ROAR.get() : IafSounds.LIGHTNINGDRAGON_CHILD_ROAR.get();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(WindElement.SET.stew.get());
    }

    @Override
    public Item getSkull() {
        return WindElement.SET.skull.get();
    }

    @Override
    public Item getBloodItem() {
        return WindElement.SET.blood.get();
    }

    @Override
    public Item getFleshItem() {
        return WindElement.SET.flesh.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return WindElement.SET.heart.get();
    }
}
