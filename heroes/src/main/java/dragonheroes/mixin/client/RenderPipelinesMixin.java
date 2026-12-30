package dragonheroes.mixin.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dragonheroes.client.ForShaders;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderPipelines.class)
abstract class RenderPipelinesMixin {
    @Inject(method = "entity", at = @At("RETURN"))
    private static void dragon_heroes$forShaders(RenderPipelines.EntityParameters params, CallbackInfoReturnable<RenderPipeline> made) {
        if (params.oitStage() == null) ForShaders.take(params.variant(), made.getReturnValue());
    }
}
