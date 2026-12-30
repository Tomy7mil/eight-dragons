package com.iafenvoy.iceandfire.render.dragon;

import static com.iafenvoy.iceandfire.render.dragon.Ease.*;
import static com.iafenvoy.iceandfire.render.dragon.Rig.*;

/**
 * Makes the pose of one frame out of the {@link DragonMotion} of a dragon: first how it stands, sits, swims or flies,
 * then what it does, and in the end the feet are put where they stand. The result is in the fields of this object.
 */
public final class Posture {
    private final Rig rig;
    private final Rig.Solver solver;
    /** Angles of the skeleton in degrees, three for each of {@link Rig#names()}. */
    public final float[] r = new float[CORE * 3];
    /** Where the body hangs. */
    public float x, y, z;
    /** How much the chest and the three pieces of the neck are swollen, 1 for not at all. */
    public final float[] swell = new float[4];
    /** Angles that horns, feathers, leaves and fins are turned by, three for each of {@link #extras()}. */
    public final float[] extra;
    /** The mouth in units of the model. */
    public final float[] mouth = new float[3];
    /** The back of the head, from where the breath points to the mouth. */
    public final float[] throat = new float[3];
    // what the moves ask for
    private final float[] free = new float[4];
    private final float[] wingUse = new float[2], wingUp = new float[2], wingOpen = new float[2], wingSweep = new float[2], wingTwist = new float[2];
    private float pivot, flare;

    public Posture(Rig rig) {
        this.rig = rig;
        this.solver = rig.new Solver();
        this.extra = new float[rig.extras.length * 3];
    }

    public String[] extras() {
        return this.rig.extras;
    }

    private void add(int bone, float rx, float ry, float rz) {
        this.r[bone * 3] += rx;
        this.r[bone * 3 + 1] += ry;
        this.r[bone * 3 + 2] += rz;
    }

    /** Neck and head at once, from the shoulders to the skull; positive is down. */
    private void neck(float a, float b, float c, float head) {
        this.r[NECK1 * 3] += a;
        this.r[NECK2 * 3] += b;
        this.r[NECK3 * 3] += c;
        this.r[HEAD * 3] += head;
    }

    /** Turns neck and head to a side, a part in every joint. */
    private void side(float yaw) {
        this.r[NECK1 * 3 + 1] += yaw * 0.2F;
        this.r[NECK2 * 3 + 1] += yaw * 0.28F;
        this.r[NECK3 * 3 + 1] += yaw * 0.28F;
        this.r[HEAD * 3 + 1] += yaw * 0.24F;
    }

    private void jaw(float open) {
        this.r[JAW * 3] += open;
    }

    private void blend(float[] pose, float w, int from, int to) {
        if (w <= 0) return;
        for (int i = from * 3; i < to * 3; i++) this.r[i] += (pose[i] - this.r[i]) * w;
    }

    private void blend(String name, float w) {
        if (w <= 0) return;
        float[] pose = this.rig.pose(name);
        this.blend(pose, w, 0, CORE);
        this.x += (pose[CORE * 3] - this.x) * w;
        this.y += (pose[CORE * 3 + 1] - this.y) * w;
        this.z += (pose[CORE * 3 + 2] - this.z) * w;
    }

    /** A move opens a wing: how much it decides (0 to 1), how high (90 is level), how open, how far back, how turned. */
    private void wing(int side, float use, float up, float open, float sweep, float twist) {
        if (use <= 0) return;
        float k = use + this.wingUse[side] <= 0 ? 0 : use / Math.max(use, this.wingUse[side] * (1 - use) + use);
        this.wingUp[side] = lerp(k, this.wingUp[side], up);
        this.wingOpen[side] = lerp(k, this.wingOpen[side], open);
        this.wingSweep[side] = lerp(k, this.wingSweep[side], sweep);
        this.wingTwist[side] = lerp(k, this.wingTwist[side], twist);
        this.wingUse[side] = Math.max(this.wingUse[side], use);
    }

    private void wings(float use, float up, float open, float sweep, float twist) {
        this.wing(0, use, up, open, sweep, twist);
        this.wing(1, use, up, open, sweep, twist);
    }

    public void make(DragonMotion m, float p) {
        float[] rest = this.rig.rest;
        System.arraycopy(rest, 0, this.r, 0, CORE * 3);
        this.x = rest[CORE * 3];
        this.y = rest[CORE * 3 + 1];
        this.z = rest[CORE * 3 + 2];
        for (int i = 0; i < 4; i++) {
            this.free[i] = 0;
            this.swell[i] = 1;
        }
        for (int i = 0; i < 2; i++) this.wingUse[i] = 0;
        this.pivot = 6.7F;
        this.flare = 0;
        this.still = this.lying = 0;
        this.hinged = false;
        this.deadWings[0] = this.deadWings[1] = 0;
        if (m.end == DragonMotion.End.LIES) {
            this.lie(m, p, 1, 1, 1, 1);
            this.deadWings[0] = this.deadWings[1] = 1;
            this.finish(m, p, 0, 0);
            return;
        }
        float limp = m.end == DragonMotion.End.NONE ? 0 : m.end == DragonMotion.End.COLLAPSE ? ramp(m.ended(p), 0.1F, 0.55F) : 1;
        float t = m.age + p;
        float air = clamp01(m.air.at(p)), sit = m.sit.at(p), sleep = clamp01(m.sleep.at(p)), swim = clamp01(m.swim.at(p)), perch = clamp01(m.shoulder.at(p));
        float ground = (1 - air) * (1 - swim) * (1 - perch);
        this.stand(m, p, t, ground, sleep, sit);
        if (sit != 0) this.sitting(m, t, sit, p);
        if (sleep > 0) this.sleeping(m, t, sleep);
        if (swim > 0) this.swimming(m, t, p, swim * (1 - air));
        if (air > 0 || m.wings.at(p) > 0.001F) this.flying(m, t, p, air);
        if (perch > 0) this.blend("sitting_shoulder", perch);
        this.look(m, p, t, (1 - sleep) * (1 - limp), air);
        this.launch(m, p);
        this.breathing(m, p, t, sleep, air);
        if (m.lastActFade > 0 || m.oldLastActFade > 0) this.act(m, m.lastAct, m.lastActTime + p, lerp(p, m.oldLastActFade, m.lastActFade), air);
        this.act(m, m.act, lerp(p, m.oldActTime, m.actTime), 1, air);
        if (m.idle != DragonMotion.Idle.NONE) this.idle(m, lerp(p, m.oldIdleTime, m.idleTime), t);
        this.flinch(m, p, air);
        this.tail(m, p, t, sleep, ground, perch);
        if (m.end != DragonMotion.End.NONE) this.end(m, p, t);
        this.finish(m, p, air, sleep);
    }

    // ---------------------------------------------------------------- on the ground

    private void stand(DragonMotion m, float p, float t, float ground, float sleep, float sit) {
        float walk = clamp01(m.walking.at(p)) * ground, run = clamp01(m.running.at(p)) * walk, calm = ground * (1 - sleep) * (1 - clamp01(sit));
        // it stands proud, and stretches forward the faster it goes
        float quiet = 1 - 0.55F * m.ridden.at(p), proud = calm * (1 - run) * (1 - walk * 0.45F) * quiet;
        this.neck(-9 * proud + 5 * run, -8 * proud + 4 * run, -2 * proud + 3 * run, 17 * proud - 13 * run);
        float g = lerp(p, m.oldGait, m.gait);
        this.y += 0.7F * calm + 0.9F * walk + 1.5F * run;
        if (walk > 0) {
            float a = (walk - run), bob = sin(g * 2 + 0.1F), side = sin(g + 0.12F), leap = sin(g + 0.30F);
            this.y += (a * 0.55F * bob - run * 2.1F * leap) * quiet;
            this.r[BODY * 3] += a * 1.2F * sin(g * 2 + 0.35F) + run * 8 * sin(g + 0.52F) * quiet;
            this.r[BODY * 3 + 1] += a * 4.5F * side;
            this.r[BODY * 3 + 2] += a * 3.2F * sin(g + 0.02F);
            this.r[HIPS * 3] += run * -9 * sin(g + 0.62F);
            this.add(HIPS, 0, -a * 8 * side, -a * 3.5F * sin(g + 0.02F));
            // the neck answers and the head stays quiet
            float nod = a * 2.6F * sin(g * 2 + 0.3F) + run * 7 * sin(g + 0.42F);
            this.neck(nod * 0.5F, nod * 0.5F, nod * 0.3F, -nod * 1.2F - run * 5 * sin(g + 0.52F));
            this.side(-a * 6 * side);
            for (int i = 0; i < 6; i++) {
                this.add(TAIL + i, run * 5 * sin(g + 0.45F - i * 0.09F) + a * 1.2F * sin(g * 2 - i * 0.12F), a * (2.5F + i * 1.1F) * sin(g + 0.55F - i * 0.1F), 0);
            }
        }
        this.r[BODY * 3] += m.lean.at(p) * 0.25F * ground;
        this.r[BODY * 3 + 2] += m.sway.at(p) * 5 * ground;
        this.y += clamp(m.heave.at(p) * 4.2F, -3, 6.5F) * ground;
        this.neck(m.heave.at(p) * 6 * ground, m.heave.at(p) * 5 * ground, 0, -m.heave.at(p) * 8 * ground);
        this.y += clamp(m.stair.at(p), -14, 14) * ground;
        // slopes: hind and fore feet at different heights
        this.y -= m.slopeY.at(p) * ground;
        float slope = m.slopePitch.at(p) * ground;
        this.r[BODY * 3] -= slope;
        float bank = m.slopeRoll.at(p) * ground;
        this.r[BODY * 3 + 2] += bank;
        this.r[NECK2 * 3 + 2] -= bank * 0.4F;
        this.r[HEAD * 3 + 2] -= bank * 0.5F;
        this.neck(slope * 0.35F, slope * 0.25F, 0, slope * 0.3F);
        this.add(TAIL, slope * 0.8F, 0, 0);
        // the tail is heavy: it comes down until the last pieces lie on the floor, and is held up on the way
        float rest = ground * (1 - sleep) * (1 - clamp01(m.walking.at(p) * 1.2F));
        this.add(TAIL, -9 * rest, 0, 0);
        this.add(TAIL + 1, -8 * rest, 0, 0);
        this.add(TAIL + 2, -4 * rest, 0, 0);
        this.add(TAIL + 3, 5 * rest, 0, 0);
        this.add(TAIL + 4, 5 * rest, 0, 0);
        // turning on the spot: the shoulders go first
        float turn = clamp(m.turn, -10, 10) * ground;
        this.r[HIPS * 3 + 1] -= turn * 1.2F;
        this.r[BODY * 3 + 1] += turn * 0.8F;
    }

