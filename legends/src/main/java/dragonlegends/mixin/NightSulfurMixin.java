package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragonlegends.client.RemadeNight;
import net.minecraft.client.model.monster.slime.SulfurCubeModel;
import net.minecraft.client.renderer.entity.layers.SulfurCubeInnerLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** So has the heart of a sulfur cube. */
@Mixin(SulfurCubeInnerLayer.class)
abstract class NightSulfurMixin {
    private static final String SUBMIT = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/SulfurCubeRenderState;FF)V";
    @Shadow
    @Final
    private SulfurCubeModel normalModel, smallModel;

    @ModifyExpressionValue(method = SUBMIT, at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/SulfurCubeInnerLayer;SULFUR_CUBE_INNER_LOCATION:Lnet/minecraft/resources/Identifier;"))
    private Identifier heart(Identifier old) {
        return RemadeNight.second(this.normalModel, old, "sulfur_cube_inner");
    }

    @ModifyExpressionValue(method = SUBMIT, at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/SulfurCubeInnerLayer;SULFUR_CUBE_SMALL_INNER_LOCATION:Lnet/minecraft/resources/Identifier;"))
    private Identifier smallHeart(Identifier old) {
        return RemadeNight.second(this.smallModel, old, "sulfur_cube_small_inner");
    }
}
