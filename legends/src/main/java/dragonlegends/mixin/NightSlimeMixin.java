package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragonlegends.client.RemadeNight;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.entity.layers.SlimeOuterLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The jelly of a slime has a picture of its own. */
@Mixin(SlimeOuterLayer.class)
abstract class NightSlimeMixin {
    @Shadow
    @Final
    private SlimeModel model;

    @ModifyExpressionValue(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/SlimeRenderState;FF)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/SlimeRenderer;SLIME_LOCATION:Lnet/minecraft/resources/Identifier;"))
    private Identifier jelly(Identifier old) {
        return RemadeNight.second(this.model, old, "slime_outer");
    }
}
