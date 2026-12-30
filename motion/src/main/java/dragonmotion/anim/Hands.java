package dragonmotion.anim;

import static dragonmotion.anim.Ease.*;
import static dragonmotion.anim.Pose.*;

/**
 * First person: only the arms, with the hands placed as seen from the eyes (pixels to the outside, down, and negative ahead).
 * Strikes are the ones of the body, brought in front of the eyes.
 */
public final class Hands {
    /** From the place that hand positions are seen from to the eye: things are drawn a little away from it, or they would cover the view. */
    public static final float EYE_DOWN = 2, EYE_AHEAD = 9;

    private final Pose pose = new Pose(), layer = new Pose(), key = new Pose(), late = new Pose(), other = new Pose();

    public Pose compose(Ctx c) {
        float mirror = c.leftHanded ? -1 : 1;
        Pose p = this.pose.clear();
        this.hold(p, c, 0, c.main);
        if (c.main.twoHanded()) {
            boolean pole = c.main.hold == WeaponKind.Hold.POLE;
            p.hand(1, 7, 13, -5).grip(1, pole ? 5.6F : -3.3F);
        } else this.hold(p, c, 1, c.off);
        this.move(p, c, mirror);
        if (c.mining > 0.01F) this.mine(p, c);
        if (c.poke > 0.01F) this.poke(p, c);
        if (c.useWeight > 0.01F) this.use(p, c);
        if (c.move != null && c.moveWeight > 0.001F) this.strike(p, c);
        if (c.cast > 0 && c.castPose != null) this.cast(p, c);
        this.weigh(p, c, mirror);
        return c.leftHanded ? p.mirror() : p;
    }

    private void hold(Pose p, Ctx c, int side, WeaponKind kind) {
        float run = smooth(3.6F, 5.4F, c.speed) * c.moving * (1 - c.air), g = c.guard, y = side == 0 ? 0 : 0.4F;
        switch (kind.hold) {
            case EMPTY -> {
                // the other hand is only seen when there is something to do for it
                float up = Math.max(side == 0 ? 0.97F : 0, run);
                p.hand(side, 7.6F, lerp(up, 24, 7.6F), -10).blade(side, -8, 30, 0);
                if (c.off == WeaponKind.NONE && c.main.hold == WeaponKind.Hold.EMPTY && g > 0)
                    p.blendArm(side, this.layer.set(p).hand(side, 5.2F, side == 0 ? 5.4F : 4.6F, side == 0 ? -9 : -11).blade(side, -14, 50, 0), g);
            }
            case TORCH -> p.hand(side, 8.6F, 7 + y, -11.5F).blade(side, -20, 80 - 14 * run, 0);
            case LANTERN -> p.hand(side, 13.6F, 2.6F + y, -16.5F).blade(side, -75, -10, 0).shrug(side, 9);
            case PALM -> p.hand(side, 8.2F, 8 + y, -11).blade(side, -14, 12, 0);
            case MAP -> p.hand(side, 6.6F, 6.6F + y, -10).blade(side, -10, 50, 0);
            case SHIELD -> p.hand(side, 8.8F, 11.5F + y, -12).blade(side, -20, 66, 0);
            case BOOK -> p.hand(side, 8, 7.4F + y, -10).blade(side, -78, 12, 0);
            case ITEM -> p.hand(side, 8.6F, 8 + y, -11.5F).blade(side, -12, 52, 0);
            // the fist is closed around the hilt and the point leans a little to the middle, never so much that it hides who comes
            case LIGHT -> p.hand(side, 8.6F, 8 + y, -11.5F).blade(side, -22, lerp(run, 70, 54), 0);
            case SWORD -> p.hand(side, 8.6F, 8 + y, -11.5F).blade(side, -24, lerp(run, 72, 54), 0);
            case SPEAR -> p.hand(side, 8.8F, 8.6F + y, -11.5F).blade(side, -26, lerp(run, 62, 44), 0);
            case BOW -> p.hand(side, 8.4F, 7.6F + y, -11.5F).blade(side, 4, 66, -30);
            case CROSSBOW -> p.hand(side, 7.2F, 7.6F + y, -11).blade(side, -2, 101, -4);      // its bow goes along the arm: up is ahead
            case TWO_HANDS -> p.hand(0, 7.4F, 8, -12).blade(0, -20, lerp(run, 70, 50), 0);
            case POLE -> p.hand(0, 8.8F, 10, -12).blade(0, -18, lerp(run, 68, 46), 0);
        }
        // the longest ones a little farther away
        if (kind == WeaponKind.LANCE || kind == WeaponKind.PIKE) p.add(ARM + side * ARM_SIZE + TZ, -3).add(ARM + side * ARM_SIZE + TY, 1);
        p.v[ARM + side * ARM_SIZE + TX] *= c.wide;
        p.firm(side, kind.firm());
        // a new thing in the hand comes up from below
        float down = 1 - c.hold[side];
        if (down > 0) p.add(ARM + side * ARM_SIZE + TY, 9 * down * down).add(ARM + side * ARM_SIZE + BPITCH, -50 * down);
    }

