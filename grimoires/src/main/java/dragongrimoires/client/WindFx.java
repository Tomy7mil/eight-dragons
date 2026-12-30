package dragongrimoires.client;

import dragongrimoires.School;
import dragongrimoires.client.Painter.Tex;
import dragongrimoires.entity.SpellEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Shapes of the wind spells: curls, feathers, funnels, the column of air and the great roc. */
final class WindFx {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int AIR = 0xBDEFF2, PALE = 0xF2FFFF;

    private WindFx() {
    }

    // ---- small things

    /** A curl of air that rolls while it moves. */
    static void curl(Vec3 at, Vec3 motion, int life, float from, float to, float alpha) {
        float roll = Fx.RANDOM.nextFloat() * Mth.TWO_PI, spin = 0.22F + Fx.RANDOM.nextFloat() * 0.2F;
        int color = Painter.mix(AIR, 0xFFFFFF, Fx.RANDOM.nextFloat());
        Fx.add(life, (p, age, t) -> {
            double way = (1 - Math.pow(0.93, age)) / 0.07;
            p.sprite(Tex.CURL, at.add(motion.scale(way)), Mth.lerp(Fx.easeOut(t), from, to), roll + spin * age, color, alpha * Math.min(1, age / 2) * Fx.fade(t));
        });
    }

    /** A feather that is thrown and then rocks down slowly. */
    static void feather(Vec3 at, Vec3 motion, int life, float size) {
        float turn = Fx.RANDOM.nextFloat() * Mth.TWO_PI, rock = 0.18F + Fx.RANDOM.nextFloat() * 0.12F;
        int root = Fx.RANDOM.nextInt(4) == 0 ? 0xF4D888 : 0xFFFFFF, tip = Painter.mix(0x7CCCD8, 0xE4FFFF, Fx.RANDOM.nextFloat());
        Fx.add(life, (p, age, t) -> {
            double way = (1 - Math.pow(0.86, age)) / 0.14, swing = Math.sin(age * rock + turn);
            Vec3 pos = at.add(motion.scale(way)).add(Math.cos(turn) * swing * 0.18, -0.03 * Math.max(0, age - 5), Math.sin(turn) * swing * 0.18);
            Vec3 along = new Vec3(Math.cos(turn + age * 0.06), swing * 0.5, Math.sin(turn + age * 0.06)).normalize();
            float s = size * Math.clamp((1 - t) * 5, 0F, 1F);
            plume(p, pos.subtract(along.scale(s)), along.scale(2 * s), new Vec3(-along.z, swing * 0.6, along.x).normalize(), s * 0.33F, root, tip);
        });
    }

    /** One feather: it starts at root and goes along; its vane opens to both sides. */
    static void plume(Painter p, Vec3 root, Vec3 along, Vec3 across, float width, int rgbRoot, int rgbTip) {
        Vec3 w = across.scale(width), end = root.add(along);
        int a = Painter.argb(rgbRoot, 1), b = Painter.argb(rgbTip, 1);
        p.face(Tex.PLUME, root.subtract(w), root.add(w), end.add(w), end.subtract(w), 0, 0, 1, 1, a, a, b, b);
    }

    private static Entity entity(int id) {
        return Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(id);
    }

