package dragonlegends.mixin;

import dragonlegends.client.WildLife;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Eyes that blink, whatever the model is. */
@Mixin(ModelFeatureRenderer.class)
abstract class WildLifeMixin {
    @Inject(method = "prepareModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V", shift = At.Shift.AFTER))
    private void live(ModelFeatureRenderer.Submit<?> submit, CallbackInfo info) {
        if (submit.state() instanceof LivingEntityRenderState state) WildLife.live(submit.model().root(), state);
    }
}
