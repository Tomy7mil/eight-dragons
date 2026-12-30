package dragondungeons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragondungeons.block.RewardBlock;
import dragondungeons.seal.RewardBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import olympus.client.RigModel;
import olympus.client.RigRenderer;
import olympus.rig.Rig;

/** The same chest that the mimics copy. */
final class ChestRenderer implements BlockEntityRenderer<RewardBlockEntity, ChestRenderer.State> {
    static final class State extends BlockEntityRenderState {
        final RigModel.State model = new RigModel.State();
        float turn;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RewardBlockEntity chest, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(chest, state, partial, camera, breaking);
        state.model.rig = Rig.get("dragon_dungeons:reward_chest");
        state.model.pose = RigModel.pose(state.model.rig, "open", Mth.lerp(partial, chest.lidBefore, chest.lid) * 14);
        state.model.lightCoords = state.lightCoords;
        state.turn = 180 - chest.getBlockState().getValue(RewardBlock.FACING).toYRot();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.rotateDegrees(Axis.YP, state.turn);
        RigRenderer.draw(state.model, pose, collector, RigModel.get(state.model.rig.name).texture, OverlayTexture.NO_OVERLAY, true);
        pose.popPose();
    }
}