    private void sitting(DragonMotion m, float t, float w, float p) {
        this.blend("sitting", clamp(w, 0, 1.08F));
        float k = clamp01(w);
        this.neck(-7 * k, -7 * k, 0, 12 * k);
        // the tail lies around one side
        float side = (m.b.id & 1) == 0 ? 1 : -1;
        for (int i = 0; i < 6; i++) this.add(TAIL + i, 0, side * k * (5 + i * 3.5F), 0);
        this.flick(m, t, k * 0.8F);
    }

    /** The tip of the tail of one who rests twitches now and then. */
    private void flick(DragonMotion m, float t, float w) {
        float beat = (t * 0.008F * m.tempo + hash(m.b.id, 9)) % 1;
        float f = bump(beat, 0, 0.05F, 0.08F, 0.2F) * w;
        if (f > 0) for (int i = 3; i < 6; i++) this.add(TAIL + i, f * 9, f * 16 * sin(beat * 9), 0);
    }

    private void sleeping(DragonMotion m, float t, float w) {
        float[] pose = this.rig.pose("sleeping");
        this.blend(pose, w, 0, TAIL);
        this.blend(pose, w, THIGH, CORE);
        this.x += (pose[CORE * 3] - this.x) * w;
        this.y += (pose[CORE * 3 + 1] - this.y) * w;
        this.z += (pose[CORE * 3 + 2] - this.z) * w;
        this.free[0] = this.free[1] = Math.max(this.free[0], w);
        // rolled up: head and tail come to the same side. The neck goes down first and the tail follows
        float side = (m.b.id & 1) == 0 ? 1 : -1, n = ramp(w, 0, 0.85F), l = ramp(w, 0.2F, 1);
        float[] rest = this.rig.rest;
        float[][] curl = {{9, 14, 4}, {4, 30, -4}, {-8, 34, -6}, {-2, 26, -16}};
        for (int i = 0; i < 4; i++) {
            int b = (NECK1 + i) * 3;
            this.r[b] += (curl[i][0] - this.r[b]) * n;
            this.r[b + 1] += (curl[i][1] * side - this.r[b + 1]) * n;
            this.r[b + 2] += (curl[i][2] * side - this.r[b + 2]) * n;
        }
        this.r[JAW * 3] += (rest[JAW * 3] - this.r[JAW * 3]) * n;
        float[] down = {-13, -6, 4, 2, 2, 0}, round = {-20, -30, -34, -36, -34, -22};
        for (int i = 0; i < 6; i++) {
            int b = (TAIL + i) * 3;
            this.r[b] += (down[i] - this.r[b]) * l;
            this.r[b + 1] += (round[i] * side - this.r[b + 1]) * l;
            this.r[b + 2] -= this.r[b + 2] * l;
        }
        // breath of one who sleeps: slow, the back rises and sinks. Sometimes it dreams
        float breath = sin(t * 0.0115F * (0.6F + m.tempo * 0.4F));
        this.y -= w * 0.35F * breath;
        this.r[NECK1 * 3] += w * 1.6F * breath;
        this.swell[0] += w * 0.05F * (breath + 0.4F);
        this.swell[1] += w * 0.03F * sin(t * 0.0115F * (0.6F + m.tempo * 0.4F) - 0.08F);
        float dream = (t * 0.0021F * m.tempo + hash(m.b.id, 5)) % 1, d = bump(dream, 0.8F, 0.83F, 0.92F, 0.97F) * w;
        if (d > 0) {
            float s = drift(t * 0.09F);
            this.add(THIGH, d * 7 * s, 0, 0);
            this.add(SHIN, d * 9 * drift(t * 0.11F), 0, 0);
            this.add(TAIL + 4, 0, d * 14 * s, 0);
            this.add(HEAD, 0, 0, d * 4 * drift(t * 0.07F));
            this.jaw(d * 7 * Math.max(0, drift(t * 0.08F)));
        }
    }

    // ---------------------------------------------------------------- water

    private void swimming(DragonMotion m, float t, float p, float w) {
        this.blend("swim1", w);
        float power = clamp01(m.speed / m.unit * 0.35F + 0.25F), s = t * 0.032F * (0.6F + m.tempo * 0.5F) * (0.7F + power * 0.6F);
        for (int i = 0; i < 6; i++) this.add(TAIL + i, 0, w * (5 + i * 2.6F) * (0.5F + power) * sin(s - 0.1F - i * 0.13F), 0);
        this.add(BODY, w * 2 * sin(s * 2), w * 5 * power * sin(s + 0.12F), w * 3 * sin(s + 0.3F));
        this.add(HIPS, 0, -w * 7 * power * sin(s + 0.05F), 0);
        this.side(-w * 7 * power * sin(s + 0.18F));
        this.neck(-10 * w, -8 * w, 0, 14 * w);
        // legs lie back and kick a little, wings beat like fins
        for (int side = 0; side < 2; side++) {
            float k = sin(s * 2 + side * 0.5F);
            this.add(THIGH + side * LEG_SIDE, w * (22 + 9 * k), 0, 0);
            this.add(SHIN + side * LEG_SIDE, w * (-8 + 10 * sin(s * 2 + side * 0.5F - 0.15F)), 0, 0);
        }
        float beat = sin(s), late = sin(s - 0.12F);
        this.wings(w * 0.75F, 74 - 17 * beat * (0.5F + power), 0.17F + 0.13F * late, 44 + 8 * late, 8 * late);
        this.y += w * 0.8F * sin(s * 2 + 0.2F);
    }

    // ---------------------------------------------------------------- air

    private void flying(DragonMotion m, float t, float p, float air) {
        float hover = clamp01(m.hover.at(p)), dive = clamp01(m.dive.at(p)), brake = clamp01(m.brake.at(p)), tackle = clamp01(m.tackle.at(p));
        float power = m.effort.at(p), amp = clamp(power, 0, 1.3F);
        this.blend("flying", air);
        if (air > 0) {
            float[] h = this.rig.pose("hovering");
            float w = hover * air * (1 - dive);
            // it hangs from its wings: chest up, the tail and the legs below
            this.blend(h, w * 0.8F, 0, ARM);
        }
        float f = lerp(p, m.oldFlap, m.flap), u = f - (float) Math.floor(f);
        float beat = wave(u), late = wave(u - 0.07F), last = wave(u - 0.15F);
        float open = 1 - 0.55F * Math.min(amp, 1) * bump(u, DOWN - 0.04F, 0.72F, 0.80F, 0.98F);
        float mid = lerp(clamp01(amp), 103, 91) + 4 * brake + 2 * hover;
        float up = mid + amp * 45 * beat;
        float sweep = 9 - amp * 11 * wave(u - 0.24F) + hover * 3 - brake * 10, twist = amp * 13 * wave(u + 0.25F) - 9 * brake - hover * 5;
        // on open wings: they tremble in the wind and the tips give way
        float glide = 1 - clamp01(amp * 1.6F);
        up += glide * 1.8F * drift(t * 0.05F);
        up = lerp(dive, up, 99 + 2 * drift(t * 0.21F));
        open = lerp(dive, open, 0.05F);
        sweep = lerp(dive, sweep, 50);
        twist = lerp(dive, twist, -8);
        if (tackle > 0) {
            up = lerp(tackle, up, 134 + 5 * drift(t * 0.1F));
            open = lerp(tackle, open, 0.92F);
            sweep = lerp(tackle, sweep, 14);
        }
        float unfold = clamp01(m.wings.at(p));
        this.wings(unfold, up, open * lerp(unfold, 0.55F, 1), sweep, twist);
        this.lag1 = unfold * (1 - dive) * amp * 26 * (late - beat);
        this.lag2 = unfold * (1 - dive) * (amp * 34 * (last - late) + glide * (3 + 2.5F * drift(t * 0.07F + 0.4F)));
        // the body hangs between the strokes; the head stays where it is
        // (less of it with somebody on its back, whose eyes do not go up and down)
        float k = air * amp * (1 - 0.45F * m.ridden.at(p)), sink = wave(u - 0.06F);
        this.y += k * (1.9F + hover) * sink;
        this.r[BODY * 3] += k * 3.2F * wave(u + 0.2F);
        float hold = k * (1.9F + hover) * sink * 2.3F;
        this.neck(-hold * 0.5F, -hold * 0.5F, -hold * 0.15F, hold * 1.05F - k * 3.2F * wave(u + 0.2F));
        for (int i = 0; i < 6; i++) this.add(TAIL + i, k * (2.2F + i * 0.9F) * wave(u - 0.1F - i * 0.085F), air * 1.6F * drift(t * 0.021F - i * 0.09F), 0);
        for (int side = 0; side < 2; side++) {
            int l = side * LEG_SIDE;
            this.add(THIGH + l, k * 5 * wave(u - 0.15F - side * 0.04F) + air * hover * 5 * drift(t * 0.03F + side * 0.4F), 0, 0);
            this.add(SHIN + l, k * 6 * wave(u - 0.26F - side * 0.04F), 0, 0);
        }
        // turns
        float roll = m.roll.at(p) * air;
        this.add(BODY, 0, roll * 0.10F, roll);
        this.side(-roll * 0.25F);
        this.r[HEAD * 3 + 2] -= roll * 0.45F;
        this.add(HIPS, 0, 0, -roll * 0.12F);
        float tip = m.pitch.at(p) * air;
        this.neck(-tip * 0.12F, -tip * 0.14F, -tip * 0.12F, -tip * 0.14F);
        // coming down: chest up, wings against the air, legs reach for the ground
        if (brake > 0) {
            float b = brake * air;
            this.add(BODY, -19 * b, 0, 0);
            this.add(HIPS, -4 * b, 0, 0);
            this.neck(5 * b, 5 * b, 3 * b, 12 * b);
            for (int i = 0; i < 6; i++) this.add(TAIL + i, (i < 2 ? 5 : 2) * b, 0, 0);
            for (int side = 0; side < 2; side++) {
                int l = side * LEG_SIDE;
                this.r[(THIGH + l) * 3] += (8 - this.r[(THIGH + l) * 3]) * b * 0.85F;
                this.r[(SHIN + l) * 3] += (-34 - this.r[(SHIN + l) * 3]) * b * 0.85F;
                for (int i = 0; i < 3; i++) this.r[(TOE + i + l) * 3] += (52 - this.r[(TOE + i + l) * 3]) * b * 0.8F;
            }
            this.flare += 0.3F * b;
        }
        if (dive > 0) {
            float d = dive * air * (1 - tackle);
            this.neck(2 * d, 1 * d, 5 * d, -14 * d);
            for (int side = 0; side < 2; side++) this.add(THIGH + side * LEG_SIDE, 14 * d, 0, 0);
            this.add(TAIL, 3 * d, 0, 0);
        }
        if (tackle > 0) {
            float a = tackle * air;
            this.add(BODY, -16 * a, 0, 0);
            this.neck(-10 * a, -12 * a, 8 * a, 28 * a);
            this.jaw(38 * a);
            for (int side = 0; side < 2; side++) {
                int l = side * LEG_SIDE;
                this.r[(THIGH + l) * 3] += (-26 - this.r[(THIGH + l) * 3]) * a;
                this.r[(SHIN + l) * 3] += (-12 - this.r[(SHIN + l) * 3]) * a;
                for (int i = 0; i < 3; i++) this.r[(TOE + i + l) * 3] += (6 - this.r[(TOE + i + l) * 3]) * a;
            }
            this.flare += 0.6F * a;
        }
    }

