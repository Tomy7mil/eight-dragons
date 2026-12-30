package dragonlegends.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonlegends.DragonLegends;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import olympus.client.RigModel;
import olympus.rig.Rig;

/** Bodies made by tools/legend_art, and the light that they give. */
final class Sculpture {
    static final int BRIGHT = 0xF000F0;

    private Sculpture() {
    }

    static ModelPart bake(String name) {
        Rig rig = Rig.get(name.indexOf(':') > 0 ? name : DragonLegends.ID + ":" + name);
        MeshDefinition mesh = new MeshDefinition();
        RigModel.fill(mesh, rig, "");
        return Box.carve(mesh.getRoot().bake(rig.width, rig.height));
    }

    static Identifier skin(String name) {
        return DragonLegends.id("textures/entity/" + name + ".png");
    }

    /** What shines by itself, as strong as asked for; beyond 1 it flares. */
    static <S> void glow(SubmitNodeCollector collector, Model<? super S> body, S state, PoseStack pose, Identifier texture, float much, int tint) {
        if (much <= 0.01F) return;
        Model<? super S> model = Box.lights(body, texture);
        // one layer that covers what is painted below, and one that adds light and knows no shadow
        float shine = Math.min(1, much * 0.75F);
        collector.order(1).submitModel(model, state, pose, RenderTypes.entityTranslucentEmissive(texture), BRIGHT, OverlayTexture.NO_OVERLAY, ARGB.color(Math.clamp(Math.round(255 * Math.min(1, much)), 0, 255), tint), null, 0);
        collector.order(2).submitModel(model, state, pose, RenderTypes.eyes(texture), BRIGHT, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(1, shine, shine, shine), null, 0);
        if (much > 1.35F) collector.order(3).submitModel(model, state, pose, RenderTypes.eyes(texture), BRIGHT, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(1, Math.min(1, much - 1.35F), Math.min(1, much - 1.35F), Math.min(1, much - 1.35F)), null, 0);
    }
}
