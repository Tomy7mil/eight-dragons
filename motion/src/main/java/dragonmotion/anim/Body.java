package dragonmotion.anim;

import static dragonmotion.anim.Ease.*;
import static dragonmotion.anim.Pose.*;

/** Third person: puts the pose of a character together, layer over layer, from what it is doing. Written for right-handed ones and mirrored for the rest. */
public final class Body {
    private final Pose pose = new Pose(), layer = new Pose(), other = new Pose();

    /** @return the pose, valid until the next call */
    public Pose compose(Ctx c) {
        float side = c.leftHanded ? -1 : 1;
        Pose p = this.pose.clear();
        this.ground(p, c, side);
        if (c.air > 0.01F) this.air(p, c, side);
        if (c.fly > 0.01F) this.fly(p, c, side);
        if (c.tread > 0.01F) this.tread(p, c);
        if (c.climb > 0.01F) this.climb(p, c);
        if (c.rideHorse + c.rideBoat + c.rideDragon + c.rideOther > 0.01F) this.ride(p, c, side);
        if (c.swim > 0.01F) this.swim(p, c);
        if (c.crawl > 0.01F) this.crawl(p, c);
        if (c.elytra > 0.01F) this.glide(p, c, side);
        // hands full: arms leave the general movement, more or less
        float free = (1 - c.swim) * (1 - c.crawl) * (1 - c.climb) * (1 - 0.6F * c.elytra);
        if (c.gesture >= 0) this.gesture(p, c);
        this.holds(p, c, free);
        if (c.mining > 0.01F) this.mine(p, c, free);
        if (c.poke > 0.01F) this.poke(p, c);
        if (c.useWeight > 0.01F) this.use(p, c, side);
        if (c.move != null && c.moveWeight > 0.001F) this.strike(p, c, 1 - c.swim);
        this.breathe(p, c);
        this.suffer(p, c, side);
        if (c.cast > 0) this.cast(p, c);
        return c.leftHanded ? p.mirror() : p;
    }

    // ---- locomotion

    /** Standing, walking in any direction, running, sneaking and stepping around while turning. */
    private void ground(Pose p, Ctx c, float mirror) {
        float t = c.time / 20, crouch = c.crouch, idle = 1 - c.moving;
        Gait gait = Gait.at(c.speed, crouch);
        float run = gait.run(), sprint = c.sprint, w = c.moving * c.walkStrength, side = c.side * mirror;

        // weight on one leg, then on the other
        float shift = wander(t * 0.55F, 1) * idle * c.idleStrength;
        p.root(shift * 0.7F, lerp(c.moving, 0.3F, 0.06F), 0).lean(shift * 2.5F, 0, shift * 0.9F);
        p.foot(0, 0.5F, 0, 1.1F * idle, 9).foot(1, 0.4F, 0, -0.7F * idle, 7);
        p.chest(-shift * 2, 1.5F, -shift * 1.4F);
        p.arm(0, 3 - shift * 1.5F, 0, 5, 9).arm(1, 1 + shift * 1.5F, 0, 5, 11);

        // hips towards where it goes, chest back towards where it looks
        float hips = c.forward >= -0.2F ? (float) Math.toDegrees(Math.atan2(side, Math.max(c.forward, 0.25F))) : (float) Math.toDegrees(Math.atan2(-side, -c.forward));
        hips = Math.clamp(hips, -48, 48) * 0.62F * w;
        float ahead = c.forward, twist = Math.clamp(c.lookYaw * mirror, -60, 60) * 0.32F;

        if (w > 0.01F || c.stepping > 0.01F) {
            float sweep = w, step = Math.max(w, 0.55F * c.stepping);
            float reach = gait.sweep() * 0.5F * 0.82F * w, drop = 12 - (float) Math.sqrt(144 - reach * reach);
            float mid = c.phase - gait.stand() / 2, bounce = cos(mid * 2);
            float bob = lerp(run, -0.5F * drop, 0.7F + 0.3F * sprint) * bounce * w;     // a walker rises over the standing leg, a runner sinks into it
            p.add(RY, drop * lerp(run, 0.5F, 0.6F) + bob + 0.25F * run);
            for (int i = 0; i < 2; i++) {
                float phase = frac(c.phase + i * 0.5F), along = gait.along(phase) * sweep, up = gait.height(phase) * step;
                int o = LEG + i * LEG_SIZE;
                float s = i == 0 ? -1 : 1;
                // running feet come closer to the middle, strafing ones never cross
                p.v[o + FX] += -side * along * lerp(Math.abs(side), 0.4F, 0.8F) - s * 0.9F * run * Math.abs(ahead);
                p.v[o + FZ] = lerp(w, p.v[o + FZ], 0.4F * run) - ahead * along;
                p.v[o + FY] = -up;
                p.v[o + LY] += hips * 0.7F;
            }
            // arms against legs, from the shoulders
            float beat = cos(c.phase), later = cos(c.phase - 0.045F), push = Math.signum(ahead == 0 ? 1 : ahead) * (0.35F + 0.65F * Math.abs(ahead));
            float amount = lerp(run, 24, 40 + 14 * sprint) * w * push, bias = lerp(run, 2, 8);
            float bent = lerp(run, 14, 72 + 14 * sprint);
            p.arm(0, lerp(w, 3, amount * later - bias), -10 * run * w, 5 + 4 * run, lerp(w, 9, bent - 16 * later * run * push));
            p.arm(1, lerp(w, 1, -amount * later - bias), -10 * run * w, 5 + 4 * run, lerp(w, 11, bent + 16 * later * run * push));
            // the pelvis goes with the leg in front, the chest against it
            float swing = lerp(run, 5, 9) * beat * w * push;
            p.v[RYAW] += hips - swing;
            p.v[CYAW] += -hips + swing * 2.1F + twist * (1 - 0.4F * run);
            p.v[RX] += sin(mid) * lerp(run, -0.55F, -0.25F) * w;
            p.v[RROLL] += sin(mid) * lerp(run, 1.6F, 2.2F) * w;
            p.v[CROLL] -= sin(mid) * lerp(run, 1.6F, 2) * w;
            float lean = (lerp(run, 2, 7) + 8 * sprint) * w * ahead;
            p.v[RPITCH] += lean * 0.55F;
            p.v[CPITCH] += lean * 0.75F + bounce * 1.6F * run * w;
            p.v[RZ] += 0.9F * lean * 0.12F;
            p.v[HPITCH] -= bounce * 1.2F * run * w;
        } else p.v[CYAW] += twist;

        // springs: starts, stops and curves throw the body around
        p.v[RPITCH] += c.push * 7;
        p.v[CPITCH] += c.push * 5;
        p.v[RROLL] -= (c.sway * 5 + c.turn * 2.2F * c.moving) * mirror;
        p.v[CROLL] -= c.sway * 3 * mirror;
        p.v[ARM + AX] += c.push * 14;
        p.v[ARM + ARM_SIZE + AX] += c.push * 14;
        float whirl = c.turn * mirror * (1 - 0.6F * run);
        p.v[ARM + AZ] += Math.max(0, whirl) * 5;
        p.v[ARM + ARM_SIZE + AZ] += Math.min(0, whirl) * 5;
        p.v[ARM + AX] += whirl * 4;
        p.v[ARM + ARM_SIZE + AX] -= whirl * 4;

        if (crouch > 0) {
            // the game lowers a sneaking player by two pixels already
            p.v[RY] += 1.5F * crouch;
            p.v[RZ] += 1.4F * crouch;
            p.v[CPITCH] += 24 * crouch;
            p.v[RPITCH] += 7 * crouch;
            p.v[ARM + AX] -= 20 * crouch;
            p.v[ARM + ARM_SIZE + AX] -= 20 * crouch;
            p.v[ARM + ELBOW] += 22 * crouch;
            p.v[ARM + ARM_SIZE + ELBOW] += 22 * crouch;
            p.v[LEG + FZ] += 1.6F * crouch * idle;
            p.v[LEG + LEG_SIZE + FZ] -= 1.4F * crouch * idle;
            p.v[LEG + FX] -= 0.4F * crouch;
            p.v[LEG + LEG_SIZE + FX] += 0.4F * crouch;
            for (int i = 0; i < 2; i++) p.v[LEG + i * LEG_SIZE + FY] -= 2 * crouch;
        }
        if (c.squash > 0) {
            float q = c.squash;
            p.v[RY] += 4.6F * q;
            p.v[RZ] += 0.8F * q;
            p.v[CPITCH] += 20 * q;
            p.v[RPITCH] += 5 * q;
            p.v[ARM + AZ] += 16 * q;
            p.v[ARM + ARM_SIZE + AZ] -= 16 * q;
            p.v[ARM + AX] += 10 * q;
            p.v[ARM + ARM_SIZE + AX] += 10 * q;
            p.v[LEG + FX] -= 0.6F * q;
            p.v[LEG + LEG_SIZE + FX] += 0.6F * q;
        }
    }

