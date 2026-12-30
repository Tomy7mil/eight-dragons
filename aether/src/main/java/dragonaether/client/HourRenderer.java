package dragonaether.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonaether.boss.Hour;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import olympus.client.RigModel;
import olympus.client.RigRenderer;

/** One of the hours that stand in the ground: it leans more, the more light it has borne. */
final class HourRenderer extends EntityRenderer<Hour, HourRenderer.State> {
    static final class State extends RigModel.State {
        float lean;
    }

    HourRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.9F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Hour hour, State state, float partial) {
        super.extractRenderState(hour, state, partial);
        state.rig = hour.rig;
        state.yaw = hour.getYRot(partial);
        state.lean = hour.cracks() * 5;
        state.pose = RigModel.pose(hour.rig, "fall", Math.min(hour.tickCount + partial, Hour.FALLS));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - state.yaw);
        pose.rotateDegrees(Axis.ZP, state.lean);
        RigRenderer.draw(state, pose, collector, RigModel.get(state.rig.name).texture, OverlayTexture.NO_OVERLAY, false);
        RigRenderer.shine(state, pose, collector);
        pose.popPose();
    }
}
