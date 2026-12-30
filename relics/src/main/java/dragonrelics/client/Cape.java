package dragonrelics.client;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonrelics.DragonRelics;
import dragonrelics.Relic;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Map;

/**
 * Cloth that hangs from the shoulders of somebody: a net of points kept together by threads, moved by weight, wind and what the wearer does.
 * It lives in the space of the body (pixels, y down, back is +z), so it looks right wherever the body is drawn.
 */
final class Cape {
    private static final int WIDE = 7, LONG = 12;
    private static final float TOP = 9.6F, BOTTOM = 15F, LENGTH = 18.5F, STEP = LENGTH / (LONG - 1), BACK = 2.35F;
    private static final Map<LivingEntity, Cape> ALL = new MapMaker().weakKeys().makeMap();

    private final Vector3f[][] now = new Vector3f[LONG][WIDE], before = new Vector3f[LONG][WIDE], shown = new Vector3f[LONG][WIDE];
    private final LivingEntity wearer;
    private float yaw;
    private Vec3 at;
    private int seen;

    private Cape(LivingEntity wearer) {
        this.wearer = wearer;
        this.yaw = wearer.yBodyRot;
        this.at = wearer.position();
        for (int i = 0; i < LONG; i++) for (int j = 0; j < WIDE; j++) {
            this.now[i][j] = pin(j).add(j == WIDE / 2 ? 0 : width(i, j) - width(0, j), i * STEP, i * 0.12F);
            this.before[i][j] = new Vector3f(this.now[i][j]);
            this.shown[i][j] = new Vector3f(this.now[i][j]);
        }
        for (int i = 0; i < 40; i++) this.step(new Vector3f(), new Vector3f(0, 1.1F, 0.05F), 0);
    }

    static Cape of(LivingEntity wearer, HumanoidRenderState state) {
        Cape cape = ALL.computeIfAbsent(wearer, Cape::new);
        cape.seen = 40;
        return cape;
    }

    static void tickAll() {
        ALL.values().removeIf(c -> --c.seen < 0 || c.wearer.isRemoved());
        ALL.values().forEach(Cape::tick);
    }

    private static float width(int row, int column) {
        return (column / (WIDE - 1F) - 0.5F) * Mth.lerp(row / (LONG - 1F), TOP, BOTTOM);
    }

    private static Vector3f pin(int column) {
        float x = width(0, column);
        // bent around the shoulders
        return new Vector3f(x, 0.1F + Math.abs(x) * 0.03F, BACK - x * x * 0.018F);
    }

    private void tick() {
        Vec3 moved = this.wearer.position().subtract(this.at);
        float turned = Mth.wrapDegrees(this.wearer.yBodyRot - this.yaw) * Mth.DEG_TO_RAD;
        this.at = this.wearer.position();
        this.yaw = this.wearer.yBodyRot;
        if (moved.lengthSqr() > 16) moved = Vec3.ZERO;
        double r = this.yaw * Mth.DEG_TO_RAD;
        // what goes forwards in the world goes to -z in the body, up is -y
        float ahead = (float) (-Math.sin(r) * moved.x + Math.cos(r) * moved.z), aside = (float) (-Math.cos(r) * moved.x - Math.sin(r) * moved.z);
        Vector3f pull = new Vector3f(aside, (float) -moved.y, -ahead).mul(16), weight = new Vector3f(0, 1.05F, 0.02F);
        boolean lying = this.wearer.isVisuallySwimming() || this.wearer.isFallFlying();
        if (lying) {
            pull.set(0, (float) -moved.length() * 16, 0);
            weight.set(0, 0.35F, -0.3F);
        } else if (this.wearer.isCrouching()) weight.set(0, 0.92F, -0.4F);
        if (this.wearer.isInWater()) weight.mul(0.35F);
        float wind = Mth.sin(this.wearer.tickCount * 0.09F) * 0.5F + Mth.sin(this.wearer.tickCount * 0.23F + 1) * 0.3F;
        weight.z += 0.05F + wind * (this.wearer.level().canSeeSky(this.wearer.blockPosition()) ? 0.07F : 0.02F);
        // everything stays where it was in the world for a moment: that is what makes it wave
        Vector3f drag = pull.mul(-0.62F, -0.55F, -0.62F);
        this.turn(turned * 0.7F);
        this.step(drag, weight, lying ? 0 : 1.4F * Math.min(1, this.wearer.walkAnimation.speed()) * Math.abs(Mth.cos(this.wearer.walkAnimation.position() * 0.6662F)));
    }

    private void turn(float angle) {
        if (Math.abs(angle) < 1.0E-3F) return;
        float limit = Math.clamp(angle, -0.6F, 0.6F);
        for (int i = 1; i < LONG; i++) for (int j = 0; j < WIDE; j++) this.now[i][j].rotateY(-limit * i / LONG);
    }