    /** Steps, stairs, ladders, water and saddles. */
    private void move(Pose p, Ctx c, float mirror) {
        float run = smooth(2.2F, 5.4F, c.speed), w = c.moving * c.walkStrength * (1 - c.air * 0.8F) * (1 - c.swim), beat = Ease.cos(c.phase), bounce = Ease.cos((c.phase - Gait.at(c.speed, c.crouch).stand() / 2) * 2);
        for (int side = 0; side < 2; side++) {
            WeaponKind kind = side == 0 ? c.main : c.off;
            int o = ARM + side * ARM_SIZE;
            boolean empty = kind.hold == WeaponKind.Hold.EMPTY, both = c.main.twoHanded();
            float s = side == 0 || both ? 1 : -1, much = (empty ? 1 : 0.45F) * w, swing = beat * s;
            p.v[o + TZ] += swing * lerp(run, 0.7F, 2.6F) * much;
            p.v[o + TY] += (swing * lerp(run, 0.25F, empty ? 2.2F : 0.8F) * much - bounce * lerp(run, -0.12F, 0.45F) * w) + 0.5F * run * w;
            p.v[o + TX] += (side == 0 ? 1 : -1) * swing * lerp(run, 0.1F, empty ? 1.1F : 0.3F) * much;
            p.v[o + BPITCH] += (swing * -9 * run - bounce * 2.5F) * much;
            p.v[o + BROLL] += beat * 2 * w;
            if (c.climb > 0) {
                float a = Ease.sin(c.climbPhase) * s;
                p.blendArm(side, this.layer.set(p).hand(side, 4.4F, 1.5F - 4.5F * a, -9 + 1.5F * Math.max(0, Ease.cos(c.climbPhase) * s)).blade(side, -8, 70, 0), c.climb * (empty ? 1 : 0.6F));
            }
            if (c.swim > 0) {
                float t = frac(c.phase + (side == 0 ? 0 : 0.5F)), pull = smooth(0.05F, 0.6F, t), back = smooth(0.62F, 1, t);
                Pose l = this.layer.set(p).hand(side, 4.5F + 4 * bump(t, 0.1F, 0.4F, 0.8F), 4 + 9 * pull - 9 * back, -14 + 9 * pull - 9 * back).blade(side, -20 + 40 * pull * (1 - back), 10, 0);
                float g = frac(c.phase), open = smooth(0.42F, 0.74F, g) - smooth(0.8F, 1, g);
                l.blendArm(side, this.other.set(p).hand(side, 1.5F + 9 * open, 5 + 2 * open, -14 + 8 * open).blade(side, 60 * open, 0, 0), c.underwater);
                p.blendArm(side, l, c.swim * smooth(0.5F, 2.5F, c.speed) * (empty ? 1 : 0.4F));
            }
            if (c.tread > 0) p.v[o + TY] += Ease.sin(c.time / 26) * 0.8F * c.tread;
            float reins = Math.max(c.rideHorse, c.rideDragon) * (empty ? 1 : 0) * (1 - c.guard);
            if (reins > 0) p.blendArm(side, this.layer.set(p).hand(side, 2.8F, 6.2F + 0.5F * Ease.sin(c.phase) * run, -10.5F).blade(side, -14, 50, 0), reins);
            if (c.rideBoat > 0 && empty) {
                float r = (side == 0) == (mirror > 0) ? c.rowRight : c.rowLeft;
                p.blendArm(side, this.layer.set(p).hand(side, 6.4F, 7.6F + 1.5F * Ease.sin(c.phase) * r, -10 - 2.4F * Ease.cos(c.phase) * r).blade(side, 50, 10, 0), c.rideBoat * r);
            }
            if (c.elytra > 0 && empty) p.v[o + TY] += 6 * c.elytra;
        }
    }

