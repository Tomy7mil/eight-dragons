package dragonlegends.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the dragon of the End as the arcane dragon that it is. */
final class EndDragonRenderer extends EntityRenderer<EnderDragon, EndDragonRenderer.State> {
    static final class State extends EntityRenderState {
        @Nullable EntityRenderState body;
        @Nullable Vec3 beam;
        Vec3 shift = Vec3.ZERO;
        float dying;
    }

    private final EntityRenderDispatcher all;

    EndDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.all = context.getEntityRenderDispatcher();
        this.shadowRadius = 4;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EnderDragon dragon, State state, float partial) {
        super.extractRenderState(dragon, state, partial);
        EndDouble body = EndDouble.of(dragon);
        state.dying = dragon.dragonDeathTime > 0 ? dragon.dragonDeathTime + partial : 0;
        body.fades(state.dying == 0 ? 1 : glow(state.dying / 200));
        state.shift = body.getPosition(partial).subtract(dragon.getPosition(partial));
        state.body = this.all.getRenderer(body).createRenderState(body, partial);
        // its body can always be told from the black sky
        state.body.lightCoords = LightCoordsUtil.withBlock(state.lightCoords, Math.max(LightCoordsUtil.block(state.lightCoords), 13));
        EndCrystal crystal = dragon.nearestCrystal;
        state.beam = crystal == null ? null : crystal.getPosition(partial).add(0, 0.4 + 0.3 * Math.sin((crystal.time + partial) * 0.2), 0).subtract(dragon.getPosition(partial));
    }

    /** How much of its light is still there: it flares up once more and then goes out. */
    private static float glow(float gone) {
        return Posing.smooth(gone / 0.25F) * (1 - Posing.smooth((gone - 0.72F) / 0.24F));
    }

    @Override
    protected boolean affectedByCulling(EnderDragon dragon) {
        return false;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.body != null) {
            pose.pushPose();
            pose.translate(state.shift.x, state.shift.y, state.shift.z);
            ((EntityRenderer<?, EntityRenderState>) this.all.getRenderer(state.body)).submit(state.body, pose, collector, camera);
            pose.popPose();
        }
        if (state.dying > 0) this.rays(state, pose, collector, state.dying / 200);
        if (state.beam != null) EnderDragonRenderer.submitCrystalBeams((float) state.beam.x, (float) state.beam.y, (float) state.beam.z, state.ageInTicks, pose, collector, state.lightCoords);
        super.submit(state, pose, collector, camera);
    }

    /** Light that breaks out of it in the end, and leaves it. */
    private void rays(State state, PoseStack pose, SubmitNodeCollector collector, float gone) {
        float light = glow(gone);
        int n = Math.round(light * 30);
        if (n == 0) return;
        pose.pushPose();
        pose.translate(state.shift.x, state.shift.y + 2.6, state.shift.z);
        collector.submitCustomGeometry(pose, RenderTypes.dragonRays(), (at, out) -> {
            java.util.Random dice = new java.util.Random(4711);
            int core = ARGB.colorFromFloat(0.85F * light, 0.95F, 0.86F, 1), edge = 0x00A040FF;
            org.joml.Vector3f a = new org.joml.Vector3f(), b = new org.joml.Vector3f(), c = new org.joml.Vector3f(), zero = new org.joml.Vector3f();
            org.joml.Quaternionf turn = new org.joml.Quaternionf();
            for (int i = 0; i < n; i++) {
                turn.rotationXYZ(dice.nextFloat() * Mth.TWO_PI, dice.nextFloat() * Mth.TWO_PI, dice.nextFloat() * Mth.TWO_PI + gone * Mth.HALF_PI);
                float length = (7 + dice.nextFloat() * 22) * (0.4F + 0.6F * light), wide = (1 + dice.nextFloat() * 2.2F) * (0.4F + 0.6F * light);
                a.set(-0.87F * wide, length, -0.5F * wide).rotate(turn);
                b.set(0.87F * wide, length, -0.5F * wide).rotate(turn);
                c.set(0, length, wide).rotate(turn);
                org.joml.Vector3f[] ends = {a, b, c};
                for (int k = 0; k < 3; k++) {
                    out.addVertex(at, zero).setColor(core);
                    out.addVertex(at, ends[k]).setColor(edge);
                    out.addVertex(at, ends[(k + 1) % 3]).setColor(edge);
                }
            }
        });
        pose.popPose();
    }
}
