package dragonelements.client;

import com.iafenvoy.iceandfire.render.entity.LegacyEntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import dragonelements.DragonElements;
import dragonelements.arcane.ArcaneStarEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A star with four points that twinkles inside its glow. */
public final class ArcaneStarRenderer extends EntityRenderer<ArcaneStarEntity, LegacyEntityRenderState<ArcaneStarEntity>> {
    private static final Identifier SPARK = DragonElements.id("textures/particle/dragon_star_0.png");

    public ArcaneStarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public LegacyEntityRenderState<ArcaneStarEntity> createRenderState() {
        return new LegacyEntityRenderState<>();
    }

    @Override
    public void submit(LegacyEntityRenderState<ArcaneStarEntity> state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        Vec3 at = new Vec3(0, 0.2, 0), eye = camera.pos.subtract(state.x, state.y, state.z);
        float time = state.ageInTicks;
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(Light.GLOW), (pose, buffer) -> Light.disc(buffer, pose, eye, at, eye.subtract(at), 0.55, 0, Light.white(0.8F)));
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(SPARK), (pose, buffer) -> {
            Light.disc(buffer, pose, eye, at, eye.subtract(at), 0.55 + 0.1 * Mth.sin(time * 0.9F), time * 0.12, -1);
            Light.disc(buffer, pose, eye, at, eye.subtract(at), 0.34, time * 0.12 + 0.785, -1);
        });
        super.submit(state, poses, collector, camera);
    }
}