    private static boolean ownEyes(Entity entity) {
        return entity == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    /** A funnel of streams of air. {@code foot} and {@code mouth}: its radius below and above. */
    static void funnel(Painter p, Vec3 at, double height, double foot, double mouth, double curve, double sway, float age, float spin, int rgb, float alpha) {
        int rings = 14, sides = 18;
        Vec3[][] points = new Vec3[rings + 1][sides + 1];
        int[] colors = new int[rings + 1];
        for (int i = 0; i <= rings; i++) {
            double t = i / (double) rings, r = foot + (mouth - foot) * Math.pow(t, curve);
            Vec3 middle = at.add(Math.sin(age * 0.11 + t * 3.1) * sway * t, t * height, Math.cos(age * 0.09 + t * 2.6) * sway * t);
            for (int j = 0; j <= sides; j++) {
                double a = j * Math.PI * 2 / sides;
                points[i][j] = middle.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            }
            colors[i] = Painter.argb(rgb, (float) (alpha * Math.min(1, (1 - t) * 4) * Math.min(1, 0.45 + t * 5)));
        }
        for (int i = 0; i < rings; i++)
            for (int j = 0; j < sides; j++) {
                float u = j / (float) sides - age * spin + i * 0.05F, v = 1 - i * 0.11F - age * spin * 0.6F;
                p.face(Tex.WIND, points[i][j], points[i][j + 1], points[i + 1][j + 1], points[i + 1][j], u, v, u + 1F / sides, v - 0.11F, colors[i], colors[i], colors[i + 1], colors[i + 1]);
            }
    }

    // ---- mantle

    /** Ribbons of wind and three feathers that turn around somebody. */
    static void mantle(int id, float size, int life) {
        Fx.add(life, (p, age, t) -> {
            Entity entity = entity(id);
            if (entity == null) return;
            float open = Fx.easeOut(age / 8) * Math.clamp((life - age) / 12, 0F, 1F);
            boolean own = ownEyes(entity);
            Vec3 at = entity.getPosition(p.partial);
            double tall = entity.getBbHeight();
            for (int ribbon = 0; ribbon < 4; ribbon++) {
                Vec3 last = null;
                for (int i = 0; i <= 12; i++) {
                    double k = i / 12.0, a = age * (0.24 + ribbon * 0.03) + ribbon * Math.PI / 2 + k * 3.2, up = tall * (0.05 + (ribbon % 2 == 0 ? k : 1 - k) * (own ? 0.35 : 0.95));
                    double r = size * (0.8 + 0.25 * Math.sin(k * Math.PI)) * open;
                    Vec3 now = at.add(Math.cos(a) * r, up, Math.sin(a) * r);
                    if (last != null) {
                        float fade = (float) Math.sin(k * Math.PI) * 0.75F * open;
                        p.beam(last, now, 0.13F, 0.13F, ribbon % 2 == 0 ? AIR : 0xFFFFFF, fade, fade);
                    }
                    last = now;
                }
            }
            for (int i = 0; i < 5 && !own; i++) {
                double a = age * 0.17 + i * Math.PI * 0.4, r = size * 1.1 * open;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), round = new Vec3(-out.z, 0.35 * Math.sin(age * 0.2 + i), out.x).normalize();
                plume(p, at.add(out.scale(r)).add(0, tall * (0.35 + 0.25 * Math.sin(age * 0.09 + i * 1.9)), 0), round.scale(-0.62 * open), out.scale(0.5).add(UP).normalize(), 0.13F, i == 0 ? 0xF4D888 : 0xFFFFFF, 0x9CE0E8);
            }
            p.disc(Tex.SIGIL_WIND, at.add(0, 0.06, 0), UP, size * 1.25F * open, age * 0.05F, School.WIND.color, 0.5F * open);
            if (!Minecraft.getInstance().isPaused() && Fx.RANDOM.nextFloat() < (own ? 0.08F : 0.3F)) {
                double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI;
                curl(at.add(Math.cos(a) * size, Fx.RANDOM.nextFloat() * 0.4, Math.sin(a) * size), new Vec3(-Math.sin(a) * 0.08, 0.04, Math.cos(a) * 0.08), 12, 0.1F, 0.25F, 0.6F);
            }
        });
    }

    // ---- skyfall

