package dragongrimoires.client;

import dragongrimoires.School;
import dragongrimoires.client.Painter.Tex;
import dragongrimoires.entity.SpellEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Stones, fangs of rock, crystals, and the colossus. */
final class EarthFx {
    private static final int DARK = 0x6A5648, ROCK = 0xA8917C, PALE = 0xEADAC0, GEM = 0x9A4CF0, GEM_TIP = 0xF0D8FF, FIRE = 0xFFB040;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private EarthFx() {
    }

    private static int opaque(int rgb, double light) {
        return 0xFF000000 | Painter.mix(0, rgb, (float) Math.clamp(light, 0, 1));
    }

    private static double dice(int seed, int k) {
        double s = Math.sin(seed * 127.1 + k * 311.7) * 43758.5453;
        return s - Math.floor(s);
    }

    /** Light from above and from one side, so that the faces of a stone can be told apart. */
    private static double light(Vec3 normal) {
        return 0.72 + 0.24 * normal.y + 0.10 * normal.x;
    }

    // ---- shapes

    /** Box around a point; x, y and z are its half sides. */
    private static void box(Painter p, Vec3 at, Vec3 x, Vec3 y, Vec3 z, int rgb, float u) {
        Vec3[][] sides = {{x, y, z}, {x.scale(-1), y, z}, {y, x, z}, {y.scale(-1), x, z}, {z, x, y}, {z.scale(-1), x, y}};
        for (Vec3[] s : sides) {
            Vec3 c = at.add(s[0]);
            int color = opaque(rgb, light(s[0].normalize()));
            p.face(Tex.STONE, c.subtract(s[1]).subtract(s[2]), c.add(s[1]).subtract(s[2]), c.add(s[1]).add(s[2]), c.subtract(s[1]).add(s[2]), u, u, u + 0.5F, u + 0.5F, color, color, color, color);
        }
    }

    /** A spike with a shoulder and a sharp point, of rock or of crystal. */
    private static void spike(Painter p, Vec3 foot, Vec3 way, double radius, int seed, boolean gem) {
        double length = way.length();
        if (length < 0.03) return;
        Vec3 up = way.scale(1 / length), x = Painter.side(up), y = up.cross(x), tip = foot.add(way);
        int sides = gem ? 6 : 5;
        Vec3[] low = new Vec3[sides], high = new Vec3[sides];
        for (int i = 0; i < sides; i++) {
            double a = i * Math.PI * 2 / sides + seed, rough = gem ? 1 : 0.8 + 0.4 * dice(seed, i);
            Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
            low[i] = foot.add(out.scale(radius * rough));
            high[i] = foot.add(way.scale(gem ? 0.7 : 0.38 + 0.2 * dice(seed, i + 20))).add(out.scale(radius * rough * (gem ? 0.95 : 0.64)));
        }
        Tex tex = gem ? Tex.GEM : Tex.STONE;
        for (int i = 0; i < sides; i++) {
            int j = (i + 1) % sides;
            double l = light(low[i].add(low[j]).scale(0.5).subtract(foot).normalize()) + (gem ? 0.2 : 0);
            int a = opaque(gem ? GEM : DARK, l), b = opaque(gem ? 0xC080FF : ROCK, l), c = opaque(gem ? GEM_TIP : PALE, l);
            float wide = (float) Math.clamp(radius * 1.1 / length, 0.08, 0.33), u = i * 0.37F % (1 - wide), v = Math.min(1, (float) length / 2);
            p.face(tex, low[i], low[j], high[j], high[i], u, 0, u + wide, v * 0.5F, a, a, b, b);
            p.face(tex, high[i], high[j], tip, tip, u, v * 0.5F, u + wide, v, b, b, c, c);
        }
    }