    /** The part of a stroke in which the wings go down. */
    static final float DOWN = 0.57F;
    private float lag1, lag2;

    /** One stroke: 1 with the wings high, -1 low. Down it goes with all its weight, and up again quickly with folded wrists. */
    private static float wave(float u) {
        u -= (float) Math.floor(u);
        float v = u < DOWN ? u / (2 * DOWN) : 0.5F + (u - DOWN) / (2 - 2 * DOWN);
        return (float) Math.cos(v * TAU);
    }

    /** Off the ground: down into the legs, wings high, and then the push. */
    private void launch(DragonMotion m, float p) {
        float l = lerp(p, m.oldLaunched, m.launched);
        if (l >= 26) return;
        float crouch = bump(l, 0, 3.6F, 4.6F, 7.5F), push = bump(l, 5, 8.5F, 11, 24);
        this.y += 4.4F * crouch - 3.4F * push;
        this.r[BODY * 3] += 5 * crouch - 13 * push;
        this.pivot = lerp(Math.max(crouch, push), this.pivot, 10);
        this.neck(5 * crouch - 2 * push, 5 * crouch - 2 * push, 2 * crouch, -10 * crouch + 9 * push);
        for (int i = 0; i < 4; i++) this.add(TAIL + i, 4 * crouch - 3 * push, 0, 0);
        this.wings(crouch, 134, 0.85F, 14, 0);
        this.free[2] = this.free[3] = Math.max(this.free[2], ramp(l, 0, 2.6F));
        for (int side = 0; side < 2; side++) this.add(SHIN + side * LEG_SIDE, 16 * push, 0, 0);
    }

    // ---------------------------------------------------------------- head

    private void look(DragonMotion m, float p, float t, float awake, float air) {
        if (awake <= 0) return;
        float yaw = m.lookYaw.at(p), late = m.lookLate.at(p), pitch = m.lookPitch.at(p);
        float quiet = 1 - m.ridden.at(p) * 0.55F;
        this.r[NECK1 * 3 + 1] += late * 0.14F * awake;
        this.r[NECK2 * 3 + 1] += late * 0.24F * awake;
        this.r[NECK3 * 3 + 1] += lerp(0.5F, yaw, late) * 0.28F * awake;
        this.r[HEAD * 3 + 1] += yaw * 0.3F * awake;
        this.r[HEAD * 3 + 2] -= yaw * 0.10F * awake;
        float down = pitch > 0 ? pitch : pitch * 0.85F;
        this.neck(down * 0.12F * awake * quiet, down * 0.2F * awake * quiet, down * 0.24F * awake, down * 0.34F * awake);
        // it never holds quite still
        float a = awake * (1 - air * 0.6F) * quiet;
        this.neck(1.2F * a * drift(t * 0.011F), 1.6F * a * drift(t * 0.011F - 0.1F), 0, -1.8F * a * drift(t * 0.011F - 0.2F));
        this.side(4.5F * a * drift(t * 0.0067F + hash(m.b.id, 2)));
    }

    // ---------------------------------------------------------------- breath

    private void breathing(DragonMotion m, float p, float t, float sleep, float air) {
        float breath = sin(t * 0.021F * (0.55F + 0.45F * m.tempo) * (1 + m.running.at(p) * 0.8F));
        float awake = 1 - sleep;
        this.swell[0] += awake * (0.022F + 0.016F * m.running.at(p)) * breath;
        this.neck(0.7F * awake * breath, 0, 0, -0.6F * awake * breath);
        this.jaw(awake * m.running.at(p) * (5 + 3 * breath));
        float in = m.inhale.at(p), out = m.blow.at(p);
        if (Math.abs(in) + Math.abs(out) < 0.004F) return;
        float calm = lerp(m.ridden.at(p), 1, 0.45F), stay = clamp01(1 - out);
        // the chest swells, the neck draws back into an S and the wings lift with it
        this.swell[0] += 0.27F * in;
        this.swell[1] += 0.24F * in * lerp(stay, 0.7F, 1);
        this.swell[2] += 0.13F * in;
        float back = in * stay;
        this.r[BODY * 3] -= 6 * back * (1 - air * 0.5F);
        this.neck(-23 * back * calm, -21 * back * calm, 4 * back * calm, 41 * back * calm);
        this.y += 0.8F * back * (1 - air);
        // and then everything goes forward
        this.r[BODY * 3] += 2.5F * out;
        this.neck(7 * out * calm, 5 * out * calm, 4 * out, -16 * out * calm + 1.5F * out);
        this.z -= 1.2F * out * (1 - air);
        float open = clamp01(out * 1.1F);
        this.jaw(36 * open + 4 * clamp01(in) * stay + open * 2.5F * sin(t * 0.23F));
        this.r[HEAD * 3] -= 9 * open;
        // the force of it runs through the neck, and balls of breath go up the throat
        float shake = open * (m.act == DragonMotion.Act.SPIT ? 0.4F : 1);
        this.add(NECK2, shake * 0.7F * sin(t * 0.31F), shake * 0.9F * sin(t * 0.27F), 0);
        this.add(NECK3, shake * 0.9F * sin(t * 0.31F - 0.2F), shake * 1.1F * sin(t * 0.27F - 0.2F), 0);
        this.add(HEAD, shake * 1.2F * sin(t * 0.31F - 0.4F), shake * 1.4F * sin(t * 0.27F - 0.4F), shake * 1.5F * sin(t * 0.19F));
        this.swell[1] += open * 0.07F * Math.max(0, sin(t * 0.07F));
        this.swell[2] += open * 0.12F * Math.max(0, sin(t * 0.07F - 0.2F));
        this.swell[3] += open * 0.12F * Math.max(0, sin(t * 0.07F - 0.4F));
        for (int i = 0; i < 6; i++) this.add(TAIL + i, back * (i < 2 ? 5 : 3) - out * 1.5F, 0, 0);
        this.flare += 0.55F * in + 0.35F * out;
        float lift = clamp01(in * 0.55F) * (1 - air);
        this.wings(lift * 0.5F, 92, 0.12F, 38, 0);
    }

    // ---------------------------------------------------------------- moves