    /** Take-off, rise, fall, and arms that look for something to hold in a long one. */
    private void air(Pose p, Ctx c, float mirror) {
        float fall = smooth(0.12F, -0.55F, c.rising), late = smooth(4, 11, c.fallen), t = c.time / 20, run = smooth(1.5F, 5, c.speed);
        Pose up = this.layer.clear(), down = this.other.clear();
        float left = c.phase < 0.5F ? 1 : 0, right = 1 - left;     // the leg that jumped stays behind
        up.root(0, -0.6F, 0).lean(0, 4 + 5 * run, 0).chest(0, 5 + 5 * run, 0);
        up.leg(0, lerp(right, 14, -42 - 14 * run), 4, 3, lerp(right, 24 + 20 * run, 66)).leg(1, lerp(left, 14, -42 - 14 * run), 4, 3, lerp(left, 24 + 20 * run, 66));
        up.arm(0, lerp(right, -46, 16), 0, 22, 34).arm(1, lerp(left, -46, 16), 0, 22, 34);
        down.root(0, 0, 0).lean(0, 3, 0).chest(0, -2, 0);
        float kick = Ease.sin(t * 1.35F), paddle = Ease.sin(t * 1.9F);
        down.leg(0, lerp(right, 6, -24) + kick * 24 * late, 5, 5, 30 + 16 * late * Ease.cos(t * 1.35F)).leg(1, lerp(left, 6, -24) - kick * 24 * late, 5, 5, 30 - 16 * late * Ease.cos(t * 1.35F));
        down.arm(0, -18 + late * (-30 + 50 * paddle), 0, 48 + late * (44 + 16 * Ease.cos(t * 1.9F)), 26).arm(1, -18 + late * (-30 + 50 * Ease.sin(t * 1.9F + 0.37F)), 0, 48 + late * (44 + 16 * Ease.cos(t * 1.9F + 0.37F)), 26);
        down.v[CPITCH] += late * 9 * Ease.sin(t * 0.95F);
        down.v[CROLL] = late * 6 * Ease.sin(t * 0.8F);
        // feet search for the floor just before they touch it; a small hop keeps most of the run
        up.blend(down, fall);
        up.v[CYAW] = p.v[CYAW];
        float w = c.air * lerp(smooth(0, 5, c.airTime), 0.55F, 1);
        p.blend(up, w);
        p.v[RROLL] -= c.sway * 4 * mirror * c.air;
    }

    /** Creative flight: hangs in the air, legs behind. */
    private void fly(Pose p, Ctx c, float mirror) {
        Pose l = this.layer.clear();
        float t = c.time / 20, a = Ease.sin(t * 0.3F), fast = smooth(1, 14, c.speed);
        l.root(0, a * 0.8F, 0).lean(0, (6 + 34 * fast) * c.forward * smooth(0.25F, 1.5F, c.speed), -c.side * 16 * fast * mirror).chest(0, 2 - 8 * fast, 0);
        l.leg(0, 6 + 4 * a, 6, 4, 22 + 6 * a - 10 * fast).leg(1, -10 - 4 * a + 14 * fast, 6, 4, 40 - 6 * a - 20 * fast);
        l.arm(0, -8 + 22 * fast, 0, 16 + 4 * a, 24).arm(1, -8 + 22 * fast, 0, 16 + 4 * a, 24);
        p.blend(l, c.fly);
    }

