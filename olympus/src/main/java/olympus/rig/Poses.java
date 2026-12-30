package olympus.rig;

import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** How a creature stands at a moment, and where its limbs are then. Both sides need it: one to draw it, the other to know what a blow meets. */
public final class Poses {
    private Poses() {
    }

    public static float[] pose(Rig rig, String move, float time) {
        float[] out = new float[rig.bones.size() * 9];
        if (rig.has(move)) rig.move(move).sample(time, 1, out);
        return out;
    }

    /** Standing and walking below, then the move that ends, then the one of now, and at last the look of the head: gaze says how much of it is left during a move. */
    public static float[] pose(Rig rig, Animator a, float age, float partial, float headYaw, float headPitch, float gaze) {
        float[] out = new float[rig.bones.size() * 9];
        float walk = Mth.lerp(partial, a.walkO, a.walk);
        if (rig.has("idle") && walk < 1) rig.move("idle").sample(age, 1 - walk, out);
        if (rig.has("walk") && walk > 0) rig.move("walk").sample(Mth.lerp(partial, a.walkTimeO, a.walkTime), walk, out);
        float busy = Mth.lerp(partial, a.weightO, a.weight), old = Mth.lerp(partial, a.fadeO, a.fade);
        over(out, a.before, a.beforeTime, old);
        over(out, a.move, Mth.lerp(partial, a.timeO, a.time), busy);
        if (!rig.hanging.isEmpty()) {
            float back = Mth.lerp(partial, a.backO, a.back), side = Mth.lerp(partial, a.sideO, a.side);
            rig.hanging.forEach((bone, much) -> {
                out[bone * 9] += back * much;
                out[bone * 9 + 2] += side * much;
            });
        }
        int head = rig.bone("head");
        if (head >= 0) {
            float free = 1 - (1 - gaze) * Math.max(busy, a.move == null ? 0 : old);
            out[head * 9] += headPitch * free;
            out[head * 9 + 1] += headYaw * free;
        }
        return out;
    }

    private static void over(float[] out, Rig.Move move, float time, float weight) {
        if (move == null || weight <= 0) return;
        float[] own = new float[out.length];
        move.sample(time, 1, own);
        weight = weight * weight * (3 - 2 * weight);
        for (int i = 0; i < out.length; i++) if (move.moves(i / 9)) out[i] = Mth.lerp(weight, out[i], own[i]);
    }

    /**
     * From the units of a bone to blocks around the feet of the creature, turned as it is turned.
     * @param size how much larger it is than its rig
     */
    public static Matrix4f place(Rig rig, float[] pose, int bone, float yaw, float size) {
        float s = rig.scale * size / 16;
        Matrix4f out = new Matrix4f().rotateY((180 - yaw) * Mth.DEG_TO_RAD).scale(-s, -s, s).translate(0, -24, 0);
        return bone < 0 ? out : along(rig, pose, bone, out);
    }

    private static Matrix4f along(Rig rig, float[] pose, int bone, Matrix4f out) {
        Rig.Bone b = rig.bones.get(bone);
        if (b.parent() >= 0) along(rig, pose, b.parent(), out);
        int o = bone * 9;
        float[] at = b.offset(), turn = b.turn();
        return out.translate(at[0] + pose[o + 3], at[1] - pose[o + 4], at[2] + pose[o + 5])
                .rotateZYX((turn[2] + pose[o + 2]) * Mth.DEG_TO_RAD, (turn[1] + pose[o + 1]) * Mth.DEG_TO_RAD, (turn[0] + pose[o]) * Mth.DEG_TO_RAD)
                .scale(1 + pose[o + 6], 1 + pose[o + 7], 1 + pose[o + 8]);
    }
}
