package dragonmotion.anim;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static dragonmotion.anim.Pose.*;

/**
 * Turns a {@link Pose} into the position, rotation and bend of the six parts of the game's humanoid models.
 * Arms and legs have two bones; the hand and foot targets are reached with the cosine rule.
 */
public final class Rig {
    public static final int HEAD = 0, BODY = 1, RIGHT_ARM = 2, LEFT_ARM = 3, RIGHT_LEG = 4, LEFT_LEG = 5;
    /** Where the limbs bend, from their joint: waist, elbow, knee. */
    public static final float WAIST = 7, ELBOW_AT = 4, KNEE_AT = 6;
    /** From the elbow to the middle of the fist, and where the fist holds things. */
    private static final float FOREARM = 4.6F, SHIN = 6;
    /** How many times longer the upper arm is drawn in first person, so that its end is never seen. */
    public static final float SEEN_LENGTH = 3;
    /** Middle of the fist along a straight arm. */
    public static final float FIST = ELBOW_AT + FOREARM;
    /** A lantern hangs from the fingers, not from the wrist. */
    public static final float LANTERN_AHEAD = -1.3F;

    public static final class Part {
        public final Vector3f pos = new Vector3f(), angles = new Vector3f();
        public final Quaternionf rot = new Quaternionf();
        /** radians around x at the joint of the part */
        public float bend, bendAt;

        /** From part space to model space, in pixels. */
        public Matrix4f matrix(Matrix4f out, boolean bent) {
            out.translation(this.pos).rotate(this.rot);
            return bent ? out.translate(0, this.bendAt, 0).rotateX(this.bend).translate(0, -this.bendAt, 0) : out;
        }
    }

    public final Part[] parts = new Part[6];
    /** Extra turn of what each hand holds, around the fist, in the space of the forearm. */
    public final Quaternionf[] wrist = {new Quaternionf(), new Quaternionf()};
    /** Whole body, in pixels, origin between the feet. */
    public final Matrix4f root = new Matrix4f();

    /** First person: straight arms that come up from the lower corners, wherever the hand is. */
    public boolean eyes;
    /** Arms of three pixels. */
    public boolean slim;
    private static final Vector3f SHOULDER = new Vector3f(5, 2, 0);

    /** Length of what each hand holds, ahead of the fist and behind it, to keep it out of the body. 0 is nothing. */
    public final float[] reach = new float[2], tail = new float[2];

    private final Quaternionf chest = new Quaternionf(), hips = new Quaternionf();
    private final Vector3f neck = new Vector3f(), give = new Vector3f();

    public Rig() {
        for (int i = 0; i < 6; i++) this.parts[i] = new Part();
        this.parts[BODY].bendAt = WAIST;
        this.parts[RIGHT_ARM].bendAt = this.parts[LEFT_ARM].bendAt = ELBOW_AT;
        this.parts[RIGHT_LEG].bendAt = this.parts[LEFT_LEG].bendAt = KNEE_AT;
    }

    private static Quaternionf turn(float x, float y, float z) {
        return new Quaternionf().rotationZYX(z * Ease.RAD, y * Ease.RAD, x * Ease.RAD);
    }

    /** Direction of a held thing (its point is -z) from yaw to the right, pitch up and roll. */
    public static Quaternionf aim(float yaw, float pitch, float roll) {
        return new Quaternionf().rotationY(yaw * Ease.RAD).rotateX(-pitch * Ease.RAD).rotateZ(roll * Ease.RAD);
    }