    private void act(DragonMotion m, DragonMotion.Act act, float t, float w, float air) {
        if (w <= 0) return;
        float land = 1 - air;
        int s = m.variant % 2 == 0 ? 1 : -1, one = s > 0 ? 0 : 1;
        float sway = m.age * 0.05F;
        switch (act) {
            case BITE -> {
                if (m.variant % 3 == 2 && land > 0.6F && m.ridden.x < 0.5F) this.claw(t, w * land, s, one);
                else this.bite(t, w, s, land);
            }
            case SHAKE -> {
                // down to the prey, up with it, and then from side to side until it gives in
                float down = bump(t, 0, 10, 13, 22) * w, high = bump(t, 13, 24, 50, 62) * w, wild = bump(t, 22, 28, 50, 57) * w, toss = bump(t, 50, 55, 57, 64) * w;
                float a = sin((t - 25) * 0.0796F), b = sin((t - 25) * 0.0796F - 0.09F);
                this.add(BODY, 6 * down - 7 * high * land, 7 * wild * a, 5 * wild * a);
                this.y += (3 * down + high) * land;
                this.neck(16 * down - 15 * high - 8 * toss, 16 * down - 13 * high - 10 * toss, 8 * down + 2 * high - 6 * toss, -12 * down + 24 * high - 12 * toss);
                this.side(52 * wild * b);
                this.add(HEAD, 0, 0, 17 * wild * sin((t - 25) * 0.0796F - 0.16F));
                this.jaw((34 * bump(t, 2, 8, 11, 14) + 13 * bump(t, 12, 15, 52, 55) + 36 * bump(t, 52, 55, 58, 61)) * w);
                for (int i = 0; i < 6; i++) this.add(TAIL + i, 3 * high, -wild * (7 + i * 3) * sin((t - 25) * 0.0796F - 0.1F * i), 0);
                this.wings(high * 0.55F * land, 96 + 8 * a, 0.25F, 34, 0);
                this.flare += high * 0.5F;
            }
            case TAIL -> {
                // coils up, looks back over the shoulder, and then the whole beast goes round once with the tail behind it
                float coil = bump(t, 0, 9, 10, 15) * w, whip = bump(t, 10, 15, 24, 36) * w;
                float turn = (-26 * bump(t, 0, 9, 10, 13) + 360 * round(clamp01((t - 9) / 19))) * s;
                if (w < 1) turn *= t > 24 ? 1 : w;
                this.r[BODY * 3 + 1] += turn * land;
                this.pivot = 11;
                this.free[2] = this.free[3] = Math.max(this.free[2], bump(t, 8, 10, 27, 33) * w * land);
                this.free[0] = this.free[1] = Math.max(this.free[0], bump(t, 9, 11, 26, 31) * w * land);
                this.y += (3.2F * coil - 1.5F * whip) * land;
                this.add(BODY, -11 * whip * land, 0, -9 * s * whip * land);
                this.neck(-6 * whip, -6 * whip, 0, 10 * whip);
                this.side(-26 * coil * s + 45 * whip * s * (1 - ramp(t, 18, 26)));
                for (int i = 0; i < 6; i++) {
                    float d = t - i * 0.9F;
                    this.add(TAIL + i, 3 * coil + (i < 2 ? 4 : -4) * whip, s * (17 * bump(d, 0, 9, 10, 14) - 25 * bump(d, 11, 15, 19, 23) + 13 * bump(d, 23, 27, 28, 36)) * w, 0);
                }
                this.wings(whip * land, 112, 0.62F, 22, 0);
                this.jaw(24 * whip);
                this.flare += whip * 0.7F;
            }
            case SPIT -> {
                // the breath itself does the chest and the throat; here is the kick of the shot
                float kick = bump(t, 19, 20.5F, 21, 28) * w;
                this.add(BODY, -5 * kick * land, 0, 0);
                this.z += 2.2F * kick * land;
                this.neck(-7 * kick, -5 * kick, 0, 6 * kick);
                for (int i = 0; i < 4; i++) this.add(TAIL + i, 4 * kick, 0, 0);
            }
            case BLAST -> this.blast(t, w, land);
            case ROAR -> {
                float in = bump(t, 0, 7, 8, 11) * w, out = bump(t, 7.5F, 12, 28, 38) * w;
                this.swell[0] += 0.17F * in + 0.05F * out;
                this.swell[1] += 0.12F * in;
                this.neck(-16 * in - 7 * out, -14 * in - 6 * out, 2 * in - 4 * out, 26 * in - 3 * out);
                this.add(BODY, -4 * in - 3 * out * land, 0, 0);
                this.y += (0.8F * in + 0.6F * out) * land;
                this.z -= 1.4F * out * land;
                this.side(13 * out * sin((t - 12) * 0.026F) * s);
                this.jaw(45 * out + 3 * out * sin(t * 0.29F));
                this.tremble(t, out);
                this.wings(out * land * 0.85F, 88 + 6 * sin(t * 0.05F), 0.34F, 30, 0);
                for (int i = 0; i < 6; i++) this.add(TAIL + i, out * (6 - i), out * 6 * sin(sway - i * 0.12F), 0);
                this.flare += out;
            }
            case EPIC -> {
                float in = bump(t, 0, 10, 12, 16) * w, out = bump(t, 12, 19, 45, 56) * w, drop = bump(t, 51, 55, 56, 60) * w;
                float rear = bump(t, 11, 18, 44, 54) * w * land;
                this.swell[0] += 0.22F * in + 0.06F * out;
                this.swell[1] += 0.16F * in;
                this.y += (4 * in + 2.6F * drop) * land;
                this.pivot = lerp(land, this.pivot, 13.5F);
                this.add(BODY, 5 * in * land - 39 * rear, 0, 5 * rear * sin((t - 14) * 0.028F) * s);
                this.y += 1.2F * rear;
                this.add(HIPS, 17 * rear, 0, 0);
                this.add(TAIL, 16 * rear, 0, 0);
                this.add(TAIL + 1, 8 * rear, 0, 0);
                this.free[2] = this.free[3] = Math.max(this.free[2], bump(t, 9, 12, 48, 54) * w * land);
                float sweep = sin((t - 18) * 0.033F) * s;
                this.neck(4 * in - 4 * out, 4 * in - 6 * out, 2 * in - 7 * out, -8 * in + 11 * out);
                this.side(30 * out * sweep);
                this.jaw(50 * out + 3 * out * sin(t * 0.31F));
                this.tremble(t, out);
                this.wings(Math.max(rear, bump(t, 7, 14, 45, 55) * w * land), 118 + 9 * sin(t * 0.045F), 0.95F, 12, -6);
                for (int i = 2; i < 6; i++) this.add(TAIL + i, 0, out * 9 * sin(sway * 1.4F - i * 0.12F), 0);
                this.flare += out * 1.15F;
            }
            case SPEAK -> {
                float a = bump(t, 0, 4, 7, 11) * w, b = bump(t, 9, 12, 14, 19) * w * 0.6F;
                this.jaw(22 * a + 22 * b);
                this.neck(-4 * a, -4 * a, -2 * b, 4 * a + 3 * b);
                this.add(HEAD, 0, 0, 5 * (a - b) * s);
                this.swell[2] += 0.06F * a;
            }
            case EAT -> {
                float down = bump(t, 0, 5, 9, 14) * w, up = bump(t, 11, 15, 16, 20) * w;
                float chew = Math.max(0, sin(t * 0.24F)) * bump(t, 3, 5, 14, 17) * w;
                this.neck(20 * down - 9 * up, 24 * down - 8 * up, 10 * down - 6 * up, -6 * down - 10 * up);
                this.y += 2.2F * down * land;
                this.jaw(26 * chew);
                this.add(HEAD, 0, 0, 9 * chew * s);
                // and down it goes
                this.swell[3] += 0.2F * bump(t, 12, 14, 14.5F, 16.5F) * w;
                this.swell[2] += 0.2F * bump(t, 14, 16, 16.5F, 18.5F) * w;
                this.swell[1] += 0.12F * bump(t, 16, 18, 18.5F, 20) * w;
            }
            case PET -> {
                // it bends its head into the hand, shuts its eyes and rubs
                float a = bump(t, 0, 9, 40, 50) * w, rub = sin((t - 9) * 0.045F) * bump(t, 9, 14, 36, 42) * w;
                this.neck(15 * a, 13 * a, 2 * a, 4 * a);
                this.side(9 * rub * s);
                this.add(HEAD, 5 * rub, 0, (13 * a + 9 * rub) * s);
                this.y += 1.3F * a * land;
                this.jaw(3 * a);
                for (int i = 1; i < 6; i++) this.add(TAIL + i, 2.5F * a, a * (4 + i * 2) * sin(t * 0.042F - i * 0.1F), 0);
                this.swell[2] += 0.04F * a * sin(t * 0.2F);
            }
            // ---- what only the dragon of the End does: its blows fall in the ticks that it has announced
            case SNAP -> this.bite(t, w, s, land);
            case CLAWS -> {
                this.claw(t + 1, w * land, 1, 0);
                this.claw(t - 14, w * land, -1, 1);
            }
            case LASH -> {
                // looks back over the shoulder, coils, and the tail cuts across behind it in tick 16
                float coil = bump(t, 0, 10, 11, 16) * w, whip = bump(t, 11, 16, 21, 34) * w;
                this.r[BODY * 3 + 1] += s * (-16 * coil + 26 * whip) * land;
                this.add(HIPS, 0, s * (-8 * coil + 14 * whip), -7 * s * whip * land);
                this.y += (2.8F * coil - whip) * land;
                this.neck(-4 * coil - 6 * whip, -4 * coil - 6 * whip, 0, 6 * coil + 9 * whip);
                this.side(s * (44 * coil - 24 * whip));
                for (int i = 0; i < 6; i++) {
                    float d = t - i * 0.8F;
                    this.add(TAIL + i, 3 * coil + (i < 2 ? 5 : -4) * whip, s * (18 * bump(d, 0, 9, 11, 15) - 29 * bump(d, 11, 16, 19, 26) + 12 * bump(d, 23, 27, 28, 37)) * w, 0);
                }
                this.wings(whip * 0.5F * land, 100, 0.2F, 34, 0);
                this.jaw(26 * whip);
                this.flare += whip * 0.8F;
            }
            case STOMP -> {
                // up on the hind legs with open wings, and down with all its weight in tick 19
                float rear = bump(t, 1, 13, 15, 19) * w * land, slam = bump(t, 17, 19.5F, 23, 37) * w * land;
                this.pivot = lerp(land, this.pivot, 13.5F);
                this.add(BODY, -36 * rear + 6 * slam, 0, 0);
                this.add(HIPS, 15 * rear, 0, 0);
                this.add(TAIL, 14 * rear, 0, 0);
                this.add(TAIL + 1, 8 * rear, 0, 0);
                this.y += 1.2F * rear + 3.6F * slam;
                this.free[2] = this.free[3] = Math.max(this.free[2], bump(t, 1, 4, 15.5F, 19) * w * land);
                this.wings(rear, 128, 0.82F, 8, -6);
                this.neck(-7 * rear + 10 * slam, -7 * rear + 8 * slam, -4 * rear + 2 * slam, 13 * rear - 11 * slam);
                this.jaw(34 * bump(t, 5, 13, 23, 31) * w);
                for (int i = 2; i < 6; i++) this.add(TAIL + i, 6 * slam - 3 * rear, 0, 0);
                this.flare += rear + 0.6F * slam;
            }
            case LIMP -> {
                // out of its senses: the belly on the floor, the wings where they fell, and it gasps
                float in = ramp(t, 0, 9) * w * land, gasp = sin(t * 0.021F);
                this.y += (7.4F + 0.5F * gasp) * in;
                this.add(BODY, 2 * in, 0, 5 * s * in);
                this.swell[0] += 0.06F * gasp * in;
                this.neck((27 - gasp) * in, 15 * in, -9 * in, -17 * in);
                this.side(17 * s * in);
                this.add(HEAD, 0, 0, 14 * s * in);
                this.jaw((17 + 6 * gasp) * in);
                this.free[2] = this.free[3] = Math.max(this.free[2], in);
                this.wings(in, 87, 0.5F, 18, 0);
                this.add(TAIL, -15 * in, 0, 0);
                this.add(TAIL + 1, -9 * in, 0, 0);
                for (int i = 1; i < 6; i++) this.add(TAIL + i, 0, s * 5 * in, 0);
            }
            case CURL -> {
                // it closes itself into its wings, and opens like a flower when the time is over
                float in = ramp(t, 0, 24) * w, breath = sin(t * 0.012F);
                this.neck(24 * in, 28 * in, 20 * in, 20 * in);
                this.add(BODY, -38 * in, 0, 0);
                this.z += 5 * in;
                this.wings(in, 48 + 4 * breath, 0.42F, -24 + 4 * breath, 18);
                for (int i = 0; i < 6; i++) this.add(TAIL + i, -(7 + i * 5) * in, 0, 0);
                this.flare += 0.7F * in;
            }
            default -> {
            }
        }
    }

