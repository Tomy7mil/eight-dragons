package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragonlegends.client.Remade;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A new body needs its own skin. */
@Mixin(LivingEntityRenderer.class)
abstract class BodySkinMixin {
    @Shadow
    protected EntityModel<?> model;

    @ModifyExpressionValue(method = "getRenderType", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getTextureLocation(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Lnet/minecraft/resources/Identifier;"))
    private Identifier remade(Identifier old) {
        return Remade.skin(this.model, old);
    }
}