    private void tread(Pose p, Ctx c) {
        Pose l = this.layer.clear();
        float t = c.time / 20, a = Ease.sin(t * 0.8F), b = Ease.cos(t * 0.8F), sway = Ease.sin(t * 0.4F);
        l.root(0, sway * 0.6F, 0).lean(0, 9 * c.moving, sway * 2).chest(sway * 5, 5, 0);
        l.leg(0, -22 + 26 * a, 10, 8, 34 - 24 * b).leg(1, -22 - 26 * a, 10, 8, 34 + 24 * b);
        l.arm(0, -42 + 12 * b, 20 * a, 34 + 16 * a, 26).arm(1, -42 + 12 * b, 20 * a, 34 + 16 * a, 26);
        l.v[CYAW] += p.v[CYAW];
        p.blend(l, c.tread * (1 - c.swim));
    }

    /** Hand over hand; the phase is the height climbed. */
    private void climb(Pose p, Ctx c) {
        Pose l = this.layer.clear();
        float a = Ease.sin(c.climbPhase), b = Ease.cos(c.climbPhase), reach = 3.4F, lift = Math.max(0, b), liftOther = Math.max(0, -b);
        l.root(a * 0.5F, 0, -1.2F).lean(0, -3, a * 3).chest(-a * 9, 7, -a * 5);
        l.hand(0, 3.6F, -3.4F - reach * a, -7.2F + 1.6F * lift).blade(0, -10, 60, 0).hand(1, 3.6F, -3.4F + reach * a, -7.2F + 1.6F * liftOther).blade(1, -10, 60, 0);
        l.leg(0, -54 + 25 * a, 9, 4, 78 - 34 * a).leg(1, -54 - 25 * a, 9, 4, 78 + 34 * a);
        l.v[LOOK] = 1;
        p.blend(l, c.climb);
    }

    private void ride(Pose p, Ctx c, float mirror) {
        float t = c.time / 20, w = c.rideHorse + c.rideBoat + c.rideDragon + c.rideOther;
        Pose l = this.layer.clear();
        float twist = Math.clamp(c.lookYaw * mirror, -70, 70), bounce = Ease.sin(c.phase), speed = smooth(0.5F, 8, c.speed);
        // everything sits; what differs is the lap and what the hands do
        l.root(0, 0, 0).chest(twist * 0.3F, 3, 0);
        l.leg(0, -84, 14, 3, 58).leg(1, -84, 14, 3, 58);
        l.arm(0, -34, 0, 6, 44).arm(1, -34, 0, 6, 44);
        if (c.rideHorse > 0) {
            Pose h = this.other.set(l);
            h.root(0, -Math.max(0, bounce) * 1.3F * speed, 0).lean(0, 3 + 9 * speed, 0).chest(twist * 0.22F, 6 + 8 * speed - 3 * bounce * speed, 0);
            h.leg(0, -58, 30, 24, 62).leg(1, -58, 30, 24, 62);
            h.hand(0, 1.6F, 8.4F + bounce * 0.5F * speed, -6.6F).blade(0, -20, 40, 0).hand(1, 1.6F, 8.4F + bounce * 0.5F * speed, -6.6F).blade(1, -20, 40, 0);
            l.blend(h, c.rideHorse / w);
        }
        if (c.rideDragon > 0) {
            Pose d = this.other.set(l);
            float wave = Ease.sin(t * 0.5F);
            d.root(0, wave * 0.5F, 0).lean(0, 8 + 14 * speed, c.sway * -6 * mirror).chest(twist * 0.2F, 12 + 10 * speed + wave * 2, 0);
            d.leg(0, -50, 34, 28, 70).leg(1, -50, 34, 28, 70);
            d.hand(0, 2.6F, 8.6F, -6.4F).blade(0, -20, 50, 0).hand(1, 2.6F, 8.6F, -6.4F).blade(1, -20, 50, 0);
            l.blend(d, c.rideDragon / w);
        }
        if (c.rideBoat > 0) {
            Pose b = this.other.set(l);
            float r = mirror > 0 ? c.rowRight : c.rowLeft, o = mirror > 0 ? c.rowLeft : c.rowRight, a = c.phase;
            b.chest(twist * 0.25F, 7 + 11 * Ease.cos(a) * Math.max(r, o), 0);
            b.leg(0, -82, 9, 2, 34).leg(1, -82, 9, 2, 34);
            b.hand(0, 4.4F, 6.6F + 1.8F * Ease.sin(a) * r, -5.6F - 2.6F * Ease.cos(a) * r).blade(0, 60, 0, 0).hand(1, 4.4F, 6.6F + 1.8F * Ease.sin(a) * o, -5.6F - 2.6F * Ease.cos(a) * o).blade(1, 60, 0, 0);
            l.blend(b, c.rideBoat / w);
        }
        p.blend(l, clamp(w));
    }