    private static float round(float t) {
        return t * t * (3 - 2 * t);
    }

    private void tremble(float t, float w) {
        this.add(NECK2, w * 0.8F * sin(t * 0.33F), w * 0.9F * sin(t * 0.29F), 0);
        this.add(NECK3, w * 1.1F * sin(t * 0.33F - 0.2F), w * 1.2F * sin(t * 0.29F - 0.2F), 0);
        this.add(HEAD, w * 1.5F * sin(t * 0.33F - 0.4F), w * 1.7F * sin(t * 0.29F - 0.4F), w * 2 * sin(t * 0.17F));
        this.swell[1] += w * 0.05F * sin(t * 0.2F);
        this.swell[2] += w * 0.06F * sin(t * 0.2F - 0.25F);
    }

    /** Draws back, shoots forward and tears; the wound comes between ticks 15 and 25. */
    private void bite(float t, float w, int s, float land) {
        float back = bump(t, 0, 9, 11, 15) * w, out = bump(t, 11, 15.5F, 20, 32) * w, tear = bump(t, 16, 18, 24, 29) * w;
        this.neck(-19 * back + 13 * out, -17 * back + 10 * out, 5 * back + 5 * out, 27 * back - 22 * out);
        this.add(BODY, (-5 * back + 6 * out) * land, 0, 0);
        this.z += (2.4F * back - 4.4F * out) * land;
        this.y += (1.2F * back + 1.4F * out) * land;
        this.jaw((40 * bump(t, 5, 11, 14, 16) + 7 * tear) * w);
        this.side(-9 * back * s + 15 * tear * sin((t - 17) * 0.13F) * s);
        this.add(HEAD, 0, 0, 20 * tear * sin((t - 17) * 0.13F - 0.12F) * s);
        for (int i = 0; i < 6; i++) this.add(TAIL + i, 4 * back - 2 * out, 5 * out * sin(t * 0.05F - i * 0.1F), 0);
        this.wings(back * 0.35F * land, 90, 0.1F, 40, 0);
        this.flare += 0.6F * out + 0.4F * back;
    }

    /** One wing goes up and comes down across the front, with the shoulders behind it. */
    private void claw(float t, float w, int s, int one) {
        float up = bump(t, 1, 10, 12, 16) * w, cut = bump(t, 12, 16.5F, 19, 29) * w;
        this.free[2 + one] = Math.max(this.free[2 + one], bump(t, 0, 4, 21, 31) * w);
        float k = Math.max(up, cut);
        this.wing(one, k, lerp(cut / Math.max(k, 0.01F), 126, 68), lerp(cut / Math.max(k, 0.01F), 0.12F, 0.13F), lerp(cut / Math.max(k, 0.01F), 30, -44), 0);
        // right is side 0: the body leans away and then throws itself after the blow
        this.add(BODY, -9 * up + 3 * cut, (-9 * up + 15 * cut) * s, (13 * up - 9 * cut) * s);
        this.neck(-10 * up, -8 * up, 0, 14 * up);
        this.side((15 * up - 12 * cut) * s);
        this.jaw(30 * bump(t, 6, 12, 20, 28) * w);
        this.y += 1.2F * cut;
        for (int i = 0; i < 6; i++) this.add(TAIL + i, 0, (6 * up - 9 * cut) * s, 0);
        this.flare += 0.8F * k;
    }

    /** Up on the hind legs and three blows of the wings: they land in the ticks 15, 25 and 35. */
    private void blast(float t, float w, float land) {
        float rear = bump(t, 0, 9, 37, 48) * w * land, on = bump(t, 0, 7, 39, 49) * w;
        this.pivot = lerp(land, this.pivot, 13.5F);
        this.add(BODY, -34 * rear, 0, 0);
        this.add(HIPS, 13 * rear, 0, 0);
        this.add(TAIL, 13 * rear, 0, 0);
        this.add(TAIL + 1, 9 * rear, 0, 0);
        this.y += 1.4F * rear + 2.4F * bump(t, 45, 48, 48, 50) * w * land;
        this.free[2] = this.free[3] = Math.max(this.free[2], bump(t, 0, 4, 41, 48) * w * land);
        // wings up at 10, 20 and 30, down at 15, 25 and 35
        float beat = beat(t), late = beat(t - 1.4F);
        this.wings(on, 97 + 42 * beat, 0.9F - 0.25F * clamp01(-(float) Math.sin((t - 10) / 10 * TAU)) * on, 4 - 24 * -Math.min(late, 0), 12 * late);
        this.lag1 = lerp(on, this.lag1, 22 * (late - beat));
        this.lag2 = lerp(on, this.lag2, 26 * (late - beat));
        this.y += 1.8F * on * late;
        this.r[BODY * 3] += 5 * on * beat * land;
        this.neck(3 * on - 5 * on * late, 4 * on - 4 * on * late, 4 * on, 9 * on + 7 * on * late);
        this.jaw(on * 28 * bump(t, 8, 13, 36, 44));
        for (int i = 0; i < 6; i++) this.add(TAIL + i, on * 3 * late, on * 5 * sin(t * 0.05F - i * 0.1F), 0);
        this.flare += on;
    }

    private static float beat(float t) {
        return t < 10 ? -0.4F + 1.4F * ramp(t, 1, 10) : t > 35 ? -1 + 1.2F * ramp(t, 35, 43) : (float) Math.cos((t - 10) / 10 * TAU);
    }

    private void flinch(DragonMotion m, float p, float air) {
        float f = clamp(m.flinch.at(p), -1, 1);
        if (Math.abs(f) < 0.002F) return;
        float s = m.flinchSide;
        this.neck(-15 * f, -10 * f, 5 * f, 13 * f);
        this.side(15 * f * s);
        this.add(BODY, -3 * f, -4 * f * s, 6 * f * s);
        this.y += 1.8F * f * (1 - air);
        this.jaw(24 * Math.max(0, f));
        for (int i = 0; i < 6; i++) this.add(TAIL + i, 3 * f, -7 * f * s, 0);
        this.wings(Math.max(0, f) * 0.35F * (1 - air), 88, 0.12F, 36, 0);
    }

    // ---------------------------------------------------------------- idle life

