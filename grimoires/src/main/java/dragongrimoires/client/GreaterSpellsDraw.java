package dragongrimoires.client;

import dragongrimoires.School;
import dragongrimoires.client.Painter.Tex;
import dragongrimoires.entity.SpellEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static dragongrimoires.client.GreaterFx.*;

/** How the entities of the greater spells look: tick leaves things behind, draw paints the thing itself. */
final class GreaterSpellsDraw {
    private GreaterSpellsDraw() {
    }

    private static float random() {
        return Fx.RANDOM.nextFloat();
    }

    static void tick(SpellEntity spell, Vec3 at, Vec3 motion) {
        int age = spell.tickCount;
        float size = spell.size() * spell.area();
        boolean fading = age > spell.life() - 16;
        switch (spell.kind()) {
            case WHEEL -> {
                Vec3 way = motion.normalize(), hub = at.add(0, size, 0);
                for (int i = 0; i < 6; i++) {
                    double a = random() * 6.28;
                    Vec3 out = way.scale(Math.cos(a)).add(0, Math.sin(a), 0), spin = way.scale(Math.sin(a)).add(0, -Math.cos(a), 0);
                    Fx.flame(hub.add(out.scale(size * 0.95)), spin.scale(0.1).add(out.scale(0.05)).add(motion.scale(0.3)), 12 + (int) (random() * 8), 0.38F, 0.15F, random() * 1.2F, 0.9F);
                }
                Fx.flame(at, new Vec3(random() * 0.06 - 0.03, 0.03, random() * 0.06 - 0.03), 34, 0.35F, 0.12F, 0.8F, 0.85F);
                Fx.spark(at.add(0, 0.1, 0), motion.scale(-0.35).add(Fx.randomDirection().scale(0.07)).add(0, 0.18, 0), 16, 0.05F, 0xFFD060, 0.03F);
                Fx.shake(at, 0.3F, 12);
            }
            case SPEAR -> {
                for (int i = 0; i < 3; i++) Fx.puff(at.subtract(motion.scale(random())), Fx.randomDirection().scale(0.02), 16, 0.28F, 0.6F, 0xFFFFFF, 0x5CB8F0, 0.4F, 0);
                Fx.chip(at, Fx.randomDirection().scale(0.06), 12, 0.13F);
            }
            case STORM -> {
                for (int i = 0; i < 4 && !fading; i++) {
                    Vec3 out = circle(random() * 6.28, size * Math.sqrt(random()));
                    Fx.puff(at.add(out).add(0, random() * 0.9 - 0.3 * out.length() / size, 0), out.scale(0.003), 30, 0.8F, 1.35F, random() < 0.5 ? 0x6C6488 : 0x4A4468, 0x1C1830, 0.55F, 0);
                }
                if (age % 2 == 0) rain(at, size, 6, 0x9C8CE8, 0.5F);
            }
            case RAIN -> {
                for (int i = 0; i < 4 && !fading; i++) {
                    Vec3 out = circle(random() * 6.28, size * 0.8 * Math.sqrt(random()));
                    Fx.puff(at.add(out).add(0, random() * 0.7, 0), out.scale(0.003), 30, 0.8F, 1.3F, 0xFFFFFF, 0x7CC4E8, 0.38F, 0);
                }
                for (int i = 0; i < 3; i++) rain(at, size, 5.5, 0x7CF0FF, 0.8F);
                if (age % 3 == 0) mote(School.PLANT.equals(spell.kind().school) ? School.PLANT : School.ARCANE, at.add(circle(random() * 6.28, size * random())).subtract(0, 5.2, 0), new Vec3(0, 0.05, 0), 18, 0.1F);
            }
            case SPORES -> {
                for (int i = 0; i < 4 && !fading; i++) {
                    Vec3 out = circle(random() * 6.28, size * 0.9 * Math.sqrt(random()));
                    Fx.puff(at.add(out).add(0, 0.2 + random() * 1.8, 0), new Vec3(-out.z * 0.006, 0.006, out.x * 0.006), 36, 0.5F, 1.2F, random() < 0.3 ? 0xE0A8FF : 0xC8F070, 0x3C6A1C, 0.3F, 0);
                }
                for (int i = 0; i < 3; i++) Fx.puff(at.add(circle(random() * 6.28, size * random())).add(0, random() * 0.4, 0), new Vec3(0, 0.03, 0), 30, 0.07F, 0.05F, 0xFFFFB0, 0xC060FF, 1, 0);
            }
            case PETALS -> {
                for (int i = 0; i < 5 && !fading; i++) {
                    double a = random() * 6.28, r = size * (0.45 + 0.55 * random());
                    Vec3 out = circle(a, 1);
                    PlantFx.leaf(at.add(out.scale(r)).add(0, random() * 2.1, 0), new Vec3(-out.z, 0.02, out.x).scale(0.34).add(out.scale(-0.04)), 16, 0.15F + random() * 0.08F, random() < 0.85F);
                }
            }
            case SANDSTORM -> {
                for (int i = 0; i < 8 && !fading; i++) {
                    double r = size * (0.45 + 0.55 * random());
                    Vec3 out = circle(random() * 6.28, 1), round = new Vec3(-out.z, 0, out.x);
                    Fx.puff(at.add(out.scale(r)).add(0, random() * 3.2, 0), round.scale(0.4).add(out.scale(-0.03)), 20, 0.5F, 1.2F, random() < 0.3 ? 0xFFF0C0 : 0xE8C480, 0x9C6E3C, 0.38F, 0);
                    if (i < 2) EarthFx.stone(at.add(out.scale(r)).add(0, random() * 2.6, 0), round.scale(0.42).add(0, 0.09, 0), 14, 0.05F + random() * 0.06F, random() < 0.2);
                }
            }
            case CRYSTALS -> {
                if (!fading) mote(School.EARTH, at.add(circle(random() * 6.28, size * random())), new Vec3(0, 0.1, 0), 20, 0.12F);
            }
            case CRESCENT -> {
                WindFx.curl(at.add(Fx.randomDirection().scale(0.6)), motion.scale(0.2), 10, 0.15F, 0.35F, 0.7F);
                Fx.spark(at.add(Fx.randomDirection().scale(0.7)), motion.scale(0.3), 8, 0.03F, 0xFFFFFF, 0);
            }
            case TORNADO -> {
                for (int i = 0; i < 6 && !fading; i++) {
                    double t = random(), r = (0.7 + 3.4 * Math.pow(t, 1.5)) * spell.area();
                    Vec3 out = circle(random() * 6.28, 1), round = new Vec3(-out.z, 0, out.x);
                    if (i < 3) WindFx.curl(at.add(out.scale(r)).add(0, t * 8 * spell.area(), 0), round.scale(0.4).add(motion).add(0, 0.08, 0), 13, 0.3F, 0.6F, 0.7F);
                    else if (i < 5) Fx.puff(at.add(out.scale(1.3)), round.scale(0.2).add(motion).add(out.scale(0.05)).add(0, 0.05, 0), 20, 0.5F, 1.1F, 0xF0F8F4, 0x9C8C70, 0.35F, 0);
                    else EarthFx.stone(at.add(out.scale(r)).add(0, t * 5, 0), round.scale(0.4).add(motion).add(0, 0.2, 0), 18, 0.07F, false);
                }
                if (age % 5 == 0) WindFx.feather(at.add(circle(random() * 6.28, 1.5)).add(0, 1, 0), motion.add(0, 0.25, 0), 26, 0.2F);
                Fx.shake(at, 0.5F, 16);
            }
            case MISSILE -> star(at, Fx.randomDirection().scale(0.015), 12, 0.14F);
            case SWORD -> {
                if (spell.prey() != null) star(at, Fx.randomDirection().scale(0.03), 10, 0.13F);
            }
            case HOLE -> {
                for (int i = 0; i < 6 && !fading; i++) {
                    Vec3 d = Fx.randomDirection().multiply(1, 0.35, 1).normalize(), axis = d.cross(UP).normalize();
                    float r0 = size * (0.5F + 0.4F * random()), width = 0.03F + random() * 0.04F;
                    int rgb = random() < 0.4 ? 0xFFC8F0 : random() < 0.5 ? 0xF040C0 : 0x7C4CFF;
                    Fx.add(20, (p, age2, t) -> {     // falls in a spiral and stretches
                        Vec3 a = spiral(d, axis, r0, t), b = spiral(d, axis, r0, Math.max(0, t - 0.09F));
                        p.beam(at.add(b), at.add(a), 0, width, rgb, 0, Math.min(1, t * 4));
                    });
                }
                if (age % 3 == 0) Fx.puff(at.add(circle(random() * 6.28, size * 0.5)), Vec3.ZERO, 14, 0.4F, 0.05F, 0x6C2C9C, 0x180428, 0.5F, 0);
                Fx.shake(at, 0.7F, 26);
            }
            case TENTACLES -> {
                for (int i = 0; i < 3; i++) {
                    Vec3 out = circle(random() * 6.28, size * 0.6 * Math.sqrt(random()));
                    Fx.foam(at.add(out).add(0, 0.1, 0), new Vec3(0, 0.03, 0), 20, 0.25F, 0.6F, 0.22F);
                    if (i == 0) Fx.drop(at.add(out), new Vec3(0, 0.2, 0), 18, 0.09F);
                }
                Fx.puff(at.add(circle(random() * 6.28, size * 0.5 * random())).add(0, 0.1, 0), new Vec3(0, 0.01, 0), 26, 0.7F, 1.2F, 0x2C1C5C, 0x080818, 0.45F, 0);
            }
            case SPIRIT -> {
                Vec3 side = motion.cross(UP).normalize();
                for (int i = 0; i < 6; i++) star(at.add(side.scale((random() - 0.5) * 7)).subtract(motion.scale(random() * 3)).add(0, random() * 1.2 - 0.4, 0), motion.scale(0.12).add(0, -0.02, 0), 22, 0.2F);
                Fx.shake(at, 0.9F, 30);
            }
            default -> {
            }
        }
    }

