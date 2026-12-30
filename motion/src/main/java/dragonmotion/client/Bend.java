package dragonmotion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import dragonmotion.anim.Rig;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Elbows, knees and waists for models that have none: while a bent part is drawn, everything on it (sleeves, armour, ornaments) is cut at the
 * height of the joint and the far piece is turned.
 */
public final class Bend {
    /** Added to {@link ModelPart}. */
    public interface Bendable {
        void dragonMotion$bend(float angle, float at, float longer);

        float dragonMotion$angle();

        float dragonMotion$at();

        /** How many times the near piece is drawn longer, away from the joint. */
        float dragonMotion$longer();

        /** @param limb as in {@link dragonmotion.anim.Rig} */
        void dragonMotion$shape(@Nullable Figure figure, int limb, boolean slim);

        @Nullable
        Figure dragonMotion$figure();

        int dragonMotion$limb();

        boolean dragonMotion$slim();
    }

    private static ModelPart owner;
    @Nullable
    private static Figure figure;
    private static int limb;
    private static boolean slim, sleeve;
    private static float at, cos, sin, midCos, midSin, stretch, longer;
    private static final Matrix4f LIMB = new Matrix4f(), INVERSE = new Matrix4f(), TO_LIMB = new Matrix4f();
    private static final Matrix3f NORMAL = new Matrix3f();

    private Bend() {
    }

    public static void set(ModelPart part, float angle, float at, float longer) {
        ((Bendable) (Object) part).dragonMotion$bend(angle, at, longer);
    }

    /** Gives a part the shape of a body until the model is posed again. */
    public static void shape(ModelPart part, @Nullable Figure figure, int limb, boolean slim) {
        ((Bendable) (Object) part).dragonMotion$shape(figure, limb, slim);
    }

    /** The whole model: its parts in the order of {@link dragonmotion.anim.Rig}. */
    public static void shape(net.minecraft.client.model.HumanoidModel<?> model, @Nullable Figure figure, boolean slim) {
        if (figure == null) return;
        shape(model.body, figure, Rig.BODY, slim);
        shape(model.rightArm, figure, Rig.RIGHT_ARM, slim);
        shape(model.leftArm, figure, Rig.LEFT_ARM, slim);
        shape(model.rightLeg, figure, Rig.RIGHT_LEG, slim);
        shape(model.leftLeg, figure, Rig.LEFT_LEG, slim);
        // arms hang from the shoulders, wherever they are
        model.rightArm.x -= figure.shoulders() * 0.8F;
        model.leftArm.x += figure.shoulders() * 0.8F;
    }

    public static void begin(ModelPart part, PoseStack.Pose pose) {
        if (owner != null) return;
        Bendable bendable = (Bendable) (Object) part;
        figure = bendable.dragonMotion$figure();
        limb = bendable.dragonMotion$limb();
        slim = bendable.dragonMotion$slim();
        sleeve = figure != null && figure.woman() && slim && (limb == Rig.RIGHT_ARM || limb == Rig.LEFT_ARM) && broad(part);
        float angle = ((Bendable) (Object) part).dragonMotion$angle();
        owner = part;
        longer = ((Bendable) (Object) part).dragonMotion$longer();
        at = ((Bendable) (Object) part).dragonMotion$at() / 16;
        cos = (float) Math.cos(angle);
        sin = (float) Math.sin(angle);
        midCos = (float) Math.cos(angle / 2);
        midSin = (float) Math.sin(angle / 2);
        stretch = Math.min(1.22F, 1 / midCos);
        LIMB.set(pose.pose());
        LIMB.invert(INVERSE);
        LIMB.normal(NORMAL);
    }

    /** Whether something is cut for arms of four pixels, as all armour is: the arms themselves, thin ones, are never that wide. */
    private static boolean broad(ModelPart arm) {
        return BROAD.computeIfAbsent(arm, part -> {
            float[] most = {0};
            // with what hangs on it, such as the sleeves of a robe
            PoseStack stack = new PoseStack();
            part.translateAndRotate(stack);
            Matrix4f back = new Matrix4f(stack.last().pose()).invert();
            part.visit(new PoseStack(), (pose, _, _, cube) -> {
                Matrix4f to = new Matrix4f(back).mul(pose.pose());
                for (ModelPart.Polygon side : cube.polygons) for (ModelPart.Vertex v : side.vertices()) most[0] = Math.max(most[0], Math.abs(to.transformPosition(V.set(v.worldX(), v.worldY(), v.worldZ())).x) * 16);
            });
            return most[0] > 2.7F;
        });
    }