    /** @param lookYaw where the head looks, relative to the body, in degrees */
    public Rig solve(Pose pose, float lookYaw, float lookPitch) {
        float[] v = pose.v;
        Quaternionf whole = turn(v[RPITCH], v[RYAW], v[RROLL]);
        this.root.translation(v[RX], v[RY] - 12, v[RZ]).rotate(whole).translate(0, 12, 0);

        // the torso stands on the hips and bends at the waist: two thirds of the pitch above it, one third below
        this.chest.set(turn(v[CPITCH], v[CYAW], v[CROLL]));
        float waist = -v[CPITCH] * 0.62F * Ease.RAD;
        this.hips.set(this.chest).rotateX(waist);
        this.neck.set(0, -(12 - WAIST), 0).rotate(this.hips).add(new Vector3f(0, -WAIST, 0).rotate(this.chest)).add(0, 12, 0);
        if (this.eyes) this.neck.zero();
        Part body = this.parts[BODY];
        body.pos.set(this.neck);
        body.rot.set(this.chest);
        body.bend = Math.abs(waist) < 0.02F ? 0 : waist;

        Part head = this.parts[HEAD];
        head.pos.set(this.neck);
        Quaternionf look = turn(lookPitch * v[LOOK], lookYaw * v[LOOK], 0);
        // the head keeps looking at the same place whatever the body does
        Quaternionf free = new Quaternionf(this.chest), still = new Quaternionf(whole).invert();
        head.rot.set(free.slerp(still, v[LOOK])).mul(look).mul(turn(v[HPITCH], v[HYAW], v[HROLL]));

        this.solveArm(v, 0);
        this.solveArm(v, 1);
        for (int side = 0; side < 2; side++) this.solveLeg(v, side);
        for (Part part : this.parts) part.rot.normalize().getEulerAnglesZYX(part.angles);
        return this;
    }

    /** Two handed weapons: the other hand takes the shaft wherever the main hand moved it. Call after {@link #solve}. */
    public Rig holdShaft(Pose pose, int mainSide) {
        float w = pose.v[GRIP];
        if (w < 0.01F) return this;
        int off = 1 - mainSide, o = ARM + off * ARM_SIZE, m = ARM + mainSide * ARM_SIZE;
        float[] v = pose.v.clone();
        Quaternionf back = new Quaternionf(this.chest).invert();
        Vector3f shoulder = this.shoulder(off), shaft = new Vector3f(), lead = this.hand(mainSide).sub(this.neck).rotate(back);
        for (int i = 0; ; i++) {
            shaft.set(this.grip(mainSide, new Vector3f(0, 0, -pose.v[GRIP_AT]))).sub(this.neck).rotate(back);
            Vector3f d = new Vector3f(shoulder).sub(shaft);
            float over = d.length() - (FIST - 0.1F);
            if (this.eyes || i == 9 || over < 0.05F || v[m + IK] < 0.5F) break;
            // too far for the other arm: the main hand comes closer to the middle, in front of the chest
            lead.add(d.normalize(over * 1.1F * w)).add(0, 0, -over * 0.8F * w);
            v[m + TX] = lead.x;
            v[m + TY] = lead.y;
            v[m + TZ] = lead.z;
            this.solveArm(v, mainSide);
            lead.set(this.hand(mainSide)).sub(this.neck).rotate(back);
        }
        if (!this.eyes) {       // still out of reach: the hand slides along the shaft to where it can hold it
            float at = pose.v[GRIP_AT], near = Math.copySign(Math.min(2.4F, Math.abs(at)), at);
            Vector3f point = new Vector3f();
            for (int i = 0; i <= 12 && shaft.distance(shoulder) > FIST - 0.05F; i++) {
                point.set(this.grip(mainSide, new Vector3f(0, 0, -Ease.lerp(i / 12F, at, near)))).sub(this.neck).rotate(back);
                if (point.distance(shoulder) < shaft.distance(shoulder)) shaft.set(point);
            }
        }
        // and at last the shoulder gives a little
        Vector3f pull = new Vector3f(shaft).sub(shoulder);
        float over = pull.length() - FIST + 0.05F;
        if (!this.eyes && over > 0) this.give.set(pull.normalize(Math.min(over, 3.4F) * w));
        float free = v[o + IK];
        if (free < 1) {     // blend from the solved free position, so that both ends are positions
            Vector3f now = this.hand(off).sub(this.neck).rotate(back);
            v[o + TX] = Ease.lerp(free, now.x, v[o + TX]);
            v[o + TY] = Ease.lerp(free, now.y, v[o + TY]);
            v[o + TZ] = Ease.lerp(free, now.z, v[o + TZ]);
        }
        v[o + TX] = Ease.lerp(w, v[o + TX], shaft.x);
        v[o + TY] = Ease.lerp(w, v[o + TY], shaft.y);
        v[o + TZ] = Ease.lerp(w, v[o + TZ], shaft.z);
        v[o + IK] = 1;
        this.solveArm(v, off);
        this.give.zero();
        for (int i = RIGHT_ARM; i <= LEFT_ARM; i++) this.parts[i].rot.normalize().getEulerAnglesZYX(this.parts[i].angles);
        return this;
    }

