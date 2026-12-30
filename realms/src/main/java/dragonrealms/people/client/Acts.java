package dragonrealms.people.client;

import dragonmotion.anim.Ease;
import dragonmotion.anim.Pose;
import dragonrealms.people.Act;
import net.minecraft.util.Mth;

import static dragonmotion.anim.Ease.bump;
import static dragonmotion.anim.Ease.frac;
import static dragonmotion.anim.Ease.lerp;
import static dragonmotion.anim.Ease.smooth;
import static dragonmotion.anim.Ease.wander;
import static dragonmotion.anim.Pose.*;

/**
 * What the body does in every {@link Act}, written over the pose of standing or walking. Hands are given from the neck: to their own side, down, and ahead with minus.
 * The beats are those of dragonrealms.people.Routine, so that a hammer sounds when it hits.
 */
final class Acts {
    private Acts() {
    }

    static void apply(Pose p, Act act, PersonState s, float t) {
        int n = s.number;
        float slow = (t + n % 1000) / 20;
        switch (act) {
            case HAMMER -> {
                float a = t % 26 / 26, up = smooth(0.02F, 0.34F, a) - smooth(0.40F, 0.55F, a), hit = bump(a, 0.52F, 0.58F, 0.8F);
                p.hand(0, lerp(up, 2.4F, 5.4F), lerp(up, 5.6F, -3.4F) - hit * 0.6F, lerp(up, -8, -3)).blade(0, lerp(up, -6, 16), lerp(up, 6, 104), 0);
                p.hand(1, 3, 7.6F, -7).blade(1, -20, 0, 0);
                p.chest(lerp(up, -12, 12), lerp(up, 17, 2), 0).head(13, 0, 0);
                p.foot(0, 1.2F, 0, 2, 22).foot(1, 0.8F, 0, -2.2F, 6).add(RY, 0.7F + hit * 0.5F);
            }
            case HOE -> {
                float a = t % 32 / 32, up = smooth(0.05F, 0.38F, a) - smooth(0.42F, 0.57F, a), drag = bump(a, 0.55F, 0.8F, 1);
                p.hand(0, 3.2F, lerp(up, 8.4F, 2.6F), lerp(up, -7, -5.4F) + drag * 1.6F).blade(0, -14, lerp(up, -42, 58) - drag * 8, 0).grip(1, 5.4F);
                p.firm(0, 0).chest(lerp(up, -4, 8), lerp(up, 32, 8) - drag * 6, 0).head(4, 0, 0);
                p.foot(0, 1, 0, 2.6F, 24).foot(1, 0.8F, 0, -2.8F, 4).lean(0, lerp(up, 6, 0), 0).add(RY, 1.1F);
            }
            case SWEEP -> {
                float a = Ease.sin(t / 24), b = Ease.cos(t / 24);
                p.hand(0, 2.6F + a * 1.2F, 6.6F - Math.abs(b) * 0.5F, -6.6F).blade(0, 26 * a - 6, -62 + 6 * b, 0).grip(1, -5.4F);
                p.firm(0, 0).chest(13 * a, 14, 2 * a).head(6, 0, 0).add(RX, a * 0.7F);
                p.foot(0, 0.8F, 0, 1.6F, 16).foot(1, 0.8F, 0, -1.6F, 10).add(RY, 0.5F);
            }
            case MINE -> {
                float a = t % 30 / 30, up = smooth(0.02F, 0.40F, a) - smooth(0.46F, 0.58F, a), hit = bump(a, 0.55F, 0.62F, 0.85F);
                p.hand(0, lerp(up, 2, 4.6F), lerp(up, 3.6F, -4), lerp(up, -8.4F, -1.6F) + hit).blade(0, lerp(up, 0, 12), lerp(up, 4, 118), 0).grip(1, -3.2F);
                p.chest(lerp(up, -16, 22), lerp(up, 18, -5), 0).head(6, 0, 0);
                p.foot(0, 1.4F, 0, 3.2F, 28).foot(1, 1, 0, -2.8F, 4).add(RY, 1 + hit * 0.6F).add(RPITCH, hit * 3);
            }
            case STIR -> {      // dries a mug, and looks at it now and then
                float look = bump(frac(slow / 9), 0.6F, 0.7F, 0.9F);
                p.hand(0, 1.8F, lerp(look, 6.2F, 2.4F), -7.3F).blade(0, -16, 74, 0);
                p.hand(1, 1.2F + 0.8F * Ease.sin(t / 13), lerp(look, 5.4F, 8.4F) + 0.7F * Ease.cos(t / 13), lerp(look, -7.6F, -5)).chest(0, 5, 0).head(lerp(look, 14, -2), 0, 0);
            }
            case READ -> {
                float page = bump(frac(slow / 8), 0.4F, 0.47F, 0.56F);
                p.hand(0, 2.4F, 5.4F, -7).blade(0, -14, 52, 0).hand(1, lerp(page, 2.4F, 0.2F), 5.8F - page * 1.4F, -7.2F).blade(1, -14, 30, 0);
                p.chest(0, 4, 0).head(20, 5 * wander(slow * 0.3F, n), 0);
                p.v[LOOK] = 0.2F;
            }
            case CAST -> {
                float a = Ease.sin(t / 60), b = Ease.sin(t / 60 + 0.25F);
                p.hand(0, 3.4F + a, 2.6F - 1.6F * b, -8).blade(0, 0, 40 + 20 * a, 0).hand(1, 3.4F - a, 2.6F + 1.6F * b, -8).blade(1, 0, 40 - 20 * a, 0);
                p.chest(6 * a, -2, 0).head(0, 6 * a, 0);
                p.v[LOOK] = 0.3F;
            }
            case PRAY -> {
                boolean one = n % 3 == 0;
                p.root(0, one ? 5.6F : 5.9F, 0.6F).lean(0, 0, 0);
                if (one) p.leg(0, -84, 6, 2, 86).leg(1, 6, 0, 2, 92);
                else p.leg(0, 3, 2, 3, 88).leg(1, 3, 2, 3, 88);
                if (n % 5 == 1) p.hand(0, -1.6F, 5, -4.6F).hand(1, -1.8F, 4.2F, -5);
                else p.hand(0, 0.7F, 3.6F, -7).blade(0, 0, 70, 0).hand(1, 0.7F, 3.6F, -7).blade(1, 0, 70, 0);
                p.chest(0, 9 + 1.5F * Ease.sin(slow / 5), 0).head(24, 0, 0);
                p.v[LOOK] = 0;
            }
            case PREACH -> {
                float g = wander(slow * 0.5F, n), up = 0.5F + 0.5F * wander(slow * 0.35F, n + 3);
                p.hand(0, 2.6F, 5.6F, -6.8F).blade(0, -14, 48, 0);
                p.hand(1, 5.6F + 1.4F * g, lerp(up, 3.6F, -4.4F), -5.6F).blade(1, 10, 50, 0);
                p.chest(8 * g, -2 + 3 * g, 0).head(-3 + 5 * g, 8 * g, 0);
            }
            case SIT, EAT, DRINK -> sit(p, act, s, t, slow, n);
            case BEG -> {
                float sway = Ease.sin(slow / 6), plead = bump(frac(slow / 7), 0.3F, 0.4F, 0.8F);
                p.root(0, 9.6F, 1).lean(0, 0, 0);
                p.leg(0, -84, 40, 4, 104).leg(1, -86, 36, 0, 100);
                p.hand(0, 3.2F, lerp(plead, 7, 4.6F), lerp(plead, -6.4F, -8)).blade(0, -10, 20, 0).hand(1, 4.4F, 9.4F, -5.4F);
                p.chest(4 * sway, 16 - 4 * plead, 2 * sway).head(-6 * plead, 0, 4 * sway);
            }
            case WAVE -> {
                float on = 1 - smooth(46, 56, t % 110) + smooth(100, 110, t % 110), a = Ease.sin(t / 9);
                Pose up = SCRATCH.set(p).hand(0, 7.4F + a * 1.5F, -4.4F, -2.6F).blade(0, 0, 80, 0);
                p.blendArm(0, up, on).add(CROLL, -3 * on).add(HROLL, -4 * on);
            }
            case TALK -> {
                float g = wander(slow * 0.9F, n), h = wander(slow * 0.8F, n + 9), big = 0.5F + 0.5F * wander(slow * 0.4F, n + 4);
                p.hand(0, 4.4F + 1.6F * g, 6.6F - 2.8F * big - g, -6.4F - 0.8F * h).blade(0, 10 * g, 30 + 20 * h, 0);
                if (n % 3 != 0 || big > 0.55F) p.hand(1, 4.2F - 1.2F * h, 7.2F - 2 * big + h, -5.8F - 0.7F * g).blade(1, 10 * h, 26, 0);
                p.chest(6 * g, 3 + 2 * h, 1.5F * h).head(3 * h + 2 * Ease.sin(t / 11), 4 * g, 3 * g);
            }
            case LISTEN -> {
                rest(p, s, 1);
                float nod = bump(frac(slow / 5.5F), 0.5F, 0.56F, 0.62F) + bump(frac(slow / 5.5F), 0.62F, 0.68F, 0.74F);
                p.add(HPITCH, 9 * nod).add(HROLL, 3 * wander(slow * 0.3F, n));
            }
            case LAUGH -> {
                float a = Ease.sin(t / 5.5F);
                p.chest(0, -6 + 2.5F * a, 0).head(-11 + 2.5F * a, 0, 3).hand(0, 1, 7, -4.8F).add(RY, 0.25F * a);
            }
            case CARVE -> {
                float a = frac(t / 22), cut = smooth(0.1F, 0.5F, a) - smooth(0.6F, 1, a);
                p.hand(0, 2.2F, 6.4F, -7).blade(0, -50, 24, 0).hand(1, lerp(cut, 0.6F, 2.8F), lerp(cut, 5.2F, 6.4F), lerp(cut, -6.6F, -8.4F));
                p.chest(-4, 9, 0).head(18, 0, 0);
            }
            case ALARM -> {
                float a = Ease.sin(t / 7), b = Ease.sin(t / 7 + 0.3F);
                p.arm(0, -158 + 14 * a, 0, 18 + 10 * b, 22).arm(1, -164 + 14 * b, 0, 18 - 10 * a, 26).add(CPITCH, 5);
            }
            case COWER -> {
                float shake = (float) Math.sin(t * 1.9F) * 0.12F;
                p.root(shake, 4.8F, 0.6F).foot(0, 0.6F, 0, 1.6F, 10).foot(1, 0.6F, 0, -1.4F, 6);
                p.chest(0, 34, 0).head(16, 0, 0).hand(0, 3.2F, -5.6F, -4.6F).hand(1, 3.2F, -5.6F, -4.6F);
                p.v[LOOK] = 0.3F;
            }
            case GUARD -> {
                p.foot(0, 1.1F, 0, 0.2F, 16).foot(1, 1.1F, 0, 0.2F, 16).add(CPITCH, -2);
                // spears and halberds stand on the floor
                var hold = dragonmotion.combat.Kinds.of(s.rightHandItemStack).hold;
                if (hold == dragonmotion.anim.WeaponKind.Hold.SPEAR || hold == dragonmotion.anim.WeaponKind.Hold.POLE) {
                    p.hand(0, 6.6F, 5.4F, -3.6F).blade(0, 0, 87, 0).grip(0, 0);
                    if (s.leftHandItemStack.isEmpty()) p.hand(1, n % 2 == 0 ? 5.4F : 0.8F, 9.5F, n % 2 == 0 ? -1.2F : 4.2F);
                }
            }
            case HUG -> {
                float in = smooth(0, 10, t), sway = Ease.sin(slow / 4);
                p.hand(0, lerp(in, 6, 3.4F), lerp(in, 6, 3.4F), lerp(in, -5, -8.2F)).hand(1, lerp(in, 6, 3.2F), lerp(in, 6, 1.2F), lerp(in, -5, -8));
                p.chest(2 * sway, 5 * in, 2 * sway).head(6 * in, n % 2 == 0 ? 16 * in : -16 * in, 9 * in);
                p.v[LOOK] = 1 - in;
            }
            case KISS_CHEEK -> {
                float near = bump(t, 4, 16, 34);
                p.hand(0, 4.2F, 1.8F, lerp(near, -5, -7.8F)).chest(0, 4 + 9 * near, 0).head(2, -14 * near, 10 * near).add(RZ, -1.2F * near).add(RY, -0.5F * near);
                p.v[LOOK] = 1 - near;
            }
            case HOLD_HANDS -> {
                // the small one gives the left hand and reaches up, the other one gives the right hand
                if (s.age.child()) p.hand(1, 6.8F, 24 - 13.6F / s.age.height, -0.8F);
                else p.hand(0, 7.6F, 10.4F, -0.8F).blade(0, 0, 0, 0);
            }
            case PLAY -> {
                float hop = Math.abs(Ease.sin(t / 22)), a = Ease.sin(t / 22);
                if (s.walkAnimationSpeed > 0.15F) {      // wings
                    p.arm(0, 0, 0, 78 + 14 * a, 6).arm(1, 0, 0, 78 - 14 * a, 6).add(CROLL, 9 * a).add(CPITCH, 5);
                } else {
                    p.add(RY, -2.6F * hop).hand(0, 5.6F, -3 - 3 * hop, -4).hand(1, 5.6F, -3 - 3 * hop, -4).chest(10 * a, 0, 0).head(-8, 0, 8 * a);
                }
            }
            case CARRY -> p.hand(0, 3.7F, 7.4F, -7).blade(0, 0, 0, 0).hand(1, 3.7F, 7.4F, -7).blade(1, 0, 0, 0).add(CPITCH, -5).add(RPITCH, -2);
            case CHEER -> {
                float a = Ease.sin(t / 8 + n % 7 / 7F), b = Ease.sin(t / 8 + 0.4F + n % 7 / 7F);
                p.arm(0, -168 + 12 * a, 0, 12 + 8 * b, 18 + 14 * a).add(RY, -1.1F * Math.max(0, a)).head(-10, 0, 3 * b);
                if (n % 3 > 0) p.arm(1, -166 + 12 * b, 0, 12 - 8 * a, 18 + 14 * b);
                p.add(CPITCH, -4);
            }
            case LEAN -> {
                float look = wander(slow * 0.25F, n);
                p.root(0, 0.7F, 2.2F).lean(0, -8, 0).foot(0, 0.7F, 0, -1.6F, 14).leg(1, -34, 4, 3, 74);
                if (n % 2 == 0) p.hand(0, -1.8F, 5.4F, -4.7F).hand(1, -2, 4.5F, -5.2F);
                else p.hand(0, 4.8F, 9.6F, -2.6F).hand(1, 4.8F, 9.6F, -2.6F);
                p.chest(0, 5, 0).head(6, 14 * look, 0);
            }
            case BOW -> {
                float down = smooth(0, 9, t) - smooth(26, 38, t);
                p.hand(0, lerp(down, 5, -1.2F), lerp(down, 8, 4.6F), lerp(down, -3, -4.8F)).arm(1, 14 * down, 0, 16 * down, 12).chest(0, 40 * down, 0).head(12 * down, 0, 0).add(RZ, 1.6F * down);
                p.foot(1, 0.5F, 0, 2.4F * down, 10);
            }
            case POINT -> {
                float up = smooth(0, 8, t), a = Ease.sin(t / 13) * 0.4F;
                p.hand(0, lerp(up, 6, 2.6F), lerp(up, 8, 0.8F) + a, lerp(up, -3, -8.4F)).blade(0, 0, 8, 0).chest(-14 * up, 3, 0).head(-2, 0, 0);
            }
            case DANCE -> {
                float a = Ease.sin(t / 24 + n % 5 / 5F), b = Ease.cos(t / 12), side = Ease.sin(t / 96) > 0 ? 1 : -1;
                p.root(1.3F * a, 0.5F + 0.6F * b, 0).lean(14 * a, 0, 3 * a).foot(0, 0.8F, Math.max(0, a) * 2.6F, 0.6F, 18).foot(1, 0.8F, Math.max(0, -a) * 2.6F, -0.6F, 18);
                p.hand(0, 6.2F, lerp(side * 0.5F + 0.5F, 8.8F, -4.6F) + b * 0.6F, -2.6F).hand(1, 6.2F, lerp(side * 0.5F + 0.5F, -4.6F, 8.8F) + b * 0.6F, -2.6F);
                p.chest(-18 * a, 2, -5 * a).head(0, 10 * a, 6 * a);
            }
            case KNEEL_AID -> {
                float a = Ease.sin(t / 26);
                p.root(0, 5.8F, 0.4F).leg(0, -84, 8, 2, 86).leg(1, 6, 0, 2, 92);
                p.hand(0, 1.4F + 0.5F * a, 9.6F + 0.4F * a, -7).hand(1, 1.8F - 0.4F * a, 10.4F, -7.2F).chest(0, 30, 0).head(16, 4 * a, 0);
                p.v[LOOK] = 0.2F;
            }
            case DOWN -> {
                float breath = Ease.sin(t / 34);
                p.root(0, 9.8F, 2).lean(6, -4, 0).leg(0, -88, 12, 2, 16).leg(1, -92, 4, 0, 64);
                p.hand(0, -0.8F, 7.6F, -3.9F).hand(1, 6.6F, 10.4F, 2.4F).chest(-6, 6 + 3 * breath, 7).head(17 - 2 * breath, 8, 6);
                p.v[LOOK] = 0.25F;
            }
            case PICK_UP -> {
                float down = bump(t, 0, 14, 32);
                p.add(RY, 5.4F * down).add(RZ, 1.6F * down).foot(0, 0.9F, 0, 1.8F, 16).foot(1, 0.7F, 0, -2.2F, 8);
                p.hand(0, lerp(down, 5, 2), lerp(down, 8, 10.6F), lerp(down, -3, -6.6F)).blade(0, 0, -30 * down, 0).chest(-8 * down, 34 * down, 0).head(-6 * down, 0, 0);
            }
            case LOOK -> {
                float a = wander(slow * 0.5F, n), up = 0.5F + 0.5F * wander(slow * 0.3F, n + 2);
                p.add(RY, -0.9F * up).chest(5 * a, 7, 0).head(-6, 5 * a, 3 * a);
                if (n % 3 == 0) p.hand(0, 2.4F, -5.2F, -5.7F).blade(0, -60, 0, 0);
                else if (n % 3 == 1) p.hand(0, 5.4F, 9.4F, -1.2F).hand(1, 5.4F, 9.4F, -1.2F);
            }
            case GASP -> {
                float in = smooth(0, 6, t), shake = (float) Math.sin(t * 1.3F) * 0.1F * (1 - smooth(20, 60, t));
                p.hand(0, lerp(in, 5, 0.9F), lerp(in, 7, -1.7F) + shake, lerp(in, -4, -6.3F)).chest(0, -5 * in, 0).head(-4 * in, 0, 0).add(RZ, 0.9F * in);
                if (n % 2 == 0) p.hand(1, lerp(in, 5, 1.2F), lerp(in, 7, -1.4F) + shake, lerp(in, -4, -6.1F));
            }
            case COUNT -> {
                float tap = frac(t / 15), a = bump(tap, 0.1F, 0.45F, 0.9F);
                p.hand(1, 1.8F, 6.6F, -6.2F).blade(1, 0, 10, 0).hand(0, 2 - 1.2F * a, 5.8F - 1.3F * a, -6.6F).chest(0, 6, 0).head(20, 3 * wander(slow * 0.3F, n), 0);
                p.v[LOOK] = 0.2F;
            }
            case WRITE -> {
                float row = frac(t / 90), a = Ease.sin(t / 5) * 0.25F;
                p.hand(1, 1.6F, 6.8F, -5.8F).blade(1, -30, 30, 0).hand(0, lerp(row, 1.4F, -0.8F) + a, 5.4F + 0.5F * a, -7.2F).blade(0, -30, 40, 0).chest(0, 5, 0).head(19, -4 + 8 * row, 0);
                p.v[LOOK] = 0.2F;
            }
            case ROCK -> {
                float a = Ease.sin(t / 48);
                p.hand(0, 1.2F, 7 + 0.4F * a, -5.6F).hand(1, 2.4F, 5.6F - 0.4F * a, -5.6F).add(CYAW, 6 * a).add(CROLL, 3 * a).add(RX, 0.6F * a).add(RROLL, 1.2F * a).head(17, 10, -5 + 2 * a);
                p.v[LOOK] = 0.2F;
            }
            case CROUCH -> {
                float a = wander(slow * 0.5F, n);
                p.root(0, 5.6F, 1.4F).foot(0, 1.2F, 0, 1.4F, 22).foot(1, 1, 0, -1.6F, 14);
                p.hand(0, 2.2F + a, 9.4F + 0.6F * Ease.sin(t / 30), -7).blade(0, 0, -10, 0).hand(1, 3.4F, 8.6F, -5).chest(4 * a, 22, 0).head(4, 6 * a, 0);
            }
            case LUTE -> {
                float beat = Ease.sin(t / 7), slide = wander(slow * 0.9F, n);
                p.hand(0, 1.6F, 7.4F + 0.7F * beat, -5.6F).blade(0, -74, 24, -102).hand(1, 6.8F + slide, 4.2F - 0.5F * slide, -5.4F).blade(1, 0, 60, 0);
                p.chest(5, 4, 2).head(9 + 2 * beat, 8, 4 * wander(slow * 0.6F, n + 5)).add(RY, 0.25F * beat);
                p.v[LOOK] = 0.5F;
            }
            case DICE -> {
                sit(p, act, s, t, slow, n);
                float a = (t + n % 40) % 84, shake = bump(a, 6, 14, 34), cast = bump(a, 32, 38, 52), r = (float) Math.sin(t * 1.7F);
                p.hand(0, lerp(shake, 3, 4.8F) - 1.4F * cast, lerp(shake, 8.6F, -1.6F) + 0.7F * r * shake, lerp(shake, -5.8F, -4) - 2.6F * cast).chest(4 * shake, 5 + 9 * cast, 0).head(4 + 12 * cast, 0, 5 * shake);
            }
            case FEED -> {
                float a = t % 46 / 46, take = bump(a, 0, 0.18F, 0.4F), cast = bump(a, 0.36F, 0.56F, 0.9F);
                p.hand(1, 2.4F, 7.4F, -5.6F).blade(1, -40, 10, 0);
                p.hand(0, 4.6F - 3 * take + 1.6F * cast, 7.6F - 1.2F * take - 2.2F * cast, -5 - 1.2F * take - 3 * cast).blade(0, 24 * cast, 0, 0).chest(-10 * cast + 8 * take, 10, 0).head(12, -8 * cast, 0);
            }
            case SPLASH -> {
                float back = bump(t, 0, 7, 13), cast = bump(t, 9, 15, 26);
                p.hand(0, 4.4F + 1.4F * back - 2 * cast, 9 - 4.4F * cast, -3 + 4.6F * back - 5.2F * cast).blade(0, 0, 10 + 30 * back - 60 * cast, 0).hand(1, 2.4F - 3.4F * back, 9 - 4 * cast, -4.4F + 1.6F * back - 3.6F * cast);
                p.chest(26 * back - 16 * cast, 8 + 8 * cast, 0).foot(1, 0.8F, 0, -3, 6).foot(0, 0.8F, 0, 2, 20);
            }
            case HANDS_UP -> {
                float shake = (float) Math.sin(t * 1.7F) * 0.12F;
                p.hand(0, 6.8F + shake, -5.8F, -2.6F).blade(0, 0, 80, 0).hand(1, 6.8F - shake, -5.6F, -2.6F).blade(1, 0, 80, 0).add(CPITCH, -3).head(3, 0, 0);
            }
            case SNEAK -> {
                float a = Ease.sin(t / 40);
                p.add(RY, 2.6F).add(CPITCH, 24).add(RPITCH, 6).add(HPITCH, -16).add(HYAW, 9 * wander(slow * 0.6F, n));
                p.hand(0, 2, 5.4F + 0.4F * a, -5.8F).hand(1, 1.8F, 6.4F - 0.4F * a, -5.6F);
            }
            case CHAT_SEATED -> {
                sit(p, act, s, t, slow, n);
                chats(p, t, slow, n);
            }
            case LAUGH_SEATED -> {
                sit(p, act, s, t, slow, n);
                laughs(p, t);
            }
            case SHY_SEATED -> {
                sit(p, act, s, t, slow, n);
                shy(p, t);
            }
            case TOAST -> {
                sit(p, act, s, t, slow, n);
                toasts(p, t);
            }
            case PICNIC -> {
                ground(p, slow, n);
                float near = s.rightHandItemStack.isEmpty() ? 0 : bump(frac((t + n % 60) / 110), 0.25F, 0.4F, 0.66F);
                if (!s.rightHandItemStack.isEmpty()) p.hand(0, lerp(near, 3.4F, 1.2F), lerp(near, 7.4F, -1.2F), lerp(near, -6.4F, -6.6F)).blade(0, -10, lerp(near, 72, 40), 0).add(HPITCH, near * (4 + 3 * Ease.sin(t / 5.5F)));
            }
            case PICNIC_TALK -> {
                ground(p, slow, n);
                chats(p, t, slow, n);
            }
            case PICNIC_LAUGH -> {
                ground(p, slow, n);
                laughs(p, t);
            }
            case PICNIC_SHY -> {
                ground(p, slow, n);
                shy(p, t);
            }
            case PICNIC_TOAST -> {
                ground(p, slow, n);
                toasts(p, t);
            }
            case LOUNGE -> {
                float sway = wander(slow * 0.25F, n);
                p.root(0, 9, 2.4F).lean(0, -14, 0).leg(0, -74, 5, 2, 24 + 4 * sway).leg(1, -62, 8, 2, 66);
                p.hand(0, 6.6F, 9.8F, 5.4F).hand(1, 6.6F, 9.8F, 5.2F).chest(3 * sway, -5, 0).head(-4, 4 * sway, 0);
                p.v[LOOK] = 0.7F;
            }
            case NESTLE -> {        // the head on the shoulder of who sits at the left
                ground(p, slow, n);
                float in = smooth(0, 24, t), breath = Ease.sin(slow / 4);
                p.chest(0, 4 + breath, 11 * in).head(4, 0, 17 * in).hand(1, 5.8F, 9.8F, -4.6F).hand(0, 1.2F, 9, -5).add(RX, 1.4F * in);
                p.v[LOOK] = 0.5F;
            }
            case WALTZ, WALTZ_LED -> {
                // a player leads, so that the hands meet: one pair held high, the others on a back and on a shoulder
                int high = s.by == null && act == Act.WALTZ ? 1 : 0;
                float a = Ease.sin(t / 26), b = Ease.sin(t / 13);
                p.root(1.1F * a, 0.5F + 0.45F * b, 0).lean(5 * a, 0, 2.5F * a);
                p.foot(0, 0.9F, Math.max(0, a) * 2.2F, -1.7F * a, 10).foot(1, 0.9F, Math.max(0, -a) * 2.2F, 1.7F * a, 10);
                p.hand(high, 8.9F, 0.4F + 0.5F * b, -4.4F).blade(high, 0, 60, 0);
                p.hand(1 - high, high == 1 ? 3 : 2.4F, high == 1 ? 4.6F : 0.6F, high == 1 ? -8 : -7.4F).chest(-6 * a, 1, 2 * a).head(-2, high == 1 ? -8 : 8, 4 * a);
            }
            case KNEEL_ASK -> {
                float in = smooth(0, 14, t), sway = Ease.sin(slow / 3) * 0.3F;
                p.root(0, 5.8F * in, 0.4F).leg(0, -84 * in, 8, 2, 86 * in).leg(1, 6, 0, 2, 92 * in);
                p.hand(0, 1 + sway, lerp(in, 7, 1.6F), lerp(in, -5, -8.6F)).blade(0, 0, 62, 0).hand(1, 1.8F, lerp(in, 7.6F, 3.8F), lerp(in, -4, -7.6F)).chest(0, 4, 0).head(-13 * in, 0, 0);
            }
            case LEFT_HAND -> p.hand(1, 7.6F, 10.4F, -0.8F).blade(1, 0, 0, 0);
            case CLAP -> {
                float beat = Math.abs(Ease.sin(t / 7)), sway = Ease.sin(slow / 2);
                p.hand(0, 0.4F + 3.2F * beat, 4.2F - 0.5F * beat, -7.6F).blade(0, 0, 50, 0).hand(1, 0.4F + 3.2F * beat, 4.4F - 0.5F * beat, -7.4F).blade(1, 0, 50, 0);
                p.chest(3 * sway, 2, 0).head(-3, 3 * sway, 2 * sway).add(RY, 0.2F * beat);
            }
            case HIGH_FIVE -> {
                // back, up against the other hand, and down again
                float back = bump(t, 0, 7, 12), meet = bump(t, 7, 13, 26);
                p.hand(0, 5 + 1.6F * back - 1.4F * meet, 6 - 6.4F * back - 11.6F * meet, -3 + 2.6F * back - 4.6F * meet).blade(0, 0, 84, 0);
                p.chest(14 * back - 14 * meet, 3 * meet, 0).head(-6 * meet, 0, 0).add(RY, -0.8F * meet).foot(1, 0.8F, 0, -1.6F * meet, 8);
            }
            case SHY -> shy(p, t);
            case TOUCHED -> {
                float in = smooth(0, 10, t), breath = Ease.sin(slow / 2.4F);
                p.hand(0, lerp(in, 5, 0.3F), lerp(in, 8, 3.4F), lerp(in, -3, -5)).hand(1, lerp(in, 5, 0), lerp(in, 8, 4.3F), lerp(in, -3, -5.6F)).chest(0, 3 - 1.5F * breath, 0).head(5, 0, 8 * in);
            }
            case IDLE, AIM -> rest(p, s, 1 - Math.min(1, s.walkAnimationSpeed * 4));
        }
    }

