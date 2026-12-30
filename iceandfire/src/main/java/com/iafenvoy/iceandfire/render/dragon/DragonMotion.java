package com.iafenvoy.iceandfire.render.dragon;

import static com.iafenvoy.iceandfire.render.dragon.Ease.*;

/**
 * How one dragon moves, as its body feels it: weights on springs, feet that stand in the world, wings that push the air.
 * Lives on the client only, steps once per tick from what the entity does and changes nothing of it. {@link Posture}
 * makes the pose of every frame out of this.
 */
public final class DragonMotion {
    public enum Act {NONE, BITE, SHAKE, TAIL, SPIT, BLAST, ROAR, EPIC, SPEAK, EAT, PET, SNAP, CLAWS, LASH, STOMP, LIMP, CURL}

    /** Small things that they do on their own when nothing happens. */
    enum Idle {NONE, LOOK, SHAKE, STRETCH, YAWN, PREEN, WINGS, SNIFF, SWISH, PAW, POUNCE, CHASE, HATCH}

    /** The floor near a place: the highest one not higher than reach over y and not deeper than reach under it, or NaN. */
    public interface Floor {
        double under(double x, double y, double z, double reach);
    }

    /** What happens to the outside of the body, for sounds and dust. */
    public interface Sounds {
        void flap(float strength);

        void step(double x, double y, double z, float weight);

        void blast();

        /** A body hits the ground, with a force between 0 and 1.5. */
        void crash(float force);

        /** A knee, a neck: something lesser of it. */
        void thud(float force);

        /** It slides on over the ground. */
        void scuff(float speed);

        /** Into the water with all its weight. */
        void splash(float force);

        /** It lies there for good. */
        void rest();

        /** What is left of its breath goes out. */
        void expire(float left);
    }

    /** How it dies: out of the sky and into the ground, on its feet, or where it rests. In the end it lies. */
    enum End {NONE, FALL, CRASH, COLLAPSE, LET_GO, LIES}

    /** What the entity does in this tick. */
    public static final class Body {
        public double x, y, z;
        /** Heading, where it looks from there, and how the whole body is tipped in the air. */
        public float yaw, lookYaw, lookPitch, pitch;
        /** Blocks for 16 units of the model. */
        public float size;
        public int id, stage, breathTicks, actTick;
        public boolean flying, hovering, swimming, onGround, sitting, sleeping, breathing, shoulder, ridden, hurt, tackling, gliding;
        public boolean dead;
        /** It has something better to do than to yawn or to scratch itself. */
        public boolean alert;
        public Act act = Act.NONE;
    }

    static final class Foot {
        double x, y, z, ox, oy, oz, fromX, fromY, fromZ;
        float t = 1, time = 8, yaw, oldYaw, fromYaw, tip, oldTip;

        boolean stands() {
            return this.t >= 1;
        }
    }

    /** Where the feet of all dragons stand below them, right and left: hind ones, then those of the wings. */
    private static final float[][] HOME = {{-3.7F, 1.1F}, {3.7F, 1.1F}, {-22.87F, -10.1F}, {22.87F, -10.1F}};
    /** Who sits has its hind feet so much further forward. */
    private static final float SEAT = 5.8F;
    final Body b;
    private final Floor floor;
    private final Sounds sounds;
    private boolean started;
    int age;
    float unit, tempo;
    double x, y, z, ox, oy, oz;
    float vx, vy, vz, turn, speed;
    private float oldSpeed;
    // heading that is seen; spin is what a young one adds when it runs after its tail
    float yaw, oldYaw, spin;
    final Spring pitch = new Spring(), roll = new Spring(), sway = new Spring();
    final Spring air = new Spring(), hover = new Spring(), dive = new Spring(), swim = new Spring(), sit = new Spring(), sleep = new Spring(), shoulder = new Spring();
    final Spring brake = new Spring(), tackle = new Spring(), contact = new Spring(1), wings = new Spring(), effort = new Spring(), push = new Spring();
    final Spring heave = new Spring(), stair = new Spring(), slopeY = new Spring(), slopePitch = new Spring(), slopeRoll = new Spring(), lean = new Spring();
    final Spring lookYaw = new Spring(), lookPitch = new Spring(), lookLate = new Spring(), climb = new Spring();
    final Spring inhale = new Spring(), blow = new Spring(), flinch = new Spring(), ridden = new Spring();
    float flinchSide = 1;
    // steps
    final Foot[] feet = {new Foot(), new Foot(), new Foot(), new Foot()};
    float gait, oldGait, stride = 20;
    final Spring walking = new Spring(), running = new Spring();
    private boolean moving;
    // wings
    float flap, oldFlap;
    private int launch = -1, strokes, rest;
    float launched = 99, oldLaunched = 99;
    private boolean wasAir, wasGround = true, wasAsleep;
    /** What it does as soon as it stands quietly. */
    private Idle soon = Idle.NONE;
    // tail: where every piece points to in the world, and what is left between them
    private final Spring[] tailYaw = new Spring[6], tailPitch = new Spring[6];
    final float[] bend = new float[6], oldBend = new float[6], droop = new float[6], oldDroop = new float[6];
    // what it is doing, and what it did before while that fades out
    Act act = Act.NONE, lastAct = Act.NONE;
    float actTime, oldActTime, lastActTime, lastActFade, oldLastActFade;
    int variant;
    Idle idle = Idle.NONE;
    float idleTime, oldIdleTime, idleLength;
    int idleSide = 1;
    private int nextIdle = 60, idles;
    // light of the breath
    float litFrom, oldLitFrom, litTo, oldLitTo, glow, oldGlow;
    private int lastBreath;
    // the end of it
    End end = End.NONE;
    float endTime, oldEndTime, endLength = 1, hit, young, fell, flat, oldFlat;
    int endSide = 1;
    private float plunge;
    private int held;
    private boolean wet, asleep;
    final Spring nose = new Spring(), barrel = new Spring(), lieY = new Spring(), liePitch = new Spring(), lieRoll = new Spring();