    /** Fists stay out of the chest and the face. */
    private static void avoid(Vector3f hand) {
        float side = 5.6F - Math.abs(hand.x), front = hand.z + 3.7F, rear = 3.7F - hand.z;
        if (side > 0 && front > 0 && rear > 0 && hand.y > 0) {
            float in = Math.min(1, hand.y);
            if (side < front && side < rear) hand.x += Math.copySign(side * in, hand.x);
            else hand.z += front < rear ? -front * in : rear * in;
        }
        float dx = hand.x, dy = hand.y + 4, dz = hand.z, far = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (far < 7.4F && far > 0.01F) hand.set(dx * 7.4F / far, dy * 7.4F / far - 4, dz * 7.4F / far);
    }

    private float middle(int side) {
        return (side == 0 ? -1 : 1) * (this.slim ? 0.5F : 1);
    }

    /** Angle between the forearm and what the hand holds, 0 when one goes on from the other. */
    public float blade(int side) {
        return (float) Math.acos(Math.clamp(this.wrist[side].transform(new Vector3f(0, 0, -1)).y, -1F, 1F));
    }

    /** Middle of the fist in model space. */
    public Vector3f hand(int side) {
        return this.parts[RIGHT_ARM + side].matrix(new Matrix4f(), true).transformPosition(new Vector3f(this.middle(side), FIST, 0));
    }

    /** A point given in the space of the held thing (point at -z, fist at the origin), in model space. */
    public Vector3f grip(int side, Vector3f local) {
        return this.gripMatrix(side, new Matrix4f()).transformPosition(local);
    }

    public Matrix4f gripMatrix(int side, Matrix4f out) {
        return this.parts[RIGHT_ARM + side].matrix(out, true).translate(this.middle(side), FIST, 0).rotate(this.wrist[side]);
    }

    private Vector3f shoulder(int side) {
        Vector3f at = new Vector3f(SHOULDER);
        return side == 0 ? at.mul(-1, 1, 1) : at;
    }

    private void solveArm(float[] v, int side) {
        if (this.eyes) {
            this.solveSeen(v, side);
            return;
        }
        int o = ARM + side * ARM_SIZE;
        float s = side == 0 ? -1 : 1, elbow = v[o + ELBOW] * Ease.RAD, w = Math.clamp(v[o + IK], 0F, 1F);
        Vector3f shoulder = this.shoulder(side).add(0, -v[o + SHRUG], 0).add(this.give);
        Quaternionf q = turn(v[o + AX], v[o + AY], v[o + AZ]), wrist = turn(v[o + WX], v[o + WY], v[o + WZ]);
        if (w > 0) {
            Vector3f d = new Vector3f(v[o + TX], v[o + TY], v[o + TZ]);
            avoid(d);
            d.sub(shoulder);
            float reach = Math.clamp(d.length(), 2.6F, FIST - 0.02F), e = bend(reach, ELBOW_AT, FOREARM);
            // elbows hang down and outwards
            Quaternionf reached = point(d, new Vector3f(s * 0.55F, 0.8F, 0.5F), ELBOW_AT + FOREARM * (float) Math.cos(e), -FOREARM * (float) Math.sin(e), 1);
            Quaternionf held = new Quaternionf(reached).rotateX(-e).invert().mul(aim(v[o + BYAW], v[o + BPITCH], v[o + BROLL]));
            q.slerp(reached, w);
            wrist.slerp(held, w);
            elbow = Ease.lerp(w, elbow, e);
        }
        Part arm = this.parts[RIGHT_ARM + side];
        arm.pos.set(shoulder).rotate(this.chest).add(this.neck);
        arm.rot.set(this.chest).mul(q);
        arm.bend = -elbow;
        this.wrist[side].set(limit(wrist, new Quaternionf(q).rotateX(-elbow), v[o + FIRM]));
        if (this.reach[side] > 0 && v[o + FIRM] > 0) {
            this.keepOff(side);
            limit(this.wrist[side], new Quaternionf(q).rotateX(-elbow), Math.min(v[o + FIRM], 20));
        }
    }

    private static final float MOST_ASIDE = 0.7F;

