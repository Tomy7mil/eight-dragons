package dragonlegends.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonlegends.client.Remade;
import dragonlegends.client.RemadeNight;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ZombieVillagerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Villagers that came back wear clothes that were cut for their new bodies. */
@Mixin(VillagerProfessionLayer.class)
abstract class NightClothesMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    private void dress(PoseStack pose, SubmitNodeCollector collector, int light, LivingEntityRenderState state, float yRot, float xRot, CallbackInfo info) {
        if (!(state instanceof ZombieVillagerRenderState dead) || !Remade.is(((RenderLayer<?, ?>) (Object) this).getParentModel())) return;
        RemadeNight.dress(pose, collector, light, dead);
        info.cancel();
    }
}
