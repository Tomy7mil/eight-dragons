package dragondeep.mixin;

import dragondeep.client.Night;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** When the light in the hand fails, it fails for a shader pack as well. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.IdMapUniforms$HeldItemSupplier", remap = false)
public abstract class ShaderHandMixin {
    @Inject(method = "getLightValue", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void dragon_deep$fails(CallbackInfoReturnable<Integer> info) {
        if (info.getReturnValueI() > 0 && Night.out()) info.setReturnValue(0);
    }
}
