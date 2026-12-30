package dragonmotion.anim;

import java.util.Arrays;

/**
 * Everything the rig needs to know, as plain numbers that can be blended. Angles are in degrees and lengths in model pixels.
 * Axes as in the game's models: x to the left hand, y down, z to the back. Index 0 of a pair is the right side, 1 the left one.
 */
public final class Pose {
    /** Whole body: moved from the feet, turned around the hips. The feet stay where they are when their legs are planted. */
    public static final int RX = 0, RY = 1, RZ = 2, RYAW = 3, RPITCH = 4, RROLL = 5;
    /** Torso relative to the hips (the spine bends with the pitch) and head on top of where the player looks. */
    public static final int CYAW = 6, CPITCH = 7, CROLL = 8, HPITCH = 9, HYAW = 10, HROLL = 11, LOOK = 12;
    /**
     * Arms: free angles, elbow and wrist, or (IK is the weight) a hand position seen from the neck with the direction of what it holds:
     * BYAW to the right, BPITCH up, BROLL around itself. SHRUG lifts the shoulder.
     * FIRM is the smallest angle, in degrees, between forearm and blade that a wrist allows, 0 for things that are not gripped by a handle.
     */
    public static final int ARM = 13, ARM_SIZE = 16, AX = 0, AY = 1, AZ = 2, ELBOW = 3, WX = 4, WY = 5, WZ = 6, SHRUG = 7, IK = 8, TX = 9, TY = 10, TZ = 11, BYAW = 12, BPITCH = 13, BROLL = 14, FIRM = 15;
    /** Legs: free angles and knee, or (PLANT is the weight) where the foot is, relative to standing straight. */
    public static final int LEG = ARM + 2 * ARM_SIZE, LEG_SIZE = 8, LX = 0, LY = 1, LZ = 2, KNEE = 3, PLANT = 4, FX = 5, FY = 6, FZ = 7;
    /** Second hand on the shaft: weight, and how far from the main hand towards the point. */
    public static final int GRIP = LEG + 2 * LEG_SIZE, GRIP_AT = GRIP + 1;
    public static final int SIZE = GRIP_AT + 1;

    public final float[] v = new float[SIZE];

    public Pose() {
        this.clear();
    }

    public Pose clear() {
        Arrays.fill(this.v, 0);
        this.v[LOOK] = 1;
        this.v[LEG + PLANT] = this.v[LEG + LEG_SIZE + PLANT] = 1;
        return this;
    }

    public Pose set(Pose other) {
        System.arraycopy(other.v, 0, this.v, 0, SIZE);
        return this;
    }

    public Pose blend(Pose to, float w) {
        return this.blend(to, w, 0, SIZE);
    }

    public Pose blend(Pose to, float w, int from, int until) {
        if (w > 0) for (int i = from; i < until; i++) this.v[i] += (to.v[i] - this.v[i]) * w;
        return this;
    }

    public Pose blendArm(int side, Pose to, float w) {
        return this.blend(to, w, ARM + side * ARM_SIZE, ARM + (side + 1) * ARM_SIZE);
    }

    public Pose blendTorso(Pose to, float w) {
        return this.blend(to, w, CYAW, LOOK);
    }

    public Pose blendLegs(Pose to, float w) {
        return this.blend(to, w, LEG, GRIP);
    }

    public Pose blendRoot(Pose to, float w) {
        return this.blend(to, w, RX, CYAW);
    }

    public Pose blendGrip(Pose to, float w) {
        // a shaft position from nowhere must not slide through the hand
        if (this.v[GRIP] < 0.01F) this.v[GRIP_AT] = to.v[GRIP_AT];
        return this.blend(to, w, GRIP, SIZE);
    }

    public Pose add(int index, float value) {
        this.v[index] += value;
        return this;
    }

    public Pose root(float x, float y, float z) {
        this.v[RX] = x;
        this.v[RY] = y;
        this.v[RZ] = z;
        return this;
    }

    public Pose lean(float yaw, float pitch, float roll) {
        this.v[RYAW] = yaw;
        this.v[RPITCH] = pitch;
        this.v[RROLL] = roll;
        return this;
    }

