package dragonelements.client;

import com.iafenvoy.iceandfire.render.entity.LegacyEntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dragonelements.DragonElements;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/** The charge of a dragon: two spheres, one inside the other, that turn in opposite directions. */
public final class OrbRenderer<T extends Entity> extends EntityRenderer<T, LegacyEntityRenderState<T>> {
    private static final int RINGS = 8, SIDES = 14;

    private final Identifier inner, outer;
    private final int color;

    /** @param color tint and opacity of the outer sphere */
    public OrbRenderer(EntityRendererProvider.Context context, String inner, String outer, int color) {
        super(context);
        this.inner = DragonElements.id("textures/entity/" + inner + ".png");
        this.outer = DragonElements.id("textures/entity/" + outer + ".png");
        this.color = color;
    }

    @Override
    public LegacyEntityRenderState<T> createRenderState() {
        return new LegacyEntityRenderState<>();
    }

    @Override
    public void submit(LegacyEntityRenderState<T> state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        float age = state.ageInTicks;
        this.sphere(poses, collector, this.inner, 0.55F, age * 14, 0xFFFFFFFF);
        this.sphere(poses, collector, this.outer, 0.95F + (float) Math.sin(age * 0.6F) * 0.06F, -age * 9, this.color);
        super.submit(state, poses, collector, camera);
    }

    private void sphere(PoseStack poses, SubmitNodeCollector collector, Identifier texture, float radius, float turn, int color) {
        poses.pushPose();
        poses.translate(0, 0.45F, 0);
        poses.rotate(Axis.YP.rotationDegrees(turn));
        poses.rotate(Axis.XP.rotationDegrees(turn * 0.6F));
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(texture), (pose, buffer) -> {
            for (int ring = 0; ring < RINGS; ring++)
                for (int side = 0; side < SIDES; side++) {
                    point(buffer, pose, radius, ring, side, color);
                    point(buffer, pose, radius, ring + 1, side, color);
                    point(buffer, pose, radius, ring + 1, side + 1, color);
                    point(buffer, pose, radius, ring, side + 1, color);
                }
        });
        poses.popPose();
    }

    private static void point(VertexConsumer buffer, PoseStack.Pose pose, float radius, int ring, int side, int color) {
        double up = Math.PI * ring / RINGS, around = Math.PI * 2 * side / SIDES;
        float x = (float) (Math.sin(up) * Math.cos(around)), y = (float) Math.cos(up), z = (float) (Math.sin(up) * Math.sin(around));
        buffer.addVertex(pose, x * radius, y * radius, z * radius).setColor(color).setUv(2F * side / SIDES, (float) ring / RINGS)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, x, y, z);
    }
}
