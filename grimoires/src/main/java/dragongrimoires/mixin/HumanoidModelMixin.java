package dragongrimoires.mixin;

import dragongrimoires.client.CastPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// after Spartan Weaponry's two-handed pose: casting wins
@Mixin(value = HumanoidModel.class, priority = 1100)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void dragonGrimoires$castPose(HumanoidRenderState state, CallbackInfo ci) {
        CastPose.apply((HumanoidModel<?>) (Object) this, state);
    }
}
