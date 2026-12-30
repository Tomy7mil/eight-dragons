package dragonheroes.client.body;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** The angles of every joint at one moment. Tails and cloth grow towards +y in their own space, ears and wings towards -y and the outside. */
final class Moves {
    private final Life.Now now;
    private final float walk, stride;
    /** degrees that the head looks down */
    private final float nod;
    /** most degrees that a tail may rise under what covers the back, or a lot */
    private final float under;

    Moves(Life.Now now, AvatarRenderState state, float nod, float under) {
        this.now = now;
        this.walk = state.walkAnimationPos * 0.6662F;
        this.stride = state.isPassenger ? 0 : Math.min(1, state.walkAnimationSpeed);
        this.nod = nod;
        this.under = under;
    }

    boolean covered() {
        return this.under < 25;
    }

    /** Turns the matrix, that already stands at the joint. */
    void turn(Anatomy.Joint j, Matrix4f m) {
        float x = j.rot()[0], y = j.rot()[1], z = j.rot()[2];
        Life.Now l = this.now;
        int i = j.i(), side = j.side() == 0 ? 1 : j.side();
        int link = Math.min(i, Life.LINKS - 1);
        float t = l.age + l.seed * 7.3F, awake = 1 - l.sleep, up = 1 - l.lying;
        float turn = l.turn[link], rise = l.rise[link], go = Math.clamp(l.go[link] / 0.28F, -0.6F, 1.6F);
        switch (j.kind()) {
            case TAIL -> {
                float tip = i / Math.max(1F, j.n() - 1);
                float straight = 1 - 0.5F * Math.clamp(go, 0, 1);
                x = i == 0 ? x + 20 * go - 14 * l.crouch : x * straight;
                // on a seat it lies flat and goes around whoever sits
                x = Mth.lerp(l.sit, x, i == 0 ? 82 : 3);
                z += (i == 0 ? 6 : 13) * l.sit;
                x -= Math.clamp(rise * (i == 0 ? 44 : 20), -40, 26);
                x += Mth.sin(t * 0.055F - i * 0.6F) * 2 + Mth.sin(t * 0.041F) * j.curl() * 9 * tip * tip;
                z += Mth.sin(t * 0.078F - i * 0.5F) * j.wag() * (0.3F + 0.7F * tip);
                z += Mth.sin(this.walk - i * 0.55F) * this.stride * j.wag() * 0.75F;
                z += Math.clamp(turn * 1.15F, -24, 24);
                if (l.lying > 0) {
                    // drawn behind, beating like that of something that swims
                    float beat = Mth.sin(t * 0.42F - i * 0.75F) * (4 + 9 * Math.clamp(go + Math.abs(rise) * 2, 0, 1)) * (0.4F + tip);
                    x = Mth.lerp(l.lying, x, (i == 0 ? 6 : 0) + beat);
                    z *= 1 - 0.6F * l.lying;
                }
                if (this.under < 90) {
                    // down between the legs and the cape, and out below it
                    if (i == 0) x = Math.min(x, this.under);
                    else if (i == 1) x = Math.min(x, 1);
                    else if (i == 2) x += Math.max(0, j.rot()[0] - this.under) * 0.7F;
                }
                x *= awake;
                z = z * awake + l.sleep * 13;
            }
            case CLOTH -> {
                float tip = i / Math.max(1F, j.n() - 1), wind = Math.clamp(Math.abs(go) + Math.abs(rise) * 1.6F, 0, 1.3F);
                x = i == 0 ? x + 58 * Math.max(0, go) * j.swing() : x * (1 - 0.4F * Math.clamp(go, 0, 1));
                x -= Math.clamp(rise * (i == 0 ? 90 : 14), -75, 6);
                x += Mth.sin(t * (0.09F + 0.0F) - i * 0.8F + j.phase()) * 2.5F + Mth.sin(t * 0.85F - i * 1.15F + j.phase()) * 11 * wind;
                z += Mth.sin(t * 0.07F - i * 0.7F + j.phase()) * 2.5F + Mth.sin(t * 0.6F - i * 0.9F + j.phase() * 2) * 5 * wind + Math.clamp(turn * 1.2F, -22, 22);
                x = Mth.lerp(l.lying, x, (i == 0 ? 14 : 0) + Mth.sin(t * 0.7F - i * 1.1F + j.phase()) * 9);
                if (i == 0) x = Math.max(x, 1);
                x *= awake;
            }
            case HANG -> {
                float loose = j.swing() * (0.5F + 0.5F * i);
                if (i == 0) x -= Math.clamp(this.nod, -55, 60) * 0.92F * up * awake;
                float out = j.front() ? -1 : 1;
                x += (Mth.sin(t * 0.06F - i * 0.7F + j.phase()) * 1.6F + Mth.sin(this.walk * 2 - i * 0.8F) * this.stride * 4) * loose;
                x += out * (Math.clamp(-rise * 34, -6, 42) + Math.max(0, go) * (j.front() ? 3 : 9)) * loose;
                z += (Mth.sin(t * 0.05F - i * 0.6F + side) * 1.6F + Math.clamp(turn * 0.8F, -16, 16) * -out) * loose;
                x = Mth.lerp(l.lying, x, out * 4);
            }
            case EAR -> {
                float fold = Math.clamp(Math.max(l.crouch * 0.75F, l.hurt) + 0.35F * Math.clamp(go - 0.8F, 0, 1) + 0.4F * l.lying, 0, 1) * j.amp();
                x -= 48 * fold;
                z += side * 16 * fold + side * Math.clamp(rise * 26, -20, 14) * j.amp();
                float flick = this.twitch(t + j.side() * 41, 118) * j.amp();
                x += Mth.sin(t * 0.045F + j.side()) * 1.2F - 9 * Math.abs(flick);
                y += side * flick * 22;
                z += side * (flick * 11 + Mth.sin(t * 0.052F + 1) * 1.1F);
            }
            case FIN -> {
                float open = Math.max(l.water, Math.max(l.hurt, 0.25F * this.twitch(t, 150)));
                x += (Mth.sin(t * 0.09F - j.lag() - i * 0.6F) * (2.5F + 5 * l.water)) * j.amp();
                z += side * ((open * 20 - 9 * l.crouch + Mth.sin(t * 0.07F - i * 0.5F) * 2.5F) * j.amp());
                y += side * Math.max(0, go) * 6 * j.amp();
            }
            case WING -> {
                float open = l.air * (1 - l.sleep), beat = l.beat;
                // now and then they shake at rest
                float shake = Math.abs(this.twitch(t, 170));
                float a = Mth.sin(l.phase * j.speed() - j.lag()), breath = Mth.sin(t * 0.055F - j.lag() * 0.5F);
                float strength = Math.max(beat, 0) * j.amp();
                float[] f = j.fold(), o = j.open(), b = j.beat();
                open = Math.max(open, 0.35F * l.water * (1 - l.lying));
                float k = open + shake * 0.10F;
                x = Mth.lerp(k, f[0], o[0]) + b[0] * (a * strength + breath * 0.07F);
                y = Mth.lerp(k, f[1], o[1]) + b[1] * (a * strength + breath * 0.09F + Mth.sin(t * 1.7F) * shake * 0.35F);
                z = Mth.lerp(k, f[2], o[2]) + b[2] * (a * strength + breath * 0.07F);
                y -= side * 10 * l.crouch * (j.parent() < 0 ? 1 : 0);
                if (j.parent() < 0) y = Mth.lerp(l.sleep, y, side * -4);
            }
            case FLAME -> {
                float blown = Math.clamp(go, 0, 1.2F);
                float high = 1 + (Mth.sin(t * 0.52F + i * 2.1F) * 0.11F + Mth.sin(t * 0.83F + i * 1.3F) * 0.08F) * j.amp() + Math.clamp(-rise * 0.7F, -0.25F, 0.5F);
                x += -(34 * blown) + Mth.sin(t * 0.33F + i * 1.7F) * 5 * j.amp();
                z += Mth.sin(t * 0.27F + i * 2.3F) * 6 * j.amp() - turn * 0.8F;
                rotate(m, x, y, z, false);
                float wide = 1 - (high - 1) * 0.45F;
                m.scale(wide, high, wide);
                return;
            }
            case FLOAT -> {
                float bob = Mth.sin(t * 0.07F + i * 1.9F) * 0.45F - Math.clamp(rise * 3, -2.2F, 2.2F);
                m.translate(0, bob * j.amp() / 16, 0);
                if (j.speed() != 1) y += t * j.speed();
                x += Mth.sin(t * 0.045F + i * 2.7F) * 9 * j.amp();
                z += Mth.sin(t * 0.038F + i * 1.1F) * 9 * j.amp();
            }
            case SWAY -> {
                x += (Mth.sin(t * 0.085F + i * 1.3F) * 3 + Math.clamp(rise * -32, -20, 34) + Mth.sin(this.walk * 2 - i) * this.stride * 5 - Math.max(0, go) * 6) * j.amp();
                z += (Mth.sin(t * 0.066F + i * 2.1F) * 3 + Math.clamp(turn * 0.7F, -14, 14)) * j.amp();
                x -= 10 * l.crouch * j.amp();
            }
            default -> {
            }
        }
        if (x != 0 || y != 0 || z != 0) rotate(m, x, y, z, j.kind().chain);
    }

    private static void rotate(Matrix4f m, float x, float y, float z, boolean chain) {
        x *= Mth.DEG_TO_RAD;
        y *= Mth.DEG_TO_RAD;
        z *= Mth.DEG_TO_RAD;
        if (chain) m.rotateXYZ(x, y, z);
        else m.rotateZYX(z, y, x);
    }

    /** Two quick shakes at moments that nobody can foresee, from -1 to 1. */
    private float twitch(float t, float every) {
        int turn = Mth.floor(t / every);
        float in = t - turn * every - 20 - Math.floorMod(turn * 7919 + this.now.seed * 31, 50);
        if (in < 0 || in > 11 || (turn * 40503 >> 3 & 3) == 0) return 0;
        return Mth.sin(in * 1.15F) * (1 - in / 11);
    }
}