    /** Round rock with flat faces. */
    private static void rock(Painter p, Vec3 at, Vec3 x, Vec3 y, Vec3 z, int seed, int rgb) {
        int rings = 4, sides = 7;
        Vec3[][] points = new Vec3[rings + 1][sides];
        for (int i = 0; i <= rings; i++)
            for (int j = 0; j < sides; j++) {
                double a = Math.PI * i / rings, b = Math.PI * 2 * (j + i % 2 * 0.5) / sides, r = 0.84 + 0.3 * dice(seed, i == 0 || i == rings ? i * 50 : i * 50 + j);
                points[i][j] = at.add(x.scale(Math.sin(a) * Math.cos(b) * r)).add(y.scale(Math.cos(a) * r)).add(z.scale(Math.sin(a) * Math.sin(b) * r));
            }
        for (int i = 0; i < rings; i++)
            for (int j = 0; j < sides; j++) {
                int k = (j + 1) % sides;
                Vec3 a = points[i][j], b = points[i][k], c = points[i + 1][k], d = points[i + 1][j];
                int color = opaque(rgb, light(a.add(b).add(c).add(d).scale(0.25).subtract(at).normalize()) + 0.08 * dice(seed, i * 9 + j) - 0.04);
                p.face(Tex.STONE, a, b, c, d, j / (float) sides, i / (float) rings, (j + 1F) / sides, (i + 1F) / rings, color, color, color, color);
            }
    }

    // ---- small effects

    /** Pebble or splinter of crystal that flies in an arc. */
    static void stone(Vec3 at, Vec3 motion, int life, float size, boolean gem) {
        Vec3 axis = Fx.randomDirection(), other = Painter.side(axis), third = axis.cross(other);
        float spin = 0.2F + Fx.RANDOM.nextFloat() * 0.4F;
        int seed = Fx.RANDOM.nextInt(1000), color = Painter.mix(DARK, PALE, Fx.RANDOM.nextFloat() * 0.8F);
        Fx.add(life, (p, age, t) -> {
            Vec3 pos = at.add(motion.scale(age)).add(0, -0.024 * age * age, 0);
            // do not cover the view when it flies past the eyes
            double s = size * Math.min(1, (1 - t) * 3) * Math.clamp(pos.distanceTo(p.camera) / 2.5, 0.1, 1);
            Vec3 x = axis.scale(Mth.cos(spin * age)).add(other.scale(Mth.sin(spin * age))), y = third;
            if (gem) spike(p, pos.subtract(x.scale(s * 1.3)), x.scale(s * 2.6), s * 0.45, seed, true);
            else box(p, pos, x.scale(s), y.scale(s * 0.8), x.cross(y).scale(s * 0.7), color, seed % 2 * 0.5F);
        });
    }

    static void fang(Vec3 at, Vec3 lean, float height, int life, int seed) {
        Vec3 way = lean.normalize();
        Fx.add(life, (p, age, t) -> {
            double grow = age < 4 ? Fx.easeOut(age / 3) * 1.1 : 1, end = Math.clamp((life - age) / 9, 0F, 1F);
            double sink = 1 - grow * end * end;
            Vec3 foot = at.subtract(way.scale(0.35 + sink * height));
            spike(p, foot, way.scale(height + 0.35), height * 0.2, seed, false);
            Vec3 side = Painter.side(way);
            spike(p, foot.add(side.scale(height * 0.14)), way.add(side.scale(0.5)).normalize().scale(height * 0.62), height * 0.11, seed + 5, false);
            if (height > 1) spike(p, foot.subtract(side.scale(height * 0.14)), way.subtract(side.scale(0.45)).normalize().scale(height * 0.6 + 0.2), height * 0.085, seed + 9, true);
        });
        if (height < 1) return;
        for (int i = 0; i < 5; i++) {
            Vec3 d = Fx.randomDirection();
            stone(at.add(0, 0.1, 0), new Vec3(d.x * 0.1, 0.18 + Fx.RANDOM.nextFloat() * 0.16, d.z * 0.1), 20, 0.06F + Fx.RANDOM.nextFloat() * 0.07F, i == 0);
            Fx.puff(at, new Vec3(d.x * 0.07, 0.05, d.z * 0.07), 20, 0.3F, 0.9F, 0xD8B888, 0x7A5636, 0.32F, 0);
        }
        Fx.shake(at, 0.4F, 14);
    }

