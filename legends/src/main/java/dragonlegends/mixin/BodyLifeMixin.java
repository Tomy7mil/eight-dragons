package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.model.monster.skeleton.SkeletonModel;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Jaws that move. */
@Mixin(SkeletonModel.class)
abstract class BodyLifeMixin<S extends SkeletonRenderState> {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/SkeletonRenderState;)V", at = @At("TAIL"))
    private void live(S state, CallbackInfo info) {
        Remade.live(((SkeletonModel<?>) (Object) this).root(), state.ageInTicks, state.isAggressive);
    }
}
