package dragonelements.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonelements.arcane.SingularityEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A black heart, the ring of light that bends around it and a disc of what is falling in. */
public final class SingularityRenderer extends EntityRenderer<SingularityEntity, SingularityRenderer.State> {
    public SingularityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(SingularityEntity entity, Frustum culler, double x, double y, double z, float partial) {
        return true;
    }

    @Override
    public void extractRenderState(SingularityEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        float age = entity.tickCount + partial, left = entity.life() - age;
        float open = Math.clamp(age / SingularityEntity.GROW, 0F, 1F);
        state.size = entity.size();
        state.open = open * (2 - open);
        // it folds before it bursts, and flashes
        state.fold = 1 - Math.clamp(left / SingularityEntity.FOLD, 0F, 1F);
        state.seed = entity.getId() % 31;
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        Vec3 eye = camera.pos.subtract(state.x, state.y, state.z), middle = Vec3.ZERO;
        // smaller and thinner right in front of the eyes, so that it does not hide a fight
        float near = (float) Math.clamp((eye.length() - 1) / 7, 0.45, 1), time = state.ageInTicks, size = state.size * state.open * near;
        if (size <= 0.01F) return;
        double heart = size * 0.15 * (1 - 0.8 * state.fold), shake = 1 + 0.05 * Mth.sin(time * 1.3F);
        Vec3 lean = new Vec3(Math.sin(state.seed) * 0.35, 1, Math.cos(state.seed) * 0.35);
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(Light.GLOW), (pose, buffer) ->
                Light.disc(buffer, pose, eye, eye.normalize().scale(-heart * 1.2), eye, size * (0.62 + 0.5 * state.fold) * shake, 0, Light.white((0.55F + 0.45F * state.fold) * near)));
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(Light.CORE), (pose, buffer) -> Light.sphere(buffer, pose, middle, heart, -1));
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(Light.DISC), (pose, buffer) -> {
            double wide = size * 0.62 * (1 - 0.75 * state.fold);
            Light.disc(buffer, pose, eye, middle, lean, wide * shake, time * 0.34, Light.white(0.95F * near));
            Light.disc(buffer, pose, eye, middle, lean.add(0.1, 0, -0.08), wide * 0.74, time * 0.55, Light.white(0.85F * near));
            // light that goes around it, always seen from the front
            Light.disc(buffer, pose, eye, eye.normalize().scale(heart * 0.4), eye, heart * 2.55, -time * 0.4, Light.white(0.95F * near));
        });
        super.submit(state, poses, collector, camera);
    }

    public static final class State extends EntityRenderState {
        private float size, open, fold;
        private int seed;
    }
}
