package dragondungeons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dragondungeons.DragonDungeons;
import dragondungeons.seal.SealBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A crystal that floats over its plinth inside turning circles: in the colour of the floor, red while there is a fight, golden when it has been won. */
final class SealRenderer implements BlockEntityRenderer<SealBlockEntity, SealRenderer.State> {
    static final class State extends BlockEntityRenderState {
        float time;
        int color;
        SealBlockEntity.State mood = SealBlockEntity.State.SLEEPING;
    }

    private static final Identifier SIGIL = DragonDungeons.id("textures/effect/sigil.png"), HALO = DragonDungeons.id("textures/effect/halo.png"), CRYSTAL = DragonDungeons.id("textures/effect/facet.png");

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SealBlockEntity seal, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(seal, state, partial, camera, breaking);
        state.time = seal.age + partial;
        state.mood = seal.state();
        state.color = switch (state.mood) {
            case FIGHTING, WAKING -> 0xFF3A2A;
            case WON -> 0xFFD060;
            default -> seal.style().color;
        };
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean angry = state.mood == SealBlockEntity.State.FIGHTING || state.mood == SealBlockEntity.State.WAKING;
        float time = state.time * (angry ? 3 : 1), bob = Mth.sin(state.time * 0.06F) * 0.06F;
        pose.pushPose();
        pose.translate(0.5, 0.4, 0.5);
        disc(pose, collector, 1.5F, time * 0.7F, state.color, 0.85F, 0.02F);
        disc(pose, collector, 0.8F, -time * 1.6F, state.color, 0.9F, 0.5F + bob);
        if (angry) disc(pose, collector, 1.1F, time, state.color, 0.7F, 1.35F - bob);
        pose.translate(0, 0.95 + bob, 0);
        pose.pushPose();
        pose.rotate(camera.orientation);
        collector.order(1).submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(HALO), (p, b) -> quad(p, b, 1.1F, state.color, angry ? 0.75F : 0.5F));
        pose.popPose();
        pose.rotate(Axis.YP.rotationDegrees(time * 2));
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(CRYSTAL), (p, b) -> gem(p, b, 0.22F, 0.48F, state.color));
        pose.popPose();
    }

    private static void disc(PoseStack pose, SubmitNodeCollector collector, float size, float turn, int color, float alpha, float y) {
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.rotate(Axis.YP.rotationDegrees(turn));
        pose.rotate(Axis.XP.rotationDegrees(-90));
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(SIGIL), (p, b) -> {
            quad(p, b, size, color, alpha);
            back(p, b, size, color, alpha);
        });
        pose.popPose();
    }

    private static void quad(PoseStack.Pose p, VertexConsumer b, float r, int color, float alpha) {
        vertex(p, b, -r, -r, 0, 0, 1, color, alpha);
        vertex(p, b, r, -r, 0, 1, 1, color, alpha);
        vertex(p, b, r, r, 0, 1, 0, color, alpha);
        vertex(p, b, -r, r, 0, 0, 0, color, alpha);
    }

    private static void back(PoseStack.Pose p, VertexConsumer b, float r, int color, float alpha) {
        vertex(p, b, -r, r, 0, 0, 0, color, alpha);
        vertex(p, b, r, r, 0, 1, 0, color, alpha);
        vertex(p, b, r, -r, 0, 1, 1, color, alpha);
        vertex(p, b, -r, -r, 0, 0, 1, color, alpha);
    }

    /** eight faces, each with its own light */
    private static void gem(PoseStack.Pose p, VertexConsumer b, float wide, float high, int color) {
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2, c = a + Math.PI / 2;
            float x0 = (float) Math.cos(a) * wide, z0 = (float) Math.sin(a) * wide, x1 = (float) Math.cos(c) * wide, z1 = (float) Math.sin(c) * wide;
            for (int s = -1; s <= 1; s += 2) {
                int shade = shade(color, s > 0 ? 1.15F - 0.12F * i : 0.72F - 0.08F * i);
                boolean flip = s > 0;
                vertex(p, b, flip ? x1 : x0, 0, flip ? z1 : z0, 0, 0, shade, 0.95F);
                vertex(p, b, flip ? x0 : x1, 0, flip ? z0 : z1, 1, 0, shade, 0.95F);
                vertex(p, b, 0, s * high, 0, 1, 1, shade(shade, 1.3F), 0.95F);
                vertex(p, b, 0, s * high, 0, 0, 1, shade(shade, 1.3F), 0.95F);
            }
        }
    }

    private static int shade(int c, float k) {
        return Math.min(255, (int) ((c >> 16 & 255) * k)) << 16 | Math.min(255, (int) ((c >> 8 & 255) * k)) << 8 | Math.min(255, (int) ((c & 255) * k));
    }

    private static void vertex(PoseStack.Pose p, VertexConsumer b, float x, float y, float z, float u, float v, int color, float alpha) {
        b.addVertex(p, x, y, z).setColor((int) (alpha * 255) << 24 | color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
    }

    @Override
    public AABB getRenderBoundingBox(SealBlockEntity seal) {
        return new AABB(seal.getBlockPos()).inflate(1.5).expandTowards(0, 1, 0);
    }
}