    /** The game lays the swimmer down; here forward is up. Crawl on the surface, breaststroke below it. */
    private void swim(Pose p, Ctx c) {
        Pose l = this.layer.clear(), b = this.other.clear();
        float a = c.phase, drive = smooth(0.4F, 2.5F, c.speed);
        for (int i = 0; i < 2; i++) {
            float turn = frac(a + i * 0.5F), angle = turn < 0.55F ? lerp(turn / 0.55F, -178, -8) : lerp((turn - 0.55F) / 0.45F, -8, 182);
            float recover = bump(turn, 0.5F, 0.78F, 1), pull = bump(turn, 0.05F, 0.3F, 0.55F);
            l.arm(i, angle, 0, 8 + 14 * recover, 10 + 46 * pull + 50 * recover);
        }
        float roll = Ease.sin(a + 0.02F) * 24 * drive, kick = Ease.sin(a * 3) * 20;
        l.lean(roll * 0.4F, 0, 0).chest(roll, -4, 0).head(-62, -roll * 0.9F, 0);
        l.leg(0, 4 + kick, 0, 2, 14 - kick * 0.6F).leg(1, 4 - kick, 0, 2, 14 + kick * 0.6F);

        float glide = frac(a), sweep = smooth(0.42F, 0.72F, glide) - smooth(0.78F, 1, glide), tuck = bump(glide, 0.6F, 0.8F, 1);
        for (int i = 0; i < 2; i++) {
            b.arm(i, lerp(sweep, -174, -84), 0, lerp(sweep, 4, 62) * (1 - tuck * 0.6F), 8 + 84 * tuck);
            b.leg(i, -46 * tuck + 6, 24 * tuck, 4 + 20 * bump(glide, 0.72F, 0.92F, 1.2F), 8 + 88 * tuck);
        }
        b.root(0, 0, 0).lean(0, 7 * Ease.sin(glide - 0.1F), 0).chest(0, -6 + 8 * tuck, 0).head(-58, 0, 0);
        l.blend(b, c.underwater);
        // hardly moving: arms and legs only keep the body afloat
        Pose rest = this.other.clear();
        float t = c.time / 20;
        rest.arm(0, -70 + 14 * Ease.sin(t * 0.45F), 0, 40, 40).arm(1, -70 + 14 * Ease.sin(t * 0.45F + 0.3F), 0, 40, 40).chest(0, -4, 0).head(-56, 0, 0);
        rest.leg(0, 6 + 16 * Ease.sin(t * 0.7F), 0, 4, 20).leg(1, 6 - 16 * Ease.sin(t * 0.7F), 0, 4, 20);
        l.blend(rest, 1 - drive);
        l.v[LOOK] = 0.25F;
        p.blend(l, c.swim);
    }

    /** Flat on the belly, on the elbows. */
    private void crawl(Pose p, Ctx c) {
        Pose l = this.layer.clear();
        float a = Ease.sin(c.phase) * c.moving, b = Ease.cos(c.phase) * c.moving;
        l.root(0, 0, 0.8F).lean(-a * 5, 0, b * 4).chest(a * 12, -16, 0).head(-46, -a * 9, 0);
        l.hand(0, 4.6F, -4 - 3 * a, -5.4F - Math.max(0, b)).blade(0, -10, 80, 0).hand(1, 4.6F, -4 + 3 * a, -5.4F - Math.max(0, -b)).blade(1, -10, 80, 0);
        l.leg(0, -10 + 16 * a, 24, 14 + 14 * Math.max(0, -a), 26 - 24 * a).leg(1, -10 - 16 * a, 24, 14 + 14 * Math.max(0, a), 26 + 24 * a);
        l.v[LOOK] = 0.3F;
        p.blend(l, c.crawl);
    }

    private void glide(Pose p, Ctx c, float mirror) {
        Pose l = this.layer.clear();
        float t = c.time / 20, shiver = Ease.sin(t * 2.3F) * 0.6F, bank = Math.clamp(c.turn * 14 * mirror, -28, 28);
        l.root(0, 0, 0).lean(0, 0, bank).chest(0, -7, -bank * 0.3F).head(-34, 0, 0);
        l.arm(0, 20 + shiver, 0, 34 - bank * 0.5F, 12).arm(1, 20 - shiver, 0, 34 + bank * 0.5F, 12);
        l.leg(0, 7 + shiver, 0, 4, 12).leg(1, 9 - shiver, 0, 4, 20);
        l.v[LOOK] = 0.3F;
        p.blend(l, c.elytra);
    }

    // ---- arms with something in the hand

    private void holds(Pose p, Ctx c, float free) {
        WeaponKind.Hold main = c.main.hold, off = c.off.hold;
        float run = smooth(2, 5.2F, c.speed) * c.moving, bob = Ease.cos(c.phase * 2) * c.moving, t = c.time / 20;
        if (c.main.twoHanded()) {
            this.twoHands(p, c, free, run, bob);
            return;
        }
        this.hold(p, c, 0, main, c.hold[0] * free, run, bob, t);
        this.hold(p, c, 1, off, c.hold[1] * free, run, bob, t);
        if (c.guard > 0) this.guard(p, c, free * c.guard);
    }

    private void hold(Pose p, Ctx c, int side, WeaponKind.Hold hold, float w, float run, float bob, float t) {
        if (w <= 0.01F || hold == WeaponKind.Hold.EMPTY) return;
        Pose l = this.layer.set(p);
        int o = ARM + side * ARM_SIZE;
        float swing = p.v[o + AX], air = c.air;
        switch (hold) {
            // up and a little ahead, so that the light does not blind who carries it
            case TORCH -> l.hand(side, 6.6F + 0.4F * bob, 1.2F + 0.8F * bob * (0.4F + run) + 3 * c.crouch - 1.5F * air, -6.6F).blade(side, 8, 78 - 14 * run + 3 * bob, 0);
            case LANTERN -> l.hand(side, 5.8F, 3.4F + 0.8F * bob * (0.4F + run) + 2 * c.crouch, -7.4F).blade(side, 0, 20, 0);
            case PALM -> l.hand(side, 4.8F, 7 + 0.5F * bob, -6.6F).blade(side, -18, 8, 0);
            case MAP -> l.hand(side, 3, 6 + 0.4F * bob, -7.2F).blade(side, -16, 48, 0);
            case SHIELD -> l.arm(side, -24 + swing * 0.3F, -8, 9, 56).wrist(side, 0, 0, 0);
            // before the belly, the cover to the front
            case BOOK -> l.hand(side, 1.4F, 7.4F + 0.4F * bob, -4.9F - 0.8F * run).blade(side, -84, 14, 0);
            case ITEM -> l.arm(side, -16 + swing * 0.55F, p.v[o + AY] * (side == 0 ? 1 : -1), 6, 26 + 26 * run).wrist(side, 8, 0, 0);
            case LIGHT -> l.arm(side, -10 + swing * 0.6F, 0, 9, 30 + 26 * run).wrist(side, 22 - 6 * run, 0, 4);
            // carried low with the point ahead, trailing behind when running
            case SWORD -> l.arm(side, -2 + swing * 0.55F + 10 * run, 0, 13, 22 + 14 * run).wrist(side, 46 + 2 * run, 10 * run, 4);
            case SPEAR -> l.hand(side, 6.6F, 7.4F + 0.5F * bob, -3 - swing * 0.03F).blade(side, 4, 62 - 48 * run, 0);
            case BOW -> l.arm(side, -10 + swing * 0.6F, 0, 9, 24 + 20 * run).wrist(side, 10, 0, 0);
            case CROSSBOW -> l.arm(side, -22 + swing * 0.4F, -14, 5, 46).wrist(side, 14, 0, 0);
            default -> {
                return;
            }
        }
        p.blendArm(side, l.firm(side, (side == 0 ? c.main : c.off).firm()), w);
    }

