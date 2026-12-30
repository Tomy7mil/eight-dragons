package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.renderer.entity.layers.MushroomCowMushroomLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The new mooshrooms have grown their own mushrooms. */
@Mixin(MushroomCowMushroomLayer.class)
abstract class WildMushroomMixin {
    @Inject(method = "submit*", at = @At("HEAD"), cancellable = true)
    private void grown(CallbackInfo info) {
        if (Remade.is(((RenderLayer<?, ?>) (Object) this).getParentModel())) info.cancel();
    }
}
