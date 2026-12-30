package olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import olympus.boss.Boss;
import olympus.rig.RigMob;

/** Draws bosses and lesser creatures, also those of other mods: the painted skin, and over it what shines in the dark. */
public class RigRenderer<T extends RigMob> extends EntityRenderer<T, RigModel.State> {
    public RigRenderer(EntityRendererProvider.Context context, float shadow) {
        super(context);
        this.shadowRadius = shadow;
    }

    @Override
    public RigModel.State createRenderState() {
        return new RigModel.State();
    }

    @Override
    public void extractRenderState(T mob, RigModel.State state, float partial) {
        super.extractRenderState(mob, state, partial);
        state.rig = mob.rig;
        state.lightCoords = least(state.lightCoords, mob.shimmer());
        state.yaw = Mth.rotLerp(partial, mob.yBodyRotO, mob.yBodyRot);
        state.size = mob.getScale();
        state.red = mob.hurtTime > mob.unmoved() && mob.deathTime == 0;
        state.hidden = RigModel.hidden(mob.rig, mob.hideable().stream().filter(mob::isHidden).toList());
        state.pose = RigModel.pose(mob.rig, mob.animator, mob.tickCount + partial, partial, Mth.wrapDegrees(Mth.rotLerp(partial, mob.yHeadRotO, mob.yHeadRot) - state.yaw), mob.getXRot(partial), mob.gaze());
        if (mob.deathTime > 0 && mob instanceof Boss) state.size *= Math.clamp((mob.rig.move("death").length - mob.deathTime - partial) / 6, 0.01F, 1F);
    }

    /** A giant's eyes are above the lamps of his own hall: he takes the best light that falls on him between the knees and the head. */
    @Override
    protected int getBlockLightLevel(T mob, BlockPos eye) {
        return best(mob, eye, LightLayer.BLOCK, super.getBlockLightLevel(mob, eye));
    }

    @Override
    protected int getSkyLightLevel(T mob, BlockPos eye) {
        return best(mob, eye, LightLayer.SKY, super.getSkyLightLevel(mob, eye));
    }

    static int least(int light, int least) {
        return least > net.minecraft.util.LightCoordsUtil.block(light) ? net.minecraft.util.LightCoordsUtil.withBlock(light, least) : light;
    }

    static int best(net.minecraft.world.entity.Entity mob, BlockPos eye, LightLayer layer, int most) {
        for (int y = eye.getY() - 2; y > mob.getBlockY(); y -= 2) most = Math.max(most, mob.level().getBrightness(layer, eye.atY(y)));
        return most;
    }

    @Override
    protected float getShadowRadius(RigModel.State state) {
        return this.shadowRadius * state.size;
    }

    @Override
    public void submit(RigModel.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - state.yaw);
        draw(state, pose, collector, state.isInvisible ? null : RigModel.get(state.rig.name).texture, OverlayTexture.pack(0, state.red ? 3 : 10), true);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    /** Only what glows, the same from all sides: for those who are a light themselves. To be drawn after the rest without its glow. */
    public static void shine(RigModel.State state, PoseStack pose, SubmitNodeCollector collector) {
        RigModel model = RigModel.get(state.rig.name);
        if (model.glow == null) return;
        float scale = state.size * state.rig.scale;
        pose.pushPose();
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.5F, 0);
        collector.order(1).submitModel(model, state, pose, RenderTypes.eyes(model.glow), 0xF000F0, OverlayTexture.NO_OVERLAY, -1, null, 0);
        pose.popPose();
    }

    /** With the feet at the origin and the front towards the north. */
    public static void draw(RigModel.State state, PoseStack pose, SubmitNodeCollector collector, net.minecraft.resources.Identifier texture, int overlay, boolean glow) {
        RigModel model = RigModel.get(state.rig.name);
        float scale = state.size * state.rig.scale;
        pose.pushPose();
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.5F, 0);
        if (texture != null) collector.submitModel(model, state, pose, RenderTypes.entityCutout(texture), state.lightCoords, overlay, -1, null, state.outlineColor);
        if (glow && model.glow != null) collector.order(1).submitModel(model, state, pose, RenderTypes.entityTranslucentEmissive(model.glow), 0xF000F0, OverlayTexture.NO_OVERLAY, -1, null, 0);
        pose.popPose();
    }
}
