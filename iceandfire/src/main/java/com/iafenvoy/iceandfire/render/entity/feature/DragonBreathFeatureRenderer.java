package com.iafenvoy.iceandfire.render.entity.feature;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.render.dragon.LivingDragon;
import com.iafenvoy.iceandfire.render.entity.LegacyEntityFeature;
import com.iafenvoy.iceandfire.render.entity.LegacyMobRenderer;
import com.iafenvoy.iceandfire.render.entity.LegacyMobRenderer.ModelPose;
import com.iafenvoy.uranus.client.model.AdvancedModelBox;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.iafenvoy.uranus.client.model.TabulaModelRenderUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The light that climbs from the belly over the breast and the throat to the mouth of a dragon that draws breath. A skin
 * of its own over that of the body, cut into small pieces so that every place can be as bright as the breath is there.
 */
public class DragonBreathFeatureRenderer<T extends DragonBaseEntity> implements LegacyEntityFeature<T> {
    /** Along the way from the hips to the mouth, in units of the model; the same numbers as in tools/dragon_art/stripes.py. */
    private static final float WAY = 35.5F;
    /** So far does it stand off the skin. */
    private static final float OFF = 0.045F;
    private static final int STEPS = 40;
    private static final Map<String, Boolean> KNOWN = new HashMap<>();
    private final TabulaModel<T> model;
    private final List<Piece> pieces = new ArrayList<>();

    private record Piece(AdvancedModelBox box, float[] points, int depth) {
    }

    public DragonBreathFeatureRenderer(LegacyMobRenderer<T, TabulaModel<T>> renderer) {
        this.model = renderer.getLegacyModel();
        this.piece("BodyUpper", 13.7F, 0);
        this.piece("BodyLower", 7, 1);
        this.piece("Neck1", 11.9F, 1);
        this.piece("Neck2", 16.6F, 2);
        this.piece("Neck3", 21, 3);
        this.piece("Head", 26.5F, 4);
        this.piece("HeadFront", 30.3F, 5);
        this.piece("Jaw", 29.8F, 5);
    }

    public static void forget() {
        KNOWN.clear();
    }

    /** Six numbers for every corner: place, texture, way. */
    private void piece(String name, float start, int depth) {
        AdvancedModelBox box = this.model.getCube(name);
        if (box == null) return;
        List<Float> out = new ArrayList<>();
        for (TabulaModelRenderUtils.ModelBox cube : box.cubeList)
            for (TabulaModelRenderUtils.TexturedQuad quad : cube.quads) {
                // nothing is painted on the back, nor where the pieces meet, but for the breast
                if (quad.normal.y < -0.5F || quad.normal.z > 0.5F || quad.normal.z < -0.5F && depth > 0) continue;
                var v = quad.vertexPositions;
                int across = Math.max(1, Math.round(v[0].position().distance(v[1].position()) / 1.2F));
                int down = Math.max(1, Math.round(v[1].position().distance(v[2].position()) / 1.2F));
                for (int i = 0; i < across; i++)
                    for (int j = 0; j < down; j++) {
                        corner(out, quad, (float) i / across, (float) j / down, start);
                        corner(out, quad, (i + 1F) / across, (float) j / down, start);
                        corner(out, quad, (i + 1F) / across, (j + 1F) / down, start);
                        corner(out, quad, (float) i / across, (j + 1F) / down, start);
                    }
            }
        float[] points = new float[out.size()];
        for (int i = 0; i < points.length; i++) points[i] = out.get(i);
        this.pieces.add(new Piece(box, points, depth));
    }

    private static void corner(List<Float> out, TabulaModelRenderUtils.TexturedQuad quad, float a, float b, float start) {
        var v = quad.vertexPositions;
        Vector3f p = new Vector3f(v[0].position()).lerp(v[1].position(), a), q = new Vector3f(v[3].position()).lerp(v[2].position(), a);
        p.lerp(q, b).add(quad.normal.x * OFF, quad.normal.y * OFF, quad.normal.z * OFF);
        float u = lerp(b, lerp(a, v[0].textureU(), v[1].textureU()), lerp(a, v[3].textureU(), v[2].textureU()));
        float w = lerp(b, lerp(a, v[0].textureV(), v[1].textureV()), lerp(a, v[3].textureV(), v[2].textureV()));
        for (float f : new float[]{p.x / 16, p.y / 16, p.z / 16, u, w, (start - p.z) / WAY * STEPS}) out.add(f);
    }

    private static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    @Override
    public void submit(T dragon, float partialTick, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera, int light, int outlineColor) {
        LivingDragon living = LivingDragon.of(dragon);
        if (!living.motion.shines() || dragon.isInvisible()) return;
        String type = dragon.dragonType.name();
        Identifier texture = IceAndFire.id("textures/entity/" + type + "dragon/breath_stripes.png");
        if (!KNOWN.computeIfAbsent(type, t -> Minecraft.getInstance().getResourceManager().getResource(texture).isPresent())) return;
        float[] bright = new float[STEPS + 2];
        for (int i = 0; i < bright.length; i++) bright[i] = living.motion.light((float) i / STEPS, partialTick);
        ModelPose.submit(collector, matrices, RenderTypes.entityTranslucentEmissive(texture), this.model, (pose, buffer) -> {
            PoseStack stack = new PoseStack();
            stack.last().set(pose);
            PoseStack.Pose[] parents = new PoseStack.Pose[8];
            parents[0] = stack.last().copy();
            for (Piece piece : this.pieces) {
                stack.pushPose();
                stack.last().set(parents[piece.depth]);
                AdvancedModelBox box = piece.box;
                box.translateAndRotate(stack);
                draw(buffer, stack.last(), piece.points, bright);
                stack.scale(1 / box.scaleX, 1 / box.scaleY, 1 / box.scaleZ);
                parents[piece.depth + 1] = stack.last().copy();
                stack.popPose();
            }
        });
    }

    private static void draw(VertexConsumer buffer, PoseStack.Pose pose, float[] p, float[] bright) {
        for (int i = 0; i < p.length; i += 24) {
            float most = 0;
            for (int k = 0; k < 4; k++) most = Math.max(most, at(bright, p[i + k * 6 + 5]));
            if (most < 0.05F) continue;
            for (int k = 0; k < 4; k++) {
                int o = i + k * 6;
                int alpha = (int) (255 * Math.clamp(at(bright, p[o + 5]), 0, 1));
                // light has no shadow side: all of it looks up
                buffer.addVertex(pose, p[o], p[o + 1], p[o + 2]).setColor(alpha << 24 | 0xFFFFFF).setUv(p[o + 3], p[o + 4])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 1, 0);
            }
        }
    }

    private static float at(float[] bright, float way) {
        way = Math.clamp(way, 0, STEPS);
        int i = (int) way;
        return lerp(way - i, bright[i], bright[i + 1]);
    }
}
