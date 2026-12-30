package dragonskills.effect;

import dragonskills.DragonSkills;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** What the meals of a dragon chef do. */
public class BanquetEffect extends MobEffect {
    public BanquetEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF79044);
        this.addAttributeModifier(Attributes.MAX_HEALTH, DragonSkills.id("dragon_banquet"), 4, Operation.ADD_VALUE);
        this.addAttributeModifier(Attributes.ATTACK_DAMAGE, DragonSkills.id("dragon_banquet"), 0.1, Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, DragonSkills.id("dragon_banquet"), 0.08, Operation.ADD_MULTIPLIED_BASE);
    }
}
