package olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import olympus.entity.Apparition;

/** The ghost of a boss, seen through, in the light of its element. */
final class ApparitionRenderer extends EntityRenderer<Apparition, ApparitionRenderer.State> {
    static final class State extends RigModel.State {
        int tint, light;
    }

    ApparitionRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Apparition ghost, State state, float partial) {
        super.extractRenderState(ghost, state, partial);
        state.rig = ghost.rig();
        state.size = ghost.scale();
        state.yaw = ghost.getYRot();
        state.pose = RigModel.pose(state.rig, ghost.animator, ghost.tickCount + partial, partial, 0, 0, 0);
        float alpha = ghost.alpha(partial);
        state.tint = Painter.argb(Painter.mix(ghost.who().theme.color, 0xFFFFFF, 0.35F), alpha);
        state.light = Painter.argb(0xFFFFFF, alpha);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        RigModel model = RigModel.get(state.rig.name);
        float scale = state.size * state.rig.scale;
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - state.yaw);
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.5F, 0);
        collector.submitModel(model, state, pose, RenderTypes.entityTranslucentEmissive(model.texture), 0xF000F0, OverlayTexture.NO_OVERLAY, state.tint, null, 0);
        if (model.glow != null) collector.order(1).submitModel(model, state, pose, RenderTypes.entityTranslucentEmissive(model.glow), 0xF000F0, OverlayTexture.NO_OVERLAY, state.light, null, 0);
        pose.popPose();
    }
}
