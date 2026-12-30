package dragonelements.wind;

import dragonelements.DragonElements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** No footing: any blow throws it far, it strikes slowly, and suffers more from lightning and earth (see {@link WindElement#adriftDamage}). */
public final class AdriftEffect extends MobEffect {
    public AdriftEffect() {
        super(MobEffectCategory.HARMFUL, 0xCFEFF5);
        this.addAttributeModifier(Attributes.GRAVITY, DragonElements.id("adrift"), -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, DragonElements.id("adrift"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.ATTACK_SPEED, DragonElements.id("adrift"), -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.ATTACK_DAMAGE, DragonElements.id("adrift"), -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        double a = entity.tickCount * 0.5;
        level.sendParticles(new GustParticleType(0.5F), entity.getX() + Math.cos(a) * entity.getBbWidth() * 0.7, entity.getY(0.15 + (entity.tickCount % 24) / 30.0), entity.getZ() + Math.sin(a) * entity.getBbWidth() * 0.7, 0, -Math.sin(a), 0.3, Math.cos(a), 0.12);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }
}
