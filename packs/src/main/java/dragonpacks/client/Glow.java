package dragonpacks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import dragonpacks.DragonPacks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

/** A soft light around a flame or a crystal, added to what is behind it. */
final class Glow {
    private static final EntityRenderPipelineVariant VARIANT = new EntityRenderPipelineVariant("dragon_packs_light", new ColorTargetState(BlendFunction.LIGHTNING), new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false),
            EntityRenderPipelineVariant.Lighting.NONE, true, false, false, false, false, true, false, false, true);
    private static RenderType type;

    private Glow() {
    }

    /** @param size half of it, in blocks */
    static void submit(PoseStack pose, SubmitNodeCollector collector, Vector3f at, float size, int color, float power) {
        if (type == null) type = RenderType.create("dragon_packs_light", RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(VARIANT, stage)))
                .withTexture("Sampler0", DragonPacks.id("textures/worn/halo.png")).sortOnUpload().createRenderSetup());
        int argb = Math.clamp((int) (power * 255), 0, 255) << 24 | color & 0xFFFFFF;
        collector.submitCustomGeometry(pose, type, (p, buffer) -> {
            // it always faces the eye
            Vector3f middle = p.pose().transformPosition(new Vector3f(at));
            float r = size * p.pose().getScale(new Vector3f()).x;
            vertex(buffer, middle, -r, -r, 0, 1, argb);
            vertex(buffer, middle, r, -r, 1, 1, argb);
            vertex(buffer, middle, r, r, 1, 0, argb);
            vertex(buffer, middle, -r, r, 0, 0, argb);
        });
    }

    private static void vertex(VertexConsumer buffer, Vector3f at, float x, float y, float u, float v, int color) {
        buffer.addVertex(at.x + x, at.y + y, at.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 0, 1);
    }
}
