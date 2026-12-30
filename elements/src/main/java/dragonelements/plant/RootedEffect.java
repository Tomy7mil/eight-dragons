package dragonelements.plant;

import dragonelements.DragonElements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Barely walks, cannot jump, and suffers more from fire and ice (see {@link PlantElement#rootedDamage}). */
public final class RootedEffect extends MobEffect {
    public RootedEffect() {
        super(MobEffectCategory.HARMFUL, 0x4E8F2A);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, DragonElements.id("rooted"), -0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.JUMP_STRENGTH, DragonElements.id("rooted"), -0.9, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, DragonElements.id("rooted"), 0.5, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        level.sendParticles(new LeafParticleType(0.6F), entity.getX(), entity.getY() + 0.2, entity.getZ(), 1, entity.getBbWidth() * 0.5, 0.15, entity.getBbWidth() * 0.5, 0.02);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 6 == 0;
    }
}