    public DragonMotion(Body body, Floor floor, Sounds sounds) {
        this.b = body;
        this.floor = floor;
        this.sounds = sounds;
        for (int i = 0; i < 6; i++) {
            this.tailYaw[i] = new Spring();
            this.tailPitch[i] = new Spring();
        }
    }

    /** Everything at once where it belongs, without a way: for the first tick and after a leap. */
    public void settle() {
        Body b = this.b;
        this.started = true;
        this.x = this.ox = b.x;
        this.y = this.oy = b.y;
        this.z = this.oz = b.z;
        this.yaw = this.oldYaw = b.yaw;
        this.vx = this.vy = this.vz = this.turn = this.spin = 0;
        this.scale();
        boolean up = b.flying || b.hovering;
        this.wasAir = up;
        this.wasGround = b.onGround;
        this.air.set(up ? 1 : 0);
        this.wings.set(up ? 1 : 0);
        this.contact.set(up || b.swimming ? 0 : 1);
        this.hover.set(b.hovering ? 1 : 0);
        this.sit.set(b.sitting && !b.sleeping ? 1 : 0);
        this.sleep.set(b.sleeping ? 1 : 0);
        this.swim.set(b.swimming ? 1 : 0);
        this.shoulder.set(b.shoulder ? 1 : 0);
        this.end = End.NONE;
        this.nose.set(0);
        this.barrel.set(0);
        if (b.dead) {
            // whoever comes later finds it where it lies, unless it is still up in the air
            float gap = this.gap(3);
            this.start(gap > 14 && !b.onGround && !b.swimming ? End.FALL : End.LIES);
            this.ground(1);
        }
        this.lookYaw.set(b.lookYaw);
        this.lookLate.set(b.lookYaw);
        this.lookPitch.set(b.lookPitch);
        this.launch = -1;
        for (int i = 0; i < 4; i++) {
            Foot f = this.feet[i];
            this.goal(i, b.x, b.z, b.yaw, f);
            f.ox = f.x;
            f.oy = f.y;
            f.oz = f.z;
            f.t = 1;
            f.yaw = f.oldYaw = b.yaw;
            f.tip = f.oldTip = 0;
        }
        for (int i = 0; i < 6; i++) {
            this.tailYaw[i].set(b.yaw);
            this.tailPitch[i].set(0);
            this.bend[i] = this.oldBend[i] = this.droop[i] = this.oldDroop[i] = 0;
        }
    }

    private void scale() {
        this.unit = Math.max(this.b.size, 0.05F) / 16;
        this.tempo = clamp(1.55F / (float) Math.pow(Math.max(this.b.size, 0.3F), 0.38), 0.62F, 1.8F);
    }

    /** One tick later. */
    public void tick() {
        Body b = this.b;
        if (!this.started || Math.abs(b.x - this.x) + Math.abs(b.y - this.y) + Math.abs(b.z - this.z) > 6 + b.size * 2) this.settle();
        this.age++;
        this.scale();
        this.ox = this.x;
        this.oy = this.y;
        this.oz = this.z;
        this.x = b.x;
        this.y = b.y;
        this.z = b.z;
        this.vx += ((float) (this.x - this.ox) - this.vx) * 0.45F;
        this.vy += ((float) (this.y - this.oy) - this.vy) * 0.45F;
        this.vz += ((float) (this.z - this.oz) - this.vz) * 0.45F;
        this.ending();
        this.head();
        this.speed = (float) Math.sqrt(this.vx * this.vx + this.vz * this.vz);
        this.states();
        this.steps();
        this.flight();
        this.tail();
        this.acts();
        this.breath();
    }

    private void head() {
        Body b = this.b;
        boolean fixed = b.shoulder || b.sleeping || b.dead;
        this.oldYaw = this.yaw;
        float want = wrap(b.yaw + this.spin - this.yaw);
        this.yaw = fixed ? this.yaw + want : this.yaw + clamp(want * 0.4F, -24, 24);
        this.turn += (this.yaw - this.oldYaw - this.turn) * 0.5F;
        float quick = 1.2F + this.tempo;
        this.lookYaw.to(clamp(wrap(b.lookYaw), -80, 80), quick, 0.75F);
        this.lookLate.to(this.lookYaw.x, quick * 1.3F, 0.7F);
        this.lookPitch.to(clamp(b.lookPitch, -70, 70), quick, 0.8F);
        this.flinch.to(0, 1.6F * this.tempo, 0.35F);
        if (b.hurt) {
            this.flinch.v = Math.min(this.flinch.v + 0.42F, 0.6F);
            this.flinchSide = hash(b.id, this.age) < 0.5F ? -1 : 1;
        }
        this.ridden.to(b.ridden ? 1 : 0, 1, 1);
    }