    /** Weapon in both hands: at ease over the hip, in front of the chest on guard, over the shoulder on a run. */
    private void twoHands(Pose p, Ctx c, float free, float run, float bob) {
        boolean pole = c.main.hold == WeaponKind.Hold.POLE;
        float w = c.hold[0] * free, on = c.guard, breath = wander(c.time / 14, 3) * 0.25F;
        Pose l = this.layer.set(p);
        if (pole) {
            l.hand(0, 5.4F, 8.2F + 0.5F * bob, -2.6F).blade(0, -34, 34 - 14 * run, 0).grip(1, 5.8F);
            Pose g = this.other.set(l).hand(0, 5.6F, 6 + breath + 0.4F * bob, -2.4F).blade(0, -42, 12, 0).grip(1, 6.4F);
            l.blend(g, on);
        } else {
            l.hand(0, 3, 8.8F + 0.5F * bob, -5).blade(0, -38 + 8 * run, 28 + 44 * run, -8).grip(1, -3.3F);
            l.v[ARM + TY] -= 2.4F * run;
            Pose g = this.other.set(l).hand(0, 2.6F, 6 + breath + 0.4F * bob, -6.4F).blade(0, -14, 52, -10);
            l.blend(g, on);
        }
        p.blendArm(0, l.firm(0, c.main.firm()), w).blendGrip(l, w);
        this.stance(p, c, w * on * (1 - 0.65F * c.moving), pole ? 26 : 18);
    }

    private void stance(Pose p, Ctx c, float w, float turn) {
        if (w <= 0.01F) return;
        Pose l = this.layer.set(p);
        float sway = Ease.sin(c.time / 34);
        l.root(sway * 0.4F, 1.3F + 0.35F * Ease.sin(c.time / 17), 0.4F).lean(turn * 0.7F, 0, 0).chest(p.v[CYAW] + turn * 0.4F, 7, 0);
        l.foot(0, 1.2F, 0, 3.2F, 26).foot(1, 0.9F, 0, -2.8F, 6);
        float ground = (1 - c.air) * (1 - c.tread) * (1 - clamp(c.rideHorse + c.rideBoat + c.rideDragon + c.rideOther));
        p.blendRoot(l, w * ground).blendLegs(l, w * ground).blend(l, w, CYAW, HPITCH);
    }

    /** After a fight the weapon stays up for a while. */
    private void guard(Pose p, Ctx c, float w) {
        float breath = wander(c.time / 14, 3) * 0.3F, bob = Ease.cos(c.phase * 2) * c.moving * 0.4F, moving = 1 - 0.55F * c.moving;
        Pose l = this.layer.set(p);
        if (c.dual) {
            l.hand(0, 6.6F, 5.8F + breath + bob, -5.8F).blade(0, -4, 44, -14).hand(1, 6.4F, 4.4F - breath + bob, -6.8F).blade(1, 12, 48, -18);
            p.blendArm(0, l, w * c.hold[0]).blendArm(1, l, w * c.hold[1]);
        } else if (c.main.hold == WeaponKind.Hold.EMPTY) {
            if (c.off != WeaponKind.NONE) return;
            l.hand(0, 3.8F, 2.4F + breath + bob, -5.2F).hand(1, 3.8F, 1.6F - breath + bob, -6.6F);
            p.blendArm(0, l, w).blendArm(1, l, w);
        } else if (c.main.weapon()) {
            if (c.main.hold == WeaponKind.Hold.SPEAR) l.hand(0, 6.6F, 6 + breath + bob, -2.6F).blade(0, -16, 14, 0);
            else if (c.main == WeaponKind.RAPIER) l.hand(0, 5.4F, 4.6F + breath + bob, -7).blade(0, -20, 14, -40);
            else l.hand(0, 5.8F, 5.4F + breath + bob, -6.2F).blade(0, -18, 48, -14);
            p.blendArm(0, l, w * c.hold[0]);
            if (c.off == WeaponKind.NONE) p.blendArm(1, l.arm(1, -34, -10, 14, 74), w * 0.8F);
            else if (c.off == WeaponKind.SHIELD) p.blendArm(1, l.arm(1, -42, -18, 8, 62), w);
        } else return;
        this.stance(p, c, w * moving, c.main == WeaponKind.RAPIER ? 34 : 20);
    }

    // ---- actions

    /** Tool strokes while a block is broken: the phase follows the swing of the game. */
    private void mine(Pose p, Ctx c, float free) {
        float a = c.miningPhase, w = c.mining * lerp(free, 0.7F, 1), up = 1 - smooth(0, 0.4F, a) + smooth(0.5F, 1, a), hit = bump(a, 0.18F, 0.42F, 0.8F);
        Pose l = this.layer.set(p);
        float down = Math.clamp(c.lookPitch, -70, 70);
        l.hand(0, lerp(up, 2.6F, 5), lerp(up, 2.6F, -3.6F) + down * 0.055F, lerp(up, -8.6F, -3)).blade(0, lerp(up, -4, 14), lerp(up, -2, 104) - down * 0.7F, -6);
        l.chest(p.v[CYAW] + lerp(up, -14, 16), lerp(up, 14, -5) + down * 0.12F, 0);
        p.blendArm(0, l, w).blend(l, w * 0.9F, CYAW, HPITCH);
        p.add(RY, hit * 0.8F * w).add(RPITCH, hit * 3 * w);
        if (c.off == WeaponKind.NONE) p.blendArm(1, l.arm(1, -22 - 16 * up, 0, 9, 44), w * 0.7F);
    }

