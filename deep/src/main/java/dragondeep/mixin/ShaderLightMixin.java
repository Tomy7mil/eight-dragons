package dragondeep.mixin;

import dragondeep.client.Night;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.DoubleSupplier;

/**
 * A shader pack reckons its own light and gives every cave a little of it, more with a higher brightness, and beyond that a glow of its sky. In the Echo it is told that the brightness is at its lowest,
 * and that it is as dark as with the effect of that name, but only far away: what a torch reaches stays as it is.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CommonUniforms", remap = false)
public abstract class ShaderLightMixin {
    @ModifyArg(method = "generalCommonUniforms", index = 2, require = 0, remap = false, at = @At(value = "INVOKE", remap = false, target = "Lnet/irisshaders/iris/gl/uniform/UniformHolder;uniform1f(Lnet/irisshaders/iris/gl/uniform/UniformUpdateFrequency;Ljava/lang/String;Ljava/util/function/DoubleSupplier;)Lnet/irisshaders/iris/gl/uniform/UniformHolder;"))
    private static DoubleSupplier dragon_deep$brightness(DoubleSupplier was) {
        // the number pi goes the same way
        return () -> {
            double value = was.getAsDouble();
            return value != Math.PI && Night.here() ? 0 : value;
        };
    }

    @Inject(method = "getDarknessFactor", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void dragon_deep$far(CallbackInfoReturnable<Float> info) {
        float dark = Night.shader();
        if (dark > info.getReturnValueF()) info.setReturnValue(dark);
    }
}
