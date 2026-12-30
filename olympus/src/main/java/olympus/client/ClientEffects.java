package olympus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import olympus.Olympus;
import olympus.Theme;
import olympus.Wrath;
import olympus.boss.Boss;
import olympus.client.Painter.Tex;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.Payloads;
import org.joml.Vector3f;

import static olympus.client.Painter.argb;

/** Draws everything that the server asks for, and the missiles and dangerous places that have no model. */
@EventBusSubscriber(modid = Olympus.ID, value = Dist.CLIENT)
public final class ClientEffects {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static int clock;

    private ClientEffects() {
    }

    // ---- what the server sends

    public static void onEffect(Payloads.Effect e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Theme theme = e.theme();
        Vec3 a = e.a(), b = e.b();
        float size = e.scale();
        int life = e.life();
        switch (e.kind()) {
            case TELL_CIRCLE -> warn(theme, a, 0, size, 0, Mth.TWO_PI, life);
            case TELL_RING -> warn(theme, a, e.extra(), size, 0, Mth.TWO_PI, life);
            case TELL_CONE -> {
                double at = Math.atan2(b.z, b.x), half = Math.toRadians(e.extra());
                warn(theme, a, 0, size, at - half, at + half, life);
            }
            case TELL_LANE -> lane(theme, a, b, size, e.extra(), life);
            case SHOCKWAVE -> shockwave(theme, a, size, life);
            case SLASH -> slash(theme, a, b, size, (int) e.extra(), life, mc.level.getEntity(e.entity()));
            case IMPACT -> impact(theme, a, size, life);
            case BOLT -> {
                long seed = Fx.RANDOM.nextLong();
                Fx.add(life, (p, age, t) -> p.bolt(a, b, size, theme.color, theme.core, 1 - t, seed + (int) (age / 2), 2));
                Fx.flash(b, size * 40, life, theme.color, theme.core);
            }
            case STRIKE -> strike(theme, a, size, life);
            case PILLAR -> pillar(theme, a, size, life);
            case RUBBLE -> {
                float spin = Fx.RANDOM.nextFloat() * 6;
                Vec3 from = a.add(Fx.RANDOM.nextGaussian(), 14, Fx.RANDOM.nextGaussian());
                Fx.add(life, (p, age, t) -> p.stone(theme == Theme.FIRE ? Tex.LAVA : Tex.ROCK, from.lerp(a, t * t), size * 0.55F, spin + age * 0.25F, spin + age * 0.18F, 0xFFFFFF));
            }
            case ROAR -> roar(theme, a, b, size, life, mc.level.getEntity(e.entity()));
            case SUMMON -> {
                Fx.sigil(theme, a.add(0, 0.06, 0), size, life);
                Fx.add(life, (p, age, t) -> {
                    for (int i = 0; i < 10; i++) {
                        double w = i * Math.PI / 5 + age * 0.03;
                        Vec3 at = a.add(Math.cos(w) * size * 0.9, 0, Math.sin(w) * size * 0.9);
                        p.beam(at, at.add(0, size * 1.6 * Math.sin(Math.PI * t), 0), 0.16F, 0.02F, theme.color, 0.7F * (1 - t), 0);
                    }
                });
            }
            case WAVE -> wave(theme, a, b, size, e.extra(), life);
            case HANDS -> hands(theme, a, size, life);
            case GAZE -> gaze(theme, b, size, e.extra(), life, mc.level.getEntity(e.entity()));
            case BREATH -> {
                for (int i = 0; i < 9; i++) {
                    Vec3 d = b.add(Fx.randomDirection().scale(0.16)).scale(size * 0.085 * (0.6 + Fx.RANDOM.nextFloat() * 0.5));
                    if (theme == Theme.FIRE || theme == Theme.BLOOD) Fx.flame(a.add(b.scale(Fx.RANDOM.nextFloat() * 0.7)), d, 13 + Fx.RANDOM.nextInt(8), 0.25F, 1.3F + Fx.RANDOM.nextFloat() * 0.8F, i % 4 * 0.45F, 0.9F);
                    else Fx.puff(a.add(b.scale(Fx.RANDOM.nextFloat() * 0.7)), d, 13 + Fx.RANDOM.nextInt(8), 0.25F, 1.4F + Fx.RANDOM.nextFloat() * 0.8F, theme.core, theme.color, 0.75F, 0);
                }
                for (int i = 0; i < 3; i++) Fx.spark(a, b.add(Fx.randomDirection().scale(0.2)).scale(size * 0.08), 14, 0.04F, theme.core, 0.01F);
            }
            case BEAM -> Fx.add(life, (p, age, t) -> {
                float fade = Math.min(1, (1 - t) * 2.5F), w = size * (0.85F + 0.15F * Mth.sin(age * 2.6F)) * fade;
                p.beam(a, b, w * 2.4F, w * 2.4F, theme.color, 0.5F * fade, 0.5F * fade);
                p.beam(a, b, w, w, theme.color, 0.9F * fade, 0.9F * fade);
                p.beam(a, b, w * 0.45F, w * 0.45F, theme.core, fade, fade);
                p.sprite(Tex.GLOW, a, w * 4, 0, theme.color, 0.7F * fade);
                p.sprite(Tex.GLOW, b, w * 5, 0, theme.core, 0.8F * fade);
            });
            case TIME_STOP -> timeStop(theme, a, size, life);
            case DEATH -> death(theme, a, size, life);
            case PETRIFY -> {
                for (int i = 0; i < 26; i++) Fx.puff(a.add(Fx.randomDirection().multiply(0.5, 1, 0.5)).add(0, 0.9, 0), Fx.randomDirection().scale(0.03), 26, 0.2F, 0.6F, 0xF2EEE6, 0x8C8880, 0.6F, 0.001F);
                for (int i = 0; i < 8; i++) Fx.rock(a.add(0, 1, 0), Fx.randomDirection().scale(0.13).add(0, 0.12, 0), 18, 0.09F);
            }
            case HEAL -> {
                Entity who = mc.level.getEntity(e.entity());
                for (int i = 0; i < 16; i++) {
                    Vec3 at = (who == null ? a : who.position()).add(Fx.RANDOM.nextGaussian() * size * 0.4, Fx.RANDOM.nextFloat() * size, Fx.RANDOM.nextGaussian() * size * 0.4);
                    Fx.puff(at, new Vec3(0, 0.08, 0), 22, 0.16F, 0.02F, theme.core, theme.color, 0.9F, 0);
                }
                Fx.ring(a.add(0, 0.1, 0), UP, size, 18, theme.color);
            }
            case TETHER -> {
                Entity who = mc.level.getEntity(e.entity());
                if (who != null) Fx.add(life, (p, age, t) -> {
                    Vec3 to = who.getPosition(p.partial).add(0, who.getBbHeight() * 0.6, 0);
                    for (int i = 0; i < 12; i++) {
                        float k = Mth.frac(i / 12F + age * 0.05F);
                        Vec3 at = a.lerp(to, k).add(0, Math.sin(k * Math.PI) * 0.7 + 0.12 * Math.sin(age * 0.8 + i), 0);
                        p.sprite(Tex.PUFF, at, 0.28F * (1 - k * 0.5F), age * 0.1F + i, Painter.mix(theme.core, theme.color, k), 0.8F * (1 - t));
                        p.sprite(Tex.GLOW, at, 0.4F, 0, theme.color, 0.4F * (1 - t));
                    }
                });
            }
            case CHARGE, GATHER -> {
                Fx.add(life, (p, age, t) -> {
                    p.sprite(Tex.GLOW, a, size * (0.3F + t * 0.9F), 0, theme.color, 0.75F * t);
                    p.sprite(Tex.GLOW, a, size * 0.5F * t, 0, theme.core, t);
                    for (int i = 0; i < 14; i++) {
                        float k = Mth.frac(i * 0.37F + age * 0.055F);
                        double w = i * 2.4 + k * 2.2, h = Math.sin(i * 1.7) * size * 0.8;
                        Vec3 out = new Vec3(Math.cos(w), h / size, Math.sin(w)).scale(size * 1.7 * (1 - k));
                        p.beam(a.add(out), a.add(out.scale(0.82)), 0.01F, 0.09F, theme.core, 0, k);
                    }
                });
                if (e.kind() == olympus.net.FxKind.CHARGE) Fx.sigil(theme, Wrath.floor(mc.level, a).add(0, 0.06, 0), size * 0.9F, life);
            }
            case CHAIN -> {
                Entity who = e.entity() < 0 ? null : mc.level.getEntity(e.entity());
                Fx.add(life, (p, age, t) -> {
                    Vec3 end = b;
                    if (who instanceof Boss boss) end = boss.getPosition(p.partial).add(Vec3.directionFromRotation(0, boss.yBodyRot).scale(1.3)).add(0, 2.1, 0);
                    else if (who != null) end = who.getPosition(p.partial).add(0, who.getBbHeight() * 0.35, 0);
                    // one that is thrown runs out and comes back
                    else end = a.lerp(b, Math.sin(Math.PI * Math.min(1, 0.25 + t)));
                    double far = a.distanceTo(end), slack = Math.max(0.05, size * (1 - far / 17));
                    p.chain(a, end, Math.min(slack, Math.max(a.y, end.y) - Math.min(a.y, end.y) + 0.4), 0xC8C0BC);
                });
            }
            case SIGN -> {
                int which = (int) e.extra();
                boolean floor = b.lengthSqr() > 0.01;
                Vec3 at = floor ? a.add(0, 0.12, 0) : a;
                Fx.add(life, (p, age, t) -> {
                    float in = Fx.easeOut(age / 6), alpha = in * Math.min(1, (1 - t) * 5), s = size * (floor ? 0.8F : 0.55F) * (1.25F - 0.25F * in);
                    if (!floor) p.sprite(Tex.GLOW, at, s * 2.4F, 0, theme.color, 0.35F * alpha);
                    p.sign(which, at, s * 1.06F, floor, theme.color, 0.7F * alpha);
                    p.sign(which, at.add(0, 0.01, 0), s, floor, theme.core, alpha);
                });
            }
            case AIM -> {
                Entity who = mc.level.getEntity(e.entity());
                if (who != null) Fx.add(life, (p, age, t) -> {
                    Vec3 to = who.getPosition(p.partial).add(0, who.getBbHeight() * 0.55, 0), over = who.getPosition(p.partial).add(0, who.getBbHeight() + 0.9, 0);
                    p.beam(a, to, 0.03F + 0.05F * t, 0.03F + 0.05F * t, theme.core, 0.15F, 0.75F);
                    // whoever is meant does not get a sign into their own eyes: a ring at their feet says it to them
                    if (who != mc.getCameraEntity() || !mc.options.getCameraType().isFirstPerson()) p.sign(olympus.Sign.SPEAR.ordinal(), over, 0.45F, false, theme.core, Math.min(1, age / 4));
                    p.disc(Tex.RING, who.getPosition(p.partial).add(0, 0.09, 0), UP, 2.4F - 1.7F * t, age * 0.05F, theme.core, 0.9F);
                });
            }
            case BURROW -> {
                for (int i = 0; i < 5; i++) {
                    double w = Fx.RANDOM.nextFloat() * Math.PI * 2;
                    Vec3 d = new Vec3(Math.cos(w), 0, Math.sin(w));
                    Fx.puff(a.add(d.scale(size * 0.5)), d.scale(0.04).add(0, 0.05, 0), 16, 0.3F, 0.8F, 0xF2F8FC, 0x9AAAB8, 0.6F, 0.003F);
                }
                for (int i = 0; i < 3; i++) Fx.rock(a.add(Fx.RANDOM.nextGaussian() * size * 0.4, 0.1, Fx.RANDOM.nextGaussian() * size * 0.4), new Vec3(Fx.RANDOM.nextGaussian() * 0.05, 0.16, Fx.RANDOM.nextGaussian() * 0.05), 16, 0.14F);
                Fx.add(life, (p, age, t) -> p.disc(Tex.CRACKS, a.add(0, 0.07, 0), UP, size * Math.min(1, age / 4), a.hashCode() % 7, 0xE8F2F8, 1 - t));
                Fx.shake(a, 0.25F, 14);
            }
            case ERUPT -> {
                shockwave(theme, a, size * 2, Math.max(8, life / 2));
                for (int i = 0; i < 60; i++) Fx.bits(theme, a.add(0, size * 0.4, 0), Fx.randomDirection().multiply(1, 0.6, 1).add(0, 0.25, 0).scale(size * 0.07 * (0.5 + Fx.RANDOM.nextFloat())), 0.9F);
                Fx.flash(a.add(0, size * 0.5, 0), size * 2.2F, 12, theme.color, theme.core);
                Fx.shake(a, 1.6F, 40);
            }
        }
    }

