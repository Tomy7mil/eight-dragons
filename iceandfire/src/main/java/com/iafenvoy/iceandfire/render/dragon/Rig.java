package com.iafenvoy.iceandfire.render.dragon;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * The skeleton that all dragons share, as numbers: the poses drawn by artists, forward and inverse kinematics.
 * Angles are degrees in the order of Tabula (z, then y, then x), lengths are units of the model, y points down and the
 * head looks to -z.
 */
public final class Rig {
    static final int BODY = 0, HIPS = 1, TAIL = 2, CLUB = 7, NECK1 = 8, NECK2 = 9, NECK3 = 10, HEAD = 11, JAW = 12;
    /** Right limbs; add LEG_SIDE or ARM_SIDE for the left ones. */
    static final int THIGH = 13, SHIN = 14, TOE = 15, TIP = 18, LEG_SIDE = 8;
    static final int ARM = 29, FORE = 30, FINGER = 31, WEB = 39, CLAW = 45, ARM_SIDE = 17;
    static final int CORE = 63;
    private static final String[] NAMES = new String[CORE];
    private static final int[] PARENT = new int[CORE];

    static {
        name(BODY, "BodyUpper", -1);
        name(HIPS, "BodyLower", BODY);
        for (int i = 0; i < 5; i++) name(TAIL + i, "Tail" + (i + 1), i == 0 ? HIPS : TAIL + i - 1);
        name(CLUB, "Club", TAIL + 4);
        for (int i = 0; i < 3; i++) name(NECK1 + i, "Neck" + (i + 1), i == 0 ? BODY : NECK1 + i - 1);
        name(HEAD, "Head", NECK3);
        name(JAW, "Jaw", HEAD);
        for (int side = 0; side < 2; side++) {
            String s = side == 0 ? "R" : "L";
            int l = side * LEG_SIDE, a = side * ARM_SIDE;
            name(THIGH + l, "Thigh" + s, HIPS);
            name(SHIN + l, "Leg" + s, THIGH + l);
            for (int i = 0; i < 3; i++) {
                name(TOE + i + l, "Toe" + s + (i + 1), SHIN + l);
                name(TIP + i + l, "Toe" + s + (i + 1) + ".1", TOE + i + l);
            }
            name(ARM + a, "arm" + s + "1", BODY);
            name(FORE + a, "arm" + s + "2", ARM + a);
            for (int i = 0; i < 4; i++) {
                name(FINGER + i * 2 + a, "finger" + s + (i + 1) + ".1", FORE + a);
                name(FINGER + i * 2 + 1 + a, i == 0 && side == 0 ? "fingerR.2" : "finger" + s + (i + 1) + ".2", FINGER + i * 2 + a);
                name(WEB + i + a, "membrane" + s + (i + 1), FINGER + i * 2 + a);
            }
            name(WEB + 4 + a, "membrane" + s + "5", FORE + a);
            name(WEB + 5 + a, "membrane" + s + "6", ARM + a);
            name(CLAW + a, "Claw" + s, FORE + a);
        }
    }

    private static void name(int bone, String name, int parent) {
        NAMES[bone] = name;
        PARENT[bone] = parent;
    }

    public static String[] names() {
        return NAMES.clone();
    }

    /** Position (3) and rotation (3) by name, of one of the poses that come with the model. */
    public interface Poses extends Function<String, Map<String, float[]>> {
    }

    private final Poses source;
    private final Map<String, float[]> ground;
    private final Map<String, float[]> poses = new HashMap<>();
    final float[] rest;
    final float[] at = new float[CORE * 3];
    /** What horns, plumes, leaves, rocks and fins do, by name. */
    final String[] extras;
    private final Map<String, float[]> extraPoses = new HashMap<>();
    /** Where the feet stand in the pose of rest: hind right, hind left, front right, front left. */
    final float[][] home = new float[4][3];
    /** The direction of the toes in the pose of rest, for each foot of the hind legs. */
    private final float[][] toes = new float[12][9];
    final float fallen;

