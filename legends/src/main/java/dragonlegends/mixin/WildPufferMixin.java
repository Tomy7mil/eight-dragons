package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dragonlegends.client.RemadeWild;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.PufferfishRenderer;
import net.minecraft.client.renderer.entity.state.PufferfishRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** One skin for each size. */
@Mixin(PufferfishRenderer.class)
abstract class WildPufferMixin {
    @ModifyReturnValue(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/PufferfishRenderState;)Lnet/minecraft/resources/Identifier;", at = @At("RETURN"))
    private Identifier remade(Identifier old, PufferfishRenderState state) {
        return RemadeWild.puffer(((LivingEntityRenderer<?, ?, ?>) (Object) this).getModel(), old, state.puffState);
    }
}
