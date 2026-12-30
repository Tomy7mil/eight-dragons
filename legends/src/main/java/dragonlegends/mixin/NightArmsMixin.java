package dragonlegends.mixin;

import dragonlegends.client.Remade;
import dragonlegends.client.RemadeNight;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What hangs from an arm hangs down, wherever the arm points. */
@Mixin(HumanoidModel.class)
abstract class NightArmsMixin<T extends HumanoidRenderState> {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void hang(T state, CallbackInfo info) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if (Remade.is(model)) RemadeNight.hang(model.root());
    }
}