    private record Drape(double[] heights, Vec3 at, double span) implements Painter.Height {
        private static final int N = 9;

        static Drape under(Vec3 at, double radius) {
            double[] h = new double[N * N];
            for (int i = 0; i < N; i++)
                for (int j = 0; j < N; j++) {
                    Vec3 p = at.add((i / (N - 1.0) * 2 - 1) * radius, 0, (j / (N - 1.0) * 2 - 1) * radius);
                    double y = Wrath.floor(Minecraft.getInstance().level, p).y;
                    h[i * N + j] = Math.abs(y - at.y) > 3 ? at.y : y;
                }
            return new Drape(h, at, radius);
        }

        @Override
        public double at(double x, double z) {
            int i = Math.clamp(Math.round((x - this.at.x + this.span) / this.span / 2 * (N - 1)), 0, N - 1), j = Math.clamp(Math.round((z - this.at.z + this.span) / this.span / 2 * (N - 1)), 0, N - 1);
            return this.heights[i * N + j] + 0.07;
        }
    }

    /** The gods of the North have ornaments of their own: whether it is one of them who does this, or something that belonged to them. */
    static boolean north(Theme theme, Vec3 at) {
        if (theme.north()) return true;
        Boss near = null;
        for (Entity entity : Minecraft.getInstance().level.entitiesForRendering())
            if (entity instanceof Boss boss && boss.distanceToSqr(at) < 70 * 70 && (near == null || boss.distanceToSqr(at) < near.distanceToSqr(at))) near = boss;
        return near != null && near.kind.north();
    }

    private static Tex border(Theme theme, Vec3 at) {
        return north(theme, at) ? Tex.NORTH_BAND : Tex.BAND;
    }

