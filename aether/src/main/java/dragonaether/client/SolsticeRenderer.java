package dragonaether.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonaether.boss.Solstice;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import olympus.client.RigModel;
import olympus.client.RigRenderer;

/** The Solstice: its dial stands still, as the sun does, and only rocks a little; its head stays turned when the night has begun. */
final class SolsticeRenderer extends EntityRenderer<Solstice, RigModel.State> {
    SolsticeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.6F;
    }

    private static final class Falling extends RigModel.State {
        float fall;
    }

    @Override
    public RigModel.State createRenderState() {
        return new Falling();
    }

    /** It shines by itself. */
    @Override
    protected int getBlockLightLevel(Solstice it, BlockPos pos) {
        return Math.max(12, super.getBlockLightLevel(it, pos));
    }

    @Override
    protected boolean affectedByCulling(Solstice it) {
        return false;
    }

    @Override
    public void extractRenderState(Solstice it, RigModel.State state, float partial) {
        super.extractRenderState(it, state, partial);
        state.rig = it.rig;
        state.yaw = Mth.rotLerp(partial, it.yBodyRotO, it.yBodyRot);
        state.size = it.getScale();
        state.red = it.hurtTime > 0 || it.deathTime > 0;
        state.hidden = RigModel.hidden(it.rig, it.hideable().stream().filter(it::isHidden).toList());
        state.pose = RigModel.pose(it.rig, it.animator, it.tickCount + partial, partial, 0, 0, 0);
        state.pose[it.rig.bone("dial") * 9 + 2] += (float) Math.sin((it.tickCount + partial) * 0.035) * 3.5F;
        float night = Mth.lerp(partial, it.nightO, it.night);
        state.pose[it.rig.bone("head") * 9 + 1] += 180 * night * night * (3 - 2 * night);
        // over on its side, as fast as the game lets everybody fall
        ((Falling) state).fall = it.deathTime > 0 ? Math.min(1, Mth.sqrt(Math.max(0, it.deathTime + partial - 1) / 20 * 1.6F)) * 90 : 0;
    }

    @Override
    public void submit(RigModel.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - state.yaw);
        pose.rotateDegrees(Axis.ZP, ((Falling) state).fall);
        RigRenderer.draw(state, pose, collector, state.isInvisible ? null : RigModel.get(state.rig.name).texture, OverlayTexture.pack(0, state.red ? 3 : 10), false);
        RigRenderer.shine(state, pose, collector);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
