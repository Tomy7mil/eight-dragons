package dragonlegends.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonlegends.client.Remade;
import dragonlegends.client.RemadeWild;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The living wear clothes that were cut for their new bodies. */
@Mixin(VillagerProfessionLayer.class)
abstract class WildClothesMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    private void dress(PoseStack pose, SubmitNodeCollector collector, int light, LivingEntityRenderState state, float yRot, float xRot, CallbackInfo info) {
        if (!(state instanceof VillagerRenderState alive) || !Remade.is(((RenderLayer<?, ?>) (Object) this).getParentModel())) return;
        RemadeWild.dress(pose, collector, light, alive);
        info.cancel();
    }
}