    public Rig(Poses source) {
        this.source = source;
        this.ground = source.apply("ground");
        this.rest = this.read(this.ground, null);
        for (int i = 0; i < CORE; i++) {
            float[] p = this.ground.get(NAMES[i]);
            if (p != null) System.arraycopy(p, 0, this.at, i * 3, 3);
        }
        this.extras = this.ground.keySet().stream().filter(n -> !isCore(n)).sorted().toArray(String[]::new);
        Solver s = new Solver();
        s.body(this.rest, this.at[1], this.at[2], 0);
        for (int f = 0; f < 4; f++) s.effector(this.rest, f, this.home[f]);
        for (int side = 0; side < 2; side++)
            for (int i = 0; i < 6; i++) {
                int bone = TOE + i + side * LEG_SIDE;
                s.world(this.rest, bone, this.toes[side * 6 + i]);
            }
        // some of the poses of the dead hang in the air: how much is missing until the belly lies on the ground
        float[] dead = this.pose("dead");
        this.fallen = Math.max(0, 18.4F - dead[CORE * 3 + 1]);
    }

    private static boolean isCore(String name) {
        for (String n : NAMES) if (n.equals(name)) return true;
        return false;
    }

    private float[] read(Map<String, float[]> from, float[] like) {
        float[] out = new float[CORE * 3 + 3];
        for (int i = 0; i < CORE; i++) {
            float[] p = from.get(NAMES[i]);
            for (int k = 0; k < 3; k++) {
                float a = p == null ? like == null ? 0 : like[i * 3 + k] : p[3 + k];
                out[i * 3 + k] = like == null ? Ease.wrap(a) : like[i * 3 + k] + Ease.wrap(a - like[i * 3 + k]);
            }
        }
        System.arraycopy(from.get(NAMES[BODY]), 0, out, CORE * 3, 3);
        return out;
    }

    /** Angles of all bones, then the position of the body. */
    float[] pose(String name) {
        float[] known = this.poses.get(name);
        if (known != null) return known;
        Map<String, float[]> from = this.source.apply(name);
        float[] made = from == null ? this.rest : this.read(from, this.rest);
        this.poses.put(name, made);
        return made;
    }

    /** Rotations of the extras in a pose, as differences to the pose of rest. */
    float[] extra(String pose) {
        return this.extraPoses.computeIfAbsent(pose, n -> {
            float[] out = new float[this.extras.length * 3];
            Map<String, float[]> from = this.source.apply(n);
            if (from != null) for (int i = 0; i < this.extras.length; i++) {
                float[] a = this.ground.get(this.extras[i]), b = from.get(this.extras[i]);
                if (b != null) for (int k = 0; k < 3; k++) out[i * 3 + k] = Ease.wrap(b[3 + k] - a[3 + k]);
            }
            return out;
        });
    }

    // ---------------------------------------------------------------- matrices, by rows

    static void euler(float[] m, float rx, float ry, float rz) {
        double x = Math.toRadians(rx), y = Math.toRadians(ry), z = Math.toRadians(rz);
        float cx = (float) Math.cos(x), sx = (float) Math.sin(x), cy = (float) Math.cos(y), sy = (float) Math.sin(y), cz = (float) Math.cos(z), sz = (float) Math.sin(z);
        m[0] = cz * cy;
        m[1] = cz * sy * sx - sz * cx;
        m[2] = cz * sy * cx + sz * sx;
        m[3] = sz * cy;
        m[4] = sz * sy * sx + cz * cx;
        m[5] = sz * sy * cx - cz * sx;
        m[6] = -sy;
        m[7] = cy * sx;
        m[8] = cy * cx;
    }