    private static final Pose SCRATCH = new Pose(), LAZY = new Pose();

    /**
     * Everybody waits in some way: hands on the hips, arms crossed, hands behind the back or before the belt, thinking. After half a minute or so they change to another one,
     * and in between they scratch their neck, stretch or look at their nails.
     */
    private static void rest(Pose p, PersonState s, float w) {
        if (w <= 0.01F || !s.leftHandItemStack.isEmpty()) return;
        boolean free = s.rightHandItemStack.isEmpty();
        float every = 520 + s.number % 330, at = (s.ageInTicks + s.number % 5000) / every;
        int turn = (int) at;
        float in = (at - turn) * every;
        LAZY.set(p);
        way(LAZY, s.number + turn * 7, free);
        if (in < 24) {      // over from the last one
            WAS.set(p);
            way(WAS, s.number + (turn - 1) * 7, free);
            LAZY.set(WAS.blend(LAZY, smooth(0, 24, in)));
        }
        p.blendArm(0, LAZY, w).blendArm(1, LAZY, w).blend(LAZY, w, CYAW, LOOK);
        // something small, once in every way of waiting
        float t = in - 150 - s.number % 120;
        if (t < 0 || t > 90) return;
        float on = w * smooth(0, 16, t) * (1 - smooth(66, 90, t));
        LAZY.set(p);
        switch ((s.number + turn) % 5) {
            case 0 -> LAZY.hand(1, 4.2F, -4.6F + 0.5F * Ease.sin(t / 5), 1.4F).head(9, -8, -7).chest(5, 3, 3);                  // the neck itches
            case 1 -> LAZY.hand(1, 3, 4.8F, -6.8F).blade(1, 0, 0, 24 * Ease.sin(t / 26)).head(24, 12, -4).chest(-6, 5, 0);    // the nails
            case 2 -> LAZY.chest(20 * Ease.sin(t / 60), 0, 0).head(-4, 26 * Ease.sin(t / 60), 0);                              // who comes there?
            case 3 -> {                                                                                                        // a long night
                if (!free) return;
                LAZY.arm(0, -152, 0, 20, 34).arm(1, -148, 0, 20, 40).chest(0, -9, 3).head(-12, 0, 4);
            }
            default -> LAZY.head(3, 0, 12 * Ease.sin(t / 45)).shrug(0, 1.1F * Math.max(0, Ease.sin(t / 45))).shrug(1, 1.1F * Math.max(0, -Ease.sin(t / 45)));
        }
        p.blendArm(0, LAZY, on).blendArm(1, LAZY, on).blend(LAZY, on, CYAW, LOOK);
    }

