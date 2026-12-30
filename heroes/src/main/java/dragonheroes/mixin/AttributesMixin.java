package dragonheroes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragonheroes.Armour;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Armour and its toughness have no end at 30 and 20 any more. */
@Mixin(Attributes.class)
abstract class AttributesMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "CONSTANT", args = "doubleValue=30.0", ordinal = 0))
    private static double dragonheroes$armour(double most) {
        return Armour.MOST;
    }

    /** the first twenty of the list is the end of the toughness; the next one is the health of whoever has no other */
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "CONSTANT", args = "doubleValue=20.0", ordinal = 0))
    private static double dragonheroes$toughness(double most) {
        return Armour.MOST;
    }
}