    private static Vec3 spiral(Vec3 d, Vec3 axis, float r0, float t) {
        double r = r0 * (1 - t * t) + 0.5, a = 5.5 * t * t + t * 1.5;
        Vec3 other = axis.cross(d).normalize();
        return d.scale(Math.cos(a) * r).add(other.scale(Math.sin(a) * r)).multiply(1, 1 - t * 0.7, 1);
    }

    private static void rain(Vec3 at, float size, double height, int rgb, float alpha) {
        Vec3 from = at.add(circle(random() * 6.28, size * Math.sqrt(random()) * 0.9));
        Fx.add(9, (p, age, t) -> {
            Vec3 now = from.subtract(0, t * height, 0);
            p.beam(now.add(0, 0.7, 0), now, 0, 0.035F, rgb, 0, alpha);
        });
        Fx.add(17, (p, age, t) -> {
            if (age > 9) p.disc(Tex.RING, from.subtract(0, height - 0.06, 0), UP, (age - 9) * 0.05F, 0, rgb, (17 - age) / 8 * alpha);
        });
    }

    // ---- drawing

    static void draw(Painter p, SpellEntity spell, Vec3 at, float age) {
        Vec3 motion = spell.getDeltaMovement(), way = motion.lengthSqr() < 1.0E-6 ? UP : motion.normalize();
        School school = spell.kind().school;
        float size = spell.size(), in = Fx.easeOut(age / 10), end = Math.clamp((spell.life() - age) / 14, 0F, 1F);
        switch (spell.kind()) {
            case WHEEL -> wheel(p, at.add(0, size, 0), way, size * Fx.easeOut(age / 5), age);
            case SPEAR -> {
                trail(p, spell, at, 0.5F, 0x5CC8FF, 0.8F);
                trail(p, spell, at, 0.16F, 0xFFFFFF, 0.9F);
                Vec3 x = Painter.side(way), y = way.cross(x), back = at.subtract(way.scale(1.3 * size));
                p.crystal(back, way, 2.5F * size, 0.2F * size, age * 0.3F, 0xCFF0FF, 0.97F);
                p.crystal(back, way.scale(-1), 0.6F * size, 0.2F * size, age * 0.3F, 0x9CD8F8, 0.97F);
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 2 / 5 + age * 0.3;
                    Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                    p.crystal(back.add(way.scale(0.7 * size)).add(out.scale(0.16 * size)), way.add(out.scale(0.75)).normalize(), 0.75F * size, 0.08F * size, i, 0x8CD0F8, 0.95F);
                }
                p.disc(Tex.RING, at.add(way.scale(0.4)), way, 0.8F * size, age * 0.2F, 0xBFE9FF, 0.8F);
                p.sprite(Tex.GLOW, at, 1.5F * size, 0, 0x5CC8FF, 0.5F);
            }
            case CRESCENT -> {
                Vec3 x = Painter.side(way), y = way.cross(x);
                double roll = spell.getId() * 2.1;
                Vec3 side = x.scale(Math.cos(roll)).add(y.scale(Math.sin(roll)));
                for (int echo = 2; echo >= 0; echo--)
                    crescent(p, at.subtract(way.scale(size * (0.9 + echo * 0.35))), way, side, size * 1.35F * Fx.easeOut(age / 4), size * 0.75F, 1, echo == 0 ? 0xC8FFFF : 0x7CD8E0, 0xFFFFFF, Math.min(1, end * 2) * (echo == 0 ? 0.95F : 0.35F / echo));
                p.sprite(Tex.GLOW, at, size * 1.2F, 0, 0x9CF0F4, 0.35F);
            }
            case MISSILE -> {
                trail(p, spell, at, 0.26F, 0xF040C0, 0.75F);
                trail(p, spell, at, 0.09F, 0xFFE8FA, 1);
                star(p, at, 0.42F * size, age * 0.25F, 0xF040C0, 1);
                p.sprite(Tex.GLOW, at, 0.75F * size, 0, 0x9C3CFF, 0.6F);
            }
            case SWORD -> sword(p, spell, at, way, age, in * end);
            case STORM, RAIN -> {
                boolean storm = spell.kind() == SpellEntity.Kind.STORM;
                double height = storm ? 5.9 : 5.4;
                Fx.drawSigil(p, Tex.sigil(school.ordinal()), school, at.subtract(0, height, 0), UP, size * in * (storm ? 1.4F : 1), age, 0.6F * end);
                for (int i = 0; i < 9; i++) {
                    double a = i * 0.7 + age * 0.006;
                    Vec3 out = circle(a, size * (i % 3) * 0.36);
                    p.sprite(Tex.PUFF, at.add(out).add(0, 0.35 + 0.15 * Math.sin(age * 0.05 + i), 0), size * (0.62F - i % 3 * 0.09F) * in, i + age * 0.004F, storm ? i % 2 == 0 ? 0x3C3658 : 0x5A5278 : i % 2 == 0 ? 0xE4F6FF : 0xA8D8F0, 0.7F * end);
                }
                if (storm) for (int i = 0; i < 3; i++) if (((int) (age / 3) + i * 5) % 7 < 2) {
                    long seed = (long) (age / 3) * 31 + i;
                    Vec3 a = at.add(circle(seed * 1.7, size * 0.8)), b = at.add(circle(seed * 1.7 + 2.2, size * 0.7)).add(0, 0.4, 0);
                    p.bolt(a, b, 0.04F, school.color, school.core, end, seed, 1);
                    p.sprite(Tex.GLOW, a.lerp(b, 0.5), size, 0, school.color, 0.5F * end);
                }
            }
            case SPORES -> {
                Fx.drawSigil(p, Tex.SIGIL_PLANT, school, at.add(0, 0.06, 0), UP, size * in, age, 0.7F * end);
                for (int i = 0; i < 9; i++) {
                    double a = i * 2.4, r = size * Math.sqrt((i + 0.5) / 9) * 0.88;
                    mushroom(p, at.add(circle(a, r)), (0.55F + i % 3 * 0.3F) * Fx.easeOut((age - i * 1.5F) / 8) * end, i, age);
                }
            }
            case PETALS -> {
                Fx.drawSigil(p, Tex.SIGIL_PLANT, school, at.add(0, 0.06, 0), UP, size * in, age * 1.6F, 0.55F * end);
                ribbons(p, at, size, 2.1, age * 0.26F, 4, 0xFF9CC8, 0xD8FF9C, 0.12F, end * in);
            }
            case SANDSTORM -> {
                Fx.drawSigil(p, Tex.SIGIL_EARTH, school, at.add(0, 0.06, 0), UP, size * in, age, 0.5F * end);
                for (int layer = 0; layer < 3; layer++)
                    WindFx.funnel(p, at, 3.6 + layer * 0.5, size * (0.98 - layer * 0.2) * in, size * (1.05 - layer * 0.17) * in, 1, 0.2, age, 0.02F + layer * 0.008F, layer == 1 ? 0xFFF0C0 : 0xD8A860, 0.5F * end);
                ribbons(p, at, size, 3.4, age * 0.2F, 5, 0xFFDC90, 0xE8B060, 0.22F, end * in * 0.8F);
            }
            case CRYSTALS -> {
                Fx.drawSigil(p, Tex.SIGIL_EARTH, school, at.add(0, 0.06, 0), UP, size * in, age, 0.8F * end);
                Vec3 sky = at.add(0, 11, 0);
                Fx.drawSigil(p, Tex.SIGIL_EARTH, school, sky, UP, size * 0.95F * in, -age, end);
                p.disc(Tex.RING, sky, UP, size * 1.1F * in, age * 0.04F, 0xE0A8FF, end);
                for (int i = 0; i < 8; i++) {      // waiting for their turn
                    double a = i * Math.PI / 4 - age * 0.03;
                    Vec3 hang = sky.add(circle(a, size * 0.6)).add(0, 0.3 * Math.sin(age * 0.1 + i), 0);
                    p.crystal(hang, new Vec3(0, -1, 0), 1.5F * in * end, 0.26F, a > 0 ? age * 0.04F : 0, i % 2 == 0 ? 0xC88CFF : 0xFFC868, 0.95F * end);
                    p.crystal(hang, UP, 0.8F * in * end, 0.26F, age * 0.04F, i % 2 == 0 ? 0xC88CFF : 0xFFC868, 0.95F * end);
                }
            }
            case TORNADO -> {
                Fx.drawSigil(p, Tex.SIGIL_WIND, school, at.add(0, 0.06, 0), UP, 2.6F * in, age * 2, 0.6F * end);
                double sway = 0.9;
                for (int layer = 0; layer < 4; layer++)
                    WindFx.funnel(p, at, 9 * in, (0.95 - layer * 0.2) * in, (4 - layer * 0.8) * in, 1.8, sway, age, 0.035F + layer * 0.014F, layer % 2 == 0 ? 0xB8E4E8 : 0xFFFFFF, 0.8F * end * in);
            }
            case HOLE -> hole(p, at, age, Fx.easeOut(age / 18) * (age > spell.life() - 6 ? Math.max(0, (spell.life() - age) / 6) : 1));
            case TENTACLES -> tentacles(p, spell, at, age, end);
            case SPIRIT -> dragon(p, spell, at, way, age, Math.min(1, age / 8) * Math.clamp((spell.life() - age) / 6, 0F, 1F));
            default -> {
            }
        }
    }

    private static void ribbons(Painter p, Vec3 at, float size, double height, float turn, int count, int rgb, int rgb2, float width, float alpha) {
        for (int ribbon = 0; ribbon < count; ribbon++) {
            Vec3 last = null;
            for (int i = 0; i <= 14; i++) {
                double t = i / 14.0, a = turn + ribbon * Math.PI * 2 / count + t * 2.4, r = size * (0.98 - 0.25 * t);
                Vec3 now = at.add(circle(a, r)).add(0, 0.2 + t * height + 0.2 * Math.sin(turn + ribbon * 2), 0);
                float glow = (float) Math.sin(t * Math.PI) * 0.75F * alpha;
                if (last != null) p.beam(last, now, width, width, ribbon % 2 == 0 ? rgb : rgb2, glow, glow);
                last = now;
            }
        }
    }

    private static void wheel(Painter p, Vec3 hub, Vec3 way, float r, float age) {
        Vec3 flat = way.multiply(1, 0, 1).normalize(), axle = flat.cross(UP);
        double turn = -age * 0.62;
        int n = 24;
        // the rim, thick and red-hot
        for (int i = 0; i < n; i++) {
            double a0 = turn + i * Math.PI * 2 / n, a1 = turn + (i + 1) * Math.PI * 2 / n;
            Vec3 d0 = flat.scale(Math.cos(a0)).add(UP.scale(Math.sin(a0))), d1 = flat.scale(Math.cos(a1)).add(UP.scale(Math.sin(a1))), wide = axle.scale(0.16 * r);
            int hot = i % 4 == 0 ? 0xFFFFE8A0 : 0xFFFF8C28, dark = i % 4 == 0 ? 0xFFFFB040 : 0xFF9C2C08;
            Vec3 o0 = hub.add(d0.scale(r)), o1 = hub.add(d1.scale(r)), i0 = hub.add(d0.scale(r * 0.8)), i1 = hub.add(d1.scale(r * 0.8));
            float u = i % 4 / 4F;
            p.face(Tex.METEOR, o0.subtract(wide), o1.subtract(wide), o1.add(wide), o0.add(wide), u, 0, u + 0.25F, 0.25F, hot, hot, hot, hot);
            for (int s = -1; s <= 1; s += 2) p.face(Tex.METEOR, o0.add(wide.scale(s)), o1.add(wide.scale(s)), i1.add(wide.scale(s)), i0.add(wide.scale(s)), u, 0, u + 0.25F, 0.25F, hot, hot, dark, dark);
            p.beam(o0, o1, 0.18F * r, 0.18F * r, 0xFF6A14, 0.8F, 0.8F);
            if (i % 3 == 0) {
                // spokes, and spikes of fire outside
                p.beam(hub, i0, 0.13F * r, 0.07F * r, 0xFFB040, 1, 1);
                p.beam(o0, o0.add(d0.scale(0.34 * r)).subtract(d0.cross(axle).scale(-0.2 * r)), 0.2F * r, 0, 0xFF8A20, 0.95F, 0.1F);
            }
        }
        p.disc(Tex.SIGIL_FIRE, hub, axle, r * 0.95F, (float) turn, 0xFFC050, 0.9F);
        p.sprite(Tex.GLOW, hub, r * 2.1F, 0, 0xFF5A10, 0.6F);
        p.sprite(Tex.GLOW, hub, r * 0.5F, 0, 0xFFF4C0, 1);
    }

    /** A blade of light: seven of them hang around their owner pointing down, until they are thrown. */
    private static void sword(Painter p, SpellEntity spell, Vec3 at, Vec3 way, float age, float alpha) {
        Entity owner = spell.getOwner();
        boolean waiting = spell.prey() == null;
        if (waiting && owner != null) {
            at = spell.orbit(owner.getPosition(p.partial), age);
            way = new Vec3(0, -1, 0);
            if (ownEyes(owner)) alpha *= 0.55F;
        } else trail(p, spell, at, 0.22F, 0xF040C0, 0.8F * alpha);
        double roll = waiting ? age * 0.05 + spell.turn() : age * 0.9;
        Vec3 x0 = Painter.side(way), y0 = way.cross(x0), x = x0.scale(Math.cos(roll)).add(y0.scale(Math.sin(roll))), y = way.cross(x);
        Vec3 guard = at.subtract(way.scale(0.35)), tip = at.add(way.scale(0.95)), neck = at.add(way.scale(0.68)), pommel = guard.subtract(way.scale(0.34));
        int edge = Painter.argb(0xF88CE0, 0.95F * alpha), core = Painter.argb(0xFFFFFF, alpha), dark = Painter.argb(0xA02CD8, 0.9F * alpha);
        for (int s = -1; s <= 1; s += 2) {
            // two bevels at each side make it a solid blade
            for (int f = -1; f <= 1; f += 2) {
                Vec3 ridge = y.scale(0.028 * f), out = x.scale(0.085 * s);
                p.face(Tex.WATER, guard.add(ridge), guard.add(out), neck.add(out), neck.add(ridge), 0, 0, 0.25F, 0.5F, core, edge, edge, core);
                p.face(Tex.WATER, neck.add(ridge), neck.add(out), tip, tip, 0, 0, 0.25F, 0.2F, core, edge, core, core);
            }
            p.beam(guard, guard.add(x.scale(0.27 * s)).add(way.scale(0.09)), 0.075F, 0.02F, 0xFFC8F0, alpha, alpha);
        }
        p.face(Tex.WATER, guard.add(x.scale(0.03)), guard.subtract(x.scale(0.03)), pommel.subtract(x.scale(0.03)), pommel.add(x.scale(0.03)), 0, 0, 0.1F, 0.2F, dark, dark, dark, dark);
        p.beam(guard, tip, 0.11F, 0.03F, 0xF040C0, 0.8F * alpha, 0.8F * alpha);
        p.sprite(Tex.GLOW, pommel, 0.13F, 0, 0xFFC8F0, alpha);
        p.sprite(Tex.GLOW, at.add(way.scale(0.2)), 0.62F, 0, 0xF040C0, 0.35F * alpha);
    }

    private static void mushroom(Painter p, Vec3 at, float s, int seed, float age) {
        if (s < 0.03F) return;
        int n = 8, cap = seed % 2 == 0 ? 0xFF9C3CD8 : 0xFF6CB02C, rim = seed % 2 == 0 ? 0xFFE8A0FF : 0xFFE0FF8C, foot = 0xFFE8E0C0, shade = 0xFFA8A078;
        Vec3 lean = circle(seed * 1.9, 0.12), neck = at.add(lean.add(0, 0.75, 0).scale(s)), top = neck.add(0, 0.42 * s, 0);
        double puff = 1 + 0.06 * Math.sin(age * 0.25 + seed);
        for (int i = 0; i < n; i++) {
            Vec3 a = circle(i * Math.PI * 2 / n, 1), b = circle((i + 1) * Math.PI * 2 / n, 1);
            int light = i < n / 2 ? foot : shade;
            p.face(Tex.FLESH, at.add(a.scale(0.13 * s)), at.add(b.scale(0.13 * s)), neck.add(b.scale(0.09 * s)), neck.add(a.scale(0.09 * s)), 0, 0, 0.25F, 1, light, light, light, light);
            Vec3 ra = neck.add(a.scale(0.5 * s * puff)).subtract(0, 0.07 * s, 0), rb = neck.add(b.scale(0.5 * s * puff)).subtract(0, 0.07 * s, 0), ma = neck.add(a.scale(0.34 * s * puff)).add(0, 0.27 * s, 0), mb = neck.add(b.scale(0.34 * s * puff)).add(0, 0.27 * s, 0);
            p.face(Tex.FLESH, ra, rb, mb, ma, i / 8F, 0.5F, (i + 1) / 8F, 1, rim, rim, cap, cap);
            p.face(Tex.FLESH, ma, mb, top, top, i / 8F, 0, (i + 1) / 8F, 0.5F, cap, cap, cap, cap);
            p.face(Tex.FLESH, ra, rb, neck, neck, 0, 0, 0.2F, 0.4F, rim, rim, 0xFF604878, 0xFF604878);
            if (i % 2 == 0) p.sprite(Tex.GLOW, ma.add(a.scale(0.05 * s)), 0.11F * s, 0, 0xFFFFC0, 0.9F);
        }
        p.sprite(Tex.GLOW, neck, 0.9F * s, 0, seed % 2 == 0 ? 0xB04CFF : 0x9CF040, 0.35F);
    }

    private static void hole(Painter p, Vec3 at, float age, float grow) {
        if (grow < 0.02F) return;
        float r = 1.25F * grow * (1 + 0.03F * Mth.sin(age * 0.7F));
        Vec3 view = p.camera.subtract(at).normalize();
        // light bent around it, always facing whoever looks
        p.disc(Tex.GLOW, at.subtract(view.scale(r)), view, r * 4.4F, 0, 0x9C2CFF, 0.6F);
        p.disc(Tex.RING, at.subtract(view.scale(r * 0.2)), view, r * 1.62F, age * 0.05F, 0xFFB0EC, 1);
        p.disc(Tex.RING, at.subtract(view.scale(r * 0.2)), view, r * 1.48F, -age * 0.07F, 0xF040C0, 1);
        // the disc of what is falling in: bands that turn faster near the centre
        Vec3 axis = new Vec3(0.28, 1, 0.12).normalize(), x = Painter.side(axis), y = axis.cross(x);
        int bands = 5, steps = 28;
        double[] radius = {1.35, 1.75, 2.2, 2.75, 3.3, 3.9};
        int[] rgb = {0xFFFFFF, 0xFFC8F0, 0xF860D0, 0xB83CF0, 0x5C28C8, 0x28106C};
        float[] alpha = {1, 0.95F, 0.85F, 0.65F, 0.4F, 0};
        for (int band = 0; band < bands; band++)
            for (int i = 0; i < steps; i++) {
                double a0 = i * Math.PI * 2 / steps, a1 = (i + 1) * Math.PI * 2 / steps;
                Vec3 d0 = x.scale(Math.cos(a0)).add(y.scale(Math.sin(a0))), d1 = x.scale(Math.cos(a1)).add(y.scale(Math.sin(a1)));
                int in = Painter.argb(rgb[band], alpha[band]), out = Painter.argb(rgb[band + 1], alpha[band + 1]);
                float u = i * 2F / steps + age * 0.03F * (bands - band) * 0.5F, v = band * 0.2F;
                p.face(Tex.WIND, at.add(d0.scale(radius[band] * r)), at.add(d1.scale(radius[band] * r)), at.add(d1.scale(radius[band + 1] * r)), at.add(d0.scale(radius[band + 1] * r)), u, v, u + 2F / steps, v + 0.2F, in, in, out, out);
            }
        p.disc(Tex.SIGIL_ARCANE, at, axis, r * 4.4F, age * 0.05F, 0xF040C0, 0.55F * grow);
        // and the darkness itself
        int rows = 8, columns = 14, black = 0xFF030006;
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < columns; j++) {
                double b0 = i * Math.PI / rows, b1 = (i + 1) * Math.PI / rows, a0 = j * Math.PI * 2 / columns, a1 = (j + 1) * Math.PI * 2 / columns;
                p.face(Tex.STONE, at.add(ball(a0, b0).scale(r)), at.add(ball(a1, b0).scale(r)), at.add(ball(a1, b1).scale(r)), at.add(ball(a0, b1).scale(r)), 0, 0, 1, 1, black, black, black, black);
            }
    }

    private static Vec3 ball(double a, double b) {
        return new Vec3(Math.cos(a) * Math.sin(b), Math.cos(b), Math.sin(a) * Math.sin(b));
    }

    /** when a blow falls: the same numbers as on the server, see SpellActs */
    private static final int SLAM = 22, SLAM_TIME = 10;

    private static void tentacles(Painter p, SpellEntity spell, Vec3 at, float age, float end) {
        float size = spell.size(), in = Fx.easeOut(age / 14);
        Fx.drawSigil(p, Tex.SIGIL_WATER, School.WATER, at.add(0, 0.09, 0), UP, size * in, age, 0.8F * end);
        for (int i = 0; i < 3; i++) p.disc(Tex.PUFF, at.add(0, 0.05 + i * 0.015, 0), UP, size * 0.95F * in, i * 2 + age * 0.01F, i == 2 ? 0x1C2C5C : 0x080818, 0.85F * end);
        Entity prey = spell.prey();
        int blow = (int) (age / SLAM);
        for (int i = 0; i < 7; i++) {
            double a = i == 0 ? 0 : i * Math.PI / 3 + 0.4;
            Vec3 foot = at.add(circle(a, i == 0 ? 0 : size * 0.52)), out = i == 0 ? circle(age * 0.02, 0.01) : circle(a, 1);
            float up = Fx.easeOut((age - 3 - i * 2) / 14) * end, tall = (i == 0 ? 5.2F : 3.7F + i % 3 * 0.45F) * up;
            if (up < 0.03F) continue;
            // one of them each time: rises, and comes down on its prey
            float hit = 0;
            Vec3 to = null;
            if (blow > 0 && i == blow % 7 && age > 18) {
                float s = age % SLAM;
                hit = s < 5 ? -s / 5 * 0.35F : s < SLAM_TIME ? Mth.lerp((s - 5) / (SLAM_TIME - 5), -0.35F, 1) : Math.max(0, 1 - (s - SLAM_TIME) / 9);
                to = prey == null ? at.add(circle(age, 3)) : prey.getPosition(p.partial);
            }
            int n = 16;
            Vec3[] spine = new Vec3[n + 1];
            double[] radius = new double[n + 1];
            Vec3 toward = to == null ? out : to.subtract(foot).multiply(1, 0, 1), side = new Vec3(-out.z, 0, out.x);
            for (int k = 0; k <= n; k++) {
                double s = k / (double) n, wave = Math.sin(age * 0.14 - s * 4 + i * 1.7) * 0.75 * s, wave2 = Math.cos(age * 0.11 - s * 3 + i) * 0.55 * s, curl = Math.pow(s, 3) * 1.1;
                Vec3 free = foot.add(0, tall * (s - 0.22 * Math.pow(s, 4)), 0).add(side.scale(wave)).add(out.scale(wave2 - curl * 0.7));
                if (hit != 0) {
                    double reach = Math.max(2, toward.length());
                    Vec3 low = foot.add(toward.scale(s)).add(0, Math.sin(s * Math.PI) * Math.min(3, tall * 0.55) + 0.15, 0), high = foot.add(0, tall * 1.15 * s, 0).subtract(toward.scale(0.35 * s * s * 3 / reach));
                    free = free.lerp(hit > 0 ? low : high, Math.min(1, Math.abs(hit) * (hit < 0 ? 2.8 : 1)));
                }
                spine[k] = free;
                radius[k] = (i == 0 ? 0.5 : 0.36) * (1 - 0.86 * Math.pow(s, 1.1)) * Math.min(1, up * 1.4);
            }
            tube(p, Tex.FLESH, spine, radius, 9, 0x18284C, 0x2C8C9C, 0x6C3C9C);
            // suckers that shine along the inner side
            for (int k = 1; k < n; k++) {
                Vec3 along = spine[k + 1].subtract(spine[k - 1]).normalize(), inner = out.scale(-1).subtract(along.scale(out.scale(-1).dot(along)));
                inner = inner.lengthSqr() < 0.01 ? along.cross(side).normalize() : inner.normalize();
                Vec3 spot = spine[k].add(inner.scale(radius[k] * 1.03));
                p.disc(Tex.DROP, spot, inner, (float) radius[k] * 0.42F, 0, 0x9CF8F0, 0.9F * end);
                p.sprite(Tex.GLOW, spot, (float) radius[k] * 0.6F, 0, 0x40E8E0, 0.5F * end);
            }
        }
    }

    /** Round body along a line of points; lighter above, with a third colour below. */
    static void tube(Painter p, Tex tex, Vec3[] spine, double[] radius, int sides, int from, int to, int belly) {
        int n = spine.length;
        Vec3 along = spine[1].subtract(spine[0]).normalize(), x = Painter.side(along);
        Vec3[] last = null;
        int[] lastColors = null;
        for (int i = 0; i < n; i++) {
            along = spine[Math.min(n - 1, i + 1)].subtract(spine[Math.max(0, i - 1)]);
            along = along.lengthSqr() < 1.0E-8 ? UP : along.normalize();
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
                double light = 0.78 + 0.22 * out.y + 0.1 * out.x;
                int c = out.y < -0.35 ? Painter.mix(color, belly, 0.7F) : color;
                colors[j] = 0xFF000000 | Painter.mix(0, c, (float) Math.min(1, light)) | 0;
            }
            if (last != null) for (int j = 0; j < sides; j++) {
                float u = j % 4 / 4F, v = i % 4 / 4F;
                p.face(tex, last[j], last[j + 1], ring[j + 1], ring[j], u, v, u + 0.25F, v + 0.25F, lastColors[j], lastColors[j + 1], colors[j + 1], colors[j]);
            }
            last = ring;
            lastColors = colors;
        }
    }

    // ---- the spirit of a dragon

    private static void dragon(Painter p, SpellEntity spell, Vec3 at, Vec3 f, float age, float alpha) {
        if (alpha < 0.03F) return;
        Vec3 r = f.cross(UP);
        r = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
        Vec3 u = r.cross(f).normalize();
        double beat = Math.sin(age * 0.42);
        Vec3 chest = at.add(u.scale(beat * -0.25));
        float s = 1.25F;
        // body from the nose to the tip of the tail, that waves like a flag
        int n = 26;
        Vec3[] spine = new Vec3[n + 1];
        float[] wide = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, along = 3.6 - t * 10.4, wave = Math.max(0, t - 0.4);
            double neck = Math.max(0, 1 - t / 0.3);
            spine[i] = chest.add(f.scale(along * s)).add(u.scale((0.55 * Math.sin(neck * Math.PI * 0.9) + Math.sin(age * 0.3 - t * 7) * wave * 1.1) * s)).add(r.scale(Math.sin(age * 0.22 - t * 6) * wave * 1.9 * s));
            wide[i] = (float) (s * (t < 0.3 ? 0.24 + 0.42 * Math.pow(t / 0.3, 1.5) : 0.66 * Math.pow(1 - (t - 0.3) / 0.7, 1.15) + 0.02));
        }
        body(p, spine, wide, r, age, alpha);
        for (int i = 2; i < n - 1; i++) {       // crest
            Vec3 along = spine[i - 1].subtract(spine[i + 1]).normalize(), up = r.cross(along).normalize();
            p.crystal(spine[i].add(up.scale(wide[i] * 0.85)), up.subtract(along.scale(0.8)).normalize(), (0.28F + wide[i] * 0.55F) * s, 0.09F * s, 0, 0xFFB8EC, 0.9F * alpha);
        }
        Vec3 fin = spine[n];
        for (int side = -1; side <= 1; side += 2) p.beam(spine[n - 1], fin.subtract(f.scale(0.9 * s)).add(r.scale(side * 0.55 * s)), 0.3F * s, 0, 0xF040C0, alpha, 0.2F * alpha);
        head(p, spine[0], f, r, u, s, age, alpha);

        for (int side = -1; side <= 1; side += 2) {
            // wings: arm, wrist, and four long fingers with the skin between them
            double lift = 0.25 + beat * 0.6, lift2 = lift - 0.2 + 0.45 * Math.sin(age * 0.42 - 0.9);
            Vec3 shoulder = chest.add(f.scale(0.7 * s)).add(r.scale(side * 0.42 * s)).add(u.scale(0.35 * s));
            Vec3 arm = r.scale(side * Math.cos(lift)).add(u.scale(Math.sin(lift))).add(f.scale(0.35)).normalize(), wrist = shoulder.add(arm.scale(2.5 * s));
            Vec3 hand = r.scale(side * Math.cos(lift2)).add(u.scale(Math.sin(lift2)));
            Vec3[] tips = new Vec3[5];
            for (int k = 0; k < 4; k++) {
                double open = 0.05 + k * 0.42;
                tips[k] = wrist.add(hand.scale(Math.cos(open)).subtract(f.scale(Math.sin(open))).scale((3.9 - k * 0.45) * s));
            }
            tips[4] = chest.subtract(f.scale(2.3 * s)).add(r.scale(side * 0.35 * s));
            for (int k = 0; k < 4; k++) {
                // the edge of the skin hangs in a curve from finger to finger
                Vec3 a = tips[k], b = tips[k + 1], sag = a.lerp(b, 0.5).lerp(k == 3 ? shoulder : wrist, 0.2), root = k == 3 ? shoulder : wrist;
                int in = Painter.argb(0x7C2CD8, 0.62F * alpha), edge = Painter.argb(0xF860D0, 0.8F * alpha), mid = Painter.argb(0xB040E8, 0.6F * alpha);
                float flow = age * 0.012F;
                p.face(Tex.WATER, wrist, k == 3 ? shoulder : wrist, sag, a, flow, 0, flow + 0.5F, 0.5F, in, in, mid, edge);
                p.face(Tex.WATER, root, root, b, sag, flow, 0, flow + 0.5F, 0.5F, in, in, edge, mid);
                p.beam(a, sag, 0.05F * s, 0.05F * s, 0xFFB0EC, 0.8F * alpha, 0.8F * alpha);
                p.beam(sag, b, 0.05F * s, 0.05F * s, 0xFFB0EC, 0.8F * alpha, 0.8F * alpha);
                p.beam(wrist, a, 0.13F * s, 0.03F * s, 0xFFD0F4, alpha, 0.7F * alpha);
            }
            p.beam(shoulder, wrist, 0.24F * s, 0.17F * s, 0xF860D0, alpha, alpha);
            p.beam(shoulder, wrist, 0.1F * s, 0.07F * s, 0xFFFFFF, alpha, alpha);
            p.crystal(wrist, f.add(u.scale(0.5)).normalize(), 0.5F * s, 0.07F * s, 0, 0xFFD8F6, alpha);
            // claws against the body
            for (int leg = 0; leg < 2; leg++) {
                Vec3 hip = chest.subtract(f.scale((leg * 2.1 - 0.6) * s)).add(r.scale(side * 0.4 * s)).subtract(u.scale(0.35 * s)), foot = hip.subtract(f.scale(0.7 * s)).subtract(u.scale(0.45 * s));
                p.beam(hip, foot, 0.2F * s, 0.1F * s, 0xC050F0, 0.9F * alpha, 0.9F * alpha);
                for (int toe = -1; toe <= 1; toe++) p.crystal(foot, f.scale(-0.7).add(r.scale(toe * 0.4)).subtract(u.scale(0.5)).normalize(), 0.35F * s, 0.05F * s, 0, 0xFFD8F6, alpha);
            }
        }
        p.sprite(Tex.GLOW, chest, 5.5F * s, 0, 0xB030E0, 0.35F * alpha);
        p.sprite(Tex.GLOW, chest, 1.1F * s, 0, 0xFFD0F4, 0.8F * alpha);
    }

    private static void body(Painter p, Vec3[] spine, float[] wide, Vec3 right, float age, float alpha) {
        int sides = 12, n = spine.length;
        Vec3[][] points = new Vec3[n][sides + 1];
        int[][] colors = new int[n][sides + 1];
        for (int i = 0; i < n; i++) {
            Vec3 along = spine[Math.max(0, i - 1)].subtract(spine[Math.min(n - 1, i + 1)]).normalize(), x = right.subtract(along.scale(right.dot(along))).normalize(), y = x.cross(along);
            Vec3 view = p.camera.subtract(spine[i]).normalize();
            for (int j = 0; j <= sides; j++) {
                double a = j * Math.PI * 2 / sides;
                Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                points[i][j] = spine[i].add(out.scale(wide[i]));
                float rim = 1 - Math.abs((float) out.dot(view)), pulse = 0.5F + 0.5F * Mth.sin(age * 0.5F - i * 0.7F);
                colors[i][j] = Painter.argb(Painter.mix(Painter.mix(0x8C30E0, 0xF040C0, pulse), 0xFFD8F6, rim * 0.8F), alpha * (0.55F + 0.45F * rim));
            }
        }
        p.sheet(points, colors, age * 0.05F);
        for (int i = 0; i + 1 < n; i++) p.beam(spine[i], spine[i + 1], wide[i] * 0.8F, wide[i + 1] * 0.8F, 0xF860D0, 0.55F * alpha, 0.55F * alpha);
    }

    private static void head(Painter p, Vec3 at, Vec3 f, Vec3 r, Vec3 u, float s, float age, float alpha) {
        double open = 0.28 + 0.1 * Math.sin(age * 0.25);
        int top = Painter.argb(0xF880DC, 0.97F * alpha), dark = Painter.argb(0x8C30E0, 0.97F * alpha), pale = Painter.argb(0xFFE0F8, 0.97F * alpha);
        Vec3 back = at.subtract(f.scale(0.35 * s)), upper = f.add(u.scale(0.08)).normalize(), lower = f.subtract(u.scale(open)).normalize();
        for (int jaw = 0; jaw < 2; jaw++) {
            Vec3 way = jaw == 0 ? upper : lower, up = r.cross(way).normalize().scale(jaw == 0 ? 1 : -1);
            double l = jaw == 0 ? 1.55 : 1.35, w = jaw == 0 ? 0.42 : 0.32, h = jaw == 0 ? 0.4 : 0.18;
            Vec3 nose = back.add(way.scale(l * s)), brow = back.add(way.scale(l * 0.42 * s)).add(up.scale(h * s));
            for (int side = -1; side <= 1; side += 2) {
                Vec3 cheek = back.add(r.scale(side * w * s)), mid = back.add(way.scale(l * 0.5 * s)).add(r.scale(side * w * 0.72 * s)), lip = nose.add(r.scale(side * 0.13 * s)), ridge = nose.add(up.scale(h * 0.45 * s));
                Vec3 crown = back.add(up.scale(h * 0.9 * s));
                p.face(Tex.WATER, crown, brow, mid, cheek, 0, 0, 0.25F, 0.25F, top, pale, dark, dark);
                p.face(Tex.WATER, brow, ridge, lip, mid, 0, 0, 0.25F, 0.25F, pale, top, dark, dark);
                p.face(Tex.WATER, cheek, mid, back, back, 0, 0, 0.2F, 0.2F, dark, dark, dark, dark);
                p.beam(cheek, mid, 0.05F * s, 0.05F * s, 0xFFC0F0, alpha, alpha);
                p.beam(mid, lip, 0.05F * s, 0.05F * s, 0xFFC0F0, alpha, alpha);
                for (int tooth = 0; tooth < 4; tooth++)
                    p.crystal(cheek.lerp(mid, 0.5).lerp(lip, tooth / 3.6), up.scale(-1).add(way.scale(0.15)).normalize(), (tooth == 3 ? 0.24F : 0.15F) * s, 0.035F * s, 0, 0xFFFFFF, alpha);
                if (jaw == 0) {
                    p.crystal(crown.add(r.scale(side * 0.2 * s)), f.scale(-1).add(up.scale(0.45)).add(r.scale(side * 0.25)).normalize(), 1.35F * s, 0.1F * s, 0, 0xFFD8F6, alpha);
                    p.crystal(cheek, f.scale(-1).add(r.scale(side * 0.6)).normalize(), 0.65F * s, 0.07F * s, 0, 0xF8A0E4, alpha);
                    Vec3 eye = back.add(way.scale(0.5 * s)).add(up.scale(h * 0.72 * s)).add(r.scale(side * 0.3 * s));
                    p.sprite(Tex.GLOW, eye, 0.34F * s, 0, 0x60F0FF, alpha);
                    p.sprite(Tex.GLOW, eye, 0.14F * s, 0, 0xFFFFFF, alpha);
                }
            }
        }
        p.sprite(Tex.GLOW, back.add(f.scale(0.8 * s)), 0.6F * s, 0, 0xF040C0, 0.8F * alpha);
    }

    private static void trail(Painter p, SpellEntity spell, Vec3 head, float width, int rgb, float alpha) {
        List<Vec3> points = new ArrayList<>(spell.trail);
        Vec3 last = head;
        for (int i = 1; i < points.size(); i++) {
            float a = 1 - (i - 1F) / points.size(), b = 1 - (float) i / points.size();
            p.beam(last, points.get(i), width * a, width * b, rgb, alpha * a, alpha * b);
            last = points.get(i);
        }
    }
}
