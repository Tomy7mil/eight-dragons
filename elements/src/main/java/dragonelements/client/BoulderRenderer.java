package dragonelements.client;

import com.iafenvoy.iceandfire.render.entity.LegacyEntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A rolling rock with crystals that come out of it. */
public final class BoulderRenderer<T extends Entity> extends EntityRenderer<T, LegacyEntityRenderState<T>> {
    public BoulderRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public LegacyEntityRenderState<T> createRenderState() {
        return new LegacyEntityRenderState<>();
    }

    @Override
    public void submit(LegacyEntityRenderState<T> state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        poses.pushPose();
        poses.translate(0, 0.45F, 0);
        poses.rotate(Axis.YP.rotationDegrees(state.ageInTicks * 5));
        poses.rotate(Axis.XP.rotationDegrees(state.ageInTicks * 17));
        collector.submitCustomGeometry(poses, RenderTypes.entityCutoutCull(SpikeRenderer.TEXTURE), (pose, buffer) -> {
            Facets.boulder(buffer, pose, light, 0.95, 5);
            for (int i = 0; i < 7; i++) {
                double up = Math.acos(1 - 2 * (i + 0.5) / 7), around = i * 2.4;
                Vec3 out = new Vec3(Math.sin(up) * Math.cos(around), Math.cos(up), Math.sin(up) * Math.sin(around));
                Facets.spike(buffer, pose, 0xF000F0, out.scale(0.5), out.scale(0.85 + 0.3 * Facets.dice(3, i)), 0.17, 6, i, 0.5F, true);
            }
        });
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
