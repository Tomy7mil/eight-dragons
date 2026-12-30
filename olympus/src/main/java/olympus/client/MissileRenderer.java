package olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import olympus.entity.Missile;
import olympus.rig.Rig;

/** Weapons and rocks that fly. The other missiles, and the trails of all, are painted by {@link ClientEffects}. */
final class MissileRenderer extends EntityRenderer<Missile, MissileRenderer.State> {
    static final class State extends RigModel.State {
        float pitch, spin;
        boolean flat;
    }

    MissileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Missile m, State state, float partial) {
        super.extractRenderState(m, state, partial);
        Missile.Kind kind = m.kind();
        String model = m.model();
        state.rig = model == null ? null : Rig.get(model);
        state.size = m.scale();
        state.yaw = m.getYRot(partial);
        state.pitch = m.getXRot(partial);
        state.flat = kind == Missile.Kind.AXE || kind == Missile.Kind.SICKLE;
        state.spin = m.isStuck() ? 0 : (m.tickCount + partial) * (kind == Missile.Kind.ROCK ? 14 : kind == Missile.Kind.HAMMER ? 42 : state.flat ? 48 : 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.rig == null) return;
        pose.pushPose();
        pose.translate(0, 0.15F, 0);
        pose.rotateDegrees(Axis.YP, state.yaw + 180);
        if (state.flat) pose.rotateDegrees(Axis.YP, state.spin);
        else pose.rotateDegrees(Axis.XP, Mth.wrapDegrees(state.pitch) + (state.spin == 0 ? 0 : -state.spin));
        RigRenderer.draw(state, pose, collector, RigModel.get(state.rig.name).texture, OverlayTexture.NO_OVERLAY, true);
        pose.popPose();
    }
}