    static void boulder(Painter p, Vec3 at, float size, float age, int seed) {
        Vec3 x = new Vec3(1, 0, 0).xRot(age * 0.22F).yRot(age * 0.09F), y = UP.xRot(age * 0.22F).yRot(age * 0.09F), z = x.cross(y);
        rock(p, at, x.scale(size), y.scale(size), z.scale(size), seed, 0xC49C78);
        for (int i = 0; i < 5; i++) {
            double up = Math.acos(1 - 2 * (i + 0.5) / 5), around = i * 2.4;
            Vec3 out = x.scale(Math.sin(up) * Math.cos(around)).add(y.scale(Math.cos(up))).add(z.scale(Math.sin(up) * Math.sin(around)));
            spike(p, at.add(out.scale(size * 0.6)), out.scale(size * 0.8), size * 0.17, seed + i, true);
        }
        p.sprite(Tex.GLOW, at, size * 1.8F, 0, 0xA050FF, 0.22F);
    }

    /** Two rings of crystals that turn in opposite directions around somebody, and burst at the end. */
    static void bulwark(int entityId, float size, int life) {
        Fx.add(life, (p, age, t) -> {
            Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(entityId);
            if (entity == null) return;
            float grow = Fx.easeOut(age / 12), end = Math.clamp(age - life + 8, 0F, 8F);
            // in front of the eyes of who wears it they would not let see
            boolean own = entity == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            Vec3 at = entity.getPosition(p.partial);
            Fx.drawSigil(p, Tex.SIGIL_EARTH, School.EARTH, at.add(0, 0.05, 0), UP, (size + 0.5F) * grow, age, 0.55F * grow * (1 - end / 8));
            for (int ring = 0; ring < 2; ring++)
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 2 / 5 + (ring == 0 ? 0.07 : -0.05) * age, r = (size + ring * 0.22 + end * 0.45) * (2 - grow);
                    double y = entity.getBbHeight() * (own ? 0.12 + ring * 0.2 : 0.25 + ring * 0.42) + 0.08 * Math.sin(age * 0.15 + i * 2);
                    Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), way = UP.scale(0.62 * grow).add(out.scale(end * 0.12));
                    Vec3 foot = at.add(out.scale(r)).add(0, y - 0.3, 0);
                    if ((i + ring) % 3 == 0) spike(p, foot, way, 0.15 * grow, i * 3 + ring, false);
                    else {
                        spike(p, foot, way, 0.12 * grow, i * 3 + ring, true);
                        spike(p, foot.add(0, 0.12, 0), way.scale(-0.45), 0.1 * grow, i * 3 + ring, true);
                    }
                    if (!own) p.sprite(Tex.GLOW, foot.add(0, 0.25, 0), 0.42F * grow, 0, 0xA050FF, 0.3F);
                }
        });
    }

    // ---- colossus

    /** 0 while a fist is down in rest, up to 1 when it is over the head, and the instant in which it hits. */
    private record Fist(double lift, double fall) {
    }

    private static Fist fist(float age, int arm) {
        for (int i = 0; i < SpellEntity.SMASHES.length; i++) {
            boolean both = i == SpellEntity.SMASHES.length - 1;
            if (!both && i % 2 != arm) continue;
            double k = age - SpellEntity.SMASHES[i], hit = SpellEntity.SMASH_TIME;
            if (k < 0 || k > hit + 16) continue;
            double up = Math.clamp(k / (hit - 4), 0, 1), down = Math.clamp((k - hit + 4) / 4, 0, 1), back = Math.clamp((k - hit - 5) / 11, 0, 1);
            return new Fist(Math.sin(up * Math.PI / 2) * (1 - down * down), down * down * (1 - back * back * (3 - 2 * back)));
        }
        return new Fist(0, 0);
    }

    private static Vec3 forward(SpellEntity spell) {
        return Vec3.directionFromRotation(0, spell.getYRot());
    }

    static void colossus(Painter p, SpellEntity spell, Vec3 at, float age) {
        int life = spell.life(), id = spell.getId();
        float grow = Fx.easeOut(age / 24), end = Math.clamp((life - age) / 18, 0F, 1F), size = spell.size();
        double out = grow * end * end * (3 - 2 * end);
        Fx.drawSigil(p, Tex.SIGIL_EARTH, School.EARTH, at.add(0, 0.06, 0), UP, size * grow * end, age, 0.8F * end);
        Vec3 f = forward(spell);
        Entity prey = spell.prey();
        if (prey != null) {
            Vec3 to = prey.getPosition(p.partial).subtract(at).multiply(1, 0, 1);
            if (to.lengthSqr() > 0.6) f = to.normalize();
        }
        Vec3 r = f.cross(UP).normalize();
        Fist left = fist(age, 1), right = fist(age, 0);
        double lean = 0.10 + 0.05 * Math.sin(age * 0.1) - 0.22 * Math.max(left.lift, right.lift) + 0.5 * Math.max(left.fall, right.fall);
        Vec3 up = UP.scale(Math.cos(lean)).add(f.scale(Math.sin(lean))), front = f.scale(Math.cos(lean)).subtract(UP.scale(Math.sin(lean)));
        Vec3 hip = at.subtract(0, (1 - out) * 7.5 + 0.4, 0);

        // ring of broken ground
        for (int i = 0; i < 13; i++) {
            double a = i * Math.PI * 2 / 13 + id, d = 2.5 + dice(id, i) * 0.9;
            Vec3 o = new Vec3(Math.cos(a), 0, Math.sin(a)), way = o.scale(0.7).add(UP).normalize().scale((0.9 + dice(id, i + 30) * 1.1) * grow * end);
            spike(p, at.add(o.scale(d)).subtract(0, 0.3, 0), way, 0.36, id + i, i % 4 == 0);
        }
        // belly, chest with a burning crystal, shoulders
        rock(p, hip.add(up.scale(1.1)), r.scale(1.35), up.scale(1.5), front.scale(1.15), id + 1, 0x9A8674);
        Vec3 chest = hip.add(up.scale(3.2));
        rock(p, chest, r.scale(2.15), up.scale(1.6), front.scale(1.45), id + 2, 0xB09A84);
        box(p, chest.add(front.scale(0.95)).add(up.scale(0.35)).add(r.scale(0.8)), r.scale(0.72).add(up.scale(0.12)), up.scale(0.62), front.scale(0.45), 0xC0A890, 0);
        box(p, chest.add(front.scale(0.95)).add(up.scale(0.35)).subtract(r.scale(0.8)), r.scale(0.72).subtract(up.scale(0.12)), up.scale(0.62), front.scale(0.45), 0xC0A890, 0.5F);
        Vec3 heart = chest.add(front.scale(1.3)).subtract(up.scale(0.35));
        float beat = 1 + 0.15F * Mth.sin(age * 0.4F);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.785;
            spike(p, heart, front.scale(0.6).add(r.scale(Math.cos(a) * 0.45)).add(up.scale(Math.sin(a) * 0.45)), 0.2, i, true);
        }
        p.sprite(Tex.GLOW, heart.add(front.scale(0.4)), 1.7F * beat * (float) out, 0, 0xB060FF, 0.7F);
        // head
        Vec3 neck = chest.add(up.scale(1.75)).add(front.scale(0.35)), brow = neck.add(up.scale(0.72));
        rock(p, neck.add(up.scale(0.4)), r.scale(0.82), up.scale(0.85), front.scale(0.85), id + 3, 0xC0A890);
        box(p, brow.add(front.scale(0.55)), r.scale(0.85), up.scale(0.17), front.scale(0.4), 0x86705E, 0);
        double jaw = 0.12 + 0.25 * Math.max(left.lift, right.lift);
        box(p, neck.add(front.scale(0.5)).subtract(up.scale(0.1 + jaw)), r.scale(0.62), up.scale(0.22), front.scale(0.48), 0x9A8674, 0.5F);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 eye = brow.add(front.scale(0.86)).add(r.scale(s * 0.34)).subtract(up.scale(0.3));
            p.sprite(Tex.GLOW, eye, 0.55F * (float) out, 0, 0xFF9A20, 0.9F);
            p.sprite(Tex.GLOW, eye, 0.2F * (float) out, 0, 0xFFF6D0, 1);
            spike(p, brow.add(r.scale(s * 0.6)), up.scale(1.0).add(r.scale(s * 0.75)).subtract(front.scale(0.35)), 0.24, id + s, false);
        }
        // crystals on the back
        for (int i = 0; i < 7; i++) {
            double s = (i % 3 - 1) * 0.95, h = 0.4 + i / 3 * 0.75;
            spike(p, chest.add(r.scale(s)).add(up.scale(h)).subtract(front.scale(0.75)), up.scale(1.2).subtract(front.scale(1.1)).add(r.scale(s * 0.5)).normalize().scale(1.7 + dice(id, i) * 1.1), 0.27, id + i, true);
        }
        // arms: three pieces of rock that float together
        Vec3 target = prey != null ? prey.getPosition(p.partial) : at.add(f.scale(3.4));
        for (int arm = 0; arm < 2; arm++) {
            Fist now = arm == 0 ? right : left;
            double s = arm == 0 ? 1 : -1;
            Vec3 shoulder = chest.add(r.scale(s * 2.35)).add(up.scale(0.75));
            Vec3 rest = at.add(r.scale(s * 3.3)).add(f.scale(1.5)).add(0, 1.4 - (1 - out) * 6 + 0.2 * Math.sin(age * 0.12 + arm * 2), 0);
            Vec3 high = chest.add(r.scale(s * 1.9)).add(up.scale(4)).subtract(front.scale(0.3));
            boolean both = age >= SpellEntity.SMASHES[SpellEntity.SMASHES.length - 1];
            Vec3 low = both ? at.add(f.scale(2.8)).add(r.scale(s * 1.1)).add(0, 0.8, 0) : target.add(0, 0.8, 0);
            Vec3 hand = rest.lerp(high, now.lift).lerp(low, now.fall);
            Vec3 elbow = shoulder.lerp(hand, 0.5).add(r.scale(s * 0.9)).add(0, 0.35 * (1 - now.lift), 0);
            rock(p, shoulder, r.scale(1.05), up.scale(0.95), front.scale(1.0), id + 5 + arm, 0xA6907A);
            spike(p, shoulder.add(up.scale(0.5)), up.add(r.scale(s * 0.55)).scale(1.0), 0.3, id + 40 + arm, arm == 0);
            limb(p, shoulder, elbow, 0.62, 0.72, id + 7 + arm);
            limb(p, elbow, hand, 0.74, 0.95, id + 9 + arm);
            rock(p, hand, r.scale(1.2), UP.scale(1.08), f.scale(1.2), id + 11 + arm, 0xC0A890);
            for (int i = 0; i < 4; i++) box(p, hand.add(f.scale(0.95)).add(r.scale((i - 1.5) * 0.5)).add(0, -0.1, 0), r.scale(0.21), UP.scale(0.4), f.scale(0.34), 0x9A8674, i % 2 * 0.5F);
            p.sprite(Tex.GLOW, elbow, 1.4F * (float) out, 0, 0xB060FF, 0.35F);
        }
    }

    private static void limb(Painter p, Vec3 from, Vec3 to, double thin, double thick, int seed) {
        Vec3 way = to.subtract(from), up = way.normalize(), x = Painter.side(up);
        rock(p, from.lerp(to, 0.5), x.scale((thin + thick) / 2), way.scale(0.5), up.cross(x).scale((thin + thick) / 2), seed, 0x9A8674);
    }

    static void tickColossus(SpellEntity spell, Vec3 at) {
        int age = spell.tickCount, life = spell.life();
        if (age < 24 || age > life - 18) {
            for (int i = 0; i < 6; i++) {
                double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = 1 + Fx.RANDOM.nextFloat() * 2.4;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                stone(at.add(out.scale(r)), out.scale(0.09).add(0, 0.2 + Fx.RANDOM.nextFloat() * 0.22, 0), 26, 0.08F + Fx.RANDOM.nextFloat() * 0.13F, i == 0);
                Fx.puff(at.add(out.scale(r)), out.scale(0.07).add(0, 0.07, 0), 26, 0.5F, 1.4F, 0xD8B888, 0x6A4A30, 0.42F, 0);
            }
            Fx.shake(at, 1.0F, 36);
        }
        if (age % 3 == 0) {     // dust and pebbles that fall from it
            Vec3 d = Fx.randomDirection();
            stone(at.add(d.x * 2, 3 + d.y, d.z * 2), new Vec3(d.x * 0.03, 0, d.z * 0.03), 22, 0.06F, age % 9 == 0);
        }
        for (int smash : SpellEntity.SMASHES) if (age == smash + SpellEntity.SMASH_TIME) Fx.shake(at, 2.2F, 40);
    }
}