    private static final Pose WAS = new Pose();

    private static void way(Pose l, int n, boolean free) {
        if (!free) {
            if (n % 3 == 0) l.hand(1, 5.4F, 9.4F, -1.2F);
            else if (n % 3 == 1) l.hand(1, 0.8F, 9.8F, 4.2F).add(CPITCH, -1);
            return;
        }
        switch (Math.floorMod(n, 9)) {
            case 0 -> l.hand(0, 5.4F, 9.4F, -1.2F).hand(1, 5.4F, 9.4F, -1.2F);
            case 1, 7 -> l.hand(0, -1.8F, 5.4F, -4.7F).hand(1, -2, 4.5F, -5.2F);
            case 2 -> l.hand(0, 0.6F, 9.2F, -4.4F).hand(1, 0.6F, 9.4F, -4.6F);
            case 3 -> l.hand(0, 0.8F, 9.6F, 4.2F).hand(1, 0.8F, 9.8F, 4.4F).add(CPITCH, -2);
            case 4 -> l.hand(1, 5.4F, 9.4F, -1.2F);
            case 5 -> l.hand(1, -1.4F, 6, -4.8F).hand(0, 0.8F, 1.2F, -5.6F).head(5, 6, 3);        // thinks, an elbow on the other hand
            case 6 -> l.hand(0, 4.4F, 9.2F, -3.4F).hand(1, 4.4F, 9.2F, -3.4F).add(CPITCH, -1);     // thumbs in the belt
            default -> {
            }
        }
    }