    private void mine(Pose p, Ctx c) {
        int side = c.miningOff ? 1 : 0;
        float a = c.miningPhase, up = 1 - smooth(0, 0.4F, a) + smooth(0.5F, 1, a);
        Pose l = this.layer.set(p).hand(side, lerp(up, 3.6F, 7.2F), lerp(up, 4.8F, 1.6F), lerp(up, -13, -8.5F)).blade(side, lerp(up, -16, -4), lerp(up, 8, 92), -10);
        p.blendArm(side, l, c.mining);
        p.v[CPITCH] += 3 * bump(a, 0.2F, 0.42F, 0.8F) * c.mining;
    }

    private void poke(Pose p, Ctx c) {
        int side = c.miningOff ? 1 : 0;
        float w = c.poke * bump(c.miningPhase, 0, 0.35F, 1);
        p.blendArm(side, this.layer.set(p).hand(side, 4, 4.4F, -14).blade(side, -10, 20, 0), w);
    }

    private void use(Pose p, Ctx c) {
        int side = c.useOff ? 1 : 0;
        float w = c.useWeight, t = c.useTicks, near = smooth(0, 5, t);
        Pose l = this.layer.set(p);
        switch (c.use) {
            case EAT -> {
                float bite = Ease.sin(t / 5.2F) * near;
                l.hand(side, lerp(near, 6, 2), lerp(near, 6, 4.8F) + 0.45F * bite, lerp(near, -10, -8)).blade(side, -34, 34 + 6 * bite, 14);
            }
            case DRINK -> {
                float tilt = smooth(3, 22, t);
                l.hand(side, lerp(near, 6, 1.6F), lerp(near, 6, 6.4F - 1.6F * tilt) + 0.2F * Ease.sin(t / 5) * near, lerp(near, -10, -9)).blade(side, -8, 60 + 24 * near + 48 * tilt, 0);
            }
            case BLOCK -> {
                if ((c.useOff ? c.off : c.main) == WeaponKind.SHIELD) l.hand(side, 4.4F, 4.8F, -9.5F).blade(side, -34, 74, 0);
                else {
                    l.hand(side, 6.4F, 4, -11.5F).blade(side, -78, 24, 40);
                    if (!c.main.twoHanded()) p.blendArm(1 - side, this.other.set(p).hand(1 - side, 5.4F, 1.5F, -12).blade(1 - side, 0, 60, 0), c.off == WeaponKind.NONE ? w : 0);
                    else p.blendGrip(l.grip(1, 9), w);
                }
            }
            case BOW -> {
                float pull = smooth(2, 16, t), shake = pull >= 1 ? (float) Math.sin(t * 2.6F) * 0.06F : 0;
                // low and leaning outwards, so that nothing is in the way of the aim
                l.hand(side, 4.6F + shake, 4.8F, -14).blade(side, 90, 58, -105);
                l.hand(1 - side, -7.4F, 8.6F + shake, lerp(pull, -13, -8.5F)).blade(1 - side, 0, 20, 0);
                p.blendArm(1 - side, l, w);
            }
            case CROSSBOW -> {
                float pull = clamp(c.useProgress);
                l.hand(side, 4.6F, 7.4F, -10).blade(side, -24, 62, -10).hand(1 - side, lerp(pull, -1.6F, 0.6F), lerp(pull, 3, 7), lerp(pull, -14, -10)).blade(1 - side, 10, 20, 0);
                p.blendArm(1 - side, l, w);
            }
            case AIM -> {
                l.hand(side, 2.6F, 6, -9.5F).blade(side, -2, 97, 0).hand(1 - side, 2.4F, 7, -14).blade(1 - side, -10, 30, 0);
                p.blendArm(1 - side, l, c.free(1 - side) ? w : 0);
            }
            case THROW -> {
                float back = smooth(0, 9, t);
                l.hand(side, 7.6F, lerp(back, 6, 2.6F), lerp(back, -9, -7.5F)).blade(side, -30, 26, 0).firm(side, 14);
            }
            case SPEAR -> l.hand(side, 6.4F, 7, -9).blade(side, -34, 24, 0).firm(side, 14);
            case HORN -> l.hand(side, 2.4F, 4, -8).blade(side, -10, 10, 0);
            case BRUSH -> {
                float a = Ease.sin(t / 10);
                l.hand(side, 3 + 2.4F * a, 4.4F, -13).blade(side, 24 * a, 0, 0);
            }
            case READ -> {
                float page = bump(frac(t / 34), 0.35F, 0.5F, 0.68F), breath = Ease.sin(t / 40) * 0.12F;
                l.hand(side, 2.5F, 5.4F + breath, -10.5F).blade(side, -4, 58, 0);
                l.hand(1 - side, lerp(page, 3, -0.6F), 6.2F + breath - 1.6F * page, -11 + 0.8F * page).blade(1 - side, 0, 40, 0);
                p.blendArm(1 - side, l, w * (c.free(1 - side) ? 1 : 0.5F));
            }
            default -> l.hand(side, 4.4F, 5, -10.5F).blade(side, -12, 30, 0);
        }
        p.blendArm(side, l, w);
        if (c.main.twoHanded() && c.use != Ctx.Use.BLOCK) p.v[GRIP] *= 1 - w;
    }