    private void poke(Pose p, Ctx c) {
        int side = c.miningOff ? 1 : 0;
        float w = c.poke * bump(c.miningPhase, 0, 0.35F, 1), look = Math.clamp(c.lookPitch, -70, 70);
        Pose l = this.layer.set(p).hand(side, 3.4F, 3.4F + look * 0.07F, -9).blade(side, 0, 26 - look * 0.6F, 0);
        p.blendArm(side, l, w).add(CPITCH, 6 * w).add(CYAW, (side == 0 ? -10 : 10) * w);
    }

    private void use(Pose p, Ctx c, float mirror) {
        int side = c.useOff ? 1 : 0;
        float w = c.useWeight, t = c.useTicks, look = Math.clamp(c.lookPitch, -80, 80), yaw = c.lookYaw * mirror, in = side == 0 ? 1 : -1;
        Pose l = this.layer.set(p);
        switch (c.use) {
            case EAT -> {
                float bite = Ease.sin(t / 5.2F), near = smooth(0, 5, t);
                l.hand(side, lerp(near, 4, 1.3F), lerp(near, 6, -1.6F) + bite * 0.5F * near, lerp(near, -7, -6.4F)).blade(side, -40, 25 + bite * 7, 20);
                l.chest(p.v[CYAW] * 0.6F, 4, 0).head(p.v[HPITCH] + 7 + bite * 3.2F * near, 0, 0);
                p.blend(l, w * 0.9F, CYAW, LOOK);
            }
            case DRINK -> {
                float near = smooth(0, 5, t), tilt = smooth(3, 22, t), gulp = Ease.sin(t / 5) * near;
                l.hand(side, lerp(near, 4, 1.2F), lerp(near, 6, 3 - 1.2F * tilt), lerp(near, -7, -8.2F)).blade(side, -8, 60 + 24 * near + 54 * tilt, 0);
                l.chest(p.v[CYAW] * 0.6F, -2 - 5 * tilt, 0).head(-14 * tilt + gulp * 1.6F, 0, 0);
                p.blend(l, w * 0.9F, CYAW, LOOK);
            }
            case BLOCK -> {
                WeaponKind with = c.useOff ? c.off : c.main;
                if (with == WeaponKind.SHIELD) {
                    float brace = 1 - 0.3F * smooth(3, 0, t);
                    // upright before the ribs, wherever the forearm comes from
                    l.hand(side, 1.8F + yaw * in * 0.03F, 5.6F + look * 0.05F, -8 * brace).blade(side, -2 + yaw * in * 0.5F, 45 - look * 0.45F, -4);
                    l.chest(p.v[CYAW] + in * -16, 9, 0);
                } else {
                    // the blade across, the other hand behind it
                    l.hand(side, 4.4F, 1.6F + look * 0.05F, -7.4F).blade(side, -82, 26, 40);
                    if (c.main.twoHanded()) p.blendGrip(l.grip(1, 5.5F), w);
                    l.chest(p.v[CYAW], 5, 0);
                }
                p.blend(l, w * 0.9F, CYAW, HPITCH);
                this.stance2(p, c, w * (1 - 0.7F * c.moving) * (1 - c.air));
            }
            case BOW -> {
                float pull = smooth(2, 16, t), shake = pull >= 1 ? (float) Math.sin(t * 2.6F) * 0.1F : 0;
                // side on to the target: the bow arm straight, the string to the cheek
                l.chest(yaw * 0.85F + in * -48 * lerp(pull, 0.6F, 1), look * 0.35F, 0);
                float around = yaw * 0.15F + in * 48 * lerp(pull, 0.6F, 1), rest = look * 0.65F;
                l.arm(1 - side, 0, 0, 0, 0);
                aim(l, side, around, rest, 13, shake, 1.4F);
                l.blade(side, 0, 0, 0);
                l.v[ARM + side * ARM_SIZE + BYAW] = around;
                l.v[ARM + side * ARM_SIZE + BPITCH] = 88 - rest;
                aim(l, 1 - side, around, rest, lerp(pull, 8.6F, 1.9F), shake, 0.6F);
                l.lean(p.v[RYAW] + in * -10, 0, 0);
                p.blend(l, w, CYAW, HPITCH).blendArm(1 - side, l, w);
                this.stance2(p, c, w * (1 - 0.8F * c.moving) * (1 - c.air));
            }
            case CROSSBOW -> {
                float pull = clamp(c.useProgress), strain = Ease.sin(t / 7) * 0.2F;
                l.hand(side, 2.8F, 6.6F, -5.6F).blade(side, -26, -30, 0);
                l.hand(1 - side, 1.2F, lerp(pull, 8.6F, 5) + strain, lerp(pull, -7.8F, -4)).chest(p.v[CYAW] * 0.5F + in * 10, 15 - 6 * pull, 0).head(p.v[HPITCH] + 14, 0, 0);
                p.blend(l, w, CYAW, LOOK).blendArm(1 - side, l, w);
            }
            case AIM -> {
                l.chest(yaw * 0.85F + in * -18, look * 0.4F, 0);
                aim(l, side, yaw * 0.15F + in * 18, look * 0.6F, 8.4F, 0, -0.6F);
                l.blade(side, in * (yaw * 0.15F) + 18, 90 - look * 0.6F, 0);     // see Hands: its bow goes along the arm
                aim(l, 1 - side, yaw * 0.15F + in * 18, look * 0.6F, 10.5F, 0, -1.6F);
                p.blend(l, w, CYAW, HPITCH).blendArm(1 - side, l, c.free(1 - side) ? w : 0);
                this.stance2(p, c, w * (1 - 0.8F * c.moving) * (1 - c.air));
            }
            case THROW, SPEAR -> {
                float back = smooth(0, 9, t);
                if (c.use == Ctx.Use.SPEAR) {      // couched under the arm, the whole body behind it
                    l.hand(side, 6, 5.6F, -2.6F).blade(side, -14 + yaw * in, 2 - look, 0).chest(yaw * 0.5F + in * 14, 14, 0).lean(p.v[RYAW], p.v[RPITCH] + 5, p.v[RROLL]);
                } else {
                    l.chest(yaw * 0.6F + in * 34 * back, -9 * back + look * 0.2F, 0);
                    l.hand(side, 7.2F, -4.6F * back, 1.4F * back).blade(side, -30 * back + yaw * in * 0.4F, -look * 0.8F - 4, 0);
                    if (c.off == WeaponKind.NONE || side == 1) p.blendArm(1 - side, l.hand(1 - side, 4, 1.5F + look * 0.05F, -8.6F).blade(1 - side, 0, 30, 0), w * back);
                }
                p.blend(l, w, CYAW, HPITCH);
                this.stance2(p, c, w * (1 - 0.8F * c.moving) * (1 - c.air));
            }
            case SPYGLASS -> {
                l.chest(yaw * 0.5F, 2, 0);
                aim(l, side, yaw * 0.5F, look, 6.8F, 0, 4.4F);
                p.blend(l, w, CYAW, HPITCH);
            }
            case HORN -> {
                l.chest(p.v[CYAW], -8 * smooth(0, 6, t), 0).head(-9, 0, 0);
                l.hand(side, 2.4F, -1.8F + look * 0.05F, -7).blade(side, -10, 20 - look, 0);
                p.blend(l, w, CYAW, LOOK);
            }
            case BRUSH -> {
                float a = Ease.sin(t / 10);
                l.hand(side, 3 + 2.4F * a, 4.4F + look * 0.05F, -8.6F).blade(side, 30 * a, -10 - look * 0.5F, 0).chest(p.v[CYAW], 12, 0);
                p.blend(l, w, CYAW, HPITCH);
            }
            case READ -> {
                float page = bump(frac(t / 34), 0.35F, 0.5F, 0.68F), breath = Ease.sin(t / 40) * 0.15F;
                l.hand(side, 2.4F, 5.4F + breath, -7).blade(side, -14, 52, 0).hand(1 - side, lerp(page, 2.4F, 0.2F), 5.8F - page * 1.4F + breath, -7.2F).blade(1 - side, -14, 30, 0);
                l.chest(p.v[CYAW] * 0.5F, 4, 0).head(18, 4 * wander(t / 20 * 0.3F, 2), 0);
                l.v[LOOK] = 0.35F;
                p.blend(l, w, CYAW, LOOK + 1).blendArm(1 - side, l, w * (c.free(1 - side) ? 1 : 0.3F));
            }
            default -> l.hand(side, 4, 4, -7.6F).blade(side, -10, 20, 0);
        }
        p.blendArm(side, l, w);
    }