    /** On the grass with crossed legs. */
    private static void ground(Pose p, float slow, int n) {
        float sway = wander(slow * 0.3F, n);
        p.root(0, 9.2F, 1).lean(0, 0, 0).leg(0, -84, 40, 4, 104).leg(1, -86, 36, 0, 100);
        p.hand(0, 4.6F, 9.4F, -5.6F).hand(1, 4.6F, 9.4F, -5.4F).chest(4 * sway, 6 + 2 * sway, 0).head(-2, 0, 2 * sway);
    }

    private static void chats(Pose p, float t, float slow, int n) {
        float g = wander(slow * 1.1F, n), h = wander(slow * 0.9F, n + 9);
        p.hand(0, 3.8F + 1.5F * g, 5.6F - 2 * h, -6.8F).blade(0, 10 * g, 30, 0);
        if (n % 2 == 0) p.hand(1, 3.8F - 1.2F * h, 6.6F + g, -6.4F).blade(1, 0, 26, 0);
        p.chest(6 * g, 5 + 2 * h, 0).head(2 + 2.4F * Ease.sin(t / 10), 4 * g, 4 * h);
    }

    private static void laughs(Pose p, float t) {
        float a = Ease.sin(t / 5.5F), in = smooth(0, 6, t);
        p.chest(0, (-5 + 2.5F * a) * in, 0).head((-11 + 2.5F * a) * in, 0, 4 * in).hand(0, lerp(in, 3, 1), lerp(in, 9, 6.6F), -4.8F).add(RY, 0.2F * a);
    }

