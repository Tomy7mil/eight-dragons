package dragonelements.water;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonChargeEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonUtils;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** An orb of water that bursts and leaves whoever it catches floating for a moment. */
public class WaterChargeEntity extends DragonChargeEntity {
    public WaterChargeEntity(EntityType<? extends Fireball> type, Level level) {
        super(type, level);
    }

    public WaterChargeEntity(Level level, DragonBaseEntity shooter, double x, double y, double z) {
        super(WaterElement.CHARGE.get(), level, shooter, x, y, z);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide())
            for (int i = 0; i < 6; i++)
                this.level().addParticle(this.isInWater() ? ParticleTypes.BUBBLE : new WaterParticleType(1.6F), this.getRandomX(0.9), this.getRandomY(), this.getRandomZ(0.9), 0, 0, 0);
        super.tick();
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.SPLASH;
    }

    @Override
    public DamageSource causeDamage(Entity cause) {
        return WaterElement.damage(cause);
    }

    @Override
    public void destroyArea(Level level, BlockPos center, DragonBaseEntity dragon) {
        IafDragonDestructionManager.destroyAreaCharge(level, center, dragon);
        if (!(level instanceof ServerLevel server)) return;
        server.sendParticles(new WaterParticleType(3), this.getX(), this.getY(), this.getZ(), 90, 1.5, 1.2, 1.5, 0.35);
        server.playSound(null, center, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 3, 0.7F);
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(4)))
            if (target != dragon && !DragonUtils.onSameTeam(dragon, target)) {
                target.addEffect(new MobEffectInstance(WaterElement.SOAKED, 200), dragon);
                target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25, 1), dragon);
            }
    }

    @Override
    public float getDamage() {
        return IafCommonConfig.INSTANCE.dragon.attackDamageIce.getValue().floatValue();
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }
}