    private static final Map<ModelPart, Boolean> BROAD = new java.util.WeakHashMap<>();

    public static void end(ModelPart part) {
        if (owner == part) owner = null;
    }

    public static boolean active() {
        return owner != null;
    }

    /** Moves a pose stack that stands at a part to the far side of its joint. */
    public static void follow(PoseStack stack, float angle, float at) {
        if (angle == 0) return;
        stack.translate(0, at / 16, 0);
        stack.rotate(new org.joml.Quaternionf().rotationX(angle));
        stack.translate(0, -at / 16, 0);
    }

    // x y z u v of up to six corners
    private static final float[][] IN = new float[4][5], NEAR = new float[6][5], FAR = new float[6][5];
    private static final Vector3f V = new Vector3f(), N = new Vector3f(), P = new Vector3f();

    public static void draw(List<ModelPart.Cube> cubes, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        boolean own = figure != null && pose.pose().equals(LIMB, 1.0E-5F);
        INVERSE.mul(pose.pose(), TO_LIMB);
        for (ModelPart.Cube cube : cubes)
            for (ModelPart.Polygon polygon : cube.polygons) {
                ModelPart.Vertex[] vertices = polygon.vertices();
                if (vertices.length != 4) continue;
                if (own) {
                    float[] all = SHAPED.computeIfAbsent(polygon, _ -> new HashMap<>()).computeIfAbsent(new Shape(figure, limb, slim, sleeve), shape -> cut(polygon, shape));
                    for (int i = 0; i < all.length; i += QUAD) {
                        float middle = 0;
                        for (int k = 0; k < 4; k++) {
                            System.arraycopy(all, i + k * 5, IN[k], 0, 5);
                            middle += IN[k][1] / 4;
                        }
                        N.set(all[i + 20], all[i + 21], all[i + 22]);
                        emit(IN, 4, middle > at, buffer, light, overlay, color);
                    }
                    continue;
                }
                TO_LIMB.transformDirection(N.set(polygon.normal())).normalize();
                if (figure != null) {
                    drape(vertices, buffer, light, overlay, color);
                    continue;
                }
                for (int i = 0; i < 4; i++) {
                    ModelPart.Vertex v = vertices[i];
                    put(IN[i], TO_LIMB.transformPosition(V.set(v.worldX(), v.worldY(), v.worldZ())), v.u(), v.v());
                }
                side(buffer, light, overlay, color);
            }
    }

    private static void put(float[] in, Vector3f at, float u, float v) {
        in[0] = at.x;
        in[1] = at.y;
        in[2] = at.z;
        in[3] = u;
        in[4] = v;
    }

    /** One side, or a piece of it, on whichever side of the joint it is. */
    private static void side(VertexConsumer buffer, int light, int overlay, int color) {
        float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
        for (float[] in : IN) {
            low = Math.min(low, in[1]);
            high = Math.max(high, in[1]);
        }
        if (high <= at + 1.0E-4F) emit(IN, 4, false, buffer, light, overlay, color);
        else if (low >= at - 1.0E-4F) emit(IN, 4, true, buffer, light, overlay, color);
        else {
            emit(NEAR, clip(NEAR, 1), false, buffer, light, overlay, color);
            emit(FAR, clip(FAR, -1), true, buffer, light, overlay, color);
        }
    }

    private static final Vector3f[] CORNERS = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
    private static final Vector3f FACE = new Vector3f(), E = new Vector3f(), F = new Vector3f();

