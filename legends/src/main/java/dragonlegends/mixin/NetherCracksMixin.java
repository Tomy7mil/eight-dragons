package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.renderer.entity.layers.IronGolemCrackinessLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The cracks of an iron golem, made for its new body. */
@Mixin(IronGolemCrackinessLayer.class)
abstract class NetherCracksMixin {
    @ModifyArg(method = "submit*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/IronGolemCrackinessLayer;renderColoredCutoutModel(Lnet/minecraft/client/model/Model;Lnet/minecraft/resources/Identifier;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;II)V"))
    private Identifier remade(Identifier old) {
        return Remade.skin(((RenderLayer<?, ?>) (Object) this).getParentModel(), old);
    }
}
