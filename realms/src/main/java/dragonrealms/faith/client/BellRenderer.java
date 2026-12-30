package dragonrealms.faith.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonrealms.faith.block.Fitting;
import dragonrealms.faith.block.Role;
import dragonrealms.faith.block.ShrineEntity;
import dragonrealms.faith.rig.Rig;
import dragonrealms.realm.Faith;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The bell inside its frame, that swings for a while after it has been struck. The frame is part of the block. */
final class BellRenderer implements BlockEntityRenderer<ShrineEntity, BellRenderer.State> {
    static final class State extends BlockEntityRenderState {
        final RigModel.State bell = new RigModel.State();
        @Nullable
        String name;
        float swing;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ShrineEntity shrine, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(shrine, state, partial, camera, breaking);
        state.name = null;
        if (!(shrine.getBlockState().getBlock() instanceof Fitting f) || f.role != Role.BELL) return;
        state.name = f.faith == Faith.CATHOLIC ? "bell_holy" : f.faith == Faith.SATANIC ? "bell_black" : "bell_old";
        state.bell.rig = Rig.get(state.name);
        state.bell.lightCoords = state.lightCoords;
        state.bell.yaw = shrine.getBlockState().getValue(Fitting.FACING).toYRot();
        float t = shrine.struck + partial;
        state.swing = t > 120 ? 0 : Mth.sin(t * 0.22F) * 32 * (1 - t / 120) * (1 - t / 120);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.name == null) return;
        pose.pushPose();
        // it hangs from a beam a little under the top of the block
        pose.translate(0.5F, 0.84F, 0.5F);
        pose.rotateDegrees(Axis.YP, 180 - state.bell.yaw);
        pose.rotateDegrees(Axis.XP, state.swing);
        RigRenderer.draw(state.bell, pose, collector, RigModel.get(state.name).texture, OverlayTexture.NO_OVERLAY, true);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(ShrineEntity shrine) {
        return new AABB(shrine.getBlockPos()).inflate(0.5);
    }
}
