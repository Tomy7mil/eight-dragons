package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.renderer.entity.layers.BreezeEyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The new breeze has a light of its own in its eyes. */
@Mixin(BreezeEyesLayer.class)
abstract class NetherBreezeEyesMixin {
    @Inject(method = "submit*", at = @At("HEAD"), cancellable = true)
    private void ours(CallbackInfo info) {
        if (Remade.is(((RenderLayer<?, ?>) (Object) this).getParentModel())) info.cancel();
    }
}
