package dragonlegends.mixin;

import dragonlegends.client.Remade;
import dragonlegends.client.RemadeNight;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Joints that the game does not know move before it moves its own. */
@Mixin(Model.class)
abstract class NightLifeMixin {
    @Inject(method = "setupAnim(Ljava/lang/Object;)V", at = @At("TAIL"))
    private void live(Object state, CallbackInfo info) {
        if (state instanceof LivingEntityRenderState living && (Object) this instanceof EntityModel<?> model && Remade.is(model)) RemadeNight.live(model.root(), living);
    }
}