    /** From the place of a hand seen from the neck to the one seen from the eyes: closer together, further ahead, and the point a little up so that the blade is seen from the side. */
    private static void raise(Pose k, Pose late, boolean shaft) {
        for (int i = CYAW; i < HPITCH; i++) k.v[i] *= 0.4F;
        for (int side = 0; side < 2; side++) {
            int o = ARM + side * ARM_SIZE;
            k.v[o + TX] *= 0.74F;
            k.v[o + TY] = Math.clamp(k.v[o + TY] * 0.52F + 2.2F, shaft ? 3.6F : k.v[GRIP] > 0 ? 2.5F : 0.5F, 7);
            k.v[o + TZ] = Math.min(k.v[o + TZ] * 0.62F - 8, -9);
            // the point comes after the hand
            for (int i = BYAW; i <= BROLL; i++) k.v[o + i] = lerp(0.7F, k.v[o + i], late.v[o + i]);
            k.v[o + BYAW] = Math.clamp(k.v[o + BYAW], -80, 80);
            k.v[o + BPITCH] = Math.clamp(shaft ? k.v[o + BPITCH] * 0.82F + 20 : k.v[o + BPITCH] * 0.64F + 36, shaft ? 20 : -4, 104);   // the shaft behind a thrust passes under the eye
        }
    }

    private void strike(Pose p, Ctx c) {
        Move move = c.move;
        Pose k = move.sample(c.moveTime, this.key);
        Pose late = move.sample(c.moveTime < 1 ? c.moveTime : Math.max(1, c.moveTime - 0.22F), this.late);
        raise(k, late, move.trail == Move.Trail.LINE && (c.main.hold == WeaponKind.Hold.SPEAR || c.main.hold == WeaponKind.Hold.POLE));
        if (c.moveFromEyes != null && c.moveTime < 1) k = this.other.set(c.moveFromEyes).blend(k, smooth(c.moveTime));
        if (c.moveOff) k = this.layer.set(k).mirror();
        // the arm goes flat and straight into the hit
        float hit = bump(c.moveTime, 1, 1.7F, 2.8F);
        for (int side = 0; side < 2; side++) k.firm(side, (side == 0 ? c.main : c.off).firm(move, hit)).add(ARM + side * ARM_SIZE + SHRUG, 5 * hit);
        int lead = c.moveOff ? 1 : 0;
        // back in sight sooner than the body stands straight again
        float w = c.moveWeight * (1 - smooth(1.9F, 2.5F, c.moveTime));
        p.blendArm(lead, k, w);
        if (k.v[GRIP] > 0) p.blendGrip(k, w);
        else {
            boolean fist = move == Move.JAB || move == Move.CROSS || move == Move.HOOK || move == Move.UPPERCUT;
            float share = move.bothHands || fist && c.off == WeaponKind.NONE ? 1 : 0;
            p.blendArm(1 - lead, k, w * share);
        }
        p.blend(k, w, CYAW, HPITCH);
    }

