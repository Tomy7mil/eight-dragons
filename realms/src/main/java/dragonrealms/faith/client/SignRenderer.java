package dragonrealms.faith.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dragonrealms.faith.mob.Sign;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The powers of the faiths, painted with light: circles and stars on the floor, pillars, walls, chains of fire. */
final class SignRenderer extends EntityRenderer<Sign, SignRenderer.State> {
    static final class State extends EntityRenderState {
        Sign.Kind kind = Sign.Kind.PRAYER;
        int color;
        float radius, age, strength, before, after;
        /** from the sign to both ends of a chain */
        Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    }

    private static final RenderType SEAL = Lights.paint("seal"), STAR = Lights.paint("star"), RUNE = Lights.paint("rune"), BEAM = Lights.paint("beam"), CORE = Lights.light("beam"), WALL = Lights.paint("wall"), CHAIN = Lights.paint("chain"), GLOW = Lights.light("glow");

    SignRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Sign sign, State state, float partial) {
        super.extractRenderState(sign, state, partial);
        state.kind = sign.kind();
        state.color = sign.color() & 0xFFFFFF;
        state.radius = sign.radius();
        state.age = sign.tickCount + partial;
        state.strength = sign.strength(partial);
        // how close the blow is, from 0 to 1, and how many ticks ago it fell
        state.before = sign.delay() <= 0 ? 1 : Math.clamp(state.age / sign.delay(), 0, 1);
        state.after = state.age - sign.delay();
        Entity from = sign.from(), to = sign.held();
        if (state.kind != Sign.Kind.CHAIN || from == null || to == null) return;
        Vec3 here = sign.getPosition(partial), side = Vec3.directionFromRotation(0, Mth.rotLerp(partial, from.yRotO, from.getYRot()) - 90);
        state.from = from.getPosition(partial).add(0, from.getBbHeight() * 0.62, 0).add(side.scale(from.getBbWidth() * 0.5)).subtract(here);
        state.to = to.getPosition(partial).add(0, to.getBbHeight() * 0.55, 0).subtract(here);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        float a = s.strength;
        switch (s.kind) {
            case JUDGEMENT -> {
                boolean fallen = s.after >= 0;
                disc(pose, collector, SEAL, s.radius * (fallen ? 1.08F : 0.5F + 0.5F * s.before), s.age * 2.4F, s.color, a * (fallen ? 1 : 0.45F + 0.45F * s.before), 0.03F);
                if (!fallen) beam(pose, collector, s.radius * 0.12F, 14, s.age * 6, 0xFFF6CC, a * 0.5F * s.before);
                else {
                    float k = Math.clamp(1 - s.after / 18, 0, 1), grow = Math.min(1, s.after / 2.5F + 0.4F);
                    beam(pose, collector, s.radius * 0.86F * grow, 18, s.age * 3, 0xFFC85A, k * 0.5F);
                    beam(pose, collector, s.radius * 0.5F * grow, 20, -s.age * 5, 0xFFE89A, k * 0.65F);
                    beam(pose, collector, s.radius * 0.2F * grow, 22, s.age * 8, 0xFFFFFF, k * 0.35F);
                    disc(pose, collector, GLOW, s.radius * (1 + s.after * 0.09F), 0, 0xFFD070, k * 0.45F, 0.06F);
                }
            }
            case VOW -> {
                float pop = 1 - (float) Math.pow(1 - Math.min(1, s.age / 9), 3);
                disc(pose, collector, SEAL, s.radius * pop, s.age * 1.1F, s.color, a, 0.03F);
                wall(pose, collector, s.radius * 0.97F * pop, 2.6F * pop, s.age * 0.8F, 0xFFD070, a * 0.42F);
                wall(pose, collector, s.radius * 0.9F * pop, 1.5F * pop, -s.age * 1.4F, 0xFFF2C0, a * 0.3F);
            }
            case PRAYER -> {
                for (int i = 0; i < 3; i++) {
                    float t = (s.age / 26 + i / 3F) % 1;
                    disc(pose, collector, SEAL, s.radius * (1 - t * 0.35F), s.age * (i % 2 == 0 ? 1.6F : -1.2F), s.color, a * (1 - t) * (s.radius > 3 ? 0.55F : 0.8F), 0.03F + t * (s.radius > 3 ? 0.9F : 2.1F));
                }
                if (s.radius <= 3) beam(pose, collector, s.radius * 0.5F, 4.5F, s.age * 2, 0xFFE89A, a * 0.2F);
            }
            case PENTAGRAM -> {
                boolean on = s.after >= 0;
                float pulse = 0.85F + 0.15F * Mth.sin(s.age * 0.5F);
                disc(pose, collector, STAR, s.radius * 1.04F, on ? s.age * 0.5F : -90 * (1 - s.before), s.color, a * (on ? pulse : 0.3F + 0.5F * s.before), 0.03F);
                if (on) {
                    float k = Math.clamp(1 - s.after / 14, 0, 1);
                    disc(pose, collector, STAR, s.radius * 0.98F, s.age * 0.5F, 0xFFB050, a * pulse * 0.6F, 0.05F);
                    disc(pose, collector, GLOW, s.radius * 1.2F, 0, 0xFF3A0A, a * (0.25F + 0.35F * k), 0.04F);
                    wall(pose, collector, s.radius * 0.98F, 0.7F + 2.8F * k, s.age * 1.5F, 0xFF3A14, a * (0.4F + 0.45F * k));
                    if (k > 0) beam(pose, collector, s.radius * 0.6F, 7 * (0.4F + k), s.age * 4, 0xFF6A20, k * 0.65F);
                    if (k > 0) beam(pose, collector, s.radius * 0.3F, 5 * (0.4F + k), -s.age * 6, 0xFFC050, k * 0.75F);
                }
            }
            case CURSE -> {
                disc(pose, collector, STAR, s.radius, s.age * 2, s.color, a * 0.9F, 0.04F);
                disc(pose, collector, STAR, s.radius * 0.55F, -s.age * 4, s.color, a * 0.7F, 2.1F + 0.1F * Mth.sin(s.age * 0.12F));
            }
            case RUNE -> {
                boolean on = s.after >= 0;
                float k = on ? Math.clamp(1 - s.after / 16, 0, 1) : 0;
                disc(pose, collector, RUNE, s.radius * (on ? 1.05F : 0.4F + 0.6F * s.before), s.age * 1.5F, s.color, a * (on ? 1 : 0.4F + 0.5F * s.before), 0.03F);
                disc(pose, collector, RUNE, s.radius * 0.55F, -s.age * 2.5F, s.color, a * 0.8F, 0.05F);
                if (k > 0) {
                    wall(pose, collector, s.radius * (0.4F + 0.6F * (1 - k)), 2.2F * k, s.age * 2, s.color, k * 0.8F);
                    disc(pose, collector, GLOW, s.radius * 1.1F, 0, s.color, k * 0.7F, 0.06F);
                }
            }
            case CHAIN -> {
                float grown = Math.min(1, s.age / 4);
                Vec3 end = s.from.add(s.to.subtract(s.from).scale(grown));
                chain(pose, collector, s.from, end, camera, s.age, a);
            }
        }
        pose.popPose();
        super.submit(s, pose, collector, camera);
    }

    // ---- shapes of light, all of them seen from both sides

    private static void disc(PoseStack pose, SubmitNodeCollector collector, RenderType texture, float r, float turn, int color, float alpha, float y) {
        if (alpha <= 0.01F || r <= 0) return;
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.rotate(Axis.YP.rotationDegrees(turn));
        collector.submitCustomGeometry(pose, texture, (p, b) -> {
            both(p, b, color, alpha, -r, 0, -r, 0, 0, -r, 0, r, 0, 1, r, 0, r, 1, 1, r, 0, -r, 1, 0);
        });
        pose.popPose();
    }

    /** a pillar of eight sides that fades at the top */
    private static void beam(PoseStack pose, SubmitNodeCollector collector, float r, float high, float turn, int color, float alpha) {
        if (alpha <= 0.01F || r <= 0) return;
        ring(pose, collector, color == 0xFFFFFF ? CORE : BEAM, r, high, turn, color, alpha, 8, 1);
    }

    private static void wall(PoseStack pose, SubmitNodeCollector collector, float r, float high, float turn, int color, float alpha) {
        if (alpha <= 0.01F || r <= 0) return;
        ring(pose, collector, WALL, r, high, turn, color, alpha, 24, Math.max(2, Math.round(r * 2)));
    }

    private static void ring(PoseStack pose, SubmitNodeCollector collector, RenderType texture, float r, float high, float turn, int color, float alpha, int sides, int times) {
        pose.pushPose();
        pose.rotate(Axis.YP.rotationDegrees(turn));
        collector.submitCustomGeometry(pose, texture, (p, b) -> {
            for (int i = 0; i < sides; i++) {
                double q0 = i * Math.PI * 2 / sides, q1 = (i + 1) * Math.PI * 2 / sides;
                float x0 = (float) Math.cos(q0) * r, z0 = (float) Math.sin(q0) * r, x1 = (float) Math.cos(q1) * r, z1 = (float) Math.sin(q1) * r, u0 = (float) i * times / sides % 1, u1 = u0 + (float) times / sides;
                both(p, b, color, alpha, x0, 0, z0, u0, 1, x1, 0, z1, u1, 1, x1, high, z1, u1, 0, x0, high, z0, u0, 0);
            }
        });
        pose.popPose();
    }

    /** links from one point to another, that hang a little and look to the camera */
    private static void chain(PoseStack pose, SubmitNodeCollector collector, Vec3 from, Vec3 to, CameraRenderState camera, float age, float alpha) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        if (length < 0.2) return;
        Vec3 side = way.cross(new Vec3(camera.orientation.transform(new org.joml.Vector3f(0, 0, 1)))).normalize().scale(0.16);
        int parts = Math.max(2, (int) (length * 1.5));
        collector.submitCustomGeometry(pose, CHAIN, (p, b) -> {
            Vec3 last = from;
            for (int i = 1; i <= parts; i++) {
                double t = (double) i / parts;
                Vec3 at = from.add(way.scale(t)).add(0, -Math.sin(t * Math.PI) * 0.25 + Math.sin(t * 9 + age * 0.9) * 0.05, 0);
                float v = (float) (length * 1.4 / parts);
                both(p, b, 0xFFFFFF, alpha, (float) (last.x - side.x), (float) (last.y - side.y), (float) (last.z - side.z), 0, 0, (float) (last.x + side.x), (float) (last.y + side.y), (float) (last.z + side.z), 1, 0,
                        (float) (at.x + side.x), (float) (at.y + side.y), (float) (at.z + side.z), 1, Math.min(1, v), (float) (at.x - side.x), (float) (at.y - side.y), (float) (at.z - side.z), 0, Math.min(1, v));
                last = at;
            }
        });
    }

    /** a quad and its back; five numbers for each corner: place and texture */
    private static void both(PoseStack.Pose p, VertexConsumer b, int color, float alpha, float... v) {
        for (int i = 0; i < 4; i++) vertex(p, b, v, i * 5, color, alpha);
        for (int i = 3; i >= 0; i--) vertex(p, b, v, i * 5, color, alpha);
    }

    private static void vertex(PoseStack.Pose p, VertexConsumer b, float[] v, int o, int color, float alpha) {
        b.addVertex(p, v[o], v[o + 1], v[o + 2]).setColor((int) (Math.min(1, alpha) * 255) << 24 | color).setUv(v[o + 3], v[o + 4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
    }

    @Override
    protected AABB getBoundingBoxForCulling(Sign sign, float partial) {
        return sign.kind() == Sign.Kind.CHAIN ? sign.getBoundingBox().inflate(24) : sign.getBoundingBox().inflate(sign.radius() + 0.5, 1, sign.radius() + 0.5).expandTowards(0, 14, 0);
    }
}
