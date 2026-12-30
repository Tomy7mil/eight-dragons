package dragonaether.mixin.client;

import dragonaether.client.ForShaders;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The colour of the daylight of a shader pack is that of the sky; where none is seen it is black, and so is the light. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CommonUniforms", remap = false)
public abstract class IrisSkyMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void dragonAether$day(CallbackInfoReturnable<Vector3d> found) {
        Vector3d sky = ForShaders.sky();
        if (sky != null) found.setReturnValue(sky);
    }
}