    private static void mul(float[] out, float[] a, float[] b) {
        for (int r = 0; r < 3; r++) {
            float x = a[r * 3], y = a[r * 3 + 1], z = a[r * 3 + 2];
            for (int c = 0; c < 3; c++) out[r * 3 + c] = x * b[c] + y * b[3 + c] + z * b[6 + c];
        }
    }

    /** Transposed a times b. */
    private static void unmul(float[] out, float[] a, float[] b) {
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++) out[r * 3 + c] = a[r] * b[c] + a[3 + r] * b[3 + c] + a[6 + r] * b[6 + c];
    }

    private static void axis(float[] m, float x, float y, float z, float angle) {
        float c = (float) Math.cos(angle), s = (float) Math.sin(angle), t = 1 - c;
        m[0] = t * x * x + c;
        m[1] = t * x * y - s * z;
        m[2] = t * x * z + s * y;
        m[3] = t * x * y + s * z;
        m[4] = t * y * y + c;
        m[5] = t * y * z - s * x;
        m[6] = t * x * z - s * y;
        m[7] = t * y * z + s * x;
        m[8] = t * z * z + c;
    }

    /** Stays over the least value, and comes near to it softly within the range. */
    private static float soft(float v, float least, float range) {
        float over = v - least - range;
        return over >= 0 ? v : least + range * (float) Math.exp(over / range);
    }

    private static float len(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    /** Writes the angles of a rotation into the pose. */
    private static void angles(float[] m, float[] r, int bone) {
        float y = (float) Math.asin(Ease.clamp(-m[6], -1, 1)), x, z;
        if (Math.abs(m[6]) < 0.9999F) {
            x = (float) Math.atan2(m[7], m[8]);
            z = (float) Math.atan2(m[3], m[0]);
        } else {
            x = (float) Math.atan2(-m[5], m[4]);
            z = 0;
        }
        r[bone * 3] = (float) Math.toDegrees(x);
        r[bone * 3 + 1] = (float) Math.toDegrees(y);
        r[bone * 3 + 2] = (float) Math.toDegrees(z);
    }

    /** Walks along the bones of a pose. One per rig is enough: all of this happens on one thread. */
    final class Solver {
        private final float[] bodyR = new float[9], hipsR = new float[9], l = new float[9], a = new float[9], b = new float[9], m = new float[9], q = new float[9];
        private final float[] bodyT = new float[3], hipsT = new float[3], s = new float[3], e = new float[3], w = new float[3], v = new float[3];

        void body(float[] r, float y, float z, float x) {
            euler(this.bodyR, r[0], r[1], r[2]);
            this.bodyT[0] = x;
            this.bodyT[1] = y;
            this.bodyT[2] = z;
            this.step(this.bodyR, this.bodyT, r, HIPS, this.hipsR, this.hipsT);
        }

        /** Rotation and place of a bone from those of its parent. */
        private void step(float[] pr, float[] pt, float[] r, int bone, float[] outR, float[] outT) {
            this.put(pr, pt, Rig.this.at, bone * 3, outT);
            euler(this.l, r[bone * 3], r[bone * 3 + 1], r[bone * 3 + 2]);
            mul(outR, pr, this.l);
        }

        private void put(float[] pr, float[] pt, float[] p, int o, float[] outT) {
            float x = p[o], y = p[o + 1], z = p[o + 2];
            float ox = pt[0], oy = pt[1], oz = pt[2];
            outT[0] = ox + pr[0] * x + pr[1] * y + pr[2] * z;
            outT[1] = oy + pr[3] * x + pr[4] * y + pr[5] * z;
            outT[2] = oz + pr[6] * x + pr[7] * y + pr[8] * z;
        }

        /** The place of a foot: the root of the middle toe, or the wrist of a wing. */
        private int chain(int foot) {
            return foot < 2 ? THIGH + foot * LEG_SIDE : ARM + (foot - 2) * ARM_SIDE;
        }

        private int end(int foot) {
            return foot < 2 ? TOE + 1 + foot * LEG_SIDE : CLAW + (foot - 2) * ARM_SIDE;
        }

        void effector(float[] r, int foot, float[] out) {
            int c = this.chain(foot);
            this.step(foot < 2 ? this.hipsR : this.bodyR, foot < 2 ? this.hipsT : this.bodyT, r, c, this.a, this.s);
            this.step(this.a, this.s, r, c + 1, this.b, this.e);
            this.put(this.b, this.e, Rig.this.at, this.end(foot) * 3, out);
        }

        private void world(float[] r, int bone, float[] out) {
            if (bone == BODY) System.arraycopy(this.bodyR, 0, out, 0, 9);
            else if (bone == HIPS) System.arraycopy(this.hipsR, 0, out, 0, 9);
            else {
                float[] parent = new float[9], local = new float[9];
                this.world(r, PARENT[bone], parent);
                euler(local, r[bone * 3], r[bone * 3 + 1], r[bone * 3 + 2]);
                mul(out, parent, local);
            }
        }

        /**
         * Bends a leg or a wing so that its foot comes to the target, as near as possible to how it was.
         * @param level how much the toes keep flat on the ground (0 to 1), turned by yaw and tipped by tip
         */
        void reach(float[] r, int foot, float tx, float ty, float tz, float level, float yaw, float tip) {
            int c = this.chain(foot);
            float[] pr = foot < 2 ? this.hipsR : this.bodyR, pt = foot < 2 ? this.hipsT : this.bodyT;
            this.step(pr, pt, r, c, this.a, this.s);
            this.step(this.a, this.s, r, c + 1, this.b, this.e);
            this.put(this.b, this.e, Rig.this.at, this.end(foot) * 3, this.w);
            float ax = this.s[0] - this.e[0], ay = this.s[1] - this.e[1], az = this.s[2] - this.e[2], bx = this.w[0] - this.e[0], by = this.w[1] - this.e[1], bz = this.w[2] - this.e[2];
            float la = len(ax, ay, az), lb = len(bx, by, bz);
            // a hind foot never comes up to its hip: the knee would not know to which side it should go
            if (foot < 2) ty = this.s[1] + soft(ty - this.s[1], 6.4F, 2.5F);
            float dx = tx - this.s[0], dy = ty - this.s[1], dz = tz - this.s[2], d = len(dx, dy, dz);
            // and a leg gets longer and longer without ever snapping straight
            float whole = la + lb, reach = Math.max(whole - soft(whole - d, whole * 0.012F, whole * 0.07F), Math.abs(la - lb) * 1.05F + 0.3F);
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, n = len(nx, ny, nz);
            if (n > 1e-4F && d > 1e-3F) {
                float now = (float) Math.acos(Ease.clamp((ax * bx + ay * by + az * bz) / (la * lb), -1, 1));
                float goal = (float) Math.acos(Ease.clamp((la * la + lb * lb - reach * reach) / (2 * la * lb), -1, 1));
                axis(this.m, nx / n, ny / n, nz / n, goal - now);
                mul(this.q, this.m, this.b);
                System.arraycopy(this.q, 0, this.b, 0, 9);
                float x = this.m[0] * bx + this.m[1] * by + this.m[2] * bz, y = this.m[3] * bx + this.m[4] * by + this.m[5] * bz, z = this.m[6] * bx + this.m[7] * by + this.m[8] * bz;
                // then the whole limb turns so that it points to the target
                float fx = this.e[0] + x - this.s[0], fy = this.e[1] + y - this.s[1], fz = this.e[2] + z - this.s[2];
                float kx = fy * dz - fz * dy, ky = fz * dx - fx * dz, kz = fx * dy - fy * dx, k = len(kx, ky, kz);
                if (k > 1e-5F) {
                    axis(this.m, kx / k, ky / k, kz / k, (float) Math.atan2(k, fx * dx + fy * dy + fz * dz));
                    mul(this.q, this.m, this.a);
                    System.arraycopy(this.q, 0, this.a, 0, 9);
                    mul(this.q, this.m, this.b);
                    System.arraycopy(this.q, 0, this.b, 0, 9);
                }
                unmul(this.q, pr, this.a);
                angles(this.q, r, c);
                unmul(this.q, this.a, this.b);
                angles(this.q, r, c + 1);
            }
            if (foot >= 2 || level <= 0) return;
            float[] flat = new float[9];
            euler(flat, tip, yaw, 0);
            for (int i = 0; i < 3; i++) {
                int bone = TOE + i + foot * LEG_SIDE;
                mul(this.m, flat, Rig.this.toes[foot * 6 + i]);
                unmul(this.q, this.b, this.m);
                float x = r[bone * 3], y = r[bone * 3 + 1], z = r[bone * 3 + 2];
                angles(this.q, r, bone);
                r[bone * 3] = x + Ease.wrap(r[bone * 3] - x) * level;
                r[bone * 3 + 1] = y + Ease.wrap(r[bone * 3 + 1] - y) * level;
                r[bone * 3 + 2] = z + Ease.wrap(r[bone * 3 + 2] - z) * level;
                int end = bone + 3;
                r[end * 3] = Ease.lerp(level, r[end * 3], Rig.this.rest[end * 3] - Math.max(0, tip) * 0.8F);
            }
        }

        /** Turns the body before all that its own bones do, first around its length and then over its nose; gives back where a place goes. */
        void turn(float[] r, float pitch, float roll, float[] out, float x, float y, float z) {
            euler(this.m, 0, 0, roll);
            euler(this.l, pitch, 0, 0);
            mul(this.q, this.l, this.m);
            euler(this.a, r[0], r[1], r[2]);
            mul(this.b, this.q, this.a);
            angles(this.b, r, BODY);
            out[0] = this.q[0] * x + this.q[1] * y + this.q[2] * z;
            out[1] = this.q[3] * x + this.q[4] * y + this.q[5] * z;
            out[2] = this.q[6] * x + this.q[7] * y + this.q[8] * z;
        }

        /** Keeps the tail out of the floor: lifts the joint before a piece that would go under it. */
        void lay(float[] r, float floor, float weight) {
            System.arraycopy(this.hipsR, 0, this.a, 0, 9);
            System.arraycopy(this.hipsT, 0, this.s, 0, 3);
            for (int i = 0; i < 6; i++) {
                int bone = TAIL + i;
                float length = i == 5 ? 8 : Rig.this.at[(bone + 1) * 3 + 2];
                this.step(this.a, this.s, r, bone, this.b, this.e);
                float end = this.e[1] + this.b[5] * length;
                if (end > floor) {
                    float lift = (float) Math.toDegrees(Math.asin(Ease.clamp((end - floor) / length, 0, 0.9F))) * weight;
                    r[bone * 3] += lift;
                    this.step(this.a, this.s, r, bone, this.b, this.e);
                }
                System.arraycopy(this.b, 0, this.a, 0, 9);
                System.arraycopy(this.e, 0, this.s, 0, 3);
            }
        }

        /** Where the mouth is: between the tips of the jaws. */
        void mouth(float[] r, float[] out, float[] throat) {
            System.arraycopy(this.bodyR, 0, this.a, 0, 9);
            System.arraycopy(this.bodyT, 0, this.s, 0, 3);
            for (int bone = NECK1; bone <= HEAD; bone++) {
                this.step(this.a, this.s, r, bone, this.b, this.e);
                System.arraycopy(this.b, 0, this.a, 0, 9);
                System.arraycopy(this.e, 0, this.s, 0, 3);
            }
            this.v[0] = 0;
            this.v[1] = 1.2F;
            this.v[2] = -8;
            this.put(this.a, this.s, this.v, 0, out);
            this.v[2] = 0;
            this.put(this.a, this.s, this.v, 0, throat);
        }
    }
}