    /** Blades and shafts go around the chest and the head instead of through them. */
    private void keepOff(int side) {
        Quaternionf back = new Quaternionf(this.chest).invert(), forearm = this.parts[RIGHT_ARM + side].matrix(new Matrix4f(), true).getNormalizedRotation(new Quaternionf());
        Vector3f fist = this.hand(side).sub(this.neck).rotate(back), was = back.transform(forearm.transform(this.wrist[side].transform(new Vector3f(0, 0, -1)))), way = new Vector3f(was);
        Vector3f head = back.transform(this.parts[HEAD].rot.transform(new Vector3f(0, -4, 0))), point = new Vector3f(), push = new Vector3f(), most = new Vector3f();
        float front = fist.z < 1 ? -1 : 1;
        for (int i = 0; i < 9; i++) {
            most.zero();
            for (float d = -this.tail[side]; d <= this.reach[side]; d++) {
                if (Math.abs(d) < 2) continue;
                point.set(way).mul(d).add(fist);
                push.zero();
                float in = 3.1F - point.z * front, edge = Math.min(Math.min(point.y + 0.5F, 9 - point.y), 4.8F - Math.abs(point.x));
                if (edge > 0 && in > 0 && in < 6.2F) {
                    // the end of a shaft passes beside the ribs of a hand that is out there
                    float beside = d < 0 ? Ease.smooth(3, 5, Math.abs(fist.x)) : 0;
                    push.set(Math.signum(fist.x) * (4.8F - Math.abs(point.x)) * beside * Math.min(1, in), 0, front * in * Math.min(1, edge) * (1 - beside));
                }
                float far = point.distance(head);
                if (far < 6.7F) push.add(new Vector3f(point).sub(head).mul((6.7F - far) / Math.max(far, 0.1F)));
                push.div(d);
                if (push.lengthSquared() > most.lengthSquared()) most.set(push);
            }
            if (most.lengthSquared() < 1.0E-4F) break;
            way.add(most).normalize();
        }
        // never so much that it would look like a jump of its own
        float turned = was.angle(way);
        if (turned < 1.0E-3F) return;
        Quaternionf arm = new Quaternionf(back).mul(forearm).invert(), turn = new Quaternionf().rotationTo(arm.transform(new Vector3f(was)), arm.transform(way));
        this.wrist[side].premul(new Quaternionf().slerp(turn, Math.min(1, MOST_ASIDE * (float) Math.tanh(turned / MOST_ASIDE) / turned)));
    }

    /** The arm of the first person points from below the corner of the view to its hand, with a flat side up. */
    private void solveSeen(float[] v, int side) {
        int o = ARM + side * ARM_SIZE;
        float s = side == 0 ? -1 : 1, out = Math.max(v[o + TX] * s, -3);     // a hand that reaches over comes from its own side all the same
        Vector3f hand = new Vector3f(v[o + TX], v[o + TY], v[o + TZ]);
        Vector3f corner = new Vector3f(s * (8 + 0.62F * out + 0.6F * v[o + SHRUG]), 17 + 1.3F * Math.max(0, 8 - hand.y) - v[o + SHRUG], 3);
        Vector3f way = new Vector3f(hand).sub(corner).normalize();
        Vector3f x = new Vector3f(way).cross(0, 1, 0).normalize();
        Quaternionf q = new Quaternionf().setFromNormalized(new Matrix3f(x, way, new Vector3f(x).cross(way)));
        Part arm = this.parts[RIGHT_ARM + side];
        arm.rot.set(this.chest).mul(q);
        arm.pos.set(hand).sub(q.transform(new Vector3f(this.middle(side), FIST, 0))).rotate(this.chest);
        arm.bend = 0;
        this.wrist[side].set(limit(new Quaternionf(q).invert().mul(aim(v[o + BYAW], v[o + BPITCH], v[o + BROLL])), q, v[o + FIRM]));
    }

