package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragonlegends.client.Remade;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The eyes of the creaking and of the copper golem: when they shine is for the game to say, how they look is ours. */
@Mixin(LivingEntityEmissiveLayer.class)
abstract class NetherEmissiveMixin {
    @Shadow
    @Final
    private EntityModel<?> model;

    @ModifyExpressionValue(method = "submit", at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 0))
    private Object remade(Object old) {
        return old instanceof Identifier skin ? Remade.skin(this.model, skin) : old;
    }
}