    /** Does not know where to look, and has a hand at the neck. */
    private static void shy(Pose p, float t) {
        float in = smooth(0, 10, t), a = Ease.sin(t / 22);
        p.hand(0, lerp(in, 5, 4.3F), lerp(in, 8, -3.8F) + 0.4F * a, lerp(in, -3, 1.4F)).chest(4 * in, 5 * in, 0).head(15 * in, -13 * in + 3 * a, 7 * in);
        p.v[LOOK] = 1 - 0.6F * in;
    }

    private static void toasts(Pose p, float t) {
        float up = smooth(0, 12, t) - smooth(30, 40, t), sip = bump(t, 32, 42, 58);
        p.hand(0, lerp(up, lerp(sip, 3, 1.2F), 1.2F), lerp(up, lerp(sip, 8, 1.6F), 1.4F), lerp(up, lerp(sip, -6.6F, -7.4F), -9.2F)).blade(0, 0, 74 + 44 * sip, 0).chest(-9 * up, 5 + 5 * up - 5 * sip, 0).head(-4 * up - 9 * sip, 0, 0);
    }

    private static void sit(Pose p, Act act, PersonState s, float t, float slow, int n) {
        // a seat is half a block high; the thighs lie on it
        float down = Math.clamp(12 - (8 / 0.9375F / s.scale + 2), -2F, 4F), sway = wander(slow * 0.3F, n);
        p.root(0, down, 1.2F).lean(0, 0, 0);
        p.leg(0, -86, 7, 2, 84 + 5 * (n % 3)).leg(1, -86, 7, 2, 84 - 6 * (n % 2));
        p.chest(4 * sway, 2 + 2 * sway, 0).head(4, 0, 2 * sway);
        p.hand(0, 3, 9.3F, -5.6F).hand(1, 3, 9.3F, -5.4F);
        if (act == Act.EAT || act == Act.DRINK) {
            float near = bump(frac((t + n % 60) / 110), 0.25F, 0.4F, 0.66F);
            boolean drinks = act == Act.DRINK;
            p.hand(0, lerp(near, 3.4F, 1.2F), lerp(near, 7.4F, drinks ? 1.6F : -1.2F), lerp(near, -7, drinks ? -7.6F : -6.6F)).blade(0, -10, lerp(near, 72, drinks ? 118 : 40), 0);
            p.add(HPITCH, near * (drinks ? -9 : 4 + 3 * Ease.sin(t / 5.5F)));
        }
    }