    static void tickUpdraft(SpellEntity spell, Vec3 at) {
        float size = spell.size();
        if (spell.tickCount < SpellEntity.DROP) {
            for (int i = 0; i < 6; i++) {
                double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = size * Math.sqrt(Fx.RANDOM.nextFloat());
                Vec3 round = new Vec3(-Math.sin(a), 0, Math.cos(a));
                curl(at.add(Math.cos(a) * r, 0.1 + Fx.RANDOM.nextFloat() * 2, Math.sin(a) * r), round.scale(0.12).add(0, 0.35 + Fx.RANDOM.nextFloat() * 0.25, 0), 18, 0.18F, 0.45F, 0.65F);
                if (i == 0) feather(at.add(Math.cos(a) * r, 0.3, Math.sin(a) * r), round.scale(0.2).add(0, 0.9 + Fx.RANDOM.nextFloat() * 0.4, 0), 34, 0.24F);
            }
        } else if (spell.tickCount < SpellEntity.CRASH) for (int i = 0; i < 14; i++) {
            double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = size * Math.sqrt(Fx.RANDOM.nextFloat());
            Fx.spark(at.add(Math.cos(a) * r, 8 + Fx.RANDOM.nextFloat() * 3, Math.sin(a) * r), new Vec3(0, -1.5, 0), 7, 0.1F, i % 2 == 0 ? 0xFFFFFF : AIR, 0);
        }
    }

    static void updraft(Painter p, SpellEntity spell, Vec3 at, float age) {
        float size = spell.size(), in = Fx.easeOut(age / 8), out = Math.clamp((spell.life() - age) / 14, 0F, 1F), drop = Math.clamp((age - SpellEntity.DROP) / (SpellEntity.CRASH - SpellEntity.DROP), 0F, 1F);
        Fx.drawSigil(p, Tex.SIGIL_WIND, School.WIND, at.add(0, 0.07, 0), UP, size * 1.1F * in, age * 1.6F, out);
        float tall = 10 * in * (1 - 0.92F * drop), thin = (1 - drop) * in;
        if (thin > 0.02F) for (int layer = 0; layer < 3; layer++)
            funnel(p, at, tall, size * (1 - layer * 0.28), size * (1.12 - layer * 0.26), 1, 0.25, age, 0.03F + layer * 0.018F, layer == 1 ? 0xFFFFFF : AIR, 0.62F * thin);
        // the lid of cloud that comes down
        if (age > SpellEntity.DROP - 8 && age < SpellEntity.CRASH + 1) {
            float show = Math.clamp((age - SpellEntity.DROP + 8) / 8, 0F, 1F);
            Vec3 lid = at.add(0, 9.6 - 9.4 * drop * drop, 0);
            p.disc(Tex.RING, lid, UP, size * 1.25F * show, age * 0.2F, 0xFFFFFF, 0.9F * show);
            p.disc(Tex.PUFF, lid.add(0, 0.1, 0), UP, size * 1.2F * show, -age * 0.12F, 0xE4FAFC, 0.7F * show);
        }
    }

    static void downburst(Vec3 at, float size, int life) {
        Fx.shockwave(School.WIND, at, size * 1.5F, life);
        Fx.impact(School.WIND, at.add(0, 0.4, 0), size * 0.55F, life);
        Fx.ring(at.add(0, 0.5, 0), UP, size * 1.1F, life / 2, 0xFFFFFF);
        for (int i = 0; i < 12; i++) feather(at.add(0, 0.5, 0), Fx.randomDirection().multiply(0.45, 0, 0.45).add(0, 0.25 + Fx.RANDOM.nextFloat() * 0.4, 0), 40 + Fx.RANDOM.nextInt(16), 0.26F);
        Fx.shake(at, 2.2F, 32);
    }

    // ---- the great roc

