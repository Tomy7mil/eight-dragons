package dragonrealms.faith.client;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import dragonrealms.DragonRealms;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/** What the powers are painted with: both kinds keep their own colour whatever the light of the place, and the second one adds itself to what is behind it, as light does. */
final class Lights {
    private static final EntityRenderPipelineVariant SOFT = variant("realms_soft", false), GLOW = variant("realms_glow", true);

    private Lights() {
    }

    private static EntityRenderPipelineVariant variant(String name, boolean adds) {
        return new EntityRenderPipelineVariant(name, new ColorTargetState(adds ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT), new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false),
                EntityRenderPipelineVariant.Lighting.NONE, true, false, false, false, false, true, false, false, adds);
    }

    static RenderType paint(String texture) {
        return type("realms_soft", SOFT, texture);
    }

    static RenderType light(String texture) {
        return type("realms_glow", GLOW, texture);
    }

    private static RenderType type(String name, EntityRenderPipelineVariant variant, String texture) {
        return RenderType.create(name, RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(variant, stage))).withTexture("Sampler0", DragonRealms.id("textures/effect/" + texture + ".png")).sortOnUpload().createRenderSetup());
    }
}
