package dragonvoid.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonvoid.DragonVoid;
import dragonvoid.mob.Husk;
import dragonvoid.mob.TheVoid;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import olympus.client.RigModel;
import olympus.client.RigRenderer;
import olympus.rig.RigMob;

/** The Void and what it leaves behind: the same body in a skin that tears more with every phase. The shadow has its own. */
final class VoidRenderer<T extends RigMob> extends RigRenderer<T> {
    private static final Identifier[] SKIN = {skin("the_void"), skin("the_void_2"), skin("the_void_3"), skin("the_shadow")}, LIGHT = {skin("the_void_glow"), skin("the_void_2_glow"), skin("the_void_3_glow"), skin("the_shadow_glow")};

    static final class State extends RigModel.State {
        int skin;
    }

    VoidRenderer(EntityRendererProvider.Context context, float shadow) {
        super(context, shadow);
    }

    private static Identifier skin(String name) {
        return DragonVoid.id("textures/entity/" + name + ".png");
    }

    @Override
    public RigModel.State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T mob, RigModel.State state, float partial) {
        super.extractRenderState(mob, state, partial);
        if (state instanceof State own) own.skin = mob instanceof Husk ? 2 : mob instanceof TheVoid it ? it.bare() ? 3 : Math.clamp(it.phase() - 1, 0, 2) : 0;
    }

    @Override
    public void submit(RigModel.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!(state instanceof State own)) return;
        RigModel model = RigModel.get(state.rig.name);
        float scale = state.size * state.rig.scale;
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - state.yaw);
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.5F, 0);
        collector.submitModel(model, state, pose, RenderTypes.entityCutout(SKIN[own.skin]), state.lightCoords, OverlayTexture.pack(0, state.red ? 3 : 10), -1, null, state.outlineColor);
        collector.order(1).submitModel(model, state, pose, RenderTypes.entityTranslucentEmissive(LIGHT[own.skin]), 0xF000F0, OverlayTexture.NO_OVERLAY, -1, null, 0);
        pose.popPose();
    }
}
