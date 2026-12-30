package dragondeep.mixin;

import dragondeep.client.Night;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Behind the last stone that is loaded a shader pack paints its sky. There is none under a vault: what stays then is the colour of the air. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pathways.HorizonRenderer", remap = false)
public abstract class ShaderSkyMixin {
    @Inject(method = "renderHorizon", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void dragon_deep$vault(CallbackInfo info) {
        if (Night.here()) info.cancel();
    }
}