    private void states() {
        Body b = this.b;
        float q = this.tempo;
        boolean up = (b.flying || b.hovering) && !b.dead;
        this.oldLaunched = this.launched;
        if (up && !this.wasAir && this.contact.x > 0.5F) {
            this.launch = 0;
            this.launched = this.oldLaunched = 0;
            this.flap = this.oldFlap = 0.62F;
            this.effort.set(0);
        }
        this.launched += q;
        boolean crouching = this.launch >= 0 && this.launched < 5;
        if (this.launch >= 0 && this.launched > 24) this.launch = -1;
        double under = this.floor.under(this.x, this.y, this.z, b.size * 1.4);
        float gap = Double.isNaN(under) ? 99 : (float) (this.y - under) / this.unit;
        boolean falling = this.end == End.FALL || !b.dead && !up && !b.onGround && !b.swimming && gap > 5;
        boolean aloft = up && !crouching || falling;
        this.air.to(aloft ? 1 : 0, 1.5F * q, 1);
        this.wings.to(up || falling ? 1 : 0, (up ? 2.2F : 1.3F) * q, 0.95F);
        this.contact.to(b.dead && this.end != End.COLLAPSE || b.swimming && !b.onGround || b.shoulder ? 0 : up ? this.launched < 8 && this.launch >= 0 ? 1 : 0 : gap < 7 || b.onGround ? 1 : 0, 2.6F * q, 1);
        this.hover.to(b.dead ? 0 : b.hovering || this.speed < 0.12F * (float) Math.sqrt(b.size) ? 1 : 0, 0.9F * q, 1);
        float down = -this.vy;
        this.dive.to(!b.dead && aloft && !b.hovering && gap > 40 && down > 0.22F && down > this.speed * 0.45F || b.tackling && aloft && !b.dead ? 1 : 0, 1.4F * q, 0.9F);
        this.tackle.to(b.tackling && aloft && gap < 70 ? 1 : 0, 1.8F * q, 0.9F);
        this.brake.to(!b.dead && aloft && this.launch < 0 && down > 0.015F && gap < 26 && !b.tackling || !b.dead && falling && gap < 40 ? 1 : 0, 1.5F * q, 0.85F);
        this.swim.to(b.swimming && !up ? 1 : 0, 0.9F * q, 1);
        this.sit.to(b.sitting && !b.sleeping && !up ? 1 : 0, 0.75F * q, 0.8F);
        this.sleep.to(b.sleeping && !up ? 1 : 0, 0.55F * q, 0.95F);
        this.shoulder.to(b.shoulder ? 1 : 0, 1.5F, 0.9F);
        this.climb.to(clamp(this.vy / (0.12F + this.speed) * 35, -40, 40), 1.2F * q, 0.9F);
        if (b.onGround && !this.wasGround && !b.swimming && !b.dead) {
            this.heave.v += clamp(-this.vy * 6 / Math.max(this.unit * 16, 0.6F) + 0.6F, 0, 2.4F);
            if (this.air.x > 0.2F) {
                this.sounds.step(this.x, this.y, this.z, 1.6F);
                this.soon = Idle.WINGS;
            }
        }
        this.heave.to(0, 1.5F * q, 0.45F);
        // up a step the feet go at once and the body comes after
        float jump = (float) (this.y - this.oy);
        this.stair.to(0, 1.7F + 0.6F * q, 1);
        if (Math.abs(jump) > 0.25F && Math.abs(jump) < 2.2F && this.contact.x > 0.8F && !up && (b.onGround || jump > 0)) this.stair.x = clamp(this.stair.x + jump / this.unit, -20, 20);
        this.wasGround = b.onGround;
        this.wasAir = up;
        this.lean.to(aloft ? 0 : clamp(this.speed / this.unit * 1.1F, 0, 9), 1.2F * q, 0.6F);
        // in a turn the lift also has to hold it against the way it wants to go: tan(bank) = speed * turn / gravity
        float bank = (float) Math.toDegrees(Math.atan(this.speed * Math.toRadians(this.turn) / 0.08F));
        this.roll.to(-clamp(bank, -58, 58) * this.air.x, 1.0F * q, 0.75F);
        this.pitch.to(b.pitch * this.air.x, 1.6F * q, 0.9F);
    }

    // ---------------------------------------------------------------- the end

    /** How high it is over what is below, in units of the model. */
    private float gap(float sizes) {
        double under = this.floor.under(this.b.x, this.b.y, this.b.z, this.b.size * sizes);
        return Double.isNaN(under) ? 99 : (float) (this.b.y - under) / this.unit;
    }

    /** The old ones roll from side to side like a tree in the wind; the young ones turn over and over instead. */
    float rock(float s) {
        return (1 - this.young) * ramp(s, 3, 16) * this.endSide * (30 * ramp(s, 9, 30) + 44 * sin(s * 0.0155F));
    }

    private void start(End what) {
        if (this.end == End.FALL) {
            // it hits the ground just as it was in the air
            this.fell = this.endTime * this.tempo;
            this.barrel.set(this.barrel.x + this.rock(this.fell) * ramp(this.nose.x, 8, 34));
            this.nose.set(this.nose.x);
        }
        // off an edge: it lay already, and lets go of that again
        this.flat = this.oldFlat = what != End.FALL ? 0 : this.end == End.LIES ? 1 : this.end == End.CRASH ? ramp(this.endTime / this.endLength, 0, 0.35F) : 0;
        this.end = what;
        this.endTime = this.oldEndTime = 0;
        // a young one is down in a second and a half, the oldest need four
        float slow = 30 + 50 * (float) Math.pow(clamp01((this.b.size - 0.5F) / 8), 0.6);
        this.endLength = switch (what) {
            case CRASH -> clamp(34 / this.tempo, 18, 54);
            case COLLAPSE -> slow;
            case LET_GO -> slow * 0.6F;
            default -> 1;
        };
        this.young = clamp01((1.9F - this.b.size) / 1.4F);
    }

