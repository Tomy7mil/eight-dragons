package dragondeep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragondeep.mob.Gentle;
import dragondeep.mob.Puppet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import olympus.client.RigModel;
import olympus.client.RigRenderer;

/** Draws those of the Echo who are no monsters, with the same rigs. */
public final class GentleRenderer<T extends Mob> extends EntityRenderer<T, RigModel.State> {
    private static final java.util.Map<String, net.minecraft.resources.Identifier> FLAMES = java.util.Map.of(dragondeep.DragonDeep.ID + ":lantern_stag", dragondeep.DragonDeep.id("textures/entity/lantern_stag_flame.png"));

    public GentleRenderer(EntityRendererProvider.Context context, float shadow) {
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
        Puppet puppet = ((Gentle) mob).puppet();
        state.rig = puppet.rig;
        state.yaw = Mth.rotLerp(partial, mob.yBodyRotO, mob.yBodyRot);
        state.size = mob.getScale();
        state.red = mob.hurtTime > 0 && mob.deathTime == 0;
        state.pose = RigModel.pose(puppet.rig, puppet.animator, mob.tickCount + partial, partial, Mth.wrapDegrees(Mth.rotLerp(partial, mob.yHeadRotO, mob.yHeadRot) - state.yaw), mob.getXRot(partial), puppet.gaze);
    }

    @Override
    public void submit(RigModel.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - state.yaw);
        RigRenderer.draw(state, pose, collector, state.isInvisible ? null : RigModel.get(state.rig.name).texture, OverlayTexture.pack(0, state.red ? 3 : 10), true);
        // flames are as bright as they are, whatever the light and the air around them
        if (FLAMES.containsKey(state.rig.name) && !state.isInvisible) {
            float scale = state.size * state.rig.scale;
            pose.pushPose();
            pose.scale(-scale, -scale, scale);
            pose.translate(0, -1.5F, 0);
            collector.order(1).submitModel(RigModel.get(state.rig.name), state, pose, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(FLAMES.get(state.rig.name)), 0xF000F0, OverlayTexture.NO_OVERLAY, -1, null, 0);
            pose.popPose();
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
