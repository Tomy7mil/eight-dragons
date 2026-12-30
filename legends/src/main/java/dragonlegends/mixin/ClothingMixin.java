package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.SkeletonClothingLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The new strays and bogged ones have their clothes on already. */
@Mixin(SkeletonClothingLayer.class)
abstract class ClothingMixin {
    @Inject(method = "submit*", at = @At("HEAD"), cancellable = true, require = 0)
    private void dressed(CallbackInfo info) {
        if (Remade.is(((RenderLayer<?, ?>) (Object) this).getParentModel())) info.cancel();
    }
}