    /** How far the end has come, 0 to 1. */
    float ended(float partial) {
        return this.end == End.LIES ? 1 : clamp01(lerp(partial, this.oldEndTime, this.endTime) / this.endLength);
    }

    private boolean passes(float part) {
        return this.oldEndTime < part * this.endLength && this.endTime >= part * this.endLength;
    }

    private void ending() {
        Body b = this.b;
        this.oldEndTime = this.endTime;
        if (!b.dead) {
            this.end = End.NONE;
            return;
        }
        float gap = this.gap(3);
        if (this.end == End.NONE) {
            this.endSide = hash(b.id, 77) < 0.5F ? -1 : 1;
            this.plunge = this.fell = 0;
            this.held = 0;
            this.wet = b.swimming;
            this.asleep = this.sleep.x > 0.5F;
            this.nose.set(0);
            this.barrel.set(0);
            boolean high = !b.swimming && !b.onGround && (this.air.x > 0.3F && gap > 4 || gap > 14);
            this.start(high ? End.FALL : this.sleep.x > 0.5F || this.sit.x > 0.5F || b.swimming || b.shoulder ? End.LET_GO : End.COLLAPSE);
        }
        if ((this.end == End.CRASH || this.end == End.LIES) && !b.onGround && !b.swimming && gap > 14 && this.vy < -0.25F) {
            this.plunge = 0;
            this.held = 0;
            this.start(End.FALL);
        }
        this.endTime++;
        float q = this.tempo;
        switch (this.end) {
            case FALL -> {
                this.oldFlat = this.flat;
                this.flat = Math.max(0, this.flat - 0.07F * q);
                this.plunge = Math.max(this.plunge, -this.vy);
                for (int stroke : new int[]{44, 86}) if (this.oldEndTime * q < stroke && this.endTime * q >= stroke) this.sounds.flap(0.7F);
                float loose = ramp(this.endTime * q, 3, 18);
                // the nose goes down, and comes up a little before the end: the body is longer than the way that is left
                this.nose.to(loose * lerp(clamp01(gap / 26), 11, 62), 0.75F * q + 0.12F, 0.85F);
                float round = 360 * Math.round(this.barrel.x / 360);
                if (gap < 26) this.barrel.to(round, 1.1F * q, 0.8F);
                else {
                    this.barrel.old = this.barrel.x;
                    this.barrel.v += (this.endSide * loose * 13 * this.young - this.barrel.v) * 0.12F;
                    this.barrel.x += this.barrel.v;
                }
                // something without a floor holds it: lava, or the edge of the world
                this.held = this.vy > -0.02F ? this.held + 1 : 0;
                if (this.held > 8) this.start(End.LET_GO);
                else if (b.swimming) {
                    this.hit = clamp(this.plunge / 0.9F, 0.2F, 1.4F);
                    this.sounds.splash(this.hit);
                    this.wet = true;
                    this.start(End.LET_GO);
                } else if (this.endTime > 2 && (gap < 1.6F || b.onGround)) {
                    this.hit = clamp(this.plunge / 0.9F, 0.25F, 1.4F);
                    this.sounds.crash(this.hit);
                    this.start(End.CRASH);
                }
            }
            case CRASH -> {
                if (this.speed > 0.05F && b.onGround) this.sounds.scuff(this.speed);
                if (this.passes(0.38F)) this.sounds.thud(0.55F * this.hit);
                if (this.passes(0.62F)) this.sounds.thud(0.25F * this.hit);
            }
            case COLLAPSE -> {
                if (this.passes(0.30F)) this.sounds.thud(0.35F);
                if (this.passes(0.66F)) this.sounds.crash(0.55F);
                if (this.passes(0.86F)) this.sounds.thud(0.45F);
            }
            case LET_GO -> {
                if (!this.wet && this.passes(0.62F)) this.sounds.thud(0.4F);
            }
            default -> {
            }
        }
        if (this.end == End.CRASH || this.end == End.LET_GO) {
            this.nose.to(0, 1.7F * q, 0.62F);
            this.barrel.to(360 * Math.round(this.barrel.x / 360), 1.7F * q, 0.7F);
        }
        float u = this.endTime / this.endLength;
        if ((this.end == End.COLLAPSE && u > 0.78F || this.end == End.CRASH && u > 0.55F) && u < 0.98F) this.sounds.expire(1 - (u - 0.55F) / 0.45F);
        if (this.end != End.FALL && this.end != End.LIES && this.endTime >= this.endLength) {
            this.start(End.LIES);
            this.sounds.rest();
        }
        if (this.end != End.FALL) this.ground(this.end == End.LIES ? 0.4F : 1.4F * q);
        this.oldEndTime = Math.min(this.oldEndTime, this.endTime);
    }