    private void idle(DragonMotion m, float t, float age) {
        int s = m.idleSide, one = s > 0 ? 0 : 1;
        float end = m.idleLength, sit = clamp01(m.sit.x);
        switch (m.idle) {
            case LOOK -> {
                float a = bump(t, 0, 14, end - 16, end), turn = ramp(t, 10, 26) - 2 * ramp(t, 40, 60) + ramp(t, end - 18, end);
                this.neck(-10 * a, -9 * a, 0, 15 * a);
                this.side(46 * turn * s);
                this.add(HEAD, 0, 0, 13 * bump(t, 24, 28, 36, 40) * s - 11 * bump(t, 58, 62, 70, 76) * s);
            }
            case SHAKE -> this.shake(t);
            case HATCH -> {
                // still rolled up as in the egg; then it tries its legs, falls over them once and shakes itself dry
                float curl = 1 - ramp(t, 20, 44);
                if (curl > 0) this.sleeping(m, age, curl);
                float up = bump(t, 24, 40, 44, 58), slip = bump(t, 32, 37, 39, 46);
                this.neck(-12 * up, -12 * up, 0, 15 * up);
                this.side(17 * up * sin(t * 0.05F));
                this.y += 4 * slip;
                this.add(BODY, 7 * slip, 0, 11 * slip * s);
                this.jaw(24 * bump(t, 40, 44, 48, 54));
                this.shake(t - 48);
            }
            case STRETCH -> {
                // first the front goes down like that of a cat, then the wings open as wide as they are
                float bow = bump(t, 0, 18, 32, 46), wide = bump(t, 36, 50, 66, end);
                this.pivot = lerp(bow, this.pivot, 14);
                this.add(BODY, 15 * bow - 6 * wide, 0, 0);
                this.add(HIPS, -9 * bow, 0, 0);
                this.y += 1.5F * bow;
                this.neck(-3 * bow - 12 * wide, -7 * bow - 10 * wide, -9 * bow, -5 * bow + 15 * wide);
                this.jaw(24 * bump(t, 14, 22, 28, 36));
                for (int i = 0; i < 6; i++) this.add(TAIL + i, (i < 3 ? 7 : 4) * bow + 2 * wide, 0, 0);
                this.free[2] = this.free[3] = Math.max(this.free[2], bump(t, 36, 44, 70, end));
                this.wings(wide, 111 + 3 * sin(t * 0.11F), 0.97F, 6, 0);
                this.lag2 += wide * 6;
                this.flare += wide * 0.5F;
            }
            case YAWN -> {
                float a = bump(t, 0, 18, 36, 50);
                this.neck(-11 * a, -10 * a, -7 * a, 3 * a);
                this.jaw(49 * bump(t, 10, 23, 33, 43) + 7 * bump(t, 45, 47, 48, 52));
                this.add(HEAD, -8 * a, 0, 11 * a * s);
                this.swell[0] += 0.1F * bump(t, 6, 22, 28, 44);
                this.wings(a * 0.3F * (1 - sit), 82, 0.08F, 40, 0);
            }
            case PREEN -> {
                // the head comes round to the shoulder and nibbles between the scales
                float a = bump(t, 0, 22, end - 26, end), n = bump(t, 24, 30, 62, 68);
                this.add(NECK1, 6 * a, 30 * a * s, 0);
                this.add(NECK2, 4 * a, 40 * a * s, 0);
                this.add(NECK3, 6 * a, 42 * a * s, 0);
                this.add(HEAD, 14 * a + 5 * n * sin(t * 0.17F), 36 * a * s, 16 * a * s);
                this.jaw(10 * n * Math.max(0, sin(t * 0.17F)));
                this.wing(one, a * 0.45F, 92, 0.16F, 38, 0);
                this.add(BODY, 0, -5 * a * s, 4 * a * s);
            }
            case WINGS -> {
                float a = bump(t, 0, 12, 34, end), f = bump(t, 12, 16, 30, 36);
                this.wings(a, 104 + 13 * f * sin(t * 0.13F), 0.46F, 24, 0);
                this.lag2 += f * 8 * sin(t * 0.13F - 0.2F);
                this.free[2] = this.free[3] = Math.max(this.free[2], bump(t, 0, 6, 40, end));
                this.add(BODY, -9 * a * (1 - sit), 0, 0);
                this.pivot = lerp(a, this.pivot, 13);
                this.neck(-5 * a, -5 * a, 0, 13 * a);
            }
            case SNIFF -> {
                float a = bump(t, 0, 18, end - 20, end), n = bump(t, 18, 24, end - 26, end - 18);
                this.neck(17 * a, 19 * a, 11 * a, -10 * a + 4 * n * sin(t * 0.12F));
                this.side(26 * n * sin((t - 18) * 0.019F) * s);
                this.y += 1.8F * a;
                this.add(BODY, 4 * a, 0, 0);
            }
            case SWISH -> {
                float a = bump(t, 0, 10, end - 14, end);
                for (int i = 0; i < 6; i++) this.add(TAIL + i, 3 * a, a * (8 + i * 2.6F) * sin(t * 0.034F - i * 0.09F) * s, 0);
                this.side(-12 * a * sin(t * 0.034F) * s);
            }
            case PAW -> {
                float a = bump(t, 0, 6, end - 12, end), c = (t * 0.052F) % 1;
                this.free[2 + one] = Math.max(this.free[2 + one], a);
                this.wing(one, a, 76 - 14 * bump(c, 0, 0.3F, 0.45F, 0.8F), 0.06F, 30 - 26 * bump(c, 0, 0.35F, 0.45F, 0.95F), 0);
                this.neck(11 * a, 11 * a, 6 * a, -2 * a);
                this.side(10 * a * s);
                this.add(BODY, 0, 0, 5 * a * s);
            }
            case POUNCE -> {
                // it wriggles with its behind in the air, jumps on nothing and bites it
                float low = bump(t, 0, 10, 24, 29), jump = bump(t, 25, 31, 32, 39), bite = bump(t, 33, 38, 46, 56);
                this.pivot = lerp(low, this.pivot, 14);
                this.add(BODY, 12 * low - 17 * bump(t, 24, 28, 30, 36) + 10 * bump(t, 32, 37, 40, 48), 0, 0);
                this.y += 2 * low - 12 * jump + 1.6F * bite;
                this.z -= 5 * bump(t, 26, 34, 42, end);
                this.add(HIPS, 0, 11 * low * sin(t * 0.13F), 0);
                for (int i = 0; i < 6; i++) this.add(TAIL + i, 9 * low, (7 + i * 3) * low * sin(t * 0.13F - i * 0.1F), 0);
                for (int i = 0; i < 4; i++) this.free[i] = Math.max(this.free[i], bump(t, 25, 28, 36, 41));
                this.neck(6 * low + 14 * bite, 6 * low + 15 * bite, 8 * bite, -10 * low - 9 * bite);
                this.jaw(33 * bump(t, 27, 32, 36, 38) + 14 * bite * Math.max(0, sin(t * 0.15F)));
                this.side(24 * bite * sin(t * 0.075F) * s);
                this.wings(jump, 126, 0.6F, 20, 0);
                this.flare += 0.4F * jump;
            }
            case CHASE -> {
                float a = bump(t, 0, 8, end - 10, end);
                this.side(64 * a * s);
                this.neck(6 * a, 6 * a, 0, 4 * a);
                this.jaw(a * 26 * Math.max(0, sin(t * 0.09F)));
                for (int i = 0; i < 6; i++) this.add(TAIL + i, 2 * a, -13 * a * s, 0);
                this.y += 0.8F * a;
                this.add(BODY, 0, 0, -6 * a * s);
            }
            default -> {
            }
        }
    }

    /** It begins at the head and runs to the tip of the tail. */
    private void shake(float t) {
        float hz = 0.16F;
        float h = bump(t, 2, 7, 24, 32), b = bump(t, 7, 13, 28, 36), l = bump(t, 13, 20, 33, 45);
        this.neck(8 * h, 8 * h, 0, -4 * h);
        this.add(HEAD, 0, 12 * h * sin(t * hz), 25 * h * sin(t * hz));
        this.add(NECK3, 0, 9 * h * sin(t * hz - 0.1F), 0);
        this.add(NECK2, 0, 6 * b * sin(t * hz - 0.2F), 0);
        this.add(BODY, 0, 3 * b * sin(t * hz - 0.3F), 8 * b * sin(t * hz - 0.3F));
        this.add(HIPS, 0, 0, -6 * b * sin(t * hz - 0.42F));
        this.y += 0.9F * b;
        for (int i = 0; i < 6; i++) this.add(TAIL + i, 0, l * (6 + i * 2.6F) * sin(t * hz - 0.5F - i * 0.1F), 0);
        this.wing(0, b * 0.5F, 88 + 12 * sin(t * hz - 0.3F), 0.16F, 38, 0);
        this.wing(1, b * 0.5F, 88 - 12 * sin(t * hz - 0.3F), 0.16F, 38, 0);
    }

    // ---------------------------------------------------------------- the rest of it

    private void tail(DragonMotion m, float p, float t, float sleep, float ground, float perch) {
        float w = 1 - sleep * 0.92F, idle = ground * w * (1 - m.walking.at(p) * 0.6F);
        float seed = hash(m.b.id, 1);
        for (int i = 0; i < 6; i++) {
            float bend = lerp(p, m.oldBend[i], m.bend[i]), droop = lerp(p, m.oldDroop[i], m.droop[i]);
            this.add(TAIL + i, droop * w, bend * w, 0);
            this.add(TAIL + i, idle * (0.8F + i * 0.35F) * drift(t * 0.0081F - i * 0.07F + seed), (idle * (2 + i * 1.15F) + perch * 3) * drift(t * 0.0112F * (0.6F + 0.4F * m.tempo) - i * 0.085F + seed), 0);
        }
    }

    // ---------------------------------------------------------------- the end

    /** How much every part already lies as the dead lie: 1 is their pose and nothing else. */
    private float still, lying;
    private final float[] deadWings = new float[2];

    private void end(DragonMotion m, float p, float t) {
        switch (m.end) {
            case FALL -> this.plunge(m, p, t);
            case CRASH -> this.crash(m, p, t);
            case COLLAPSE -> this.collapse(m, p, t);
            case LET_GO -> this.letGo(m, p, t);
            default -> {
            }
        }
    }

    /** The pose of the dead, by body, legs, tail and neck, on the ground that is there. */
    private void lie(DragonMotion m, float p, float body, float legs, float tail, float neck) {
        float[] pose = this.rig.pose("dead");
        this.blend(pose, body, 0, TAIL);
        this.blend(pose, tail, TAIL, NECK1);
        this.blend(pose, neck, NECK1, THIGH);
        this.blend(pose, legs, THIGH, ARM);
        this.x += (pose[CORE * 3] - this.x) * body;
        this.y += (pose[CORE * 3 + 1] + this.rig.fallen - this.y) * body;
        this.z += (pose[CORE * 3 + 2] - this.z) * body;
        for (int i = 0; i < 4; i++) this.swell[i] = lerp(body, this.swell[i], 1);
        this.still = body;
        this.lying = Math.min(body, tail);
        this.y -= m.lieY.at(p) * body;
        this.turnAll(m, p, -m.liePitch.at(p) * body, m.lieRoll.at(p) * body, 24, 0);
    }