    /** Hand at a distance along the line of sight, a little under the eyes. */
    private static void aim(Pose l, int side, float yaw, float pitch, float distance, float shake, float up) {
        float cy = (float) Math.cos(yaw * RAD), sy = (float) Math.sin(yaw * RAD), cp = (float) Math.cos(pitch * RAD), sp = (float) Math.sin(pitch * RAD);
        int o = ARM + side * ARM_SIZE;
        l.v[o + IK] = 1;
        l.v[o + TX] = -sy * cp * distance + shake + (side == 0 ? -1.2F : 1.2F) * cy;
        l.v[o + TY] = 3.2F - up + sp * distance + shake;
        l.v[o + TZ] = -cy * cp * distance;
    }

    private void stance2(Pose p, Ctx c, float w) {
        if (w <= 0.01F) return;
        float x = c.useOff ? 1 : -1;
        Pose l = this.other.set(p);
        l.v[RY] += 0.8F;
        l.foot(c.useOff ? 1 : 0, 1.2F, 0, 3, 28).foot(c.useOff ? 0 : 1, 0.9F, 0, -2.6F, 4);
        l.v[RYAW] += -x * 12;
        l.v[CYAW] -= -x * 12;
        p.blendRoot(l, w).blendLegs(l, w).blend(l, w, CYAW, CPITCH);
    }

    private final Pose key = new Pose();

    private void strike(Pose p, Ctx c, float allowed) {
        Move move = c.move;
        Pose k = move.sample(c.moveTime, this.key);
        if (c.moveFrom != null && c.moveTime < 1) {
            // flows out of the last strike instead of jumping to the first key
            Pose mixed = this.other.set(c.moveFrom);
            k = mixed.blend(k, smooth(c.moveTime));
        }
        float w = c.moveWeight * allowed;
        if (c.moveOff) k = this.layer.set(k).mirror();
        for (int side = 0; side < 2; side++) k.firm(side, (side == 0 ? c.main : c.off).firm(move, bump(c.moveTime, 1, 1.7F, 2.8F)));
        boolean fist = move == Move.JAB || move == Move.CROSS || move == Move.HOOK || move == Move.UPPERCUT, both = k.v[GRIP] > 0;
        int lead = c.moveOff ? 1 : 0;
        p.blendArm(lead, k, w);
        if (both) p.blendGrip(k, w);
        else {
            WeaponKind other = c.moveOff ? c.main : c.off;
            // a torch or a shield in the other hand stays quiet
            boolean busy = other == WeaponKind.TORCH || other == WeaponKind.LANTERN || other == WeaponKind.SHIELD || other == WeaponKind.MAP;
            float share = move.bothHands ? 1 : fist && !busy ? 1 : busy ? 0.15F : other == WeaponKind.NONE ? 0.9F : 0.55F;
            Pose q = k;
            if (!move.bothHands && !fist && other.weapon()) {   // the waiting blade keeps pointing somewhere sensible
                q = this.layer.set(k);
                int o = ARM + (1 - lead) * ARM_SIZE;
                System.arraycopy(p.v, o + BYAW, q.v, o + BYAW, 3);
            }
            p.blendArm(1 - lead, q, w * share);
        }
        float seat = clamp(c.rideHorse + c.rideBoat + c.rideDragon + c.rideOther), ground = (1 - c.air) * (1 - c.tread) * (1 - seat) * (1 - c.climb) * (1 - c.elytra);
        boolean spin = move == Move.SPIN || move == Move.WHIRL || move == Move.HEAVY_SPIN || move == Move.POLE_SPIN;
        float look = p.v[LOOK];
        p.blend(k, w * lerp(seat, 1, 0.7F), CYAW, HPITCH);
        // legs: the whole step when standing, less and less when running
        float planted = w * ground * (1 - 0.88F * c.moving);
        p.blendLegs(k, planted);
        p.blendRoot(k, w * (1 - seat) * lerp(ground, 0.35F, 1) * (1 - 0.75F * c.moving));
        if (spin) {
            p.v[RYAW] = turned(p.v[RYAW], k.v[RYAW], w * (1 - seat));
            p.v[LOOK] = look * (1 - w * bump(c.moveTime, 0.9F, 1.5F, 2.2F));
        }
    }