    private void cast(Pose p, Ctx c) {
        int side = c.castOff ? 1 : 0;
        float g = c.castCharge, r = out(Math.min(1, c.castRelease * 2.4F)), shake = Ease.sin(c.time * 0.33F) * 0.14F * g * (1 - r);
        Pose l = this.layer.set(p);
        switch (c.castPose) {
            // drawn back beside the face, the free hand aims; then the lunge
            case "THRUST" -> l.hand(side, lerp(r, 7.6F, 2.4F), lerp(r, 2.4F, 3.4F) + shake, lerp(r, -7.6F, -15)).blade(side, lerp(r, -26, -4), lerp(r, 46, 6), 0)
                    .hand(1 - side, lerp(r, 3.6F, 8), lerp(r, 4.6F, 9), lerp(r, -13.5F, -7)).blade(1 - side, 0, 40, 0);
            // both palms ahead, shaking with the force
            case "CHANNEL" -> l.hand(side, 3.4F + shake, 3.8F - shake, -11.5F - 3 * Math.max(g * 0.7F, r)).blade(side, -10, 14, 0)
                    .hand(1 - side, 4 - shake, 4.2F + shake, -11 - 3 * Math.max(g * 0.7F, r)).blade(1 - side, -14, 30, 0);
            // power gathered above the head and thrown down
            case "SKY" -> l.hand(side, lerp(r, 6, 3), lerp(r, -4.6F, 5) + shake, lerp(r, -10.5F, -14)).blade(side, lerp(r, -14, -10), lerp(r, 84, 4), 0)
                    .hand(1 - side, lerp(r, 7, 4), lerp(r, -4, 6) - shake, lerp(r, -10, -13)).blade(1 - side, 0, 60, 0);
            default -> l.hand(side, lerp(r, 4, 3), lerp(r, -4.4F, 7.4F) + shake, lerp(r, -9.5F, -12)).blade(side, -10, lerp(r, 96, -20), 0)
                    .hand(1 - side, 8, lerp(r, 7, 10), -8).blade(1 - side, 0, 30, 0);
        }
        float w = c.cast * lerp(r, Math.max(g, 0.35F), 1);
        p.blendArm(side, l, w).blendArm(1 - side, l, w * (c.off == WeaponKind.NONE || side == 1 && c.main == WeaponKind.NONE ? 1 : 0.4F));
    }

    /** Hands have weight: they come behind the view, sink on landing and rise and fall with the breath. */
    private void weigh(Pose p, Ctx c, float mirror) {
        float t = c.time / 20, tired = Math.max(c.weak, c.sprint * 0.5F), breath = Ease.sin(t * lerp(tired, 0.22F, 0.45F)) * lerp(tired, 0.12F, 0.3F) * c.idleStrength;
        for (int side = 0; side < 2; side++) {
            int o = ARM + side * ARM_SIZE;
            float out = side == 0 ? -1 : 1;
            p.v[o + TY] += breath * (side == 0 ? 1 : 0.8F) + 2.6F * c.squash + Math.clamp(c.rising, -0.8F, 0.5F) * 1.5F * c.air + Math.abs(c.lagYaw) * 0.01F - c.lagPitch * 0.075F + 0.3F * c.crouch;
            p.v[o + TX] = p.v[o + TX] * 1.5F + c.lagYaw * mirror * 0.085F + c.sway * 0.8F * mirror;
            p.v[o + TZ] += c.push * 0.9F + 0.5F * c.crouch;
            p.v[o + BROLL] -= c.lagYaw * mirror * 0.4F;
            p.v[o + BYAW] -= c.lagYaw * mirror * 0.45F;
            p.v[o + BPITCH] += c.lagPitch * 0.35F - 9 * c.squash;
            if (c.hurt > 0) {
                p.v[o + TY] += 1.6F * c.hurt;
                p.v[o + TX] += out * 0.8F * c.hurt;
            }
            if (c.weak > 0) p.v[o + TX] += wander(t * 2, 5 + side) * 0.35F * c.weak;
        }
        p.v[CROLL] += c.lagYaw * mirror * 0.05F;
    }
}