    /** Plates and buckles that are fixed on a limb at an angle of their own: large ones are cut like the limb itself, or the body would come out through them. */
    private static void drape(ModelPart.Vertex[] v, VertexConsumer buffer, int light, int overlay, int color) {
        for (int i = 0; i < 4; i++) TO_LIMB.transformPosition(CORNERS[i].set(v[i].worldX(), v[i].worldY(), v[i].worldZ())).mul(16);
        FACE.set(N);
        float back = Float.MAX_VALUE, front = Float.MAX_VALUE, low = 0;
        for (Vector3f c : CORNERS) {
            back = Math.min(back, c.z);
            front = Math.min(front, -c.z);
            low = Math.max(low, c.y);
        }
        boolean hangs = limb == Rig.BODY && figure.woman() && Figure.hangs(Math.max(back, front), low);
        float piece = limb == Rig.BODY ? 1.8F : 3;
        int across = Math.clamp((int) Math.ceil(CORNERS[0].distance(CORNERS[1]) / piece), 1, 8), down = Math.clamp((int) Math.ceil(CORNERS[1].distance(CORNERS[2]) / piece), 1, 8);
        for (int j = 0; j < down; j++) for (int i = 0; i < across; i++) {
            for (int k = 0; k < 4; k++) {
                float s = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) across, t = (j + (k >= 2 ? 1 : 0)) / (float) down;
                float a = (1 - s) * (1 - t), b = s * (1 - t), c = s * t, d = (1 - s) * t;
                V.set(CORNERS[0]).mul(a).add(P.set(CORNERS[1]).mul(b)).add(P.set(CORNERS[2]).mul(c)).add(P.set(CORNERS[3]).mul(d));
                if (hangs) figure.hang(V);
                else figure.move(limb, slim, sleeve, V);
                put(IN[k], V.div(16), v[0].u() * a + v[1].u() * b + v[2].u() * c + v[3].u() * d, v[0].v() * a + v[1].v() * b + v[2].v() * c + v[3].v() * d);
            }
            E.set(IN[2][0] - IN[0][0], IN[2][1] - IN[0][1], IN[2][2] - IN[0][2]);
            F.set(IN[3][0] - IN[1][0], IN[3][1] - IN[1][1], IN[3][2] - IN[1][2]);
            N.set(FACE);
            E.cross(F);
            if (E.lengthSquared() > 1.0E-12F) {
                E.normalize();
                if (E.dot(FACE) < 0) E.negate();
                N.set(E.lerp(FACE, 0.35F)).normalize();
            }
            side(buffer, light, overlay, color);
        }
    }

    // ---- the shape of a body: cuts the sides of the limb into small pieces, once for every figure, and keeps them

    private record Shape(Figure figure, int limb, boolean slim, boolean sleeve) {
    }

    private static final int QUAD = 23;
    private static final Map<ModelPart.Polygon, Map<Shape, float[]>> SHAPED = new IdentityHashMap<>();

    /** The models of before are gone. */
    static void forget() {
        SHAPED.clear();
        BROAD.clear();
    }

    /** Where to cut a side that goes from a to b, in parts of it. */
    private static float[] cuts(float a, float b, float[] lines) {
        float[] out = new float[lines.length + 2];
        int n = 1;
        boolean up = b > a;
        for (int i = 0; i < lines.length; i++) {
            float t = (lines[up ? i : lines.length - 1 - i] - a) / (b - a);
            if (t > 0.02F && t < 0.98F) out[n++] = t;
        }
        out[n++] = 1;
        return Arrays.copyOf(out, n);
    }

    private static float[] cuts(ModelPart.Vertex a, ModelPart.Vertex b, int limb, boolean front) {
        if (Math.abs(a.y() - b.y()) > 2) return cuts(a.y(), b.y(), Figure.ROWS[limb]);
        return Math.abs(a.x() - b.x()) > 4.5F ? cuts(a.x(), b.x(), front ? Figure.FRONT : Figure.MIDDLE) : Math.abs(a.z() - b.z()) > 2 ? cuts(a.z(), b.z(), Figure.MIDDLE) : new float[]{0, 1};
    }

    /** x y z u v of the corners and the normal of each piece, in blocks. */
    private static float[] cut(ModelPart.Polygon polygon, Shape shape) {
        ModelPart.Vertex[] v = polygon.vertices();
        boolean ahead = polygon.normal().z() < -0.5F;
        float[] s = cuts(v[0], v[1], shape.limb, ahead), t = cuts(v[1], v[2], shape.limb, ahead);
        float[][][] grid = new float[t.length][s.length][];
        float back = Float.MAX_VALUE, front = Float.MAX_VALUE, low = 0;
        for (ModelPart.Vertex one : v) {
            back = Math.min(back, one.z());
            front = Math.min(front, -one.z());
            low = Math.max(low, one.y());
        }
        boolean hangs = shape.limb == Rig.BODY && shape.figure.woman() && Figure.hangs(Math.max(back, front), low);
        Vector3f p = new Vector3f();
        for (int j = 0; j < t.length; j++) for (int i = 0; i < s.length; i++) {
            float a = (1 - s[i]) * (1 - t[j]), b = s[i] * (1 - t[j]), c = s[i] * t[j], d = (1 - s[i]) * t[j];
            p.set(v[0].x() * a + v[1].x() * b + v[2].x() * c + v[3].x() * d, v[0].y() * a + v[1].y() * b + v[2].y() * c + v[3].y() * d, v[0].z() * a + v[1].z() * b + v[2].z() * c + v[3].z() * d);
            if (hangs) shape.figure.hang(p);
            else shape.figure.move(shape.limb, shape.slim, shape.sleeve, p);
            grid[j][i] = new float[]{p.x / 16, p.y / 16, p.z / 16, v[0].u() * a + v[1].u() * b + v[2].u() * c + v[3].u() * d, v[0].v() * a + v[1].v() * b + v[2].v() * c + v[3].v() * d};
        }
        float[] out = new float[(t.length - 1) * (s.length - 1) * QUAD];
        int n = 0;
        Vector3f e = new Vector3f(), f = new Vector3f();
        for (int j = 0; j + 1 < t.length; j++) for (int i = 0; i + 1 < s.length; i++) {
            float[][] corners = {grid[j][i], grid[j][i + 1], grid[j + 1][i + 1], grid[j + 1][i]};
            for (int k = 0; k < 4; k++) System.arraycopy(corners[k], 0, out, n + k * 5, 5);
            e.set(corners[2][0] - corners[0][0], corners[2][1] - corners[0][1], corners[2][2] - corners[0][2]);
            f.set(corners[3][0] - corners[1][0], corners[3][1] - corners[1][1], corners[3][2] - corners[1][2]);
            e.cross(f).normalize();
            if (e.dot(polygon.normal()) < 0) e.negate();
            // soft: half of the way back to the flat side
            e.lerp(new Vector3f(polygon.normal()), 0.35F).normalize();
            out[n + 20] = e.x;
            out[n + 21] = e.y;
            out[n + 22] = e.z;
            n += QUAD;
        }
        return out;
    }

    /** Keeps the part of the polygon on one side of the joint. */
    private static int clip(float[][] out, float side) {
        int n = 0;
        for (int i = 0; i < 4; i++) {
            float[] a = IN[i], b = IN[(i + 1) % 4];
            float da = (at - a[1]) * side, db = (at - b[1]) * side;
            if (da >= 0) System.arraycopy(a, 0, out[n++], 0, 5);
            if (da * db < 0) {
                float t = da / (da - db);
                for (int k = 0; k < 5; k++) out[n][k] = a[k] + (b[k] - a[k]) * t;
                out[n++][1] = at;
            }
        }
        return n;
    }

    private static void emit(float[][] corners, int n, boolean far, VertexConsumer buffer, int light, int overlay, int color) {
        if (n < 3) return;
        float ny = far ? N.y * cos - N.z * sin : N.y, nz = far ? N.y * sin + N.z * cos : N.z;
        NORMAL.transform(V.set(N.x, ny, nz)).normalize();
        float nx = V.x;
        ny = V.y;
        nz = V.z;
        for (int q = 1; q + 1 < n; q += 2)
            for (int k = 0; k < 4; k++) {
                float[] c = corners[k == 0 ? 0 : Math.min(q + k - 1, n - 1)];
                float y = c[1] - at, z = c[2];
                if (Math.abs(y) < 1.0E-4F) {    // on the joint: half the turn, so that both pieces meet
                    P.set(c[0], at - z * stretch * midSin, z * stretch * midCos);
                } else if (far) P.set(c[0], at + y * cos - z * sin, y * sin + z * cos);
                else P.set(c[0], at + y * longer, z);
                LIMB.transformPosition(P);
                buffer.addVertex(P.x, P.y, P.z, color, c[3], c[4], overlay, light, nx, ny, nz);
            }
    }
}