    /** A border, meanders for the Greeks and lozenges for the North, and a floor that fills up until the blow comes. */
    private static void warn(Theme theme, Vec3 at, double inner, double outer, double a0, double a1, int life) {
        Drape floor = Drape.under(at, outer);
        Tex border = border(theme, at), filling = border == Tex.BAND ? Tex.FLOOR : Tex.NORTH_FLOOR;
        boolean whole = a1 - a0 > 6.2;
        double band = Math.min(0.55, outer * 0.16);
        float repeat = Math.max(2, Math.round((a1 - a0) * outer / band / 1.0));
        Fx.add(life + 3, (p, age, t) -> {
            float k = Math.min(1, age / life), in = Fx.easeOut(age / 4), after = age > life ? 1 - (age - life) / 3 : 1, pulse = 0.75F + 0.25F * Mth.sin(age * (0.4F + k * 0.9F));
            int soft = argb(theme.color, 0.16F * after), edge = argb(theme.color, 0.34F * after), line = argb(Painter.mix(theme.color, theme.core, 0.35F), in * pulse * after);
            double grow = inner + (outer - inner) * k;
            p.sector(filling, at, floor, inner, outer, a0, a1, 3, 0, soft, edge);
            p.sector(filling, at, floor, inner, grow, a0, a1, 3, 0, argb(theme.color, 0.14F * after), argb(theme.core, 0.55F * after));
            p.sector(border, at, floor, outer - band, outer, a0, a1, repeat, 0, line, line);
            if (inner > 0.5) p.sector(border, at, floor, inner + band, inner, a0, a1, repeat, 0, line, line);
            if (!whole) for (double a : new double[]{a0, a1}) {
                Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)), s = new Vec3(-d.z, 0, d.x).scale(0.07), from = at.add(0, 0.08, 0), to = from.add(d.scale(outer));
                p.quad(Tex.GLOW, from.subtract(s), from.add(s), to.add(s), to.subtract(s), 0.4F, 0.4F, 0.6F, 0.6F, line, line);
            }
        });
    }

    private static void lane(Theme theme, Vec3 at, Vec3 d, float length, float half, int life) {
        Vec3 s = new Vec3(d.z, 0, -d.x), from = at.add(0, 0.09, 0);
        double band = Math.min(0.5, half * 0.35);
        Tex border = border(theme, at), filling = border == Tex.BAND ? Tex.FLOOR : Tex.NORTH_FLOOR;
        Fx.add(life + 3, (p, age, t) -> {
            float k = Math.min(1, age / life), after = age > life ? 1 - (age - life) / 3 : 1, pulse = 0.75F + 0.25F * Mth.sin(age * (0.4F + k * 0.9F));
            int line = argb(Painter.mix(theme.color, theme.core, 0.35F), Fx.easeOut(age / 4) * pulse * after);
            Vec3 to = from.add(d.scale(length)), now = from.add(d.scale(length * k));
            p.quad(filling, from.subtract(s.scale(half)), from.add(s.scale(half)), to.add(s.scale(half)), to.subtract(s.scale(half)), 0, 0, half / 2, length / 4, argb(theme.color, 0.24F * after), argb(theme.color, 0.24F * after));
            p.quad(filling, from.subtract(s.scale(half)), from.add(s.scale(half)), now.add(s.scale(half)), now.subtract(s.scale(half)), 0, 0, half / 2, length * k / 4, argb(theme.color, 0.1F * after), argb(theme.core, 0.6F * after));
            for (int q = -1; q <= 1; q += 2) {
                Vec3 out = s.scale(q * half), in = s.scale(q * (half - band));
                p.sweep(border, from.add(in), to.add(in), to.add(out), from.add(out), 0, Math.round(length / band), line, line);
            }
        });
    }

    static void shockwave(Theme theme, Vec3 at, float max, int life) {
        Fx.shake(at, 1.3F, max * 2.2F);
        Tex border = border(theme, at);
        Fx.add(life + 26, (p, age, t) -> p.disc(Tex.CRACKS, at.add(0, 0.06, 0), UP, Math.min(3.4F, max * 0.4F) * Fx.easeOut(age / 5), at.hashCode() % 7, Painter.mix(theme.core, theme.color, age / 10), 1 - t));
        Fx.add(life, (p, age, t) -> {
            float r = max * t, high = 0.9F * (1 - t * 0.5F);
            int n = Math.max(16, (int) (r * 7));
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n, b = (i + 1) * Math.PI * 2 / n, h = high * (0.7 + 0.3 * Math.sin(i * 2.1 + age));
                Vec3 x = at.add(Math.cos(a) * r, 0.05, Math.sin(a) * r), y = at.add(Math.cos(b) * r, 0.05, Math.sin(b) * r);
                p.quad(Tex.GLOW, x, y, y.add(0, h, 0), x.add(0, h, 0), 0.5F, 0.5F, 0.5F, 0, argb(theme.color, 0.75F * (1 - t * 0.6F)), argb(theme.core, 0));
            }
            p.sector(border, at.add(0, 0.09, 0), null, Math.max(0, r - 0.9), r + 0.1, 0, Mth.TWO_PI, Math.max(4, Math.round(r * 6)), 0, argb(theme.color, 0), argb(theme.core, 0.9F * (1 - t * 0.5F)));
        });
        for (int i = 0; i < 26; i++) {
            double a = Fx.RANDOM.nextFloat() * Math.PI * 2;
            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
            Fx.bits(theme, at.add(d.scale(0.6)).add(0, 0.3, 0), d.scale(max / life * (0.4 + Fx.RANDOM.nextFloat() * 0.6)), 1);
        }
    }

    private static void slash(Theme theme, Vec3 at, Vec3 forward, float reach, int way, int life, Entity owner) {
        Vec3 side = new Vec3(forward.z, 0, -forward.x);     // to its left
        Vec3 x = forward, y = way == 0 ? side.scale(-1) : way == 1 ? side : UP.scale(way == 2 ? -1 : 1);
        if (way < 2) x = x.add(0, -0.16, 0).normalize();
        double from = way < 2 ? -1.75 : -1.9, to = way < 2 ? 1.75 : 0.75;
        Vec3 ax = x;
        Fx.add(life, (p, age, t) -> {
            Vec3 c = owner == null ? at : at.add(owner.getPosition(p.partial).subtract(owner.position()));
            float head = Fx.easeOut(Math.min(1, t * 2)), fade = Math.min(1, (1 - t) * 2);
            double a1 = from + (to - from) * head, a0 = Math.max(from, a1 - 1.9);
            int n = 14;
            for (int i = 0; i < n; i++) {
                double b0 = a0 + (a1 - a0) * i / n, b1 = a0 + (a1 - a0) * (i + 1) / n;
                Vec3 d0 = ax.scale(Math.cos(b0)).add(y.scale(Math.sin(b0))), d1 = ax.scale(Math.cos(b1)).add(y.scale(Math.sin(b1)));
                p.sweep(Tex.SLASH, c.add(d0.scale(reach * 0.5)), c.add(d1.scale(reach * 0.5)), c.add(d1.scale(reach)), c.add(d0.scale(reach)), i / (float) n, (i + 1) / (float) n, argb(theme.color, fade * 0.9F), argb(theme.color, fade * 0.9F));
                p.sweep(Tex.SLASH, c.add(d0.scale(reach * 0.8)), c.add(d1.scale(reach * 0.8)), c.add(d1.scale(reach)), c.add(d0.scale(reach)), i / (float) n, (i + 1) / (float) n, argb(theme.core, fade), argb(theme.core, fade));
            }
        });
    }

    static void impact(Theme theme, Vec3 at, float size, int life) {
        Fx.flash(at, size * 1.6F, Math.max(6, life / 2), theme.color, theme.core);
        Fx.ring(at.add(0, 0.08, 0), UP, size * 1.2F, life, theme.color);
        int n = Math.min(40, 8 + (int) (size * 8));
        for (int i = 0; i < n; i++) {
            Vec3 d = Fx.randomDirection();
            Fx.bits(theme, at.add(d.scale(size * 0.2)), new Vec3(d.x, Math.abs(d.y) * 0.9, d.z).scale(0.06 + size * 0.06 * Fx.RANDOM.nextFloat()), 0.4F + size * 0.18F);
        }
        if (size >= 2) {
            Vec3 floor = Wrath.floor(Minecraft.getInstance().level, at).add(0, 0.07, 0);
            float roll = Fx.RANDOM.nextFloat() * 6;
            Fx.add(life + 24, (p, age, t) -> p.disc(Tex.CRACKS, floor, UP, size * 0.95F, roll, Painter.mix(theme.core, theme.color, age / 12), 1 - t));
            Fx.shake(at, 0.3F + size * 0.22F, 30);
        }
    }

    private static void strike(Theme theme, Vec3 at, float size, int life) {
        long seed = Fx.RANDOM.nextLong();
        Vec3 sky = at.add(Fx.RANDOM.nextGaussian() * 2, 24, Fx.RANDOM.nextGaussian() * 2);
        Fx.add(life, (p, age, t) -> {
            p.bolt(sky, at, 0.05F + size * 0.018F, theme.color, theme.core, (1 - t) * (age % 3 < 1 ? 0.55F : 1), seed + (int) (age / 3), 2);
            p.beam(sky, at, size * 0.5F, size * 0.5F, theme.color, 0, 0.35F * (1 - t));
        });
        impact(theme, at, size, life);
    }

    private static void pillar(Theme theme, Vec3 at, float size, int life) {
        Fx.add(life, (p, age, t) -> {
            float in = Fx.easeOut(age / 4), out = Math.min(1, (1 - t) * 2.5F), w = size * out;
            Vec3 top = at.add(0, 16 * in, 0);
            p.beam(at, top, w * 1.5F, w * 1.2F, theme.color, 0.75F * out, 0);
            p.beam(at, top, w * 0.6F, w * 0.4F, theme.core, out, 0);
            p.disc(Tex.RING, at.add(0, 0.08, 0), UP, w * 1.6F, age * 0.1F, theme.core, out);
        });
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            Fx.bits(theme, at.add(Math.cos(a) * size * 0.7, 0.2, Math.sin(a) * size * 0.7), new Vec3(Math.cos(a) * 0.05, 0.25 + Fx.RANDOM.nextFloat() * 0.3, Math.sin(a) * 0.05), 0.8F);
        }
        Fx.shake(at, 0.8F, 24);
    }

    private static void roar(Theme theme, Vec3 at, Vec3 d, float size, int life, Entity owner) {
        Fx.shake(at, 1.8F, 36);
        Fx.add(life, (p, age, t) -> {
            for (int i = 0; i < 4; i++) {
                float k = (age - i * 3) / (life - 9F);
                if (k <= 0 || k >= 1) continue;
                p.disc(Tex.RING, at.add(d.scale(k * size)), d, 0.4F + k * size * 0.55F, 0, Painter.mix(theme.core, theme.color, k), (1 - k) * 0.7F);
            }
        });
        for (int i = 0; i < 20; i++) Fx.bits(theme, at, d.scale(0.4).add(Fx.randomDirection().scale(0.14)), 0.7F);
    }

    /** A wall of water, sand or fire that runs over the floor. */
    private static void wave(Theme theme, Vec3 at, Vec3 d, float half, float speed, int life) {
        Vec3 s = new Vec3(d.z, 0, -d.x);
        Fx.add(life, (p, age, t) -> {
            Vec3 c = at.add(d.scale(speed * age));
            float in = Fx.easeOut(age / 5) * Math.min(1, (1 - t) * 4), high = 2.6F * in;
            int n = Math.max(4, (int) (half * 2)), dark = argb(theme.color, 0.9F * in), foam = argb(theme.core, 0.95F * in);
            for (int i = 0; i < n; i++) {
                double u0 = -half + 2 * half * i / n, u1 = -half + 2 * half * (i + 1) / n;
                float h0 = high * (0.85F + 0.15F * Mth.sin((float) u0 * 1.7F + age * 0.5F)), h1 = high * (0.85F + 0.15F * Mth.sin((float) u1 * 1.7F + age * 0.5F));
                // back slope, body and crest that falls forward
                double[][] prof = {{-2.6, 0}, {-1.1, 0.55}, {-0.1, 1}, {0.7, 0.9}, {0.75, 0.62}, {0.3, 0.35}, {0.35, 0}};
                for (int q = 0; q + 1 < prof.length; q++) {
                    Vec3 a = c.add(s.scale(u0)).add(d.scale(prof[q][0])).add(0, prof[q][1] * h0, 0), b = c.add(s.scale(u1)).add(d.scale(prof[q][0])).add(0, prof[q][1] * h1, 0);
                    Vec3 a2 = c.add(s.scale(u0)).add(d.scale(prof[q + 1][0])).add(0, prof[q + 1][1] * h0, 0), b2 = c.add(s.scale(u1)).add(d.scale(prof[q + 1][0])).add(0, prof[q + 1][1] * h1, 0);
                    float v = q * 0.25F - age * 0.06F;
                    p.quad(Tex.WATER, a, b, b2, a2, i * 0.5F, v, i * 0.5F + 0.5F, v + 0.25F, q == 2 || q == 3 ? foam : dark, q == 1 || q == 2 ? foam : dark);
                }
                if ((i + (int) age) % 3 == 0) p.sprite(Tex.PUFF, c.add(s.scale((u0 + u1) / 2)).add(d.scale(0.8)).add(0, 0.25, 0), 0.6F, age, theme.core, 0.6F * in);
            }
        });
        Fx.shake(at, 1, 30);
    }

    /** Hands of the dead that come out of the floor. */
    private static void hands(Theme theme, Vec3 at, float radius, int life) {
        int n = Math.max(4, (int) (radius * radius * 1.3F));
        for (int i = 0; i < n; i++) {
            double a = i * 2.4, r = radius * Math.sqrt((i + 0.5) / n);
            Vec3 base = Wrath.floor(Minecraft.getInstance().level, at.add(Math.cos(a) * r, 0, Math.sin(a) * r));
            float turn = Fx.RANDOM.nextFloat() * 6, late = Fx.RANDOM.nextFloat() * 5, tall = 0.9F + Fx.RANDOM.nextFloat() * 0.7F;
            Fx.add(life, (p, age, t) -> {
                float up = Fx.easeOut((age - late) / 6) * Math.min(1, (life - age) / 7);
                if (up <= 0) return;
                Vec3 lean = new Vec3(Math.cos(turn) * 0.25, 1, Math.sin(turn) * 0.25).add(0.16 * Math.sin(age * 0.5 + i(turn)), 0, 0).normalize(), wrist = base.add(lean.scale(tall * up));
                p.beam(base, wrist, 0.17F, 0.1F, theme.color, 0.85F, 0.95F);
                Vec3 x = Painter.side(lean), y = lean.cross(x);
                for (int f = 0; f < 5; f++) {
                    double w = (f - 2) * 0.5;
                    Vec3 out = x.scale(Math.sin(w)).add(lean.scale(Math.cos(w))).add(y.scale(0.35 + 0.3 * Math.sin(age * 0.7 + f)));
                    p.beam(wrist, wrist.add(out.scale(0.34 * up)), 0.06F, 0.02F, theme.core, 0.95F, 0.7F);
                }
                p.sprite(Tex.GLOW, wrist, 0.5F, 0, theme.color, 0.35F);
            });
        }
    }

    private static int i(float f) {
        return (int) (f * 10);
    }

    /** The look of Medusa: two rays that open into a cone and follow her eyes. */
    private static void gaze(Theme theme, Vec3 d, float reach, float half, int life, Entity owner) {
        Fx.add(life, (p, age, t) -> {
            if (owner == null) return;
            float yaw = owner.getViewYRot(p.partial), in = Math.min(1, age / 6) * Math.min(1, (life - age) / 5);
            Vec3 f = Vec3.directionFromRotation(owner.getViewXRot(p.partial), yaw), s = Vec3.directionFromRotation(0, yaw + 90), eye = owner.getPosition(p.partial).add(0, owner.getBbHeight() * 0.9, 0).add(f.scale(owner.getBbWidth() * 0.45));
            double w = Math.tan(Math.toRadians(half));
            for (int i = -5; i <= 5; i++) {
                Vec3 to = eye.add(f.add(s.scale(w * i / 5)).normalize().scale(reach));
                p.beam(eye, to, 0.05F, 0.9F, i % 2 == 0 ? theme.color : theme.core, 0.5F * in, 0);
            }
            for (int i = 0; i < 3; i++) {
                float k = Mth.frac(age * 0.06F + i / 3F);
                p.disc(Tex.RING, eye.add(f.scale(reach * k)), f, (float) (w * reach * k), 0, theme.core, (1 - k) * 0.8F * in);
            }
            p.sprite(Tex.GLOW, eye, 1.3F * in, 0, theme.core, 0.9F * in);
        });
    }

    private static void timeStop(Theme theme, Vec3 at, float size, int life) {
        Fx.add(life, (p, age, t) -> {
            float r = size * Fx.easeOut(age / 8), out = Math.min(1, (life - age) / 6);
            p.disc(Tex.SIGIL, at.add(0, 0.1, 0), UP, r, 0, theme.color, 0.9F * out);
            p.sector(Tex.FLOOR, at.add(0, 0.08, 0), null, 0, r, 0, Mth.TWO_PI, 4, 0, argb(0x20242C, 0.5F * out), argb(theme.color, 0.35F * out));
            for (int i = 0; i < 2; i++) {       // the hands of a clock that stand still, and tremble
                double a = i == 0 ? -1.2 : 0.5 + 0.02 * Math.sin(age * 2);
                Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                p.beam(at.add(0, 0.16, 0), at.add(d.scale(r * (i == 0 ? 0.85 : 0.55))).add(0, 0.16, 0), 0.16F, 0.05F, theme.core, out, out);
            }
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6, y = 1.2 + (i % 3) * 1.1;
                p.sprite(Tex.GLOW, at.add(Math.cos(a) * r * 0.8, y, Math.sin(a) * r * 0.8), 0.22F, 0, theme.core, out);
            }
        });
        Fx.shake(at, 1, 40);
    }

    private static void death(Theme theme, Vec3 at, float height, int life) {
        Vec3 c = at.add(0, height * 0.4, 0);
        Fx.add(life, (p, age, t) -> {
            float k = Math.min(1, age / 14), out = age < 14 ? 1 : 1 - (age - 14) / (life - 14F);
            p.sprite(Tex.GLOW, c, height * (0.3F + k), 0, theme.color, 0.8F * out);
            p.sprite(Tex.GLOW, c, height * 0.6F * k, 0, theme.core, out);
            for (int i = 0; i < 16; i++) {      // rays that come out of it
                double a = i * 2.399, y = 1 - (i + 0.5) / 8;
                double r = Math.sqrt(1 - y * y);
                Vec3 d = new Vec3(Math.cos(a + age * 0.02) * r, y, Math.sin(a + age * 0.02) * r);
                p.beam(c, c.add(d.scale(height * (0.6 + 1.6 * k) * (0.7 + 0.3 * Math.sin(i * 5)))), 0.05F, height * 0.13F * k, theme.core, 0.8F * out, 0);
            }
        });
        for (int i = 0; i < 70; i++) {
            Vec3 from = at.add(Fx.RANDOM.nextGaussian() * height * 0.25, Fx.RANDOM.nextFloat() * height * 0.6, Fx.RANDOM.nextGaussian() * height * 0.25);
            Fx.puff(from, new Vec3(Fx.RANDOM.nextGaussian() * 0.05, 0.05 + Fx.RANDOM.nextFloat() * 0.13, Fx.RANDOM.nextGaussian() * 0.05), 30 + Fx.RANDOM.nextInt(30), 0.35F, 0.05F, theme.core, theme.color, 0.9F, 0);
        }
        Fx.sigil(theme, at.add(0, 0.07, 0), height, life + 20);
        Fx.shake(at, 2, 50);
    }

    // ---- every tick

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        // when time stands still, light and sparks do so too
        if (mc.level == null || mc.isPaused() || !mc.level.tickRateManager().runsNormally()) return;
        clock++;
        Fx.tick();
        for (Entity entity : mc.level.entitiesForRendering())
            if (entity instanceof Missile m) tick(m);
            else if (entity instanceof Zone z) tick(z);
            else if (entity instanceof Boss boss) aura(boss);
        BossMusic.tick(mc);
    }

    private static void aura(Boss boss) {
        if (boss.state() == Boss.State.DORMANT || boss.isDeadOrDying()) return;
        int phase = boss.phase();
        if (phase > 1 && clock % Math.max(1, 5 - phase) == 0) {
            Vec3 at = boss.position().add(Fx.RANDOM.nextGaussian() * boss.getBbWidth() * 0.3, Fx.RANDOM.nextFloat() * boss.getBbHeight(), Fx.RANDOM.nextGaussian() * boss.getBbWidth() * 0.3);
            Fx.bits(boss.kind.theme, at, new Vec3(0, 0.05, 0), 0.6F);
        }
        if (boss.stunned()) for (int i = 0; i < 2; i++) {
            double a = clock * 0.25 + i * Math.PI;
            Fx.spark(boss.position().add(Math.cos(a) * 0.9, boss.getBbHeight() * 0.8, Math.sin(a) * 0.9), new Vec3(-Math.sin(a) * 0.1, 0, Math.cos(a) * 0.1), 8, 0.08F, 0xFFE27A, 0);
        }
    }

    private static void tick(Missile m) {
        if (m.isStuck()) return;
        Theme theme = m.theme();
        Vec3 at = m.position(), motion = m.getDeltaMovement();
        switch (m.kind()) {
            case FIREBALL -> {
                // a star of the End burns violet
                if (theme == Theme.VOID) for (int i = 0; i < 4; i++) Fx.puff(at.subtract(motion.scale(Fx.RANDOM.nextFloat())), Fx.randomDirection().scale(0.03), 14, 0.42F * m.scale(), 0.1F, theme.core, theme.color, 0.85F, 0);
                else for (int i = 0; i < 4; i++) Fx.flame(at.subtract(motion.scale(Fx.RANDOM.nextFloat())), Fx.randomDirection().scale(0.03), 12, 0.45F * m.scale(), 0.15F, Fx.RANDOM.nextFloat(), 0.9F);
                Fx.spark(at, Fx.randomDirection().scale(0.1), 9, 0.03F, theme.core, 0.03F);
            }
            case GLOB, ORB -> Fx.bits(theme, at.add(Fx.randomDirection().scale(0.2)), Fx.randomDirection().scale(0.02), 0.45F * m.scale());
            case SKULL -> Fx.puff(at, motion.scale(-0.05).add(0, 0.02, 0), 16, 0.4F * m.scale(), 0.1F, theme.core, theme.color, 0.7F, 0);
            case AXE, SICKLE, TRIDENT, SPEAR, HAMMER, GUNGNIR, KNIFE -> {
                if (m.tickCount % 2 == 0) Fx.spark(at.add(Fx.randomDirection().scale(0.4)), Fx.randomDirection().scale(0.05), 9, 0.03F, theme.core, 0.01F);
            }
            case BOLT -> Fx.spark(at, Fx.randomDirection().scale(0.16), 7, 0.03F, theme.core, 0);
            case ROCK -> Fx.bits(theme == Theme.EARTH ? Theme.EARTH : theme, at.add(Fx.randomDirection().scale(0.5)), Fx.randomDirection().scale(0.02), 0.6F);
            default -> {
            }
        }
    }

    private static void tick(Zone z) {
        Theme theme = z.theme();
        float r = z.radius();
        int age = z.tickCount;
        Vec3 at = z.position();
        double a = Fx.RANDOM.nextFloat() * Math.PI * 2, d = r * Math.sqrt(Fx.RANDOM.nextFloat());
        Vec3 some = at.add(Math.cos(a) * d, 0.1, Math.sin(a) * d), out = new Vec3(Math.cos(a), 0, Math.sin(a));
        switch (z.kind()) {
            case FLAMES -> {
                if (age > z.life() - 8) return;
                for (int i = 0; i < Math.ceil(r); i++) {
                    double b = Fx.RANDOM.nextFloat() * Math.PI * 2, q = r * Math.sqrt(Fx.RANDOM.nextFloat());
                    Vec3 p = at.add(Math.cos(b) * q, 0.15, Math.sin(b) * q);
                    if (theme == Theme.FIRE || theme == Theme.BLOOD) Fx.flame(p, new Vec3(0, 0.05 + Fx.RANDOM.nextFloat() * 0.06, 0), 14 + Fx.RANDOM.nextInt(8), 0.55F, 0.12F, Fx.RANDOM.nextFloat() * 1.3F, 0.9F);
                    else Fx.puff(p, new Vec3(0, 0.07 + Fx.RANDOM.nextFloat() * 0.06, 0), 16, 0.5F, 0.08F, theme.core, theme.color, 0.8F, 0);
                }
                if (age % 30 == 1) z.level().playLocalSound(at.x, at.y, at.z, SoundEvents.FIRE_AMBIENT, SoundSource.HOSTILE, 0.8F, 0.8F, false);
            }
            case VENOM -> {
                if (age % 3 == 0) Fx.puff(some, new Vec3(0, 0.04, 0), 14, 0.08F, 0.3F, theme.core, theme.color, 0.7F, 0);
            }
            case WHIRLPOOL -> {
                for (int i = 0; i < 2; i++) Fx.bits(Theme.WATER, some.add(0, 0.3, 0), new Vec3(-out.z * 0.2, 0.05, out.x * 0.2), 0.5F);
            }
            case FROST -> Fx.puff(some, new Vec3(0, 0.025, 0), 20, 0.3F, 0.6F, 0xFFFFFF, 0xBFE4F8, 0.4F, 0);
            case HURRICANE -> {
                Fx.puff(some, new Vec3(-out.z * 0.25, 0.12, out.x * 0.25), 18, 0.6F, 1.2F, 0xE8DCC4, 0x8A7A64, 0.35F, 0);
                if (age % 4 == 0) Fx.rock(some, new Vec3(-out.z * 0.2, 0.3, out.x * 0.2), 24, 0.14F);
            }
            case SAND -> Fx.puff(some, new Vec3(-out.x * 0.05, 0.02, -out.z * 0.05), 16, 0.3F, 0.5F, 0xF0D8A0, 0xA87C3C, 0.45F, 0);
            case GEYSER -> {
                if (age < Zone.BURST) Fx.bits(theme, some, new Vec3(0, 0.05, 0), 0.3F);
                else if (age < Zone.BURST + 10) for (int i = 0; i < 10; i++) Fx.bits(theme, at.add(Fx.RANDOM.nextGaussian() * r * 0.3, 0.2, Fx.RANDOM.nextGaussian() * r * 0.3), new Vec3(Fx.RANDOM.nextGaussian() * 0.03, 0.35 + Fx.RANDOM.nextFloat() * 0.35, Fx.RANDOM.nextGaussian() * 0.03), 1.3F);
                if (age == Zone.BURST) Fx.shake(at, 0.5F, 16);
            }
            case STORM -> Fx.puff(at.add(Math.cos(a) * d, 11 + Fx.RANDOM.nextFloat() * 1.5, Math.sin(a) * d), out.scale(0.02), 40, 2, 3.2F, 0x8A94B0, 0x262C40, 0.5F, 0);
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Fx.clear();
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (Fx.shake < 0.02F) return;
        float t = clock + (float) event.getPartialTick();
        event.setPitch(event.getPitch() + Mth.sin(t * 2.3F) * Fx.shake);
        event.setYaw(event.getYaw() + Mth.sin(t * 1.9F + 1) * Fx.shake * 0.8F);
        event.setRoll(event.getRoll() + Mth.sin(t * 2.7F + 2) * Fx.shake * 0.9F);
    }

    // ---- every frame

    @SubscribeEvent
    public static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var camera = event.getLevelRenderState().cameraRenderState;
        Vector3f right = camera.orientation.transform(new Vector3f(1, 0, 0)), up = camera.orientation.transform(new Vector3f(0, 1, 0));
        Painter painter = new Painter(camera.pos, new Vec3(right), new Vec3(up), mc.isPaused() ? 1 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        for (Entity entity : mc.level.entitiesForRendering())
            if (entity instanceof Missile m) draw(painter, m);
            else if (entity instanceof Zone z) draw(painter, z);
        Fx.drawAll(painter);
        painter.submit(event.getPoseStack(), event.getSubmitNodeCollector());
    }

    private static void draw(Painter p, Missile m) {
        Theme theme = m.theme();
        Vec3 at = m.getPosition(p.partial).add(0, 0.15, 0), d = m.getDeltaMovement().lengthSqr() < 1.0E-4 ? UP : m.getDeltaMovement().normalize();
        float age = m.tickCount + p.partial, s = m.kind().size * m.scale();
        // right before one's eyes it would hide everything
        s *= Math.clamp((float) (at.distanceTo(p.camera) - 1) / (s * 4 + 0.5F), 0.12F, 1F);
        if (!m.isStuck() && m.kind() != Missile.Kind.FEATHER) {
            Vec3 last = at;
            int i = 0, n = m.trail.size();
            for (Vec3 q : m.trail) {
                q = q.add(0, 0.15, 0);
                float a = 1 - i / (float) n, b = 1 - (i + 1F) / n;
                p.beam(last, q, s * a, s * b, theme.color, 0.5F * a, 0.5F * b);
                last = q;
                i++;
            }
        }
        switch (m.kind()) {
            case BOLT -> {
                p.beam(at.subtract(d.scale(1.6 * m.scale())), at.add(d.scale(1.2 * m.scale())), 0.3F * m.scale(), 0.12F * m.scale(), theme.color, 0.9F, 0.9F);
                p.bolt(at.subtract(d.scale(2.2 * m.scale())), at.add(d.scale(1.3 * m.scale())), 0.05F * m.scale(), theme.color, theme.core, 1, (long) (age / 2) + m.getId() * 31L, 1);
                p.sprite(Tex.GLOW, at, 1.3F * m.scale(), 0, theme.color, 0.8F);
            }
            case FIREBALL -> {
                boolean star = theme == Theme.VOID;
                p.stone(Tex.LAVA, at, s * 0.8F, age * 0.3F, age * 0.2F, star ? 0xE2B8FF : 0xFFFFFF);
                p.sprite(Tex.FLAME, at, s * 2, age * 0.3F, star ? theme.color : 0xFF8A1E, 0.9F);
                p.sprite(Tex.GLOW, at, s * 3.4F, 0, theme.color, 0.7F);
            }
            case GLOB -> {
                float q = 1 + 0.15F * Mth.sin(age * 0.9F);
                p.sprite(Tex.PUFF, at, s * 1.5F * q, age * 0.2F, theme.color, 0.95F);
                p.sprite(Tex.PUFF, at, s * 0.8F / q, -age * 0.3F, theme.core, 0.9F);
                p.sprite(Tex.GLOW, at, s * 2, 0, theme.color, 0.5F);
            }
            case WEB -> {
                p.sprite(Tex.WEB, at, s * 2, age * 0.25F, 0xFFFFFF, 0.95F);
                p.sprite(Tex.GLOW, at, s * 1.6F, 0, theme.color, 0.6F);
            }
            case ORB -> {
                p.sprite(Tex.GLOW, at, s * 2.6F, 0, theme.color, 0.8F);
                p.sprite(theme == Theme.WATER ? Tex.PUFF : Tex.GLOW, at, s * 1.2F, age * 0.15F, theme.core, 0.95F);
                for (int i = 0; i < 3; i++) p.disc(Tex.RING, at, new Vec3(Math.sin(age * 0.2 + i * 2), Math.cos(age * 0.17 + i), Math.cos(age * 0.2 + i * 2)).normalize(), s * 1.4F, age * 0.1F, theme.core, 0.8F);
            }
            case GUST -> {
                Vec3 side = Painter.side(d), up = d.cross(side);
                for (int i = 0; i < 8; i++) {
                    double a0 = (i / 8.0 - 0.5) * 2.2, a1 = ((i + 1) / 8.0 - 0.5) * 2.2;
                    Vec3 x0 = side.scale(Math.sin(a0)).add(d.scale(Math.cos(a0))), x1 = side.scale(Math.sin(a1)).add(d.scale(Math.cos(a1)));
                    float alpha = 1 - Math.abs(i - 3.5F) / 4.5F;
                    p.quad(Tex.GLOW, at.add(x0.scale(s * 1.1)), at.add(x1.scale(s * 1.1)), at.add(x1.scale(s * 1.7)).add(up.scale(0.06)), at.add(x0.scale(s * 1.7)).add(up.scale(0.06)), 0.5F, 0.15F, 0.5F, 0.5F, argb(theme.color, 0), argb(theme.core, alpha));
                }
            }
            case FEATHER -> {
                Vec3 side = Painter.side(d).scale(0.16 * m.scale()), tip = at.add(d.scale(0.42 * m.scale())), end = at.subtract(d.scale(0.42 * m.scale()));
                p.quad(Tex.FEATHER, end.subtract(side), end.add(side), tip.add(side), tip.subtract(side), 0, 1, 1, 0, argb(theme == Theme.WIND ? 0xFFFFFF : theme.color, 1), argb(theme == Theme.WIND ? 0xFFFFFF : theme.core, 1));
            }
            default -> {
                if (!m.isStuck()) p.sprite(Tex.GLOW, at, s * 1.8F, 0, theme.color, 0.35F);
                else p.disc(Tex.RING, at.add(0, 0.1, 0), UP, 0.8F + 0.15F * Mth.sin(age * 0.3F), 0, theme.color, 0.6F);
            }
        }
    }

    private static void draw(Painter p, Zone z) {
        Theme theme = z.theme();
        Vec3 at = z.getPosition(p.partial).add(0, 0.07, 0);
        float age = z.tickCount + p.partial, in = Fx.easeOut(age / 8) * Math.clamp((z.life() - age) / 10, 0F, 1F), r = z.radius();
        Tex border = border(theme, at), filling = border == Tex.BAND ? Tex.FLOOR : Tex.NORTH_FLOOR;
        switch (z.kind()) {
            case FLAMES -> {
                p.disc(Tex.CRACKS, at, UP, r * in, z.getId(), theme.color, 0.9F * in);
                p.disc(Tex.GLOW, at.add(0, 0.05, 0), UP, r * 1.3F, 0, theme.color, 0.55F * in);
                p.sector(border, at, null, r - 0.3, r, 0, Mth.TWO_PI, Math.round(r * 14), age * 0.02F, argb(theme.color, 0.3F * in), argb(theme.core, 0.5F * in));
            }
            case VENOM -> {
                p.disc(Tex.PUFF, at, UP, r * 1.12F * in, z.getId(), Painter.mix(theme.color, 0x103008, 0.35F), 0.85F * in);
                p.disc(Tex.WATER, at.add(0, 0.02, 0), UP, r * 0.7F * in, age * 0.01F, theme.color, 0.5F * in);
                p.disc(Tex.RING, at.add(0, 0.03, 0), UP, r * (0.9F + 0.06F * Mth.sin(age * 0.2F)) * in, 0, theme.core, 0.6F * in);
            }
            case FROST -> {
                p.disc(Tex.PUFF, at, UP, r * 1.1F * in, z.getId(), 0xDCF0FA, 0.75F * in);
                p.disc(Tex.CRACKS, at.add(0, 0.02, 0), UP, r * in, z.getId() * 2, 0xFFFFFF, 0.9F * in);
                p.disc(Tex.RING, at.add(0, 0.03, 0), UP, r * in, 0, theme.color, 0.5F * in);
            }
            case WEB -> {
                p.disc(Tex.WEB, at, UP, r * in, z.getId(), 0xFFFFFF, 0.95F);
                p.disc(Tex.WEB, at.add(0, 0.25, 0), new Vec3(0.1, 1, 0.05).normalize(), r * 0.8F * in, z.getId() + 1, theme.core, 0.5F);
            }
            case SAND -> {
                for (int i = 0; i < 5; i++) {
                    double q0 = r * (1 - i / 5.0) * in, q1 = r * (1 - (i + 1) / 5.0) * in;
                    Vec3 low = at.add(0, 0.02 * i, 0);
                    p.sector(filling, low, null, q1, q0, age * 0.03 * (i + 1), age * 0.03 * (i + 1) + Math.PI * 2, 5, 0, argb(0x5A3A18, 0.85F * in), argb(0xE8C070, 0.8F * in));
                }
            }
            case WHIRLPOOL, HURRICANE -> {
                boolean wind = z.kind() == Zone.Kind.HURRICANE;
                int layers = wind ? 9 : 5;
                float high = wind ? 9 : 1.6F;
                for (int i = 0; i < layers; i++) {
                    float k = i / (float) (layers - 1), q = (wind ? r * (0.35F + 0.9F * k * k) : r * (0.25F + 1.1F * k)) * in, y = high * k * in, q2 = (wind ? r * (0.35F + 0.9F * (k + 0.12F) * (k + 0.12F)) : r * (0.25F + 1.1F * (k + 0.25F))) * in;
                    double turn = age * (0.42 - 0.2 * k);
                    Vec3 c = at.add(wind ? Math.sin(age * 0.13 + k * 3) * 0.7 * k : 0, 0, wind ? Math.cos(age * 0.11 + k * 3) * 0.7 * k : 0);
                    int n = 18, color = wind ? 0xE8E0D0 : theme.color;
                    for (int j = 0; j < n; j++) {
                        double a0 = turn + j * Math.PI * 2 / n, a1 = turn + (j + 1) * Math.PI * 2 / n;
                        double up = high / layers * 1.5 * in;
                        p.quad(wind ? Tex.WIND : Tex.WATER, c.add(Math.cos(a0) * q, y, Math.sin(a0) * q), c.add(Math.cos(a1) * q, y, Math.sin(a1) * q), c.add(Math.cos(a1) * q2, y + up, Math.sin(a1) * q2), c.add(Math.cos(a0) * q2, y + up, Math.sin(a0) * q2),
                                j / 6F, 0, (j + 1) / 6F, 1, argb(color, 0.8F * in), argb(theme.core, (wind ? 0.7F : 0.5F) * in));
                    }
                }
                if (!wind) p.disc(Tex.WATER, at, UP, r * 1.4F * in, -age * 0.2F, theme.color, 0.7F * in);
            }
            case GEYSER -> {
                if (age < Zone.BURST) {
                    float k = age / Zone.BURST;
                    p.sector(filling, at, null, 0, r, 0, Mth.TWO_PI, 3, 0, argb(theme.color, 0.2F), argb(theme.color, 0.35F));
                    p.sector(filling, at, null, 0, r * k, 0, Mth.TWO_PI, 3, 0, argb(theme.color, 0.2F), argb(theme.core, 0.6F));
                    p.sector(border, at, null, r - 0.35, r, 0, Mth.TWO_PI, Math.round(r * 12), 0, argb(theme.core, 0.9F), argb(theme.core, 0.9F));
                } else {
                    float t = (age - Zone.BURST) / Math.max(1, z.life() - Zone.BURST), h = 7 * Fx.easeOut(t * 3) * Math.min(1, (1 - t) * 3);
                    p.beam(at, at.add(0, h, 0), r * 0.8F, r * 0.5F, theme.color, 0.9F, 0.2F);
                    p.beam(at, at.add(0, h * 0.8, 0), r * 0.4F, r * 0.2F, theme.core, 1, 0.3F);
                }
            }
            case SERPENTS -> {
                if (age < Zone.BURST) {
                    float k = age / Zone.BURST;
                    p.sector(filling, at, null, 0, r * k, 0, Mth.TWO_PI, 3, 0, argb(theme.color, 0.2F), argb(theme.core, 0.6F));
                    p.sector(border, at, null, r - 0.35, r, 0, Mth.TWO_PI, Math.round(r * 12), 0, argb(theme.core, 0.9F), argb(theme.core, 0.9F));
                } else {
                    float up = Fx.easeOut((age - Zone.BURST) / 5) * Math.min(1, (z.life() - age) / 6);
                    for (int i = 0; i < 5; i++) {
                        double a = i * Math.PI * 2 / 5 + z.getId(), q = r * 0.6;
                        Vec3 base = at.add(Math.cos(a) * q, 0, Math.sin(a) * q), in2 = new Vec3(Math.cos(a), 0, Math.sin(a));
                        Vec3[] pts = new Vec3[7];
                        float[] w = new float[7];
                        for (int j = 0; j < 7; j++) {
                            double k = j / 6.0;
                            pts[j] = base.add(0, k * 2.1 * up, 0).add(in2.scale(0.45 * Math.sin(k * 5 + age * 0.35 + i) * k)).add(in2.scale(k > 0.8 ? 0.35 * up : 0));
                            w[j] = (float) (j == 6 ? 0.1 : j == 5 ? 0.24 : 0.2 - 0.06 * k);
                        }
                        p.tube(theme == Theme.WATER ? Tex.TENTACLE : Tex.SNAKE, pts, w, 6, 0xFFFFFF, 1);
                        if (theme != Theme.WATER) p.sprite(Tex.GLOW, pts[5], 0.22F, 0, 0xFFE25A, 0.9F);
                    }
                }
            }
            case STORM -> {
                for (int i = 0; i < 6; i++) p.sprite(Tex.PUFF, at.add(Math.cos(i * 1.05 + age * 0.01) * r * 0.55, 11.5, Math.sin(i * 1.05 + age * 0.01) * r * 0.55), r * 0.55F, i, 0x3A4258, 0.75F * in);
                p.sector(border, at, null, r - 0.4, r, 0, Mth.TWO_PI, Math.round(r * 10), age * 0.02F, argb(theme.color, 0.35F * in), argb(theme.color, 0.35F * in));
            }
            case CLOCK -> {
                p.disc(Tex.SIGIL, at, UP, r * 0.45F * in, age * 0.01F, theme.color, 0.9F * in);
                p.sector(Tex.BAND, at, null, r - 0.6, r, 0, Mth.TWO_PI, Math.round(r * 7), 0, argb(theme.color, 0.6F * in), argb(theme.color, 0.6F * in));
                boolean on = age > 24;
                for (int i = 0; i < 3; i++) {
                    double a = Zone.beam(i, age);
                    Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)), from = at.add(0, 0.35, 0), to = from.add(d.scale(r));
                    if (on) p.beam(from, to, 0.8F, 0.8F, theme.color, 0.8F * in, 0.6F * in);
                    p.beam(from, to, on ? 0.3F : 0.06F, on ? 0.3F : 0.06F, theme.core, in, in);
                    if (on) p.quad(Tex.GLOW, at.subtract(Painter.side(d)), at.add(Painter.side(d)), at.add(d.scale(r)).add(Painter.side(d)), at.add(d.scale(r)).subtract(Painter.side(d)), 0, 0.5F, 1, 0.5F, argb(theme.color, 0.6F * in), argb(theme.color, 0.6F * in));
                }
            }
        }
    }
}
