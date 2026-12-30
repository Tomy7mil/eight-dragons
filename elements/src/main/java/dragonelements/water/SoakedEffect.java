package dragonelements.water;

import dragonelements.DragonElements;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Slower, cannot burn, and suffers more from ice and lightning (see {@link WaterElement#soakedDamage}). */
public final class SoakedEffect extends MobEffect {
    public SoakedEffect() {
        super(MobEffectCategory.HARMFUL, 0x2F8FD6);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, DragonElements.id("soaked"), -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.clearFire();
        level.sendParticles(ParticleTypes.FALLING_WATER, entity.getX(), entity.getY(0.6), entity.getZ(), 3, entity.getBbWidth() * 0.4, entity.getBbHeight() * 0.3, entity.getBbWidth() * 0.4, 0);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }
}
