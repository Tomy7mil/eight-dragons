package dragongrimoires.client;

import dragongrimoires.School;
import dragongrimoires.client.Painter.Tex;
import dragongrimoires.entity.SpellEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The things that grow: leaves, thorny vines, the flower of life and the devourer. */
final class PlantFx {
    private static final int DARK = 0x1F5A14, GREEN = 0x3F9A22, LIGHT = 0x8CDC3C, THORN = 0xE8D8A0, ROSE = 0xF06AA0, PALE = 0xFFE4F0, CRIMSON = 0xB01848, GOLD = 0xFFD24A;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private PlantFx() {
    }

    private static int opaque(int rgb, double light) {
        return 0xFF000000 | Painter.mix(0, rgb, (float) Math.min(1, light));
    }

    // ---- shapes

    /** Round stem along a spine; thorns grow out of it every few rings when {@code thorns} is not 0. */
    /** piece of a thorny ring around somebody, from a to b */
    static void branch(Painter p, Vec3 a, Vec3 b, Vec3 centre, double ring, float thick) {
        int n = 7;
        Vec3[] spine = new Vec3[n + 1];
        double[] radius = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            Vec3 at = a.lerp(b, i / (double) n), out = at.subtract(centre).multiply(1, 0, 1);
            out = out.lengthSqr() < 1.0E-4 ? new Vec3(ring, 0, 0) : out.normalize().scale(ring);
            spine[i] = new Vec3(centre.x + out.x, at.y, centre.z + out.z);
            radius[i] = thick * (0.6 + 0.4 * Math.sin(i * Math.PI / n));
        }
        stem(p, spine, radius, 5, 0x3C6A1C, 0x6CA02C, 0.17);
    }

    private static void stem(Painter p, Vec3[] spine, double[] radius, int sides, int from, int to, double thorns) {
        int n = spine.length;
        Vec3 along = spine[1].subtract(spine[0]).normalize(), x = Painter.side(along);
        Vec3[] last = null;
        int[] lastColor = null;
        for (int i = 0; i < n; i++) {
            along = spine[Math.min(n - 1, i + 1)].subtract(spine[Math.max(0, i - 1)]);
            if (along.lengthSqr() < 1.0E-8) along = UP;
            along = along.normalize();
            // carry the frame along the curve, so that the stem does not twist
            x = x.subtract(along.scale(x.dot(along)));
            x = x.lengthSqr() < 1.0E-6 ? Painter.side(along) : x.normalize();
            Vec3 y = along.cross(x);
            Vec3[] ring = new Vec3[sides + 1];
            int[] colors = new int[sides + 1];
            int color = Painter.mix(from, to, i / (float) (n - 1));
            for (int j = 0; j <= sides; j++) {
                double a = j * Math.PI * 2 / sides;
                Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                ring[j] = spine[i].add(out.scale(radius[i]));
                colors[j] = opaque(color, 0.74 + 0.22 * out.y + 0.1 * out.x);
            }
            if (last != null) for (int j = 0; j < sides; j++) {
                float u = j % 4 / 4F, v = i % 4 / 4F;
                p.face(Tex.BARK, last[j], last[j + 1], ring[j + 1], ring[j], u, v, u + 0.25F, v + 0.25F, lastColor[j], lastColor[j + 1], colors[j + 1], colors[j]);
            }
            if (thorns > 0 && i > 0 && i < n - 1 && i % 2 == 1) {
                double a = i * 2.4;
                Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                double size = thorns * (0.6 + 0.4 * radius[i] / radius[0]);
                spike(p, spine[i].add(out.scale(radius[i] * 0.8)), out.add(along.scale(0.45)).normalize(), size, size * 0.24, color, THORN);
            }
            last = ring;
            lastColor = colors;
        }
    }

    private static void spike(Painter p, Vec3 base, Vec3 direction, double height, double radius, int from, int to) {
        Vec3 x = Painter.side(direction), y = direction.cross(x), tip = base.add(direction.scale(height));
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2, b = a + Math.PI / 2;
            Vec3 oa = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), ob = x.scale(Math.cos(b)).add(y.scale(Math.sin(b)));
            double light = 0.8 + 0.2 * oa.add(ob).y * 0.7;
            int low = opaque(from, light), high = opaque(to, light);
            p.face(Tex.FLESH, base.add(oa.scale(radius)), base.add(ob.scale(radius)), tip, tip, 0, 0, 0.5F, 0.5F, low, low, high, high);
        }
    }

    /**
     * Leaf or petal folded along its middle.
     * @param up the side that catches the light, and where it curls to when {@code bend} is positive
     */
    private static void leafBlade(Painter p, Tex tex, Vec3 root, Vec3 direction, Vec3 up, double length, double width, double bend, int from, int to) {
        if (length < 0.03) return;
        Vec3 across = direction.cross(up).normalize();
        up = across.cross(direction).normalize();
        int steps = 6;
        Vec3 at = root;
        Vec3[] mid = new Vec3[steps + 1], lift = new Vec3[steps + 1];
        for (int i = 0; i <= steps; i++) {
            double a = bend * i / steps;
            Vec3 way = direction.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
            mid[i] = at;
            lift[i] = up.scale(Math.cos(a)).subtract(direction.scale(Math.sin(a)));
            at = at.add(way.scale(length / steps));
        }
        for (int i = 0; i < steps; i++) {
            float v0 = 1 - i / (float) steps, v1 = 1 - (i + 1F) / steps;
            int c0 = Painter.mix(from, to, i / (float) steps), c1 = Painter.mix(from, to, (i + 1F) / steps);
            double light = 0.9 + 0.1 * lift[i].y;
            for (int side = -1; side <= 1; side += 2) {
                Vec3 e0 = across.scale(side * width).add(lift[i].scale(width * 0.3)), e1 = across.scale(side * width).add(lift[i + 1].scale(width * 0.3));
                double l = light * (side < 0 ? 1 : 0.86);
                p.face(tex, mid[i], mid[i].add(e0), mid[i + 1].add(e1), mid[i + 1], 0.5F, v0, side < 0 ? 0 : 1, v1, opaque(c0, l), opaque(c0, l), opaque(c1, l), opaque(c1, l));
            }
        }
    }

    // ---- small effects

    private static final int[] LEAVES = {0x2F8A1C, 0x4CB428, 0x7CD43A, 0xA8E05C}, PETALS = {0xFF8CB8, 0xFFC0DC, 0xFFF0F6, 0xFFE07A};

    /** Leaf (or petal) that tumbles through the air. */
    static void leaf(Vec3 at, Vec3 motion, int life, float size, boolean petal) {
        Vec3 axis = Fx.randomDirection(), other = Painter.side(axis);
        float spin = 0.15F + Fx.RANDOM.nextFloat() * 0.35F, turn = Fx.RANDOM.nextFloat() * Mth.TWO_PI;
        int color = (petal ? PETALS : LEAVES)[Fx.RANDOM.nextInt(4)];
        Fx.add(life, (p, age, t) -> {
            double way = (1 - Math.pow(0.9, age)) / 0.1;
            Vec3 pos = at.add(motion.scale(way)).add(Math.cos(turn + age * 0.2) * 0.012 * age, -0.0035 * age * age, Math.sin(turn + age * 0.2) * 0.012 * age);
            // do not cover the view when it flies past the eyes
            double s = size * Math.min(1, (1 - t) * 3) * Math.clamp(pos.distanceTo(p.camera) / 2.5, 0.1, 1);
            Vec3 x = axis.scale(Mth.cos(spin * age + turn)).add(other.scale(Mth.sin(spin * age + turn))), y = axis.cross(other);
            Vec3 h = x.scale(s), w = y.scale(s * 0.6);
            int c = opaque(color, 0.75 + 0.25 * Math.abs(x.cross(y).y));
            p.face(petal ? Tex.PETAL : Tex.LEAF, pos.subtract(h).subtract(w), pos.subtract(h).add(w), pos.add(h).add(w), pos.add(h).subtract(w), 0, 1, 1, 0, c, c, c, c);
        });
    }

    /** Thorn that shoots out of the ground and sinks again. */
    static void thorn(Vec3 at, Vec3 out, float height, int life) {
        Vec3 direction = UP.add(out.scale(0.5)).add(Fx.randomDirection().scale(0.2)).normalize();
        Fx.add(life, (p, age, t) -> {
            double grow = Fx.easeOut(age / 4) * Math.clamp((life - age) / 6, 0F, 1F);
            spike(p, at.subtract(0, 0.1, 0), direction, height * grow, height * 0.16, DARK, THORN);
        });
    }

    /** Sparks of life that swing from a point to a creature. */
    static void drain(Vec3 from, int entityId, float amount, int life) {
        for (int i = 0; i < 3 + amount * 5; i++) {
            Vec3 bow = Fx.randomDirection().scale(1.4).add(0, 0.8, 0);
            int late = Fx.RANDOM.nextInt(6), color = i % 3 == 0 ? GOLD : 0x7CFF4C;
            Fx.add(life + late, (p, age, t) -> {
                Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(entityId);
                if (entity == null || age < late) return;
                float s = (age - late) / life;
                Vec3 to = entity.getPosition(p.partial).add(0, entity.getBbHeight() * 0.55, 0);
                Vec3 now = path(from, to, bow, s), tail = path(from, to, bow, Math.max(0, s - 0.12F));
                float near = near(p, now);
                p.beam(tail, now, 0, 0.07F * near, color, 0, 0.8F * near);
                p.sprite(Tex.GLOW, now, 0.2F * (1 - 0.4F * s) * near, 0, color, 0.9F * near);
                p.sprite(Tex.GLOW, now, 0.08F * near, 0, 0xFFFFE0, near);
            });
        }
    }

    /** Things that fly towards the eyes of the player get smaller, so that they do not cover the view. */
    static float near(Painter p, Vec3 at) {
        return (float) Math.clamp((at.distanceTo(p.camera) - 0.6) / 3, 0.0, 1.0);
    }

    private static Vec3 path(Vec3 from, Vec3 to, Vec3 bow, float s) {
        float e = s * s * (3 - 2 * s);
        return from.lerp(to, e).add(bow.scale(Math.sin(Math.PI * s)));
    }

    // ---- razor leaf

    /** Three leaves that spin like a throwing star. */
    static void razor(Painter p, Vec3 at, Vec3 direction, float size, float age, int seed) {
        Vec3 side = Painter.side(direction), normal = direction.cross(side).scale(direction.cross(side).y < 0 ? -1 : 1);
        double tilt = (seed % 3 - 1) * 0.35;
        normal = normal.scale(Math.cos(tilt)).add(side.scale(Math.sin(tilt)));
        Vec3 x = Painter.side(normal), y = normal.cross(x);
        double grow = size * Fx.easeOut(age / 3) * (age < 8 ? 1 : 0.15 + 0.85 * near(p, at));
        for (int i = 0; i < 3; i++) {
            double a = -age * 1.1 + i * Math.PI * 2 / 3;
            Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
            leafBlade(p, Tex.LEAF, at, out, normal, 0.95 * grow, 0.3 * grow, 0.35, GREEN, 0xC8FF6C);
        }
        p.disc(Tex.RING, at, normal, 0.95F * (float) grow, age, 0xD8FF8C, 0.35F);
        p.sprite(Tex.GLOW, at, 0.9F * (float) grow, 0, 0x5CD020, 0.5F);
        p.sprite(Tex.GLOW, at, 0.25F * (float) grow, 0, 0xFFFFC8, 0.9F);
    }

    // ---- vines around a creature

    static void vines(int entityId, int life) {
        Fx.add(life, (p, age, t) -> {
            Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(entityId);
            if (entity == null) return;
            Vec3 at = entity.getPosition(p.partial);
            float grow = Fx.easeOut(age / 12), end = Math.clamp((life - age) / 8, 0F, 1F);
            double squeeze = 1 - 0.13 * Math.max(0, Math.sin(age * Math.PI / 5));
            double wide = entity.getBbWidth() * 0.62 * squeeze + 0.1, tall = entity.getBbHeight() * 0.95 + 0.15, thick = (0.07 + 0.045 * Math.min(entity.getBbHeight(), 6)) * end;
            for (int k = 0; k < 3; k++) {
                int n = 26;
                Vec3[] spine = new Vec3[n];
                double[] radius = new double[n];
                double way = k == 2 ? -1 : 1, phase = k * 2.1;
                for (int i = 0; i < n; i++) {
                    double s = i / (n - 1.0) * grow, a = phase + way * s * (8.5 - k);
                    // it comes out of the ground a little further away and closes in
                    double r = wide * (1 + 0.9 * Math.pow(1 - Math.min(1, s * 4), 2)) * (1 - 0.12 * s);
                    spine[i] = at.add(Math.cos(a) * r, -0.25 + s * (tall + 0.25), Math.sin(a) * r);
                    radius[i] = thick * (1.15 - 0.95 * i / (n - 1.0)) + 0.008;
                }
                stem(p, spine, radius, 6, DARK, k == 1 ? 0x6CA82C : GREEN, thick * 2.4);
                for (int i = 4 + k; i < n; i += 5) {
                    Vec3 out = spine[i].subtract(at).multiply(1, 0, 1).normalize();
                    leafBlade(p, Tex.LEAF, spine[i], out.add(0, 0.5, 0).normalize(), UP, thick * 3.6, thick * 1.3, -0.5, GREEN, LIGHT);
                }
            }
            p.sprite(Tex.GLOW, at.add(0, tall * 0.5, 0), (float) (wide + tall) * 0.7F, 0, 0x4CC020, 0.16F * end);
            if (age < 8 && !Minecraft.getInstance().isPaused() && Fx.RANDOM.nextFloat() < 0.5F) leaf(at.add(Fx.randomDirection().multiply(wide, 0, wide)), new Vec3(0, 0.16, 0).add(Fx.randomDirection().scale(0.06)), 20, 0.12F, false);
        });
    }

    // ---- flower of life

    static void bloom(Painter p, Vec3 at, float size, float age, int life) {
        float open = Fx.easeOut((age - 2) / 16) * Math.clamp((life - age) / 12, 0F, 1F), grow = Fx.easeOut(age / 9) * Math.clamp((life - age) / 9, 0F, 1F);
        double breathe = Math.sin(age * 0.09) * 0.05;
        // whoever stands inside must be able to look over the petals
        double inside = Math.clamp((3 - p.camera.distanceTo(at.add(0, 1.6, 0))) / 1.5, 0.0, 1.0), low = 1 - 0.75 * inside;
        Fx.drawSigil(p, Tex.SIGIL_PLANT, School.PLANT, at.add(0, 0.05, 0), UP, size * grow, age * 0.6F, 0.75F * grow);
        ring(p, Tex.LEAF, at, 9, 0.2, size * 0.92 * grow, size * 0.2, 0.05 + (1 - open) * 1.1, 0.12, DARK, LIGHT);
        ring(p, Tex.PETAL, at.add(0, 0.05, 0), 11, 0, size * 0.8 * grow, size * 0.23, 0.16 * low + (1 - open) * 1.2 + breathe, 0.3 * low, CRIMSON, 0xFF9CC4);
        ring(p, Tex.PETAL, at.add(0, 0.1, 0), 9, 0.35, size * 0.58 * grow, size * 0.18, 0.42 * low + (1 - open) * low + breathe, 0.4 * low, 0xD83C78, 0xFFC8E0);
        ring(p, Tex.PETAL, at.add(0, 0.14, 0), 7, 0.1, size * 0.36 * grow * (1 - 0.3 * inside), size * 0.12, 0.72 * low + (1 - open) * 0.7 * low + breathe, 0.4 * low, ROSE, PALE);
        // stamens with a light on every tip
        for (int i = 0; i < 14; i++) {
            double a = i * 2.4, r = (0.3 + 0.09 * i) * open, sway = Math.sin(age * 0.12 + i) * 0.08;
            Vec3 root = at.add(Math.cos(a) * r * 0.5, 0.05, Math.sin(a) * r * 0.5), tip = at.add(Math.cos(a) * (r + sway), (0.75 + 0.25 * Math.sin(i * 1.7)) * grow * low, Math.sin(a) * (r + sway));
            p.beam(root, tip, 0.03F, 0.025F, 0xFFE88C, grow, grow);
            p.sprite(Tex.GLOW, tip, 0.17F * grow, 0, GOLD, 0.95F);
            p.sprite(Tex.GLOW, tip, 0.07F * grow, 0, 0xFFFFF0, 1);
        }
        float pulse = (age + 8) % 20 / 20;
        p.disc(Tex.RING, at.add(0, 0.25 + pulse * 0.4, 0), UP, size * (0.2F + 0.85F * pulse), age * 0.02F, 0xC8FF7C, (1 - pulse) * 0.7F * open);
        p.disc(Tex.GLOW, at.add(0, 0.2, 0), UP, size * 0.9F * grow, 0, 0xFFC85C, 0.25F * open);
    }

    private static void ring(Painter p, Tex tex, Vec3 at, int count, double turn, double length, double width, double raise, double bend, int from, int to) {
        for (int i = 0; i < count; i++) {
            double a = turn + i * Math.PI * 2 / count;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            leafBlade(p, tex, at, out.scale(Math.cos(raise)).add(UP.scale(Math.sin(raise))), UP.scale(Math.cos(raise)).subtract(out.scale(Math.sin(raise))), length, width, bend, from, to);
        }
    }

    static void tickBloom(SpellEntity spell, Vec3 at) {
        if (spell.tickCount < 6 || spell.tickCount > spell.life() - 14) return;
        for (int i = 0; i < 3; i++) {
            double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = spell.size() * Math.sqrt(Fx.RANDOM.nextFloat());
            Vec3 from = at.add(Math.cos(a) * r, 0.3, Math.sin(a) * r);
            Fx.spark(from, new Vec3(Math.sin(a) * 0.02, 0.05 + Fx.RANDOM.nextFloat() * 0.06, -Math.cos(a) * 0.02), 24, 0.035F, i == 0 ? 0xFFE27A : 0xB4FF6C, 0);
        }
        if (spell.tickCount % 3 == 0) {
            double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = spell.size() * 0.8;
            leaf(at.add(Math.cos(a) * r, 0.5, Math.sin(a) * r), new Vec3(-Math.sin(a) * 0.14, 0.12, Math.cos(a) * 0.14), 30, 0.13F, true);
        }
    }

    // ---- devourer

    /** Where the head is and how much it opens the jaws. */
    private record Head(Vec3 hinge, Vec3 forward, double open) {
    }

    private static Head head(SpellEntity spell, Vec3 at, float age, float partial) {
        double grow = Fx.easeOut((age - 6) / 20) * Math.clamp((spell.life() - age) / 14, 0F, 1F);
        double turn = age * 0.045 + spell.getId();
        Vec3 look = new Vec3(Math.cos(turn), 0, Math.sin(turn));
        Entity prey = spell.prey();
        Vec3 aim = at.add(look.scale(4));
        if (prey != null) {
            aim = prey.getPosition(partial).add(0, prey.getBbHeight() * 0.5, 0);
            Vec3 flat = aim.subtract(at).multiply(1, 0, 1);
            if (flat.lengthSqr() > 0.05) look = flat.normalize();
        }
        Vec3 rest = at.add(look.scale(0.7)).add(Math.sin(age * 0.11) * 0.35, 5.4 + Math.sin(age * 0.17) * 0.25, Math.cos(age * 0.13) * 0.35);
        double open = 0.42 + 0.14 * Math.sin(age * 0.35), lunge = 0, back = 0;
        boolean last = false;
        for (int i = 0; i < SpellEntity.BITES.length; i++) {
            double k = age - SpellEntity.BITES[i];
            if (k < 0 || k > SpellEntity.BITE_TIME + 16) continue;
            last = i == SpellEntity.BITES.length - 1;
            double hit = SpellEntity.BITE_TIME, wind = Math.clamp(k / (hit - 4), 0, 1), go = Math.clamp((k - hit + 4) / 4, 0, 1), rest2 = Math.clamp((k - hit - 3) / 12, 0, 1);
            back = Math.sin(wind * Math.PI / 2) * (1 - go);
            lunge = go * go * (1 - rest2 * rest2 * (3 - 2 * rest2));
            open = k < hit ? 0.42 + 0.85 * wind : k < hit + 3 ? Math.max(0, 1.27 * (1 - (k - hit + 1) / 2)) : 0.12 + 0.12 * Math.abs(Math.sin((k - hit) * 0.9));
        }
        if (last) {     // the last bite falls straight down on the middle
            aim = at.add(look.scale(0.4)).add(0, 0.8, 0);
            rest = rest.add(0, back * 1.6, 0);
        } else rest = rest.subtract(look.scale(back * 1.3)).add(0, back * 0.6, 0);
        Vec3 forward = aim.subtract(rest).normalize().lerp(look.add(0, -0.12, 0), last ? 0 : prey == null ? 1 : 0.35 * (1 - Math.max(back, lunge))).normalize();
        Vec3 hinge = rest.lerp(aim.subtract(forward.scale(2.6)), lunge);
        return new Head(at.add(hinge.subtract(at).scale(grow)).subtract(0, (1 - grow) * 1.5, 0), forward, open);
    }

    static void devourer(Painter p, SpellEntity spell, Vec3 at, float age) {
        int life = spell.life();
        float grow = Fx.easeOut(age / 16) * Math.clamp((life - age) / 14, 0F, 1F), size = spell.size();
        Fx.drawSigil(p, Tex.SIGIL_PLANT, School.PLANT, at.add(0, 0.06, 0), UP, size * 1.1F * grow, age, 0.85F * grow);
        ring(p, Tex.LEAF, at, 9, 0.3, 4.4 * grow, 1.15, 0.28 + (1 - grow), -0.35, DARK, 0x6CB82C);
        ring(p, Tex.LEAF, at, 7, 0, 3 * grow, 0.9, 0.75 + (1 - grow) * 0.6, -0.7, 0x2C7418, LIGHT);

        Head head = head(spell, at, age, p.partial);
        // stem: leans back from the head and bends towards it
        int n = 18;
        Vec3[] spine = new Vec3[n];
        double[] radius = new double[n];
        Vec3 flat = head.forward.multiply(1, 0, 1), mid = at.add(0, head.hinge.y - at.y, 0).lerp(head.hinge, 0.35).subtract(flat.scale(1.5)).add(0, 0.5 * grow, 0);
        for (int i = 0; i < n; i++) {
            double t = i / (n - 1.0), s = 1 - t;
            spine[i] = at.subtract(0, 0.3, 0).scale(s * s).add(mid.scale(2 * s * t)).add(head.hinge.scale(t * t));
            radius[i] = (0.95 - 0.4 * Math.sin(t * Math.PI * 0.5) + 0.04 * Math.sin(age * 0.4 - i * 0.9)) * grow + 0.02;
        }
        stem(p, spine, radius, 10, 0x2A5E1A, 0x58A02C, 0.55 * grow);
        jaws(p, head, grow * 1.4F, age);

        // tentacles around it
        for (int k = 0; k < 7; k++) {
            double a = k * Math.PI * 2 / 7 + 0.4, r = 3.3 + k % 3 * 0.9;
            double g = Fx.easeOut((age - 4 - k * 1.5F) / 14) * Math.clamp((life - age - k) / 12, 0F, 1F);
            if (g <= 0.02) continue;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), round = new Vec3(-out.z, 0, out.x), root = at.add(out.scale(r)).subtract(0, 0.2, 0);
            int m = 16;
            Vec3[] arm = new Vec3[m];
            double[] thick = new double[m];
            Vec3 now = root;
            for (int i = 0; i < m; i++) {
                double t = i / (m - 1.0);
                arm[i] = now;
                thick[i] = (0.27 * (1 - t) + 0.025) * g;
                double lean = 0.25 + t * (1.6 + 0.7 * Math.sin(age * 0.13 + k * 1.3)), swing = Math.sin(age * 0.19 + k * 2 - t * 3) * 0.7 * t;
                now = now.add(UP.scale(Math.cos(lean)).add(out.scale(Math.sin(lean) * (k % 2 == 0 ? 1 : -0.7))).add(round.scale(swing)).normalize().scale((3.1 + k % 2) * g / m));
            }
            stem(p, arm, thick, 6, DARK, 0x7CBC34, 0.34 * g);
            leafBlade(p, Tex.LEAF, arm[6], round.add(0, 0.6, 0).normalize(), UP, 0.8 * g, 0.26 * g, -0.4, GREEN, LIGHT);
            leafBlade(p, Tex.LEAF, arm[9], round.scale(-1).add(0, 0.5, 0).normalize(), UP, 0.65 * g, 0.22 * g, -0.4, GREEN, LIGHT);
        }
    }

    private static void jaws(Painter p, Head head, float grow, float age) {
        Vec3 f = head.forward, r = Math.abs(f.y) > 0.97 ? new Vec3(1, 0, 0) : f.cross(UP).normalize(), u = r.cross(f);
        double length = 1.45 * grow, wide = 1.3 * grow;
        // collar of petals behind the head
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10;
            Vec3 out = r.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
            leafBlade(p, Tex.PETAL, head.hinge.add(f.scale(0.2)), out.scale(0.95).subtract(f.scale(0.22 + 0.06 * Math.sin(age * 0.2 + i))).normalize(), f, 1.95 * grow, 0.55 * grow, -0.5, CRIMSON, 0xFF8CBC);
        }
        for (int jaw = 0; jaw < 2; jaw++) {
            boolean upper = jaw == 0;
            double a = head.open * (upper ? 0.75 : -0.6), high = (upper ? 0.95 : 0.6) * grow;
            Vec3 fj = f.scale(Math.cos(a)).add(u.scale(Math.sin(a))), uj = u.scale(Math.cos(a)).subtract(f.scale(Math.sin(a))).scale(upper ? 1 : -1);
            Vec3 centre = head.hinge.add(fj.scale(length * 0.93));
            dome(p, Tex.BARK, centre, fj, r, uj, length, wide, high, upper ? 0x4C9426 : 0x6CA83C, 0x2C6A1C, true);
            dome(p, Tex.FLESH, centre, fj, r, uj, length * 0.93, wide * 0.93, high * 0.86, 0x6A0C2C, 0xF0608C, false);
            int teeth = 15;
            Vec3 lipBefore = null;
            for (int i = 0; i <= 28; i++) {     // lip
                double b = -2.75 + 5.5 * i / 28;
                Vec3 at = centre.add(fj.scale(Math.cos(b) * length * 0.985)).add(r.scale(Math.sin(b) * wide * 0.985));
                if (lipBefore != null) {
                    Vec3 up = uj.scale(0.1 * grow), out = at.subtract(centre).normalize().scale(0.1 * grow);
                    int c = opaque(0xD83C5C, 1), d = opaque(0x9C1C40, 1);
                    p.face(Tex.FLESH, lipBefore.add(up), at.add(up), at.add(out), lipBefore.add(out), 0, 0, 0.25F, 0.25F, c, c, c, c);
                    p.face(Tex.FLESH, lipBefore.add(out), at.add(out), at.subtract(up), lipBefore.subtract(up), 0, 0, 0.25F, 0.25F, c, c, d, d);
                }
                lipBefore = at;
            }
            for (int i = 0; i < teeth; i++) {
                double b = -2.3 + 4.6 * (i + (upper ? 0 : 0.5)) / (teeth - 1);
                Vec3 out = fj.scale(Math.cos(b)).add(r.scale(Math.sin(b)));
                Vec3 at = centre.add(fj.scale(Math.cos(b) * length * 0.96)).add(r.scale(Math.sin(b) * wide * 0.96));
                double tall = (0.42 + 0.22 * Math.cos(b) + (i % 3 == 1 ? 0.14 : 0)) * grow;
                spike(p, at, uj.scale(-1).add(out.scale(0.18)).normalize(), tall, 0.095 * grow, 0xE8D8A8, 0xFFFFF0);
            }
            if (!upper) {       // tongue
                Vec3[] spine = new Vec3[9];
                double[] radius = new double[9];
                for (int i = 0; i < 9; i++) {
                    double t = i / 8.0;
                    spine[i] = head.hinge.add(fj.scale((0.35 + t * 2.5) * grow)).add(uj.scale(-(0.05 + 0.35 * Math.sin(t * 3)) * grow * (0.4 + head.open))).add(r.scale(Math.sin(age * 0.4 - t * 4) * 0.35 * t * grow));
                    radius[i] = 0.2 * grow * (1 - t * 0.85);
                }
                stem(p, spine, radius, 6, 0xA01848, 0xFF6C9C, 0);
                p.sprite(Tex.GLOW, head.hinge.add(fj.scale(length)), 1.1F * grow, 0, 0xFFB43C, 0.35F * (float) Math.min(1, head.open));
            } else for (int side = -1; side <= 1; side += 2)
                for (int k = 0; k < 3; k++) {   // burning spots instead of eyes
                    double ro = 0.62, ph = side * (0.75 + k * 0.42), s = (0.2 - k * 0.045) * grow;
                    Vec3 at = centre.add(fj.scale(Math.cos(ph) * length * ro)).add(r.scale(Math.sin(ph) * wide * ro)).add(uj.scale(high * (Math.sqrt(1 - ro * ro) + 0.08)));
                    p.sprite(Tex.GLOW, at, (float) s * 3, 0, 0xC8FF2C, 0.7F);
                    p.sprite(Tex.GLOW, at, (float) s * 1.3F, 0, 0xFFFFC8, 1);
                }
        }
        for (int i = 0; i < 3; i++) leafBlade(p, Tex.LEAF, head.hinge.add(u.scale(0.45 * grow)), u.scale(0.9).subtract(f.scale(0.4)).add(r.scale((i - 1) * 0.7)).normalize(), f, 1.3 * grow, 0.36 * grow, -0.7, GREEN, LIGHT);
    }

    /** Half an ellipsoid, open below. */
    private static void dome(Painter p, Tex tex, Vec3 centre, Vec3 f, Vec3 r, Vec3 u, double length, double wide, double high, int top, int rim, boolean spots) {
        int rows = 5, columns = 16;
        Vec3[] last = null;
        int[] lastColor = null;
        for (int i = 0; i <= rows; i++) {
            double e = i * Math.PI / 2 / rows, out = Math.sin(e), up = Math.cos(e);
            Vec3[] ring = new Vec3[columns + 1];
            int[] colors = new int[columns + 1];
            for (int j = 0; j <= columns; j++) {
                double a = j * Math.PI * 2 / columns;
                Vec3 d = f.scale(Math.cos(a) * out * length).add(r.scale(Math.sin(a) * out * wide)).add(u.scale(up * high));
                ring[j] = centre.add(d);
                int color = Painter.mix(top, rim, i / (float) rows);
                if (spots && (i * 5 + j % columns * 3) % 7 == 0 && i > 0 && i < rows) color = 0xB03468;
                colors[j] = opaque(color, spots ? 0.82 + 0.2 * d.normalize().y : 0.95);
            }
            if (last != null) for (int j = 0; j < columns; j++) {
                float a = j % 4 / 4F, v = i % 4 / 4F;
                p.face(tex, last[j], last[j + 1], ring[j + 1], ring[j], a, v, a + 0.25F, v + 0.25F, lastColor[j], lastColor[j + 1], colors[j + 1], colors[j]);
            }
            last = ring;
            lastColor = colors;
        }
    }

    static void tickDevourer(SpellEntity spell, Vec3 at) {
        int age = spell.tickCount, life = spell.life();
        if (age < 18) {
            for (int i = 0; i < 5; i++) {
                double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = 0.6 + Fx.RANDOM.nextFloat() * 3.5;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                leaf(at.add(out.scale(r)), out.scale(0.08).add(0, 0.25 + Fx.RANDOM.nextFloat() * 0.2, 0), 28, 0.16F, i == 0);
                Fx.puff(at.add(out.scale(r)), out.scale(0.05).add(0, 0.08, 0), 20, 0.4F, 1.1F, 0x8C7048, 0x4C3820, 0.45F, 0);
            }
            Fx.shake(at, 0.9F, 34);
        }
        if (age > life - 14) return;
        for (int i = 0; i < 3; i++) {
            double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = spell.size() * (0.7 + 0.35 * Fx.RANDOM.nextFloat());
            leaf(at.add(Math.cos(a) * r, 0.2 + Fx.RANDOM.nextFloat(), Math.sin(a) * r), new Vec3(-Math.sin(a) * 0.2, 0.05, Math.cos(a) * 0.2), 22, 0.12F, i == 0);
        }
        Head head = head(spell, at, age, 1);
        if (age % 2 == 0) {
            Vec3 mouth = head.hinge.add(head.forward.scale(2)).subtract(0, 0.4, 0);
            int color = 0xB4F03C;
            Fx.add(20, (p, old, t) -> p.beam(mouth.add(0, -0.03 * old * old, 0), mouth.add(0, -0.03 * old * old - 0.18, 0), 0.02F, 0.06F, color, 0.5F, 0.9F * Fx.fade(t)));
        }
        for (int bite : SpellEntity.BITES) if (age == bite + SpellEntity.BITE_TIME) {
            Vec3 mouth = head.hinge.add(head.forward.scale(1.8));
            for (int i = 0; i < 14; i++) leaf(mouth, Fx.randomDirection().scale(0.22), 20, 0.15F, i % 2 == 0);
            Fx.shake(at, 1.4F, 34);
        }
    }
}
