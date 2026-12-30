package dragonelements.earth;

import dragonelements.DragonElements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Armour full of cracks and heavy feet; water and plants get in through the cracks (see {@link EarthElement#fracturedDamage}). */
public final class FracturedEffect extends MobEffect {
    public FracturedEffect() {
        super(MobEffectCategory.HARMFUL, 0xB8743A);
        this.addAttributeModifier(Attributes.ARMOR, DragonElements.id("fractured"), -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.ARMOR_TOUGHNESS, DragonElements.id("fractured"), -0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, DragonElements.id("fractured"), -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        level.sendParticles(new RockParticleType(0.45F), entity.getX(), entity.getY(0.5), entity.getZ(), 1, entity.getBbWidth() * 0.4, entity.getBbHeight() * 0.3, entity.getBbWidth() * 0.4, 0.03);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 7 == 0;
    }
}
