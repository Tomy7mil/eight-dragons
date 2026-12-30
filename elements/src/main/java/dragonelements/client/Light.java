package dragonelements.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonelements.DragonElements;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

/** Flat things made of arcane light: ribbons that turn to the eye, discs and glows. All coordinates are those of the pose. */
final class Light {
    static final Identifier GLOW = texture("arcane_glow"), DISC = texture("singularity_disc"), CORE = texture("singularity_core");
    static final Vec3 UP = new Vec3(0, 1, 0);

    private Light() {
    }

    static Identifier texture(String name) {
        return DragonElements.id("textures/entity/" + name + ".png");
    }

    static int white(float alpha) {
        return ARGB.white(Math.clamp(alpha, 0F, 1F));
    }

    /** @param bright what is left of the colour, from 0 to 1 */
    static int shade(int rgb, float bright, float alpha) {
        return ARGB.colorFromFloat(Math.clamp(alpha, 0F, 1F), (rgb >> 16 & 255) / 255F * bright, (rgb >> 8 & 255) / 255F * bright, (rgb & 255) / 255F * bright);
    }

    private static void put(VertexConsumer buffer, PoseStack.Pose pose, Vec3 p, float u, float v, int color) {
        buffer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0);
    }

    /** A ribbon from a to b that shows its wide side to the eye. */
    static void ribbon(VertexConsumer buffer, PoseStack.Pose pose, Vec3 eye, Vec3 a, Vec3 b, double wideA, double wideB, float v0, float v1, int color) {
        Vec3 way = b.subtract(a), side = way.cross(eye.subtract(a.add(b).scale(0.5)));
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
        // the face that is lit has to look at the eye: the game darkens the other one
        put(buffer, pose, a.add(side.scale(wideA)), 1, v0, color);
        put(buffer, pose, b.add(side.scale(wideB)), 1, v1, color);
        put(buffer, pose, b.subtract(side.scale(wideB)), 0, v1, color);
        put(buffer, pose, a.subtract(side.scale(wideA)), 0, v0, color);
    }

    /** A square around a point, across a direction, turned by an angle. */
    static void disc(VertexConsumer buffer, PoseStack.Pose pose, Vec3 eye, Vec3 at, Vec3 normal, double radius, double turn, int color) {
        Vec3 n = normal.dot(eye.subtract(at)) < 0 ? normal.normalize().scale(-1) : normal.normalize(), u = n.cross(Math.abs(n.y) > 0.9 ? new Vec3(1, 0, 0) : UP).normalize(), v = u.cross(n);
        Vec3 x = u.scale(Math.cos(turn)).add(v.scale(Math.sin(turn))).scale(radius), y = v.scale(Math.cos(turn)).subtract(u.scale(Math.sin(turn))).scale(radius);
        put(buffer, pose, at.subtract(x).subtract(y), 0, 0, color);
        put(buffer, pose, at.subtract(x).add(y), 0, 1, color);
        put(buffer, pose, at.add(x).add(y), 1, 1, color);
        put(buffer, pose, at.add(x).subtract(y), 1, 0, color);
    }

    static void sphere(VertexConsumer buffer, PoseStack.Pose pose, Vec3 at, double radius, int color) {
        int rings = 8, sides = 12;
        for (int ring = 0; ring < rings; ring++)
            for (int side = 0; side < sides; side++)
                for (int[] k : new int[][]{{0, 0}, {1, 0}, {1, 1}, {0, 1}}) {
                    double up = Math.PI * (ring + k[0]) / rings, around = Math.PI * 2 * (side + k[1]) / sides;
                    put(buffer, pose, at.add(Math.sin(up) * Math.cos(around) * radius, Math.cos(up) * radius, Math.sin(up) * Math.sin(around) * radius), (float) (side + k[1]) / sides, (float) (ring + k[0]) / rings, color);
                }
    }
}