    /** Asleep on the back, hands on the blanket; or fallen. */
    static void lie(Pose p, PersonState s) {
        p.v[LEG + PLANT] = p.v[LEG + LEG_SIZE + PLANT] = 0;
        p.v[LOOK] = 0;
        if (s.deathTime > 0) p.arm(0, -8, 0, 5, 14).arm(1, 6, 0, 5, 18).leg(0, -10, 0, 8, 20).leg(1, 4, 0, 6, 10);
        else p.hand(0, 1.4F, 7.4F, -3.6F).hand(1, 1.6F, 8.4F, -3.6F).head(s.number % 3 == 0 ? 6 : 0, (s.number % 5 - 2) * 12, 0).leg(0, 0, 4, 3, 2).leg(1, -8 * (s.number % 2), 4, 3, 14 * (s.number % 2));
    }

    /** On its back, and it turns the head now and then. */
    static void swaddled(Pose p, PersonState s) {
        float t = (s.ageInTicks + s.number % 500) / 20;
        p.root(0, 9.4F, -12).lean(0, -90, 2 * Ease.sin(t / 5)).head(6, 16 * wander(t * 0.3F, s.number), 6 * wander(t * 0.2F, s.number + 3));
        p.v[LEG + PLANT] = p.v[LEG + LEG_SIZE + PLANT] = 0;
        p.v[LOOK] = 0;
    }

    /** Nobody stands quite straight. */
    static void breathe(Pose p, PersonState s) {
        int n = s.number;
        p.add(HROLL, (n % 5 - 2) * 0.8F).add(CPITCH, (n / 5 % 4) * 0.8F);
        // a belly is carried before the feet, and broad backs keep the arms away from the ribs
        int build = s.recipe.figure() == 0 ? 0 : (s.recipe.figure() - 1) % 4;
        if (build == 2 && !s.act.seated()) p.add(CPITCH, -3.5F).add(RPITCH, -1).add(HPITCH, 2);
        if (build >= 2) p.add(ARM + AZ, 4).add(ARM + ARM_SIZE + AZ, -4);
        if (s.walkAnimationSpeed < 0.1F) p.add(CPITCH, 0.6F * Mth.sin((s.ageInTicks + n % 100) * 0.09F));
    }
}