    /**
     * Keeps the blade where a wrist can bring it. One that would go on from the forearm climbs over it on the side of the thumb, which is up, or ahead
     * when the arm hangs: so it swings around the arm from one side to the other and never jumps.
     *
     * @param forearm rotation of the far half of the arm, its hand along y
     */
    private static Quaternionf limit(Quaternionf wrist, Quaternionf forearm, float firm) {
        if (firm <= 0) return wrist;
        Vector3f raw = wrist.transform(new Vector3f(0, 0, -1)), to = new Vector3f(raw);
        float most = (180 - 50 * Math.min(1, firm / 6)) * Ease.RAD, now = (float) Math.acos(Math.clamp(raw.y, -1F, 1F));
        if (raw.y > 0.05F) {
            Vector3f thumb = new Quaternionf(forearm).invert().transform(new Vector3f(0, -1, -0.7F * forearm.transform(new Vector3f(0, 1, 0)).y));
            thumb.y = 0;
            if (thumb.lengthSquared() < 1.0E-4F) thumb.set(0, 0, -1);
            thumb.normalize();
            // on the plane ahead of the fist: how far the point is on the side of the thumb, how far across, and the hill it has to climb over
            Vector3f across = new Vector3f(thumb).cross(0, 1, 0);
            float radius = (float) Math.tan(firm * Ease.RAD), along = (raw.x * thumb.x + raw.z * thumb.z) / raw.y, side = Math.abs(raw.x * across.x + raw.z * across.z) / raw.y / radius;
            float near = Math.max(0, 1 - side * side / 2.25F), hill = radius * near * near, d = along - hill, soft = 0.25F * hill;
            float up = side < 1.5F ? (along + hill + (float) Math.sqrt(d * d + soft * soft)) / 2 : along < 0 ? along * Ease.smooth(1.5F, 3.5F, side) : along;
            to.add(thumb.mul((up - along) * raw.y)).normalize();
        } else if (now > most) {
            float flat = Math.max(0.001F, (float) Math.hypot(raw.x, raw.z)), sin = (float) Math.sin(most) / flat;
            to.set(raw.x * sin, Math.cos(most), raw.z * sin);
        } else return wrist;
        return wrist.premul(new Quaternionf().rotationTo(raw, to));
    }

    private void solveLeg(float[] v, int side) {
        int o = LEG + side * LEG_SIZE;
        float s = side == 0 ? -1 : 1, knee = v[o + KNEE] * Ease.RAD, w = Math.clamp(v[o + PLANT], 0F, 1F);
        Quaternionf q = turn(v[o + LX], v[o + LY], v[o + LZ]);
        if (w > 0) {
            // the foot is given on the floor: bring it into the turned body
            Vector3f foot = new Vector3f(s * 1.9F + v[o + FX], v[o + FY], v[o + FZ]);
            new Matrix4f(this.root).invertAffine().transformPosition(foot).add(0, 24, 0);
            Vector3f d = foot.sub(s * 1.9F, 12, 0);
            float reach = Math.clamp(d.length(), 4, KNEE_AT + SHIN - 0.01F), k = bend(reach, KNEE_AT, SHIN), toe = v[o + LY] * Ease.RAD;
            Quaternionf planted = point(d, new Vector3f(-(float) Math.sin(toe), 0, -(float) Math.cos(toe)), KNEE_AT + SHIN * (float) Math.cos(k), SHIN * (float) Math.sin(k), -1);
            q.slerp(planted, w);
            knee = Ease.lerp(w, knee, k);
        }
        Part leg = this.parts[RIGHT_LEG + side];
        leg.pos.set(s * 1.9F, 12, 0);
        leg.rot.set(q);
        leg.bend = knee;
    }

    /** Angle between two bones that must span this distance, 0 when stretched. */
    private static float bend(float reach, float a, float b) {
        return (float) (Math.PI - Math.acos(Math.clamp((a * a + b * b - reach * reach) / (2 * a * b), -1F, 1F)));
    }

    /**
     * Rotation that brings the end of a bent limb (at y, z in its own space) in line with d, with the joint towards the pole.
     *
     * @param jointSide sign of z on which the joint sticks out in the space of the limb
     */
    private static Quaternionf point(Vector3f d, Vector3f pole, float y, float z, float jointSide) {
        Vector3f a = new Vector3f(d).normalize(), b = new Vector3f(pole).sub(new Vector3f(a).mul(a.dot(pole)));
        if (b.lengthSquared() < 1.0E-4F) b.set(0, 0, 1).sub(new Vector3f(a).mul(a.z));
        b.normalize();
        Vector3f la = new Vector3f(0, y, z).normalize(), lb = new Vector3f(0, -la.z, la.y).mul(jointSide);
        Matrix3f to = new Matrix3f(a, b, new Vector3f(a).cross(b)), from = new Matrix3f(la, lb, new Vector3f(la).cross(lb));
        return new Quaternionf().setFromNormalized(to.mul(from.transpose()));
    }
}
