package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.renderer.entity.layers.DrownedOuterLayer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.FrostbiteOuterLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The new bodies have their clothes on and light in their eyes already. */
@Mixin({DrownedOuterLayer.class, FrostbiteOuterLayer.class, EyesLayer.class})
abstract class NightLayersMixin {
    @Inject(method = "submit*", at = @At("HEAD"), cancellable = true, require = 0)
    private void dressed(CallbackInfo info) {
        if (Remade.is(((RenderLayer<?, ?>) (Object) this).getParentModel())) info.cancel();
    }
}
