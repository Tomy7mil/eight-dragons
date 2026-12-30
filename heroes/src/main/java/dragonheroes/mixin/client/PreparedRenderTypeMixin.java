package dragonheroes.mixin.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.logging.LogUtils;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

/** With improved transparency the game closes when something is drawn in a way that was not made for it. Better not to see that thing, and to read its name in the log. */
@Mixin(PreparedRenderType.class)
abstract class PreparedRenderTypeMixin {
    @Shadow
    @Final
    private String name;
    @Shadow
    @Final
    private Function<OitStage, RenderPipeline> pipelineProvider;
    @Unique
    private static final Set<String> dragon_heroes$TOLD = new HashSet<>();

    @Inject(method = "drawFromBufferOit", at = @At("HEAD"), cancellable = true)
    private void dragon_heroes$skip(StagedVertexBuffer.ExecuteInfo info, OitStage stage, RenderPass renderPass, CallbackInfo callback) {
        if (this.pipelineProvider.apply(stage) != null) return;
        if (dragon_heroes$TOLD.add(this.name)) LogUtils.getLogger().warn("Render type {} cannot be drawn with improved transparency, so it is left out", this.name);
        callback.cancel();
    }
}