    /** The ground that it lies on, under its whole length and width. */
    private void ground(float hertz) {
        if (this.end == End.LIES && this.age % 10 != 0 && Math.abs(this.lieY.v) + Math.abs(this.liePitch.v) + Math.abs(this.lieRoll.v) < 0.001F && this.age > 40) {
            for (Spring still : new Spring[]{this.lieY, this.liePitch, this.lieRoll}) still.old = still.x;
            return;
        }
        float front = this.under(0, -15), back = this.under(0, 17), right = this.under(-14, -2), left = this.under(14, -2);
        float y = clamp((front + back + right + left) / 4, -10, 6);
        float pitch = clamp((float) Math.toDegrees(Math.atan((front - back) / 32)), -36, 36), roll = clamp((float) Math.toDegrees(Math.atan((right - left) / 28)), -30, 30);
        if (hertz == 1 && this.endTime == 0) {
            this.lieY.set(y);
            this.liePitch.set(pitch);
            this.lieRoll.set(roll);
        }
        this.lieY.to(y, hertz, 1);
        this.liePitch.to(pitch, hertz, 1);
        this.lieRoll.to(roll, hertz, 1);
    }

    /** Height of the floor at a place of the model, in its units over the feet; where there is none, a bit below. */
    private float under(float mx, float mz) {
        double r = Math.toRadians(180 - this.b.yaw), x = -mx * this.unit, z = mz * this.unit;
        double floor = this.floor.under(this.b.x + x * Math.cos(r) + z * Math.sin(r), this.b.y, this.b.z - x * Math.sin(r) + z * Math.cos(r), this.unit * 11);
        return Double.isNaN(floor) ? -5 : (float) (floor - this.b.y) / this.unit;
    }

    /** What light is left in its eyes. */
    public float sight() {
        float u = this.ended(1);
        return switch (this.end) {
            case NONE -> 1;
            case FALL -> 1 - 0.35F * ramp(this.endTime * this.tempo, 10, 40);
            case CRASH -> 0.65F * (1 - ramp(u, 0.45F, 0.78F));
            case COLLAPSE -> 1 - ramp(u, 0.84F, 0.96F);
            case LET_GO -> this.asleep ? 0 : 1 - ramp(u, 0.3F, 0.7F);
            case LIES -> 0;
        };
    }

    // ---------------------------------------------------------------- feet

    /** Where a foot would stand under the body at that place and heading. */
    private void goal(int foot, double bx, double bz, float heading, Foot out) {
        float[] h = HOME[foot];
        double r = Math.toRadians(180 - heading), sin = Math.sin(r), cos = Math.cos(r);
        double mx = -h[0] * this.unit, mz = (h[1] - (foot < 2 && this.sit.x > 0.35F ? SEAT : 0)) * this.unit;
        out.x = bx + mx * cos + mz * sin;
        out.z = bz - mx * sin + mz * cos;
        double floor = this.floor.under(out.x, this.y, out.z, this.unit * 11);
        out.y = Double.isNaN(floor) ? this.y - this.unit * 2.5 : floor;
    }

    private final Foot want = new Foot();