    /** @param leg angle of the leg that is behind, which pushes the cloth */
    private void step(Vector3f drag, Vector3f weight, float leg) {
        Vector3f last = new Vector3f();
        for (int i = 0; i < LONG; i++) for (int j = 0; j < WIDE; j++) {
            Vector3f p = this.now[i][j];
            last.set(p);
            if (i > 0) {
                float loose = Math.min(1, i / 3F);
                p.x += (p.x - this.before[i][j].x) * 0.86F + (drag.x * loose + weight.x) * 0.55F;
                p.y += (p.y - this.before[i][j].y) * 0.86F + (drag.y * loose + weight.y) * 0.55F;
                p.z += (p.z - this.before[i][j].z) * 0.86F + (drag.z * loose + weight.z) * 0.55F;
            }
            this.before[i][j].set(last);
        }
        for (int round = 0; round < 6; round++) {
            for (int j = 0; j < WIDE; j++) this.now[0][j].set(pin(j));
            for (int i = 1; i < LONG; i++) for (int j = 0; j < WIDE; j++) {
                hold(this.now[i - 1][j], this.now[i][j], STEP, i == 1 ? 0 : 0.5F);
                if (j > 0) hold(this.now[i][j - 1], this.now[i][j], width(i, j) - width(i, j - 1), 0.5F);
                if (i > 1) hold(this.now[i - 2][j], this.now[i][j], STEP * 2 * 0.96F, i == 2 ? 0 : 0.3F);
            }
            for (int i = 1; i < LONG; i++) for (int j = 0; j < WIDE; j++) {
                Vector3f p = this.now[i][j];
                float body = p.y < 12 ? BACK : 2.2F + Mth.sin(leg) * Math.min(12, p.y - 12) * 0.75F;
                p.z = Math.max(p.z, body - Math.max(0, Math.abs(p.x) - 5) * 0.5F);
            }
        }
    }

    /** A thread: brings two points to their distance. */
    private static void hold(Vector3f a, Vector3f b, float length, float share) {
        float x = b.x - a.x, y = b.y - a.y, z = b.z - a.z, d = Mth.sqrt(x * x + y * y + z * z);
        if (d < 1.0E-4F) return;
        float f = (d - length) / d;
        a.add(x * f * share, y * f * share, z * f * share);
        b.sub(x * f * (1 - share), y * f * (1 - share), z * f * (1 - share));
    }

    void submit(Relic relic, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean armor, float partial) {
        for (int i = 0; i < LONG; i++) for (int j = 0; j < WIDE; j++) {
            this.before[i][j].lerp(this.now[i][j], partial, this.shown[i][j]);
            if (armor) this.shown[i][j].z += 1.1F;
        }
        pose.pushPose();
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        Vector3f[][] points = new Vector3f[LONG][WIDE];
        for (int i = 0; i < LONG; i++) for (int j = 0; j < WIDE; j++) points[i][j] = new Vector3f(this.shown[i][j]);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(DragonRelics.id("textures/worn/" + relic.id + ".png")), (p, buffer) -> draw(p, buffer, points, light, overlay));
        pose.popPose();
    }

    private static void draw(PoseStack.Pose pose, VertexConsumer buffer, Vector3f[][] points, int light, int overlay) {
        Vector3f[][] normals = new Vector3f[LONG][WIDE];
        for (int i = 0; i < LONG; i++) for (int j = 0; j < WIDE; j++) {
            Vector3f down = new Vector3f(points[Math.min(LONG - 1, i + 1)][j]).sub(points[Math.max(0, i - 1)][j]), across = new Vector3f(points[i][Math.min(WIDE - 1, j + 1)]).sub(points[i][Math.max(0, j - 1)]);
            normals[i][j] = across.cross(down).normalize();
        }
        // the outside is the left half of the texture, the lining the right one, a bit closer to the body
        for (int side = 0; side < 2; side++) for (int i = 0; i + 1 < LONG; i++) for (int j = 0; j + 1 < WIDE; j++)
            for (int k = 0; k < 4; k++) {
                int row = k >= 2 ? i + 1 : i, column = (k == 1 || k == 2) == (side == 0) ? j + 1 : j;
                Vector3f v = points[row][column], n = normals[row][column];
                float in = side == 0 ? 0.12F : -0.12F, u = column / (WIDE - 1F) * 0.5F + side * 0.5F, turn = side == 0 ? 1 : -1;
                buffer.addVertex(pose, v.x + n.x * in, v.y + n.y * in, v.z + n.z * in).setColor(-1).setUv(Math.clamp(u, 0.004F + side * 0.5F, 0.496F + side * 0.5F), row / (LONG - 1F)).setOverlay(overlay).setLight(light)
                        .setNormal(pose, n.x * turn, n.y * turn, n.z * turn);
            }
    }
}