    /** Turns the whole body around a point of its middle line: over its nose, and around its own length. */
    private void turnAll(DragonMotion m, float p, float pitch, float roll, float py, float pz) {
        if (Math.abs(pitch) + Math.abs(roll) < 0.01F) return;
        this.hinge(m, p, clamp01(m.sleep.at(p)));
        this.solver.turn(this.r, pitch, roll, this.place, this.x, this.y - py, this.z - pz);
        this.x = this.place[0];
        this.y = this.place[1] + py;
        this.z = this.place[2] + pz;
    }

    private final float[] place = new float[3];

    /** Out of the sky: the air tears the wings up, one folds first, and what it still does does not hold it. */
    private void plunge(DragonMotion m, float p, float t) {
        float s = lerp(p, m.oldEndTime, m.endTime) * m.tempo;
        float beat = this.limbs(m, t, s), flat = lerp(p, m.oldFlat, m.flat);
        if (flat > 0) {
            this.lie(m, p, flat, flat, flat, flat);
            this.wide(0, flat, flat);
        }
        this.turnAll(m, p, m.nose.at(p) - 14 * beat, m.barrel.at(p) + m.rock(s) * ramp(m.nose.at(p), 8, 34), 13, -2);
    }

    /** What wings, legs, neck and tail do while they fall; gives back how much it beats its wings once more. */
    private float limbs(DragonMotion m, float t, float s) {
        float loose = ramp(s, 3, 16), shock = bump(s, 0, 3, 6, 15);
        int one = m.endSide > 0 ? 0 : 1;
        float beat = 0.9F * bump(s, 40, 45, 48, 60) + 0.55F * bump(s, 82, 87, 89, 101);
        this.neck(-20 * shock, -16 * shock, 0, 8 * shock);
        this.jaw(40 * shock + loose * 9 * (1 + drift(t * 0.03F)));
        this.add(BODY, -7 * shock, 0, 0);
        for (int side = 0; side < 2; side++) {
            float fold = side == one ? ramp(s, 7, 19) : ramp(s, 27, 44);
            float tear = drift(t * 0.13F * m.tempo + side * 0.37F), try_ = beat * (side == one ? 0.45F : 1);
            this.wing(side, loose, 141 - 12 * (1 - fold) + 8 * tear - 78 * try_, lerp(fold, 0.86F, 0.2F) + 0.07F * drift(t * 0.19F + side) + 0.35F * try_, 12 + 24 * fold + 6 * drift(t * 0.11F + side), 9 * drift(t * 0.09F - side * 0.2F));
        }
        this.lag1 = loose * 5 * drift(t * 0.15F) - 10 * beat;
        this.lag2 = loose * (13 + 8 * drift(t * 0.21F)) - 16 * beat;
        // legs, neck and tail trail behind what falls
        for (int side = 0; side < 2; side++) {
            int l = side * LEG_SIDE;
            this.r[(THIGH + l) * 3] += (84 + 15 * drift(t * 0.05F + side * 0.4F) - this.r[(THIGH + l) * 3]) * loose;
            this.r[(SHIN + l) * 3] += (-38 + 24 * drift(t * 0.06F + side * 0.3F) - this.r[(SHIN + l) * 3]) * loose;
            this.add(THIGH + l, 0, (side == 0 ? 1 : -1) * 9 * loose, 0);
        }
        float throwAbout = loose * (0.7F + 0.6F * m.young);
        this.neck(-9 * loose + 11 * throwAbout * drift(t * 0.047F), -11 * loose + 13 * throwAbout * drift(t * 0.047F - 0.12F), -6 * loose, 14 * throwAbout * drift(t * 0.047F - 0.26F) - 8 * loose);
        this.side(34 * throwAbout * drift(t * 0.036F + 0.2F));
        for (int i = 0; i < 6; i++) this.add(TAIL + i, loose * (6 + 4 * drift(t * 0.05F - i * 0.13F)), throwAbout * 13 * drift(t * 0.042F - i * 0.14F), 0);
        this.y -= 2.4F * beat;
        return beat;
    }

    /** The ground takes it: the body first, the wings fall open one after the other, and the neck strikes last. */
    private void crash(DragonMotion m, float p, float t) {
        float u = m.ended(p), k = m.hit;
        int one = m.endSide > 0 ? 0 : 1;
        // everything goes on as it was, until the ground has it
        this.limbs(m, t, Math.max(m.fell, 0) + lerp(p, m.oldEndTime, m.endTime) * m.tempo);
        float jolt = bump(u, 0, 0.05F, 0.12F, 0.30F), neck = strike(u, 0.16F, 0.38F);
        this.neck(-24 * jolt * k, -20 * jolt * k, 0, 20 * jolt * k);
        this.side(20 * jolt * m.endSide);
        this.jaw(30 * jolt);
        for (int i = 0; i < 6; i++) this.add(TAIL + i, 11 * k * bump(u, 0.02F, 0.12F, 0.2F, 0.44F), 0, 0);
        this.lie(m, p, ramp(u, 0, 0.13F), ramp(u, 0.02F, 0.24F), strike(u, 0.10F, 0.52F), neck);
        // it gives, springs up once and comes down again
        float up = bump(u, 0.10F, 0.18F, 0.20F, 0.30F) * k * (0.7F + 0.8F * m.young);
        this.y += 1.7F * bump(u, 0, 0.03F, 0.06F, 0.12F) * k - 4.2F * up;
        this.r[BODY * 3 + 2] += 7 * up * m.endSide;
        this.neck(-7 * bump(u, 0.38F, 0.43F, 0.45F, 0.54F) * k, -6 * bump(u, 0.38F, 0.43F, 0.45F, 0.54F) * k, 0, 0);
        this.wide(one, ramp(u, 0.06F, 0.34F), ramp(u, 0.14F, 0.62F));
        this.sigh(bump(u, 0.55F, 0.68F, 0.7F, 0.95F));
        this.turnAll(m, p, m.nose.at(p), m.barrel.at(p), 13, -2);
    }

    /** On its feet: it staggers, one leg gives way, it stands up once more, and then the chest goes down. */
    private void collapse(DragonMotion m, float p, float t) {
        float u = m.ended(p);
        int s = m.endSide, one = s > 0 ? 0 : 1;
        float reel = bump(u, 0, 0.06F, 0.15F, 0.24F), knee = bump(u, 0.20F, 0.30F, 0.35F, 0.46F), again = bump(u, 0.38F, 0.48F, 0.52F, 0.60F);
        float chest = strike(u, 0.52F, 0.66F), neck = strike(u, 0.70F, 0.86F), held = bump(u, 0.52F, 0.62F, 0.70F, 0.85F);
        this.neck(-17 * reel, -14 * reel, 0, 14 * reel);
        this.jaw(38 * reel + 18 * again + 12 * held);
        this.side(24 * reel * sin(u * 9) * s);
        this.add(BODY, 0, 8 * reel * sin(u * 7) * s, 15 * reel * sin(u * 8 + 0.1F) * s);
        this.x += 4.2F * reel * sin(u * 8) * s;
        // the hind leg of one side
        this.pivot = lerp(knee, this.pivot, 2);
        this.add(BODY, -14 * knee, 0, 17 * knee * s);
        this.y += 5.2F * knee;
        this.neck(9 * knee, 9 * knee, 2 * knee, -6 * knee);
        // up again, and everything trembles with it
        float tremble = again * drift(t * 0.35F);
        this.y -= 0.8F * again - 0.35F * tremble;
        this.neck(-14 * again + 1.8F * tremble, -13 * again + 2.4F * tremble, 0, 12 * again + 2.4F * tremble);
        this.add(BODY, -5 * again, 0, 2 * tremble);
        this.jaw(16 * again);
        this.wings(0.5F * again, 90, 0.1F, 38, 0);
        for (int i = 0; i < 6; i++) this.add(TAIL + i, 4 * knee - 3 * again, 6 * reel * sin(u * 8 - i * 0.1F) * s, 0);
        // the wrist of one wing slips away first, then the other, and the hind legs last
        this.free[2 + one] = Math.max(this.free[2 + one], ramp(u, 0.52F, 0.64F));
        this.free[3 - one] = Math.max(this.free[3 - one], ramp(u, 0.56F, 0.68F));
        this.free[one] = Math.max(this.free[one], ramp(u, 0.56F, 0.68F));
        this.free[1 - one] = Math.max(this.free[1 - one], ramp(u, 0.60F, 0.74F));
        this.lie(m, p, chest, ramp(u, 0.56F, 0.76F), ramp(u, 0.5F, 0.9F), neck);
        this.r[BODY * 3 + 2] += 8 * bump(u, 0.52F, 0.61F, 0.62F, 0.68F) * s;
        this.y += 1.3F * bump(u, 0.65F, 0.67F, 0.68F, 0.71F) - 1.8F * bump(u, 0.68F, 0.715F, 0.72F, 0.77F);
        // the head is held up while the chest already lies
        float up = held * (1 - neck);
        this.neck(-15 * up, -13 * up, 0, 19 * up);
        this.neck(-5 * bump(u, 0.86F, 0.885F, 0.89F, 0.94F), -4 * bump(u, 0.86F, 0.885F, 0.89F, 0.94F), 0, 0);
        this.wide(one, ramp(u, 0.54F, 0.86F), ramp(u, 0.60F, 0.97F));
        this.sigh(bump(u, 0.72F, 0.79F, 0.80F, 0.92F));
    }