    static void tickRoc(SpellEntity spell, Vec3 at) {
        float age = spell.tickCount;
        Vec3 bird = spell.bird(age, 1), before = spell.bird(age - 1, 1), speed = bird.subtract(before);
        curl(bird.add(Fx.randomDirection().scale(2.2)), speed.scale(-0.08), 16, 0.3F, 0.7F, 0.55F);
        if (spell.tickCount % 3 == 0) feather(bird.add(Fx.randomDirection().scale(1.5)), speed.scale(0.15), 46, 0.3F);
        float storm = age - SpellEntity.STORM;
        if (storm > 0 && storm < 44) for (int i = 0; i < 5; i++) {
            double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, up = Fx.RANDOM.nextFloat(), r = 1.2 + 5 * up * up;
            curl(at.add(Math.cos(a) * r, up * 11, Math.sin(a) * r), new Vec3(-Math.sin(a) * 0.3, 0.12, Math.cos(a) * 0.3), 14, 0.3F, 0.7F, 0.6F);
            if (i == 0) feather(at.add(Math.cos(a) * 2, 0.4, Math.sin(a) * 2), new Vec3(-Math.sin(a) * 0.4, 0.7, Math.cos(a) * 0.4), 40, 0.28F);
        }
    }

    static void roc(Painter p, SpellEntity spell, Vec3 at, float age) {
        float in = Fx.easeOut(age / 14), end = Math.clamp((spell.life() - age) / 16, 0F, 1F), storm = age - SpellEntity.STORM;
        Fx.drawSigil(p, Tex.SIGIL_WIND, School.WIND, at.add(0, 0.07, 0), UP, 6.5F * in, age, 0.85F * end);
        if (storm > 0) {
            float grow = Fx.easeOut(storm / 12) * Math.clamp((50 - storm) / 10, 0F, 1F);
            if (grow > 0.02F) for (int layer = 0; layer < 4; layer++)
                funnel(p, at, 12 * (0.3 + 0.7 * grow), (0.9 - layer * 0.18) * grow, (6 - layer * 1.25) * grow, 1.7, 1.1, age, 0.028F + layer * 0.013F, layer % 2 == 0 ? AIR : 0xFFFFFF, 0.75F * grow);
        }
        // how it flies: where it goes, and how much it leans to the side in the turns
        Vec3 now = spell.bird(age, p.partial), next = spell.bird(age + 1.5F, p.partial), after = spell.bird(age + 3, p.partial);
        Vec3 f = next.subtract(now);
        if (f.lengthSqr() < 1.0E-4) f = new Vec3(0, 0, 1);
        double speed = f.length() / 1.5;
        f = f.normalize();
        Vec3 r = f.cross(UP);
        r = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
        double lean = Math.clamp(after.subtract(next).normalize().subtract(f).dot(r) * 3, -0.9, 0.9);
        Vec3 u = r.cross(f).add(r.scale(lean)).normalize();
        r = f.cross(u).normalize();
        double dive = Math.clamp(-f.y * 1.4, 0, 1);
        bird(p, now, f, r, u, age, (float) dive, 1.7F * in, storm > 0 ? end : 1);
        // the wind that its wings leave behind
        for (int side = -1; side <= 1; side += 2) {
            Vec3 last = null;
            for (int i = 0; i < 9; i++) {
                float back = age - i * 1.1F;
                if (back < 1) break;
                Vec3 was = spell.bird(back, p.partial), tip = was.add(r.scale(side * (6 - dive * 3.8))).add(u.scale(0.6));
                if (last != null) p.beam(last, tip, 0.2F * (1 - i / 9F), 0.2F * (1 - (i + 1) / 9F), 0xFFFFFF, (float) Math.min(0.7, speed) * (1 - i / 9F), (float) Math.min(0.7, speed) * (1 - (i + 1) / 9F));
                last = tip;
            }
        }
    }

