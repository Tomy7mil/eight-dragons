package dragonelements.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonelements.DragonElements;
import dragonelements.plant.BrambleEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Vines with thorns that twist around each other, shoot out of the ground and go back into it. */
public final class BrambleRenderer extends EntityRenderer<BrambleEntity, BrambleRenderer.State> {
    private static final Identifier TEXTURE = DragonElements.id("textures/entity/bramble.png");
    private static final int VINES = 5, STEPS = 9;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    public BrambleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BrambleEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        state.id = entity.getId();
        state.size = entity.size();
        state.age = entity.tickCount + partial - entity.delay();
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        float age = state.age, size = state.size;
        float grown = Math.clamp(age / 4, 0F, 1F), left = Math.clamp((BrambleEntity.LIFE - age) / 8, 0F, 1F);
        // it overshoots a little when it comes out
        float grow = (1 - (1 - grown) * (1 - grown)) * (1 + 0.18F * (float) Math.sin(Math.min(age, 10) / 10 * Math.PI)) * left * left;
        if (grow < 0.02F) return;
        int light = state.lightCoords, id = state.id;
        collector.submitCustomGeometry(poses, RenderTypes.entityCutoutCull(TEXTURE), (pose, buffer) -> {
            for (int i = 0; i < VINES; i++) vine(buffer, pose, light, size, grow, i, id * 1.7 + i * Math.PI * 2 / VINES, age);
        });
    }

    public static final class State extends EntityRenderState {
        private int id;
        private float size, age;
    }

    private static Vec3 point(double t, float size, float grow, int i, double turn, float age) {
        double tall = 1.9 - i % 3 * 0.35, a = turn + t * (i % 2 == 0 ? 2.1 : -1.7);
        double out = 0.10 + 0.20 * Math.sin(t * Math.PI) + 0.55 * Math.pow(t, 2.4) + Math.sin(age * 0.35 + i) * 0.03 * t;
        double curl = t > 0.8 ? (t - 0.8) * 1.2 : 0;
        return new Vec3(Math.cos(a) * out * size, (t * tall * grow - curl * grow) * size, Math.sin(a) * out * size);
    }

    private static void vine(VertexConsumer buffer, PoseStack.Pose pose, int light, float size, float grow, int i, double turn, float age) {
        Vec3 last = point(0, size, grow, i, turn, age);
        for (int s = 1; s <= STEPS; s++) {
            double t = s / (double) STEPS;
            Vec3 now = point(t, size, grow, i, turn, age), way = now.subtract(last);
            if (way.lengthSqr() < 1.0E-6) continue;
            way = way.normalize();
            Vec3 side = way.cross(Math.abs(way.y) > 0.95 ? new Vec3(1, 0, 0) : UP).normalize(), front = side.cross(way);
            double r0 = 0.105 * size * (1 - (t - 1.0 / STEPS) * 0.9), r1 = 0.105 * size * (1 - t * 0.9);
            for (int k = 0; k < 4; k++) {
                double a = k * Math.PI / 2, b = a + Math.PI / 2;
                Vec3 u = side.scale(Math.cos(a)).add(front.scale(Math.sin(a))), v = side.scale(Math.cos(b)).add(front.scale(Math.sin(b)));
                Vec3 normal = u.add(v).normalize();
                float v0 = s % 2 * 0.5F;
                both(buffer, pose, light, last.add(u.scale(r0)), last.add(v.scale(r0)), now.add(v.scale(r1)), now.add(u.scale(r1)), 0, v0 + 0.5F, 0.5F, v0, normal);
            }
            // a thorn on one side and a leaf on the other
            double a = s * 2.4 + i;
            Vec3 out = side.scale(Math.cos(a)).add(front.scale(Math.sin(a))), wide = way.scale(0.09 * size);
            Vec3 base = now.add(out.scale(r1 * 0.6)), tip = base.add(out.scale(0.27 * size)).add(way.scale(0.10 * size));
            both(buffer, pose, light, base.subtract(wide), base.add(wide), tip.add(wide), tip.subtract(wide), 0.5F, 0.5F, 0.75F, 0);
            both(buffer, pose, light, base.subtract(out.cross(way).scale(0.07 * size)), base.add(out.cross(way).scale(0.07 * size)),
                    tip.add(out.cross(way).scale(0.07 * size)), tip.subtract(out.cross(way).scale(0.07 * size)), 0.5F, 0.5F, 0.75F, 0);
            if ((s + i) % 3 == 0) {
                Vec3 leaf = out.scale(-0.42 * size).add(0, 0.12 * size, 0), across = way.cross(out).scale(0.17 * size);
                Vec3 from = now;
                both(buffer, pose, light, from.subtract(across), from.add(across), from.add(leaf).add(across), from.add(leaf).subtract(across), 0.5F, 1, 1, 0.5F);
            }
            last = now;
        }
    }

    /** A flat piece that is seen from both sides. */
    private static void both(VertexConsumer buffer, PoseStack.Pose pose, int light, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1) {
        both(buffer, pose, light, a, b, c, d, u0, v0, u1, v1, UP);
    }

    private static void both(VertexConsumer buffer, PoseStack.Pose pose, int light, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, Vec3 normal) {
        quad(buffer, pose, light, a, b, c, d, normal, u0, v0, u1, v1);
        quad(buffer, pose, light, b, a, d, c, normal, u1, v0, u0, v1);
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, int light, Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 normal, float u0, float v0, float u1, float v1) {
        put(buffer, pose, light, a, normal, u0, v0);
        put(buffer, pose, light, b, normal, u1, v0);
        put(buffer, pose, light, c, normal, u1, v1);
        put(buffer, pose, light, d, normal, u0, v1);
    }

    private static void put(VertexConsumer buffer, PoseStack.Pose pose, int light, Vec3 p, Vec3 normal, float u, float v) {
        buffer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