    public Pose chest(float yaw, float pitch, float roll) {
        this.v[CYAW] = yaw;
        this.v[CPITCH] = pitch;
        this.v[CROLL] = roll;
        return this;
    }

    public Pose head(float pitch, float yaw, float roll) {
        this.v[HPITCH] = pitch;
        this.v[HYAW] = yaw;
        this.v[HROLL] = roll;
        return this;
    }

    /** x forward is negative; y and z are given for the right arm and mirrored for the left one: positive opens the arm to the outside. */
    public Pose arm(int side, float x, float y, float z, float elbow) {
        int o = ARM + side * ARM_SIZE;
        float s = side == 0 ? 1 : -1;
        this.v[o + AX] = x;
        this.v[o + AY] = y * s;
        this.v[o + AZ] = z * s;
        this.v[o + ELBOW] = elbow;
        this.v[o + IK] = 0;
        return this;
    }

    public Pose wrist(int side, float x, float y, float z) {
        int o = ARM + side * ARM_SIZE;
        float s = side == 0 ? 1 : -1;
        this.v[o + WX] = x;
        this.v[o + WY] = y * s;
        this.v[o + WZ] = z * s;
        return this;
    }

    /** Hand of the arm at this place, out is to its own side. */
    public Pose hand(int side, float out, float y, float z) {
        int o = ARM + side * ARM_SIZE;
        this.v[o + IK] = 1;
        this.v[o + TX] = side == 0 ? -out : out;
        this.v[o + TY] = y;
        this.v[o + TZ] = z;
        return this;
    }

    /** Direction of the held thing, yaw positive to the own side of the hand, pitch positive up. */
    public Pose blade(int side, float yaw, float pitch, float roll) {
        int o = ARM + side * ARM_SIZE;
        float s = side == 0 ? 1 : -1;
        this.v[o + BYAW] = yaw * s;
        this.v[o + BPITCH] = pitch;
        this.v[o + BROLL] = roll * s;
        return this;
    }

    public Pose firm(int side, float angle) {
        this.v[ARM + side * ARM_SIZE + FIRM] = angle;
        return this;
    }

    public Pose shrug(int side, float up) {
        this.v[ARM + side * ARM_SIZE + SHRUG] = up;
        return this;
    }

    public Pose leg(int side, float x, float y, float z, float knee) {
        int o = LEG + side * LEG_SIZE;
        float s = side == 0 ? 1 : -1;
        this.v[o + LX] = x;
        this.v[o + LY] = y * s;
        this.v[o + LZ] = z * s;
        this.v[o + KNEE] = knee;
        this.v[o + PLANT] = 0;
        return this;
    }

    public Pose foot(int side, float out, float up, float z, float toeOut) {
        int o = LEG + side * LEG_SIZE;
        float s = side == 0 ? 1 : -1;
        this.v[o + PLANT] = 1;
        this.v[o + FX] = -out * s;
        this.v[o + FY] = -up;
        this.v[o + FZ] = z;
        this.v[o + LY] = toeOut * s;
        return this;
    }

    public Pose grip(float weight, float at) {
        this.v[GRIP] = weight;
        this.v[GRIP_AT] = at;
        return this;
    }

    private static final int[] FLIPPED = {RX, RYAW, RROLL, CYAW, CROLL, HYAW, HROLL}, FLIPPED_ARM = {AY, AZ, WY, WZ, TX, BYAW, BROLL}, FLIPPED_LEG = {LY, LZ, FX};

    /** The same pose for a left-handed player. */
    public Pose mirror() {
        for (int i : FLIPPED) this.v[i] = -this.v[i];
        swap(ARM, ARM_SIZE, FLIPPED_ARM);
        swap(LEG, LEG_SIZE, FLIPPED_LEG);
        return this;
    }

    private void swap(int start, int size, int[] flipped) {
        for (int i = start; i < start + size; i++) {
            float t = this.v[i];
            this.v[i] = this.v[i + size];
            this.v[i + size] = t;
        }
        for (int i : flipped) {
            this.v[start + i] = -this.v[start + i];
            this.v[start + size + i] = -this.v[start + size + i];
        }
    }
}
