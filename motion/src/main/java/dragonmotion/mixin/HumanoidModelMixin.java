package dragonmotion.mixin;

import dragonmotion.client.Bodies;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// before the poses of Spartan Weaponry and the grimoires, which are blended over this one
@Mixin(value = HumanoidModel.class, priority = 500)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void dragonMotion$pose(HumanoidRenderState state, CallbackInfo ci) {
        Bodies.pose((HumanoidModel<?>) (Object) this, state);
    }
}
