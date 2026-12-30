package dragonelements.earth;

import dragonelements.GroundBurstEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** A bunch of stone spikes with crystals that shoots out of the ground and throws whoever is there into the air. */
public class SpikeEntity extends GroundBurstEntity {
    public static final int LIFE = 38;

    public SpikeEntity(EntityType<? extends SpikeEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int life() {
        return LIFE;
    }

    @Override
    protected void burst(ServerLevel level, float size) {
        level.sendParticles(new RockParticleType(1), this.getX(), this.getY() + size * 0.6, this.getZ(), 6, size * 0.3, size * 0.4, size * 0.3, 0.16);
        level.playSound(null, this.blockPosition(), EarthElement.sound(size > 1.5F ? SoundEvents.DEEPSLATE : SoundEvents.POINTED_DRIPSTONE), SoundSource.HOSTILE, 0.9F + size * 0.4F, 0.5F + this.random.nextFloat() * 0.25F);
    }

    @Override
    protected DamageSource source(LivingEntity owner) {
        return EarthElement.damage(owner);
    }

    @Override
    protected void onHurt(LivingEntity target) {
        target.addEffect(new MobEffectInstance(EarthElement.FRACTURED, this.hold), this.owner);
        EarthElement.lift(target, 0.32 + this.size() * 0.16);
    }
}
