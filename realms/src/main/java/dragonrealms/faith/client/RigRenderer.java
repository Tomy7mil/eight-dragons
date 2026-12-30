package dragonrealms.faith.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonrealms.faith.mob.Actor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** Draws those who have a rig: the painted skin, and over it what shines in the dark. */
public final class RigRenderer<T extends Actor> extends EntityRenderer<T, RigModel.State> {
    public RigRenderer(EntityRendererProvider.Context context, float shadow) {
        super(context);
        this.shadowRadius = shadow;
    }

    @Override
    public RigModel.State createRenderState() {
        return new RigModel.State();
    }

    @Override
    protected boolean shouldShowName(T mob, double far) {
        return mob.speech() != null || super.shouldShowName(mob, far);
    }

    @Override
    @Nullable
    protected Component getNameTag(T mob) {
        Component speech = mob.speech();
        return speech == null ? super.getNameTag(mob) : speech;
    }

    @Override
    public void extractRenderState(T mob, RigModel.State state, float partial) {
        super.extractRenderState(mob, state, partial);
        state.rig = mob.rig;
        state.yaw = Mth.rotLerp(partial, mob.yBodyRotO, mob.yBodyRot);
        state.size = mob.getScale();
        state.glow = mob.glow();
        state.red = mob.hurtTime > 0 && mob.deathTime == 0;
        state.hidden = RigModel.hidden(mob.rig, mob.hidden());
        state.pose = RigModel.pose(mob.rig, mob.animator, mob.tickCount + partial, partial, Mth.wrapDegrees(Mth.rotLerp(partial, mob.yHeadRotO, mob.yHeadRot) - state.yaw), mob.getXRot(partial), 0.25F);
    }

    @Override
    protected float getShadowRadius(RigModel.State state) {
        return this.shadowRadius * state.size;
    }

    @Override
    public void submit(RigModel.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - state.yaw);
        draw(state, pose, collector, state.isInvisible ? null : RigModel.get(state.rig.name).texture, OverlayTexture.pack(0, state.red ? 3 : 10), !state.isInvisible);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    /** With the feet at the origin and the front towards the north. */
    static void draw(RigModel.State state, PoseStack pose, SubmitNodeCollector collector, @Nullable Identifier texture, int overlay, boolean glow) {
        RigModel model = RigModel.get(state.rig.name);
        float scale = state.size * state.rig.scale;
        pose.pushPose();
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.5F, 0);
        if (texture != null) collector.submitModel(model, state, pose, RenderTypes.entityCutout(texture), state.lightCoords, overlay, -1, null, state.outlineColor);
        if (glow && model.glow != null) collector.order(1).submitModel(model, state, pose, RenderTypes.entityTranslucentEmissive(model.glow), 0xF000F0, OverlayTexture.NO_OVERLAY, state.glow, null, 0);
        pose.popPose();
    }
}