    private void steps() {
        Body b = this.b;
        float v = this.speed / this.unit;
        float turning = Math.abs(this.turn) * 0.3F;
        float effective = Math.max(v, turning);
        boolean grounded = this.contact.x > 0.4F && this.sit.x < 0.5F && this.sleep.x < 0.5F && !b.dead;
        this.moving = grounded && effective > (this.moving ? 0.12F : 0.3F);
        float run = ramp(v, 1.6F, 3.6F);
        this.walking.to(this.moving ? 1 : 0, 1.6F * this.tempo, 0.9F);
        this.running.to(this.moving ? run : 0, 1.2F * this.tempo, 0.9F);
        this.stride += (clamp(15 + effective * 6.5F, 17, 46) - this.stride) * 0.2F;
        float cadence = Math.min(effective / this.stride, 0.13F);
        float duty = clamp(14.5F / this.stride, 0.32F, 0.68F);
        this.oldGait = this.gait;
        if (this.moving) this.gait += cadence;
        float r = this.running.x;
        // walk: hind right, front right, hind left, front left. run: the wings reach together, then the legs push
        float[] shift = {0, lerp(r, 0.5F, 0.14F), lerp(r, 0.72F, 0.5F), lerp(r, 0.22F, 0.60F)};
        float hind = 0, front = 0, tilt = 0;
        int inAir = 0;
        for (Foot f : this.feet) if (!f.stands()) inAir++;
        for (int i = 0; i < 4; i++) {
            Foot f = this.feet[i];
            f.ox = f.x;
            f.oy = f.y;
            f.oz = f.z;
            f.oldYaw = f.yaw;
            f.oldTip = f.tip;
            if (this.contact.x < 0.06F || b.dead && this.end != End.COLLAPSE) {
                this.goal(i, this.x, this.z, this.yaw, f);
                f.yaw = this.yaw;
                f.t = 1;
                f.tip = 0;
                f.ox = f.x;
                f.oy = f.y;
                f.oz = f.z;
                f.oldYaw = f.yaw;
                continue;
            }
            float swing = (1 - duty) / Math.max(cadence, 0.012F);
            if (f.stands()) {
                boolean go = false;
                if (this.moving) {
                    float phase = this.gait + shift[i];
                    phase -= (float) Math.floor(phase);
                    go = phase >= duty && phase < 0.97F;
                    if (go) swing = (1 - phase) / Math.max(cadence, 0.012F);
                }
                this.goal(i, this.x, this.z, this.yaw, this.want);
                double off = Math.hypot(this.want.x - f.x, this.want.z - f.z) / this.unit;
                if (!this.moving && (off > (i < 2 ? 3.2F : 5) || Math.abs(this.want.y - f.y) > this.unit * 1.5) && inAir < 2 && this.feet[i ^ 1].stands()) {
                    go = true;
                    swing = 7.5F / this.tempo;
                }
                if (off > (i < 2 ? 17 : 28)) go = true;
                if (go) {
                    inAir++;
                    f.t = 0;
                    f.time = Math.max(swing, 2);
                    f.fromX = f.x;
                    f.fromY = f.y;
                    f.fromZ = f.z;
                    f.fromYaw = f.yaw;
                }
            }
            if (!f.stands()) {
                f.t = Math.min(1, f.t + 1 / f.time);
                float left = (1 - f.t) * f.time;
                float lead = this.moving ? left + duty / Math.max(cadence, 0.012F) * 0.5F : 0;
                float most = (i < 2 ? 9 : 15) * this.unit + this.speed * left;
                float k = this.speed * lead > most ? most / (this.speed * lead) : 1;
                float ahead = clamp(this.turn * lead, -40, 40);
                this.goal(i, this.x + this.vx * lead * k, this.z + this.vz * lead * k, this.yaw + ahead, this.want);
                float t = ramp(f.t, 0, 1);
                f.x = lerp(t, f.fromX, this.want.x);
                f.z = lerp(t, f.fromZ, this.want.z);
                f.yaw = f.fromYaw + wrap(this.yaw + ahead - f.fromYaw) * t;
                float up = sin(f.t / 2);
                up *= up * (1.5F - 0.5F * up);
                f.tip = up * (f.t < 0.5F ? 40 : 40 - 74 * (f.t - 0.5F));
                float lift = (i < 2 ? lerp(r, 2.6F, 4.2F) : lerp(r, 4.6F, 7)) * this.unit * (this.moving ? 1 : 0.7F);
                f.y = lerp(ramp(f.t, 0, 0.85F), f.fromY, this.want.y) + up * lift;
                if (f.t >= 1) {
                    f.y = this.want.y;
                    f.tip = 0;
                    float weight = (i < 2 ? 0.16F : 0.22F) * (0.6F + r * 0.9F) * (this.moving ? 1 : 0.45F);
                    this.heave.v += weight;
                    this.sway.v += (i % 2 == 0 ? 1 : -1) * weight * 1.6F;
                    this.sounds.step(f.x, f.y, f.z, weight * 3);
                }
            }
            double floor = f.stands() ? f.y : this.want.y;
            tilt += (i % 2 == 0 ? 1 : -1) * (float) (floor - this.y) / this.unit / (i < 2 ? 20 : 60);
            if (i < 2) hind += (float) (floor - this.y) / this.unit / 2;
            else front += (float) (floor - this.y) / this.unit / 2;
        }
        this.sway.to(0, 1.3F * this.tempo, 0.5F);
        float k = this.contact.x * (1 - this.air.x);
        this.slopeY.to(clamp((hind + front) / 2, -9, 9) * k, 1.6F * this.tempo, 1);
        this.slopeRoll.to(clamp((float) Math.toDegrees(Math.atan(tilt)), -13, 13) * k, 1.4F * this.tempo, 1);
        this.slopePitch.to(clamp((float) Math.toDegrees(Math.atan((front - hind) / 19)), -26, 26) * k, 1.4F * this.tempo, 1);
    }

    // ---------------------------------------------------------------- wings

    private void flight() {
        Body b = this.b;
        float goal;
        this.push.to(this.speed - this.oldSpeed, 1.2F, 1);
        this.oldSpeed = this.speed;
        float fast = this.speed / (0.25F * (float) Math.sqrt(b.size) + 0.1F);
        if (b.dead || this.wings.x < 0.3F && this.launch < 0) goal = 0;
        else if (this.launch >= 0) goal = 1.25F;
        else if (this.dive.x > 0.5F && this.tackle.x < 0.5F) goal = 0;
        else if (this.brake.x > 0.5F) goal = 1.1F;
        else if (this.hover.x > 0.5F) goal = 1;
        else if (b.gliding || this.vy < -0.05F) goal = 0;
        else if (this.vy > 0.05F) goal = clamp(0.75F + this.vy, 0, 1.1F);
        else if (this.push.x > 0.004F * fast || fast < 0.7F) goal = clamp(0.7F + this.push.x * 12, 0.7F, 1.1F);
        else {
            // level and fast enough: on open wings, and now and then a few strokes for what the air takes away
            if (this.rest > 0) this.rest--;
            else if (this.strokes >= 2 + (int) (hash(b.id, this.age / 200) * 3)) {
                this.strokes = 0;
                this.rest = (int) ((45 + hash(b.id, this.age) * 60) / this.tempo);
            }
            goal = this.rest > 0 ? 0 : 0.62F;
        }
        this.effort.to(goal, 1.3F * this.tempo, 0.9F);
        this.oldFlap = this.flap;
        float power = Math.max(this.effort.x, 0);
        this.flap += this.tempo / 23 * (0.72F + 0.42F * Math.min(power, 1.3F)) * (this.launch >= 0 && this.launched < 12 ? 1.25F : 1);
        // the push itself: halfway down
        if (Math.floor(this.flap - 0.27F) > Math.floor(this.oldFlap - 0.27F)) {
            this.strokes++;
            if (power > 0.25F && this.wings.x > 0.4F) this.sounds.flap(Math.min(power, 1));
        }
        if (this.flap > 1000) {
            this.flap -= 1000;
            this.oldFlap -= 1000;
        }
    }

