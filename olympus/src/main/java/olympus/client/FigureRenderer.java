package olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import olympus.boss.Boss;
import olympus.entity.Figure;

import java.util.Set;

/** Draws ravens, stones, reflections and whatever else goes with a boss, and the picture of a thing that Loki has borrowed. */
final class FigureRenderer extends EntityRenderer<Figure, FigureRenderer.State> {
    static final class State extends RigModel.State {
        final ItemStackRenderState item = new ItemStackRenderState();
        float pitch, age;
        boolean shadow, bright;
    }

    /** those that pretend to be a god himself */
    private static final Set<String> GODS = Set.of("loki");

    private final ItemModelResolver items;

    FigureRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /** a serpent that hangs down is much taller than the place where it is */
    @Override
    protected AABB getBoundingBoxForCulling(Figure figure, float partial) {
        return super.getBoundingBoxForCulling(figure, partial).inflate(6);
    }

    @Override
    public void extractRenderState(Figure figure, State state, float partial) {
        super.extractRenderState(figure, state, partial);
        state.rig = figure.rig();
        state.size = figure.scale();
        state.yaw = figure.getYRot(partial);
        state.pitch = figure.getXRot(partial);
        state.age = figure.tickCount + partial;
        state.shadow = figure.castsShadow();
        state.bright = figure.isBright();
        if (state.rig != null && GODS.contains(state.rig.name)) state.lightCoords = RigRenderer.least(state.lightCoords, Boss.SEEN);
        state.pose = state.rig == null ? null : RigModel.pose(state.rig, figure.animator, state.age, partial, 0, 0, 0);
        this.items.updateForTopItem(state.item, figure.item(), ItemDisplayContext.FIXED, figure.level(), null, 0);
    }

    // a false Loki takes the light in the same way as the true one: nobody can tell them apart by that
    @Override
    protected int getBlockLightLevel(Figure figure, BlockPos eye) {
        return RigRenderer.best(figure, eye, LightLayer.BLOCK, super.getBlockLightLevel(figure, eye));
    }

    @Override
    protected int getSkyLightLevel(Figure figure, BlockPos eye) {
        return RigRenderer.best(figure, eye, LightLayer.SKY, super.getSkyLightLevel(figure, eye));
    }

    @Override
    protected float getShadowRadius(State state) {
        return state.shadow && state.rig != null ? 0.7F * state.size : 0;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.bright) state.lightCoords = 0xF000F0;
        pose.pushPose();
        if (state.rig != null) {
            pose.rotateDegrees(Axis.YP, 180 - state.yaw);
            pose.rotateDegrees(Axis.XP, -state.pitch);
            RigRenderer.draw(state, pose, collector, RigModel.get(state.rig.name).texture, OverlayTexture.NO_OVERLAY, true);
        } else if (!state.item.isEmpty()) {
            pose.rotateDegrees(Axis.YP, state.age * 4);
            pose.scale(state.size, state.size, state.size);
            state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