    /** Asleep, sitting or in the water: nothing holds it any more. */
    private void letGo(DragonMotion m, float p, float t) {
        float u = m.ended(p), free = ramp(u, 0, 0.35F);
        if (m.fell > 0) this.limbs(m, t, m.fell + lerp(p, m.oldEndTime, m.endTime) * m.tempo);
        int one = m.endSide > 0 ? 0 : 1;
        for (int i = 0; i < 4; i++) this.free[i] = Math.max(this.free[i], free);
        this.lie(m, p, ramp(u, 0, 0.66F), ramp(u, 0.08F, 0.7F), ramp(u, 0.15F, 0.92F), ramp(u, 0.12F, 0.88F));
        this.wide(one, ramp(u, 0.1F, 0.8F), ramp(u, 0.2F, 0.98F));
        this.sigh(bump(u, 0.1F, 0.3F, 0.35F, 0.8F));
        this.turnAll(m, p, m.nose.at(p), m.barrel.at(p), 13, -2);
        // in the water the limbs come after the body
        float drag = clamp(-m.vy / m.unit, 0, 3) * (1 - u) * 5;
        for (int i = 0; i < 6; i++) this.add(TAIL + i, drag, 0, 0);
        this.neck(-drag, -drag, 0, 0);
    }

    private void wide(int one, float first, float second) {
        this.deadWings[one] = first;
        this.deadWings[1 - one] = second;
    }

    /** The last air goes out of the chest. */
    private void sigh(float w) {
        this.swell[0] += 0.10F * w;
        this.swell[1] += 0.05F * w;
        this.jaw(9 * w);
    }

    private boolean hinged;

    /** Once per frame, before the body is turned as a whole. */
    private void hinge(DragonMotion m, float p, float sleep) {
        if (this.hinged) return;
        this.hinged = true;
        // the body turns around a point between shoulders and hips and not around its front
        float[] was = new float[9], is = new float[9];
        Rig.euler(was, this.rig.rest[0], 0, 0);
        Rig.euler(is, this.r[0], this.r[1], this.r[2]);
        float turned = Math.abs(this.r[0] - this.rig.rest[0]) + Math.abs(this.r[1]) + Math.abs(this.r[2]);
        float alive = 1 - this.still;
        float low = Math.max(sleep, clamp01(m.sit.at(p)));
        if (turned > 0.01F && alive > 0) {
            float k = this.pivot * alive * (1 - low);
            this.x += (was[2] - is[2]) * k;
            this.y += (was[5] - is[5]) * k;
            this.z += (was[8] - is[8]) * k;
        }
    }

    /** Wings, pivot, feet, tail on the floor, and all that hangs on the skeleton. */
    private void finish(DragonMotion m, float p, float air, float sleep) {
        for (int side = 0; side < 2; side++) if (this.wingUse[side] > 0) this.spread(side, clamp01(m.contact.at(p)));
        for (int side = 0; side < 2; side++) this.blend(this.rig.pose("dead"), this.deadWings[side], ARM + side * ARM_SIDE, ARM + (side + 1) * ARM_SIDE);
        this.lag1 = this.lag2 = 0;
        this.hinge(m, p, sleep);
        float alive = 1 - this.still;
        this.solver.body(this.r, this.y, this.z, this.x);
        float contact = clamp01(m.contact.at(p)) * (1 - clamp01(m.shoulder.at(p))) * alive;
        if (contact > 0.01F) this.plant(m, p, contact);
        float flat = Math.max(1 - air, 0) * (1 - clamp01(m.swim.at(p))) * (1 - clamp01(m.shoulder.at(p))) * (1 - this.lying);
        if (flat > 0.02F) this.solver.lay(this.r, 22.6F, flat);
        this.solver.mouth(this.r, this.mouth, this.throat);
        this.hang(m, p, air, sleep, 1 - alive);
    }

    /** One wing as the moves want it: the shoulder lifts, elbow and fingers open together, the tips come later. */
    private void spread(int side, float planted) {
        float w = clamp01(this.wingUse[side]), k = side == 0 ? 1 : -1, open = this.wingOpen[side];
        int a = side * ARM_SIDE;
        // while the wrist stands on the floor the fingers stay folded, or they would go into it
        float fan = open * (1 - 0.75F * planted * (1 - clamp01(this.free[2 + side])));
        this.mix(ARM + a, w, this.wingSweep[side], this.wingTwist[side] * k, this.wingUp[side] * k);
        this.mix(FORE + a, w, lerp(open, -90, -44), 0, (lerp(open, -14, -5) + this.lag1) * k);
        for (int i = 0; i < 4; i++) {
            float folded = i == 0 ? 120 : i == 1 ? 130 : i == 2 ? 145 : 160, wide = i == 0 ? 33 : i == 1 ? 65 : i == 2 ? 99 : 133;
            float turn = lerp(fan, folded, wide), bend = this.lag2 * (1 - i * 0.12F);
            float in = (float) Math.toRadians(turn);
            this.mix(FINGER + i * 2 + a, w, turn, -bend * (float) Math.sin(in) * k, bend * (float) Math.cos(in) * k);
        }
        this.mix(WEB + 5 + a, w, lerp(open, -90, -83), lerp(open, 6, 0) * (side == 0 ? 1 : 1), 0);
        this.mix(CLAW + a, w, side == 0 ? -180 : 0, 40, side == 0 ? 90 : 90);
    }

    private void mix(int bone, float w, float rx, float ry, float rz) {
        int b = bone * 3;
        this.r[b] += wrap(rx - this.r[b]) * w;
        this.r[b + 1] += wrap(ry - this.r[b + 1]) * w;
        this.r[b + 2] += wrap(rz - this.r[b + 2]) * w;
    }

    private final float[] now = new float[3], before = new float[15];

    /** Brings every foot to where it stands in the world. */
    private void plant(DragonMotion m, float p, float contact) {
        double bx = lerp(p, m.ox, m.x), by = lerp(p, m.oy, m.y), bz = lerp(p, m.oz, m.z);
        double turn = Math.toRadians(180 - m.heading(p)), sin = Math.sin(turn), cos = Math.cos(turn);
        for (int i = 0; i < 4; i++) {
            float w = contact * (1 - clamp01(this.free[i]));
            if (w <= 0.005F) continue;
            DragonMotion.Foot f = m.feet[i];
            double wx = (lerp(p, f.ox, f.x) - bx) / m.unit, wz = (lerp(p, f.oz, f.z) - bz) / m.unit;
            float tx = (float) -(wx * cos - wz * sin), tz = (float) (wx * sin + wz * cos);
            float ty = this.rig.home[i][1] - (float) ((lerp(p, f.oy, f.y) - by) / m.unit);
            this.solver.effector(this.r, i, this.now);
            float yaw = wrap(f.oldYaw + wrap(f.yaw - f.oldYaw) * p - m.heading(p));
            float tip = i < 2 ? lerp(p, f.oldTip, f.tip) : 0, close = Math.min(w * 4, 1);
            int from = i < 2 ? THIGH + i * LEG_SIDE : ARM + (i - 2) * ARM_SIDE, length = i < 2 ? 5 : 2;
            if (close < 1) System.arraycopy(this.r, from * 3, this.before, 0, length * 3);
            this.solver.reach(this.r, i, lerp(w, this.now[0], tx), lerp(w, this.now[1], ty), lerp(w, this.now[2], tz), w, clamp(yaw, -60, 60), tip);
            // a foot that hardly stands any more goes over into the pose without a jump
            if (close < 1) for (int k = 0; k < length * 3; k++) this.r[from * 3 + k] = this.before[k] + wrap(this.r[from * 3 + k] - this.before[k]) * close;
        }
    }

    /** Horns, crests, plumes, leaves, rocks and fins: they stand up in anger and swing with the rest. */
    private void hang(DragonMotion m, float p, float air, float sleep, float dead) {
        if (this.extra.length == 0) return;
        float[] roar = this.rig.extra("roar2"), fly = this.rig.extra("flying"), dive = this.rig.extra("diving"), lie = this.rig.extra("sleeping"), gone = this.rig.extra("dead");
        float flare = clamp(this.flare, 0, 1.2F) * (1 - dead), d = clamp01(m.dive.at(p)) * air, t = m.age + p;
        float wind = (0.25F + clamp01(m.speed * 1.4F) * 0.75F) * (1 - sleep * 0.8F) * (1 - dead), yaw = clamp(m.turn, -8, 8);
        for (int i = 0; i < this.extra.length; i++)
            this.extra[i] = roar[i] * flare + fly[i] * air * (1 - d) + dive[i] * d + lie[i] * sleep * (1 - dead) + gone[i] * dead;
        for (int i = 0; i < this.rig.extras.length; i++) {
            float soft = softness(this.rig.extras[i]);
            if (soft == 0) continue;
            float o = i * 0.137F;
            this.extra[i * 3] += soft * wind * 5 * sin(t * 0.041F - o) + soft * m.heave.at(p) * 8;
            this.extra[i * 3 + 1] += soft * (wind * 5 * sin(t * 0.033F - o * 1.7F) - yaw * 1.6F);
        }
    }

    private static float softness(String name) {
        if (name.startsWith("Plume") || name.startsWith("Crest") || name.contains("Plume")) return 0.8F;
        if (name.startsWith("Whisker") || name.startsWith("Streamer") || name.startsWith("Beard") || name.startsWith("Vine")) return 1.3F;
        if (name.contains("Leaf") || name.contains("Fin") || name.contains("Sail") || name.startsWith("Fan") || name.contains("Fern") || name.contains("Moss")) return 0.6F;
        return 0;
    }
}
