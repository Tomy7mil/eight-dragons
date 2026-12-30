package olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import olympus.block.StatueBlock;
import olympus.block.StatueBlockEntity;

/** A small boss that breathes on its pedestal, or a creature of stone in the pose of its last blow. */
final class StatueRenderer implements BlockEntityRenderer<StatueBlockEntity, StatueRenderer.State> {
    static final class State extends BlockEntityRenderState {
        final RigModel.State model = new RigModel.State();
        boolean alive;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StatueBlockEntity statue, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(statue, state, partial, camera, breaking);
        StatueBlock block = (StatueBlock) statue.getBlockState().getBlock();
        state.alive = block.boss != null;
        RigModel.State m = state.model;
        m.rig = statue.rig;
        m.lightCoords = state.lightCoords;
        m.yaw = statue.getBlockState().getValue(StatueBlock.ROTATION) * 22.5F;
        m.size = block.boss == null ? 0.94F : 1.25F / Math.max(block.boss.height, block.boss.width * 1.25F);
        m.pose = state.alive ? RigModel.pose(statue.rig, statue.animator, statue.age + partial, partial, 0, 0, 0) : RigModel.pose(statue.rig, statue.rig.has("attack") ? "attack" : "idle", 6);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, state.alive ? 0.625F : 0.125F, 0.5F);
        pose.rotateDegrees(Axis.YP, 180 - state.model.yaw);
        RigModel model = RigModel.get(state.model.rig.name);
        RigRenderer.draw(state.model, pose, collector, state.alive ? model.texture : model.stone, OverlayTexture.NO_OVERLAY, state.alive);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(StatueBlockEntity statue) {
        return new AABB(statue.getBlockPos()).inflate(1.5, 0, 1.5).expandTowards(0, 2, 0);
    }
}