    /** Every feather of it. f, r and u: its front, right and top. */
    private static void bird(Painter p, Vec3 at, Vec3 f, Vec3 r, Vec3 u, float age, float dive, float s, float alpha) {
        if (alpha < 0.05F) return;
        s *= 0.4F + 0.6F * alpha;
        float beat = Mth.sin(age * 0.33F) * (1 - dive);
        // body: rings of feathers that overlap like tiles, thin at the neck and the tail
        double[] far = {1.75, 1.35, 0.9, 0.4, -0.1, -0.6, -1.1, -1.55}, wide = {0.26, 0.36, 0.5, 0.62, 0.64, 0.56, 0.42, 0.26};
        for (int ring = far.length - 1; ring >= 0; ring--) {
            int n = 10;
            for (int i = 0; i < n; i++) {
                double a = (i + (ring % 2) * 0.5) * Math.PI * 2 / n;
                Vec3 out = r.scale(Math.cos(a)).add(u.scale(Math.sin(a) * 0.92)), side = r.scale(-Math.sin(a)).add(u.scale(Math.cos(a)));
                boolean belly = Math.sin(a) < -0.3;
                plume(p, at.add(f.scale(far[ring] * s)).add(out.scale(wide[ring] * s)), f.scale(-0.85).add(out.scale(0.1)).scale(s), side, 0.26F * s, belly ? 0xFFFFFF : ring < 2 ? 0xF6E2A4 : 0xDDF4F4, belly ? 0xE4F4F0 : 0x74BCC8);
            }
        }
        // head: crest, eyes and a hooked beak of gold
        Vec3 head = at.add(f.scale(2.05 * s)).add(u.scale(0.22 * s));
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            Vec3 out = r.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
            plume(p, head.add(f.scale(0.38 * s)).add(out.scale(0.12 * s)), f.scale(-0.9).add(out.scale(0.28)).scale(s), r.scale(-Math.sin(a)).add(u.scale(Math.cos(a))), 0.2F * s, 0xFFFFFF, 0xE8F8F6);
        }
        for (int i = -2; i <= 2; i++)
            plume(p, head.add(u.scale(0.2 * s)), f.scale(-1.05 + Math.abs(i) * 0.12).add(u.scale(0.62 - Math.abs(i) * 0.12)).add(r.scale(i * 0.16)).scale(s), r, 0.12F * s, 0xF4D070, 0xD8982C);
        Vec3 bill = head.add(f.scale(0.34 * s));
        p.face(Tex.GEM, bill.add(r.scale(0.17 * s)), bill.add(u.scale(0.2 * s)), bill.add(f.scale(0.72 * s)).subtract(u.scale(0.2 * s)), bill.add(f.scale(0.3 * s)), 0, 0, 1, 1, 0xFFF0B83C, 0xFFFFD870, 0xFF9C6418, 0xFFD89A2C);
        p.face(Tex.GEM, bill.subtract(r.scale(0.17 * s)), bill.add(u.scale(0.2 * s)), bill.add(f.scale(0.72 * s)).subtract(u.scale(0.2 * s)), bill.add(f.scale(0.3 * s)), 0, 0, 1, 1, 0xFFF0B83C, 0xFFFFD870, 0xFF9C6418, 0xFFD89A2C);
        p.face(Tex.GEM, bill.add(r.scale(0.15 * s)), bill.subtract(r.scale(0.15 * s)), bill.add(f.scale(0.4 * s)).subtract(u.scale(0.14 * s)), bill.add(f.scale(0.4 * s)).subtract(u.scale(0.14 * s)), 0, 0, 1, 1, 0xFFC88A28, 0xFFC88A28, 0xFF8C5414, 0xFF8C5414);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 eye = head.add(f.scale(0.22 * s)).add(r.scale(side * 0.24 * s)).add(u.scale(0.1 * s));
            p.sprite(Tex.GLOW, eye, 0.42F * s, 0, 0x5CF0FF, 0.95F * alpha);
            p.sprite(Tex.GLOW, eye, 0.18F * s, 0, 0xFFFFFF, alpha);
        }
        // tail: a fan with two long streamers
        for (int i = -4; i <= 4; i++) {
            double a = i * (0.15 - dive * 0.08);
            Vec3 along = f.scale(-Math.cos(a)).add(r.scale(Math.sin(a))).subtract(u.scale(0.08 + 0.05 * Mth.sin(age * 0.2F + i)));
            plume(p, at.subtract(f.scale(1.5 * s)).subtract(u.scale(Math.abs(i) * 0.015 * s)), along.scale((2.1 - Math.abs(i) * 0.12) * s), r.scale(Math.cos(a)).add(f.scale(Math.sin(a))), 0.24F * s, 0xFFFFFF, i % 2 == 0 ? 0x4CA4B8 : 0xF0C860);
        }
        for (int side = -1; side <= 1; side += 2) {
            // wing: arm up to the wrist, and hand; both move with the beat, and close in a dive
            double lift = 0.12 + beat * 0.55 + dive * 0.55, fold = 0.18 + dive * 1.05, lift2 = lift - 0.25 + 0.5 * Mth.sin(age * 0.33F - 0.9F) * (1 - dive);
            Vec3 arm = r.scale(side * Math.cos(fold * 0.5) * Math.cos(lift)).add(u.scale(Math.sin(lift))).add(f.scale(0.34 - dive * 0.2)).normalize();
            Vec3 hand = r.scale(side * Math.cos(fold) * Math.cos(lift2)).add(u.scale(Math.sin(lift2))).subtract(f.scale(0.1 + dive * 1.5)).normalize();
            Vec3 shoulder = at.add(f.scale(0.75 * s)).add(r.scale(side * 0.42 * s)).add(u.scale(0.32 * s)), wrist = shoulder.add(arm.scale(2.1 * s)), tip = wrist.add(hand.scale(1.7 * s));
            Vec3 back = f.scale(-1).subtract(u.scale(0.06));
            for (int layer = 0; layer < 3; layer++) {     // long feathers, and two rows of coverts over them
                float length = layer == 0 ? 1 : layer == 1 ? 0.62F : 0.34F;
                Vec3 over = u.scale(layer * 0.05 * s);
                int root = layer == 2 ? 0xFFFFFF : layer == 1 ? 0xF0FCFC : 0xD4F0F0, close = layer == 2 ? 0xF4D888 : layer == 1 ? 0xA8DCE4 : 0x4C9CB4;
                for (int i = 0; i < 9; i++) {
                    double t = i / 8.0;
                    Vec3 along = back.scale(1 - t * 0.12).add(arm.scale(0.12 + t * 0.16)).normalize();
                    plume(p, shoulder.lerp(wrist, t).add(over), along.scale((1.55 + t * 0.3) * length * s), arm, 0.25F * s, root, close);
                }
                for (int i = 0; i < 9; i++) {
                    double t = i / 8.0, open = t * (1.25 - dive * 0.9);
                    Vec3 along = back.scale(Math.cos(open)).add(hand.scale(Math.sin(open) + 0.25)).normalize();
                    plume(p, wrist.lerp(tip, t).add(over), along.scale((1.9 + 0.75 * Math.sin(t * 2.4)) * length * s), hand.scale(Math.cos(open)).subtract(back.scale(Math.sin(open))).normalize(), 0.23F * s, root, layer == 0 && i % 2 == 0 ? 0x347C98 : close);
                }
            }
            p.beam(shoulder.add(f.scale(0.05 * s)), wrist, 0.14F * s, 0.12F * s, 0xFFFFFF, 0.8F * alpha, 0.8F * alpha);
            p.beam(wrist, tip, 0.12F * s, 0.04F * s, 0xFFFFFF, 0.8F * alpha, 0.5F * alpha);
            // claws, that come forward in the dive
            Vec3 hip = at.subtract(f.scale(0.35 * s)).add(r.scale(side * 0.3 * s)).subtract(u.scale(0.5 * s)), foot = hip.add(f.scale((dive - 0.6) * 0.9 * s)).subtract(u.scale((0.25 + dive * 0.55) * s));
            for (int toe = -1; toe <= 1; toe++) p.crystal(foot, f.scale(0.5 + dive * 0.5).add(r.scale(toe * 0.4)).subtract(u.scale(0.55)).normalize(), 0.6F * s, 0.07F * s, 0, 0xF4C860, alpha);
        }
        p.sprite(Tex.GLOW, at, 3.6F * s, 0, School.WIND.color, 0.22F * alpha);
    }
}