    // ---------------------------------------------------------------- tail

    private void tail() {
        float before = this.yaw, beforePitch = 0;
        float drag = clamp(-this.vy / this.unit * (this.air.x > 0.5F ? 1.6F : 0.8F), -16, 16) + this.climb.x * 0.2F * this.air.x;
        boolean still = this.b.shoulder;
        for (int i = 0; i < 6; i++) {
            this.oldBend[i] = this.bend[i];
            this.oldDroop[i] = this.droop[i];
            Spring s = this.tailYaw[i];
            float hz = (1.9F - i * 0.13F) * (0.55F + this.tempo * 0.45F);
            s.turn(before, still ? 4 : hz, 0.5F);
            float off = wrap(s.x - before);
            float most = i == 5 ? 14 : 27;
            if (Math.abs(off) > most) {
                s.x = before + clamp(off, -most, most);
                s.v *= 0.5F;
                off = clamp(off, -most, most);
            }
            this.bend[i] = off;
            before = s.x;
            Spring p = this.tailPitch[i];
            p.to(beforePitch + drag * (0.35F + i * 0.1F), hz, 0.5F);
            this.droop[i] = clamp(p.x - beforePitch, -20, 20);
            beforePitch = p.x;
        }
    }

    // ---------------------------------------------------------------- what it does

    private void acts() {
        Body b = this.b;
        this.oldActTime = this.actTime;
        this.oldLastActFade = this.lastActFade;
        this.lastActFade = Math.max(0, this.lastActFade - 0.2F);
        this.lastActTime++;
        Act now = b.dead ? Act.NONE : b.act;
        boolean again = now == this.act && now != Act.NONE && b.actTick + 6 < this.actTime;
        if (now != this.act || again) {
            // what was cut off fades out; what came to its end has nothing left to fade
            this.lastAct = this.act;
            this.lastActTime = this.actTime;
            this.lastActFade = this.oldLastActFade = this.act == Act.NONE ? 0 : 1;
            this.act = now;
            this.actTime = this.oldActTime = Math.max(0, b.actTick - 1);
            this.variant = (int) (hash(b.id, this.age) * 1000);
        }
        if (now != Act.NONE) this.actTime = this.actTime < b.actTick - 3 || this.actTime > b.actTick + 3 ? b.actTick : this.actTime + (b.actTick - this.actTime) * 0.34F + 0.66F;
        if (now == Act.BLAST) for (int beat : new int[]{15, 25, 35})
            if (this.oldActTime < beat && this.actTime >= beat) this.sounds.blast();
        this.idles();
    }

    private void idles() {
        Body b = this.b;
        boolean calm = !b.alert && b.act == Act.NONE && !b.breathing && this.air.x < 0.05F && this.wings.x < 0.05F && !b.dead && this.swim.x < 0.05F
                && !this.moving && this.sleep.x < 0.05F && !b.ridden && !b.shoulder && Math.abs(this.flinch.x) < 0.1F && this.contact.x > 0.9F;
        this.oldIdleTime = this.idleTime;
        if (this.idle != Idle.NONE) {
            this.idleTime += this.tempo;
            boolean end = this.idleTime >= this.idleLength;
            if (this.idle == Idle.CHASE) {
                this.spin = this.idleSide * 720 * ramp(this.idleTime, 6, this.idleLength - 6);
                calm = b.act == Act.NONE && !b.breathing && !b.dead && this.speed < 0.05F && !b.sitting && !b.ridden && !b.shoulder;
            }
            if (end || !calm) {
                this.spin = 0;
                if (!end) this.idleTime = Math.max(this.idleTime, this.idleLength - 6);
                if (end || this.idle == Idle.CHASE) {
                    this.idle = Idle.NONE;
                    this.nextIdle = (int) ((b.stage < 3 ? 50 : 90) + hash(b.id * 31, this.idles) * (b.stage < 3 ? 110 : 220));
                }
            }
            return;
        }
        if (b.sleeping) this.wasAsleep = true;
        else if (this.wasAsleep) {
            this.wasAsleep = false;
            this.soon = hash(b.id, this.age) < 0.6F ? Idle.STRETCH : Idle.YAWN;
        }
        if (this.soon != Idle.NONE && calm && this.sit.x < 0.2F) {
            this.play(this.soon, hash(b.id, this.age) < 0.5F ? -1 : 1);
            this.soon = Idle.NONE;
            return;
        }
        if (!calm || --this.nextIdle > 0) return;
        this.idles++;
        float pick = hash(b.id, this.idles * 7 + 3);
        Idle[] list = b.sitting ? new Idle[]{Idle.LOOK, Idle.YAWN, Idle.PREEN, Idle.WINGS, Idle.SWISH, Idle.LOOK}
                : b.stage < 3 ? new Idle[]{Idle.POUNCE, Idle.CHASE, Idle.SHAKE, Idle.SNIFF, Idle.LOOK, Idle.STRETCH, Idle.YAWN, Idle.POUNCE, Idle.SWISH, Idle.PAW}
                : new Idle[]{Idle.LOOK, Idle.SHAKE, Idle.STRETCH, Idle.YAWN, Idle.PREEN, Idle.WINGS, Idle.SNIFF, Idle.SWISH, Idle.PAW, Idle.LOOK};
        this.play(list[Math.min((int) (pick * list.length), list.length - 1)], hash(b.id * 7, this.idles) < 0.5F ? -1 : 1);
    }

