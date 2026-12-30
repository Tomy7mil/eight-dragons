package com.iafenvoy.iceandfire.render.misc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;

/** Light without an edge, added to what is behind it: ribbons and balls that always look at the eye. For RenderTypes.lightning(). */
public final class Shine {
    /** Along the points, as wide as the two ends say, brightest in the middle and gone at the sides. */
    public static void ribbon(PoseStack.Pose pose, VertexConsumer buffer, Vec3[] at, Vec3 eye, float from, float to, float r, float g, float b, float a, float end) {
        Vec3 before = null;
        float lightBefore = 0;
        for (int i = 0; i < at.length; i++) {
            float t = (float) i / (at.length - 1), width = from + (to - from) * t, light = a + (end - a) * t;
            Vec3 way = at[Math.min(i + 1, at.length - 1)].subtract(at[Math.max(i - 1, 0)]);
            Vec3 side = way.cross(eye.subtract(at[i]));
            double n = side.length();
            side = n < 1e-6 ? new Vec3(0, width, 0) : side.scale(width / n);
            if (before != null) {
                corner(pose, buffer, at[i - 1].add(before), r, g, b, 0);
                corner(pose, buffer, at[i].add(side), r, g, b, 0);
                corner(pose, buffer, at[i], r, g, b, light);
                corner(pose, buffer, at[i - 1], r, g, b, lightBefore);
                corner(pose, buffer, at[i - 1], r, g, b, lightBefore);
                corner(pose, buffer, at[i], r, g, b, light);
                corner(pose, buffer, at[i].subtract(side), r, g, b, 0);
                corner(pose, buffer, at[i - 1].subtract(before), r, g, b, 0);
            }
            before = side;
            lightBefore = light;
        }
    }

    /** Light that falls on the floor, seen from above. */
    public static void pool(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, float radius, float r, float g, float b, float a) {
        if (a > 0) disc(pose, buffer, at, new Vec3(1, 0, 0), new Vec3(0, 0, -1), radius, r, g, b, a);
    }

    /** A ball of light, moved a little towards the eye so that the ground does not cut it in half. */
    public static void ball(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, Vec3 eye, float radius, float r, float g, float b, float a) {
        Vec3 look = eye.subtract(at);
        double far = look.length();
        if (far < 0.2 || a <= 0) return;
        look = look.scale(1 / far);
        at = at.add(look.scale(Math.min(radius * 0.8, far * 0.5)));
        Vec3 right = (Math.abs(look.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).cross(look).normalize(), up = look.cross(right);
        disc(pose, buffer, at, right, up, radius, r, g, b, a);
    }

    private static void disc(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, Vec3 right, Vec3 up, float radius, float r, float g, float b, float a) {
        int parts = 16;
        for (int ring = 0; ring < 2; ring++) {
            // bright within, and then a long way out to nothing
            double in = ring == 0 ? 0 : 0.42, out = ring == 0 ? 0.42 : 1;
            float light = ring == 0 ? a : a * 0.34F, dim = ring == 0 ? a * 0.34F : 0;
            for (int i = 0; i < parts; i++) {
                double u = Math.PI * 2 * i / parts, v = Math.PI * 2 * (i + 1) / parts;
                Vec3 p = right.scale(Math.cos(u)).add(up.scale(Math.sin(u))), q = right.scale(Math.cos(v)).add(up.scale(Math.sin(v)));
                corner(pose, buffer, at.add(p.scale(radius * in)), r, g, b, light);
                corner(pose, buffer, at.add(p.scale(radius * out)), r, g, b, dim);
                corner(pose, buffer, at.add(q.scale(radius * out)), r, g, b, dim);
                corner(pose, buffer, at.add(q.scale(radius * in)), r, g, b, light);
            }
        }
    }

    static void corner(PoseStack.Pose pose, VertexConsumer buffer, Vec3 p, float r, float g, float b, float a) {
        buffer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, Math.clamp(a, 0, 1));
    }

    private Shine() {
    }
}