    /** Blend towards an angle that may be anywhere in a full turn without unwinding it. */
    private static float turned(float from, float to, float w) {
        return w > 0.98F ? to : from + (to - from) * w;
    }

    private void gesture(Pose p, Ctx c) {
        float t = c.gestureTime, w = c.gestureWeight;
        Pose l = this.layer.set(p);
        switch (c.gesture) {
            case 0 -> {     // stretches the neck and rolls the shoulders
                float a = Ease.sin(t / 34);
                l.head(4, 12 * a, 14 * a).shrug(0, 0.8F * Math.max(0, a)).shrug(1, 0.8F * Math.max(0, -a));
                p.blend(l, w, HPITCH, LOOK).blendArm(0, l, w).blendArm(1, l, w);
            }
            case 1 -> {     // looks at the hand, opens and closes it
                if (c.off != WeaponKind.NONE) return;
                float a = Ease.sin(t / 18);
                l.hand(1, 3.4F, 4.6F, -6.8F).blade(1, 0, 0, 30 * a).chest(p.v[CYAW] - 6, 6, 0).head(26, 14, -4);
                p.blendArm(1, l, w).blend(l, w, CYAW, LOOK);
            }
            case 2 -> {     // scratches the back of the head
                if (c.off != WeaponKind.NONE) return;
                float a = Ease.sin(t / 5);
                l.hand(1, 4.4F, -5.4F + 0.5F * a, 1.2F).head(9, -9, -7).chest(p.v[CYAW] + 5, 2, 3).shrug(1, 1);
                p.blendArm(1, l, w).blend(l, w, CYAW, LOOK);
            }
            case 3 -> {     // looks around, hand over the eyes
                if (c.off != WeaponKind.NONE) return;
                float a = Ease.sin(t / 60);
                l.hand(1, 2.4F, -5.4F, -5.6F).blade(1, -60, 0, 0).chest(p.v[CYAW] + 16 * a, 6, 0).head(-4, 24 * a, 0);
                p.blendArm(1, l, w).blend(l, w, CYAW, LOOK);
            }
            default -> {    // turns the weapon in the hand
                if (!c.main.weapon() || c.main.twoHanded() || c.main.hold == WeaponKind.Hold.SPEAR) return;
                float a = smooth(0.25F, 0.75F, t / 60);
                l.arm(0, -46, 6, 10, 44).wrist(0, 30 - 360 * a, 0, 0).firm(0, 0).chest(p.v[CYAW] + 5, 3, 0).head(12, -10, 0);
                p.blendArm(0, l, w).blend(l, w, CYAW, LOOK);
            }
        }
    }

    // ---- on top of everything

    private void breathe(Pose p, Ctx c) {
        float t = c.time / 20, tired = Math.max(c.weak, c.sprint * 0.6F), a = Ease.sin(t * lerp(tired, 0.24F, 0.5F)) * lerp(tired, 0.8F, 1.5F) * (1 - c.swim) * c.idleStrength;
        p.add(CPITCH, -a * 1.1F).add(HPITCH, a * 0.8F);
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1;
            p.add(ARM + i * ARM_SIZE + SHRUG, a * 0.28F).add(ARM + i * ARM_SIZE + AZ, a * 1.1F * s);
        }
    }

    private void suffer(Pose p, Ctx c, float mirror) {
        if (c.weak > 0) {       // holds its side and drags a leg
            float w = c.weak * (1 - c.swim) * (1 - c.crawl), limp = Math.max(0, Ease.sin(c.phase)) * c.moving;
            p.add(CPITCH, 13 * w).add(HPITCH, 7 * w).add(CROLL, 5 * w).add(RY, 0.7F * w + limp * 0.9F * w).add(RROLL, 3 * w * limp + 1.5F * w * Ease.sin(c.time / 47));
            if (c.off == WeaponKind.NONE && c.useWeight < 0.5F && c.moveWeight < 0.5F && !c.main.twoHanded() && c.climb < 0.1F) {
                Pose l = this.layer.set(p).hand(1, -0.6F, 8.4F, -3.8F).blade(1, 0, 0, 0);
                p.blendArm(1, l, w * (1 - c.air) * (1 - c.guard) * 0.95F);
            }
        }
        if (c.hurt > 0) {
            float h = c.hurt, s = c.hurtSide * mirror;
            p.add(CPITCH, -12 * h * (1 - Math.abs(s) * 0.4F)).add(CYAW, 16 * h * s).add(CROLL, -11 * h * s).add(HPITCH, 9 * h).add(HROLL, -9 * h * s).add(RZ, 1.4F * h).add(RY, 0.7F * h).add(RPITCH, -4 * h);
            p.add(ARM + AZ, 14 * h).add(ARM + ARM_SIZE + AZ, -14 * h).add(ARM + ELBOW, 24 * h).add(ARM + ARM_SIZE + ELBOW, 24 * h);
        }
    }

    /** Spells have a pose of their own that is written over the arms: only take what would twist it out of the way. */
    private void cast(Pose p, Ctx c) {
        for (int side = 0; side < 2; side++) {
            Pose l = this.layer.set(p).arm(side, -20, 0, 5, 0);
            p.blendArm(side, l, c.cast);
        }
        for (int i = CYAW; i < HPITCH; i++) p.v[i] *= 1 - c.cast;
        p.v[RYAW] *= 1 - 0.8F * c.cast;
        p.v[GRIP] *= 1 - c.cast;
    }
}