    /** It has just come out of the egg. */
    public void hatch() {
        this.play(Idle.HATCH, 1);
    }

    void play(Idle what, int side) {
        this.idle = what;
        this.idleSide = side;
        this.idleTime = this.oldIdleTime = 0;
        this.idleLength = switch (what) {
            case NONE -> 0;
            case LOOK -> 90;
            case SHAKE -> 46;
            case STRETCH -> 88;
            case YAWN -> 56;
            case PREEN -> 96;
            case WINGS -> 58;
            case SNIFF -> 80;
            case SWISH -> 60;
            case PAW -> 54;
            case POUNCE -> 60;
            case CHASE -> 118;
            case HATCH -> 92;
        };
    }

    // ---------------------------------------------------------------- breath

    private void breath() {
        Body b = this.b;
        float in = 0, out = 0;
        this.oldLitTo = this.litTo;
        this.oldLitFrom = this.litFrom;
        this.oldGlow = this.glow;
        boolean burning = false;
        if (b.dead) {
            this.lastBreath = 99;
            float u = this.endTime / this.endLength;
            // once more all its light climbs up the breast, and goes out for good
            if (this.end == End.COLLAPSE && u > 0.66F && u < 0.82F || this.end == End.CRASH && u > 0.42F && u < 0.60F) {
                this.litTo = Math.min(1.2F, this.litTo + 6 / this.endLength * 1.6F);
                burning = true;
            }
        } else if (b.breathing) {
            if (b.breathTicks <= 20) in = ramp(b.breathTicks, 0, 15);
            else {
                out = 1;
                in = 0.42F + 0.1F * sin(this.age * 0.09F);
            }
            this.litTo = Math.max(this.litTo, clamp(b.breathTicks / 16F, 0, 1.2F));
            if (b.breathTicks > 20) this.litTo = 1.2F;
            burning = true;
        } else if (b.act == Act.SPIT && b.actTick < 24) {
            in = ramp(b.actTick, 0, 13) * (1 - ramp(b.actTick, 17, 20));
            out = b.actTick >= 18 ? 1 : 0;
            this.litTo = Math.max(this.litTo, clamp(b.actTick / 14F, 0, 1.2F));
            burning = true;
        }
        if (burning) {
            this.glow = Math.min(1, this.glow + 0.16F);
            this.litFrom = 0;
            if (!b.dead) this.lastBreath = 0;
        } else {
            // the last light runs up to the mouth
            this.lastBreath++;
            this.litFrom = Math.min(1.3F, this.litFrom + 0.075F);
            this.glow = Math.max(0, this.glow - 0.05F);
            if (this.glow == 0) this.litTo = this.litFrom = this.oldLitFrom = this.oldLitTo = 0;
        }
        this.inhale.to(in, 1.9F, 0.75F);
        this.blow.to(out, 1.9F, 0.7F);
    }

    /** Some time after a breath: the throat still smokes. */
    public boolean smokes() {
        return this.lastBreath > 2 && this.lastBreath < 26 && this.age > 40;
    }

    /** How bright the whole dragon is because of its breath. */
    public float brightness(float partial) {
        return lerp(partial, this.oldGlow, this.glow);
    }

    public boolean shines() {
        return this.glow > 0 || this.oldGlow > 0;
    }

    /** How far a breath has come that is still being drawn, 0 to 1; 0 as well once it is let out. */
    public float gathers() {
        return this.b.breathing && this.b.breathTicks <= 20 ? this.b.breathTicks / 20F : this.b.act == Act.SPIT && this.b.actTick < 20 ? this.b.actTick / 20F : 0;
    }

    /** Light of the stripes at a place between the belly (0) and the tip of the mouth (1). */
    public float light(float along, float partial) {
        float g = lerp(partial, this.oldGlow, this.glow), to = lerp(partial, this.oldLitTo, this.litTo), from = lerp(partial, this.oldLitFrom, this.litFrom);
        float front = clamp01((to - along) * 9) * clamp01((along - from) * 6 + (from <= 0 ? 1 : 0));
        if (front <= 0) return 0;
        float edge = clamp01(1 - Math.abs(to - along - 0.06F) * 7);
        float t = this.age + partial, out = this.blow.at(partial);
        float wave = 0.5F + 0.5F * sin(along * 2.2F - t * (0.045F + 0.02F * out));
        float level = lerp(clamp01(out), 0.74F + 0.24F * wave, 0.68F + 0.55F * wave * wave);
        return Math.min(g * front * (level + edge * 0.6F), 1.25F);
    }

    /** Heading of the body as it is drawn. */
    public float heading(float partial) {
        return lerp(partial, this.oldYaw, this.yaw);
    }

    public float tip(float partial) {
        return this.pitch.at(partial);
    }

    /** Whether it has its eyes closed for something that it does. */
    public boolean shutsEyes() {
        if (this.act == Act.PET) return this.actTime > 8 && this.actTime < 42;
        return switch (this.idle) {
            case YAWN -> this.idleTime > 14 && this.idleTime < 40;
            case HATCH -> this.idleTime < 24;
            case SHAKE -> this.idleTime > 5 && this.idleTime < 38;
            case PREEN -> this.idleTime > 26 && this.idleTime < 70;
            case STRETCH -> this.idleTime > 22 && this.idleTime < 40;
            default -> this.flinch.x > 0.35F;
        };
    }
}
