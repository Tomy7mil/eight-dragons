package dragonelements.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/** Stones and crystals out of flat faces, each with its own light. */
final class Facets {
    private Facets() {
    }

    static double dice(int seed, int k) {
        double s = Math.sin(seed * 127.1 + k * 311.7) * 43758.5453;
        return s - Math.floor(s);
    }

    /** A flat face; the corners in the order in which they are seen from outside. */
    static void face(VertexConsumer buffer, PoseStack.Pose pose, int light, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1) {
        Vec3 normal = b.subtract(a).cross(d.subtract(a));
        if (normal.lengthSqr() < 1.0E-10) normal = c.subtract(b).cross(a.subtract(b));
        normal = normal.normalize();
        put(buffer, pose, light, a, normal, u0, v1);
        put(buffer, pose, light, b, normal, u1, v1);
        put(buffer, pose, light, c, normal, u1, v0);
        put(buffer, pose, light, d, normal, u0, v0);
    }

    private static void put(VertexConsumer buffer, PoseStack.Pose pose, int light, Vec3 p, Vec3 normal, float u, float v) {
        buffer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    /**
     * A spike with a shoulder and a sharp point.
     *
     * @param way    from its foot to its tip
     * @param radius of the foot
     * @param u      where its drawing starts in the texture, which is half as wide as the texture
     */
    static void spike(VertexConsumer buffer, PoseStack.Pose pose, int light, Vec3 foot, Vec3 way, double radius, int sides, int seed, float u, boolean crystal) {
        Vec3 up = way.normalize(), across = up.cross(Math.abs(up.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), other = across.cross(up);
        double shoulder = crystal ? 0.72 : 0.42;
        Vec3 tip = foot.add(way);
        for (int i = 0; i < sides; i++) {
            Vec3[] low = new Vec3[2], high = new Vec3[2];
            for (int k = 0; k < 2; k++) {
                int n = (i + k) % sides;
                double a = Math.PI * 2 * n / sides, rough = crystal ? 1 : 0.8 + 0.4 * dice(seed, n), rise = shoulder + (crystal ? 0.05 : 0.22) * (dice(seed, n + 20) - 0.5);
                Vec3 out = across.scale(Math.cos(a)).add(other.scale(Math.sin(a)));
                low[k] = foot.add(out.scale(radius * rough));
                high[k] = foot.add(way.scale(rise)).add(out.scale(radius * rough * (crystal ? 0.92 : 0.62)));
            }
            float u0 = u + 0.5F * i / sides, u1 = u + 0.5F * (i + 1) / sides;
            face(buffer, pose, light, low[1], low[0], high[0], high[1], u0, 0.45F, u1, 1);
            face(buffer, pose, light, high[1], high[0], tip, tip, u0, 0, u1, 0.45F);
        }
    }

    /** A rough boulder around the origin. */
    static void boulder(VertexConsumer buffer, PoseStack.Pose pose, int light, double radius, int seed) {
        int rings = 5, sides = 7;
        for (int ring = 0; ring < rings; ring++)
            for (int side = 0; side < sides; side++)
                face(buffer, pose, light, point(radius, ring + 1, side + 1, rings, sides, seed), point(radius, ring + 1, side, rings, sides, seed),
                        point(radius, ring, side, rings, sides, seed), point(radius, ring, side + 1, rings, sides, seed),
                        0.5F * side / sides, (float) ring / rings, 0.5F * (side + 1) / sides, (float) (ring + 1) / rings);
    }

    static Vec3 point(double radius, int ring, int side, int rings, int sides, int seed) {
        side %= sides;
        boolean pole = ring == 0 || ring == rings;
        double up = Math.PI * ring / rings, around = Math.PI * 2 * (side + (ring % 2) * 0.5) / sides, r = radius * (0.84 + 0.32 * dice(seed, pole ? ring * 50 : ring * 50 + side));
        return new Vec3(Math.sin(up) * Math.cos(around) * r, Math.cos(up) * r, Math.sin(up) * Math.sin(around) * r);
    }
}
