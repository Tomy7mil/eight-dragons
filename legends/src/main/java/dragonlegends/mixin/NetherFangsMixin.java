package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dragonlegends.client.Remade;
import dragonlegends.client.RemadeNether;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.effects.EvokerFangsModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EvokerFangsRenderer;
import net.minecraft.client.renderer.entity.state.EvokerFangsRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The jaws that an evoker calls: new skin and the light in their cracks. */
@Mixin(EvokerFangsRenderer.class)
abstract class NetherFangsMixin {
    @Shadow
    @Final
    private EvokerFangsModel model;

    @WrapOperation(method = "submit*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/resources/Identifier;III)V"))
    private void remade(SubmitNodeCollector collector, Model<?> model, Object state, PoseStack pose, Identifier skin, int light, int overlay, int outline, Operation<Void> old) {
        old.call(collector, model, state, pose, Remade.skin(this.model, skin), light, overlay, outline);
        RemadeNether.fangs(this.model, (EvokerFangsRenderState) state, pose, collector);
    }
}
