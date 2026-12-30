package dragonelements.arcane;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A star that waits above the dragon for its turn and then goes for its enemy; it goes out against a wall. */
public class ArcaneStarEntity extends Entity {
    private static final int LIFE = 110;
    @Nullable
    private LivingEntity owner, prey;
    private float damage;
    private int wait;

    public ArcaneStarEntity(EntityType<? extends ArcaneStarEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    void start(LivingEntity owner, LivingEntity prey, Vec3 at, Vec3 speed, float damage, int wait) {
        this.owner = owner;
        this.prey = prey;
        this.damage = damage;
        this.wait = wait;
        this.setDeltaMovement(speed);
        this.snapTo(at.x, at.y, at.z, 0, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            this.level().addParticle(new StarParticleType(0.7F), this.getX(), this.getY(0.5), this.getZ(), this.random.nextGaussian() * 0.01, this.random.nextGaussian() * 0.01, this.random.nextGaussian() * 0.01);
            return;
        }
        if (this.tickCount > LIFE || this.owner == null || !this.owner.isAlive()) {
            this.fade(level);
            return;
        }
        Vec3 speed = this.getDeltaMovement();
        if (this.tickCount < this.wait || this.prey == null || !this.prey.isAlive()) speed = speed.scale(0.88);
        else {
            Vec3 to = this.prey.getBoundingBox().getCenter().subtract(this.position());
            double fast = Math.min(1.15, 0.45 + (this.tickCount - this.wait) * 0.05);
            // it turns, but not at once: whoever steps aside at the last moment is missed
            speed = speed.lengthSqr() < 0.02 ? to.normalize().scale(fast) : speed.normalize().scale(0.80).add(to.normalize().scale(0.20)).normalize().scale(fast);
        }
        Vec3 next = this.position().add(speed);
        HitResult wall = level.clip(new ClipContext(this.position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        this.setDeltaMovement(speed);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().expandTowards(speed).inflate(0.3), e -> e == this.prey || Rift.catches(this.owner, e))) {
            target.hurtServer(level, ArcaneElement.damage(this.owner), this.damage);
            target.addEffect(new MobEffectInstance(ArcaneElement.UNWARDED, 60), this.owner);
            this.fade(level);
            return;
        }
        if (wall.getType() != HitResult.Type.MISS && this.tickCount >= this.wait) {
            this.fade(level);
            return;
        }
        this.setPos(next);
    }

    private void fade(ServerLevel level) {
        level.sendParticles(new StarParticleType(1.1F), this.getX(), this.getY(0.5), this.getZ(), 10, 0.1, 0.1, 0.1, 0.12);
        level.playSound(null, this.blockPosition(), ArcaneElement.CHIME, SoundSource.HOSTILE, 0.8F, 1.6F + this.random.nextFloat() * 0.3F);
        this.discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
