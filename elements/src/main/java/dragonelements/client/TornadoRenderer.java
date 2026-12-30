package dragonelements.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonelements.DragonElements;
import dragonelements.wind.TornadoEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Three funnels, one inside the other, that turn at different speeds and sway like a rope. */
public final class TornadoRenderer extends EntityRenderer<TornadoEntity, TornadoRenderer.State> {
    private static final Identifier TEXTURE = DragonElements.id("textures/entity/tornado.png");
    private static final int RINGS = 14, SIDES = 18;

    public TornadoRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(TornadoEntity entity, Frustum culler, double x, double y, double z, float partial) {
        return true;
    }

    @Override
    public void extractRenderState(TornadoEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        float age = entity.tickCount + partial;
        state.size = entity.size();
        state.grown = Math.clamp(Math.min(age / TornadoEntity.GROW, (entity.life() - age) / TornadoEntity.GROW), 0F, 1F);
        state.seed = entity.getId() % 17;
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.grown <= 0) return;
        for (int layer = 0; layer < 3; layer++) {
            float wide = 1.12F - layer * 0.3F, spin = state.ageInTicks * (0.035F + layer * 0.022F);
            int alpha = (int) (state.grown * (layer == 0 ? 150 : 210));
            collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(TEXTURE), (pose, buffer) -> {
                for (int ring = 0; ring < RINGS; ring++)
                    for (int side = 0; side < SIDES; side++) {
                        point(state, buffer, pose, ring, side, wide, spin, alpha);
                        point(state, buffer, pose, ring + 1, side, wide, spin, alpha);
                        point(state, buffer, pose, ring + 1, side + 1, wide, spin, alpha);
                        point(state, buffer, pose, ring, side + 1, wide, spin, alpha);
                    }
            });
        }
        super.submit(state, poses, collector, camera);
    }

    private static void point(State state, VertexConsumer buffer, PoseStack.Pose pose, int ring, int side, float wide, float spin, int alpha) {
        float up = (float) ring / RINGS, around = Mth.TWO_PI * side / SIDES, time = state.ageInTicks;
        float height = state.size * (0.35F + 0.65F * state.grown), r = TornadoEntity.funnel(state.size, up) * wide * state.grown + 0.04F;
        // fades into the air at the top
        float fade = up > 0.8F ? (1 - up) / 0.2F : 1;
        float x = Mth.cos(around) * r + Mth.sin(time * 0.13F + up * 3.2F + state.seed) * state.size * 0.09F * up, z = Mth.sin(around) * r + Mth.cos(time * 0.11F + up * 2.7F + state.seed) * state.size * 0.09F * up;
        buffer.addVertex(pose, x, up * height, z).setColor((int) (alpha * fade) << 24 | 0xFFFFFF).setUv((float) side / SIDES + spin + up * 0.5F, 1 - up * 1.4F - spin * 0.7F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0);
    }

    public static final class State extends EntityRenderState {
        private float size, grown;
        private int seed;
    }
}
