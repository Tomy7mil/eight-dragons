package dragondeep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragondeep.DragonDeep;
import dragondeep.block.LighthouseBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A ray that turns: two sheets of pale light that cross, thin at the lamp and wide where they end in the fog. */
public final class LighthouseRenderer implements BlockEntityRenderer<LighthouseBlockEntity, LighthouseRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        double angle;
    }

    private static final Identifier RAY = DragonDeep.id("textures/block/ray.png");

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LighthouseBlockEntity lamp, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(lamp, state, partial, camera, breaking);
        state.angle = lamp.getLevel() == null ? 0 : LighthouseBlockEntity.angle(lamp.getLevel().getGameTime(), partial);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotateDegrees(com.mojang.math.Axis.YP, (float) -Math.toDegrees(state.angle));
        for (int side = 0; side < 2; side++) for (int half = 0; half < 2; half++) {
            boolean up = half == 1;
            // it goes a little down, to the shore; the second ray looks the other way and is hardly there
            float far = side == 0 ? LighthouseBlockEntity.FAR : -LighthouseBlockEntity.FAR * 0.8F;
            int alpha = side == 0 ? 120 : 40;
            collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(RAY, true), (at, out) -> sheet(at, out, far, up, alpha));
        }
        pose.popPose();
    }

    private static void sheet(PoseStack.Pose at, VertexConsumer out, float far, boolean up, int alpha) {
        float a = 0.35F, b = 4.2F, low = -7;
        float[][] q = up ? new float[][]{{0, -a, 0, 0, 0}, {0, a, 0, 0, 1}, {far, low + b, 0, 1, 1}, {far, low - b, 0, 1, 0}} : new float[][]{{0, 0, -a, 0, 0}, {0, 0, a, 0, 1}, {far, low, b, 1, 1}, {far, low, -b, 1, 0}};
        for (int turn = 0; turn < 2; turn++) for (int i = 0; i < 4; i++) {
            float[] p = q[turn == 0 ? i : 3 - i];
            out.addVertex(at, p[0], p[1], p[2]).setColor(170, 214, 208, alpha).setUv(p[3], p[4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(at, 0, 1, 0);
        }
    }

    @Override
    public AABB getRenderBoundingBox(LighthouseBlockEntity lamp) {
        return new AABB(lamp.getBlockPos()).inflate(LighthouseBlockEntity.FAR, 16, LighthouseBlockEntity.FAR);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
