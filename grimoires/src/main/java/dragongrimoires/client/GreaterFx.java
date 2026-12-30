package dragongrimoires.client;

import dragongrimoires.School;
import dragongrimoires.client.Painter.Tex;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Effects of the greater spells that the server sends: rays, columns, auras, domes, portals... */
final class GreaterFx {
    static final Vec3 UP = new Vec3(0, 1, 0);

    private GreaterFx() {
    }

    // ---- helpers

    static Entity entity(int id) {
        return Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(id);
    }

    /** in front of the eyes of whoever wears it, an effect would only cover the view */
    static boolean ownEyes(Entity entity) {
        return entity == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    /** once per frame on average {@code chance} of the times, never while the game is stopped */
    static boolean now(float chance) {
        return Fx.RANDOM.nextFloat() < chance && !Minecraft.getInstance().isPaused();
    }

    static Vec3 circle(double angle, double radius) {
        return new Vec3(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    /** something small of every element */
    static void mote(School school, Vec3 at, Vec3 motion, int life, float size) {
        switch (school) {
            case FIRE -> Fx.flame(at, motion, life, size, size * 0.4F, 0.5F, 0.9F);
            case ICE -> Fx.puff(at, motion, life, size, size * 0.3F, 0xFFFFFF, 0x6CC8FF, 0.8F, 0);
            case LIGHTNING -> Fx.spark(at, motion, life, size * 0.35F, 0xE8D0FF, 0);
            case WATER -> Fx.drop(at, motion.add(0, 0.12, 0), life, size * 0.6F);
            case PLANT -> PlantFx.leaf(at, motion, life, size, Fx.RANDOM.nextInt(3) == 0);
            case EARTH -> EarthFx.stone(at, motion, life, size * 0.5F, Fx.RANDOM.nextInt(3) == 0);
            case WIND -> WindFx.curl(at, motion, life, size * 0.7F, size * 1.4F, 0.8F);
            case ARCANE -> star(at, motion, life, size);
        }
    }

    /** Four-pointed star of pure magic that turns while it fades. */
    static void star(Vec3 at, Vec3 motion, int life, float size) {
        float roll = Fx.RANDOM.nextFloat() * 1.5F, spin = (Fx.RANDOM.nextFloat() - 0.5F) * 0.3F;
        int color = Painter.mix(0xF040C0, 0x8C5CFF, Fx.RANDOM.nextFloat());
        Fx.add(life, (p, age, t) -> {
            double way = (1 - Math.pow(0.92, age)) / 0.08;
            star(p, at.add(motion.scale(way)), size * (1 - t * t), roll + spin * age, color, Fx.fade(t));
        });
    }

    static void star(Painter p, Vec3 at, float size, float roll, int rgb, float alpha) {
        for (int i = 0; i < 2; i++) {
            double a = roll + i * Math.PI / 2;
            Vec3 d = p.right.scale(Math.cos(a) * size).add(p.up.scale(Math.sin(a) * size));
            p.beam(at.subtract(d), at, 0, size * 0.22F, rgb, 0, alpha);
            p.beam(at, at.add(d), size * 0.22F, 0, rgb, alpha, 0);
        }
        p.sprite(Tex.GLOW, at, size * 0.7F, 0, rgb, alpha * 0.8F);
        p.sprite(Tex.GLOW, at, size * 0.28F, 0, 0xFFFFFF, alpha);
    }

    /** Sword stroke: a moon of light, sharp outside. @param open part of the arc already drawn, 0 to 1 */
    static void crescent(Painter p, Vec3 centre, Vec3 forward, Vec3 side, float radius, float width, float open, int rgb, int core, float alpha) {
        int steps = 20;
        for (int i = 0; i < steps * open; i++) {
            double a0 = -1.35 + 2.7 * i / steps, a1 = -1.35 + 2.7 * (i + 1) / steps;
            Vec3 d0 = forward.scale(Math.cos(a0)).add(side.scale(Math.sin(a0))), d1 = forward.scale(Math.cos(a1)).add(side.scale(Math.sin(a1)));
            double w0 = Math.cos(a0 * 1.16) * width, w1 = Math.cos(a1 * 1.16) * width;
            Vec3 o0 = centre.add(d0.scale(radius)), o1 = centre.add(d1.scale(radius)), i0 = centre.add(d0.scale(radius - Math.max(0, w0))), i1 = centre.add(d1.scale(radius - Math.max(0, w1)));
            float u = i / (float) steps;
            p.face(Tex.WATER, i0, i1, o1, o0, u, 0, u + 1F / steps, 0.5F, Painter.argb(rgb, 0), Painter.argb(rgb, 0), Painter.argb(rgb, alpha), Painter.argb(rgb, alpha));
            p.beam(o0, o1, 0.05F * radius, 0.05F * radius, core, alpha, alpha);
        }
    }

    // ---- lines

    static void ray(School school, Vec3 a, Vec3 b, float thick, int life) {
        long seed = Fx.RANDOM.nextLong();
        Vec3 way = b.subtract(a).normalize(), x = Painter.side(way), y = way.cross(x);
        double length = a.distanceTo(b);
        boolean big = life > 12;
        Fx.add(life, (p, age, t) -> {
            float on = big ? Fx.easeOut(age / 3) * Math.min(1, (1 - t) * 2.2F) : 1 - t;
            float w = thick * on * (1 + 0.12F * Mth.sin(age * 2.1F));
            p.beam(a, b, w * 3.4F, w * 4, school.color, 0.4F * on, 0.4F * on);
            p.beam(a, b, w * 1.7F, w * 2, school.color, 0.9F * on, 0.9F * on);
            p.beam(a, b, w * 0.9F, w, school.core, on, on);
            p.beam(a, b, w * 0.45F, w * 0.5F, 0xFFFFFF, on, on);
            p.sprite(Tex.GLOW, a, w * 5, 0, school.color, on);
            p.sprite(Tex.GLOW, a, w * 2.4F, 0, 0xFFFFFF, on);
            p.sprite(Tex.GLOW, b, w * 7, 0, school.color, on);
            p.sprite(Tex.GLOW, b, w * 3, 0, 0xFFFFFF, on);
            // two strands that wind around it
            for (int strand = 0; strand < 2; strand++) {
                Vec3 last = null;
                int n = (int) Math.min(60, length * 2);
                for (int i = 0; i <= n; i++) {
                    double turn = i * 0.42 - (big ? age * 0.7 : seed % 7 + age * 0.7) + strand * Math.PI, r = thick * (1.5 + 0.35 * Math.sin(i * 0.31));
                    Vec3 at = a.lerp(b, i / (double) n).add(x.scale(Math.cos(turn) * r)).add(y.scale(Math.sin(turn) * r));
                    if (last != null) p.beam(last, at, thick * 0.22F, thick * 0.22F, school.core, 0.75F * on, 0.75F * on);
                    last = at;
                }
            }
            if (!big) return;
            for (int i = 0; i < 3; i++) p.bolt(a, b, 0.05F * on, school.color, school.core, on, seed + i * 31 + (long) (age / 2), 1);
            for (int i = 0; i < 5; i++) p.disc(Tex.RING, a.lerp(b, (i + (age * 0.05) % 1) / 5), way, thick * (1.9F + 0.5F * Mth.sin(i + age * 0.4F)), 0, school.core, 0.7F * on);
        });
        for (int i = 0; i < (big ? 50 : 3); i++) {
            Vec3 at = a.lerp(b, Fx.RANDOM.nextFloat()), out = Fx.randomDirection();
            mote(school, at.add(out.scale(thick)), out.scale(0.04 + 0.08 * Fx.RANDOM.nextFloat()), 12 + Fx.RANDOM.nextInt(10), 0.14F);
        }
        if (school == School.FIRE) for (int i = 0; i < 4; i++) Fx.flame(b, Fx.randomDirection().scale(0.09).subtract(way.scale(0.08)), 12, 0.25F, 0.6F, 0.4F, 0.9F);
        if (big) Fx.shake(a, 1.6F, 30);
    }

    /** The ground opens from a to b, and light comes out of it. */
    static void rift(Vec3 a, Vec3 b, float width, int life) {
        Vec3 way = b.subtract(a).multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x);
        int n = 16;
        Vec3[] middle = new Vec3[n + 1];
        double[] wide = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            middle[i] = a.lerp(b, i / (double) n).add(side.scale(i % n == 0 ? 0 : Fx.RANDOM.nextGaussian() * 0.28)).add(0, 0.06, 0);
            wide[i] = width * (i % n == 0 ? 0.03 : 0.28 + 0.2 * Fx.RANDOM.nextFloat());
        }
        Fx.add(life, (p, age, t) -> {
            float reach = Math.min(1, age / 18), end = Math.min(1, (life - age) / 14);
            for (int i = 0; i < n * reach; i++) {
                Vec3 l0 = middle[i].subtract(side.scale(wide[i] * end)), r0 = middle[i].add(side.scale(wide[i] * end)), l1 = middle[i + 1].subtract(side.scale(wide[i + 1] * end)), r1 = middle[i + 1].add(side.scale(wide[i + 1] * end));
                p.face(Tex.STONE, l0, r0, r1, l1, 0, 0, 1, 1, 0xFF140A08, 0xFF140A08, 0xFF140A08, 0xFF140A08);
                Vec3 m0 = middle[i].add(0, 0.02, 0), m1 = middle[i + 1].add(0, 0.02, 0);
                p.beam(m0, m1, 0.3F * width, 0.3F * width, 0xFF9A28, 0.9F * end, 0.9F * end);
                p.beam(m0, m1, 0.1F * width, 0.1F * width, 0xFFF4C0, end, end);
                // light that rises
                double high = 0.9 + 0.5 * Math.sin(age * 0.4 + i);
                p.quad(Tex.BEAM, m0, m0.add(0, high, 0), m1.add(0, high, 0), m1, 0.5F, 0, 1, 1, Painter.argb(0xFFA030, 0.35F * end), Painter.argb(0xFFA030, 0.35F * end));
            }
        });
        for (int i = 1; i < n; i++) {
            Vec3 at = middle[i];
            int k = i;
            Fx.add(i + 3, (p, age, t) -> {
                if (age < k + 1 || !now(0.9F)) return;
                EarthFx.stone(at, new Vec3(Fx.RANDOM.nextGaussian() * 0.08, 0.22 + Fx.RANDOM.nextFloat() * 0.2, Fx.RANDOM.nextGaussian() * 0.08), 24, 0.1F + Fx.RANDOM.nextFloat() * 0.12F, Fx.RANDOM.nextInt(4) == 0);
                Fx.puff(at, new Vec3(Fx.RANDOM.nextGaussian() * 0.05, 0.08, Fx.RANDOM.nextGaussian() * 0.05), 22, 0.4F, 1.1F, 0xE8C894, 0x7A5636, 0.4F, 0);
            });
            for (int s = -1; s <= 1; s += 2) if ((i + s) % 2 == 0) EarthFx.fang(at.add(side.scale(s * 0.55 * width)), UP.add(side.scale(s * 0.7)), 0.8F + Fx.RANDOM.nextFloat() * 0.8F, life - i, i * 3 + s);
        }
        Fx.shake(a, 2, 26);
    }

    static void slash(School school, Vec3 at, Vec3 way, float size, int life, int seed) {
        Vec3 x = Painter.side(way), y = way.cross(x);
        double a = seed * 1.9 + Fx.RANDOM.nextFloat();
        Vec3 side = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
        Fx.add(life, (p, age, t) -> crescent(p, at.subtract(way.scale(size * 0.7)), way, side, size * (1 + 0.2F * t), size * 0.6F, Fx.easeOut(t * 3), school.color, school.core, 1 - t));
        Fx.flash(at, size * 0.9F, life, school.color, school.core);
        for (int i = 0; i < 7; i++) mote(school, at, side.scale(Fx.RANDOM.nextGaussian() * 0.12).add(way.scale(0.1)).add(Fx.randomDirection().scale(0.05)), 12, 0.14F);
    }

    // ---- columns

    static void pillar(School school, Vec3 at, float radius, int life) {
        float height = radius * (school == School.WATER ? 5.2F : 4.6F);
        Fx.sigil(school, at.add(0, 0.05, 0), UP, radius * 1.5F, life);
        if (school == School.WATER) {
            Fx.add(life, (p, age, t) -> {
                float up = Fx.easeOut(age / 6) * Math.min(1, (1 - t) * 2.4F), alpha = Math.min(1, (1 - t) * 3);
                for (int layer = 0; layer < 2; layer++) {
                    int rows = 12, columns = 14;
                    Vec3[][] points = new Vec3[rows + 1][columns + 1];
                    int[][] colors = new int[rows + 1][columns + 1];
                    for (int i = 0; i <= rows; i++) {
                        double s = i / (double) rows, open = Math.pow(s, 5) * 0.9, r = radius * (layer == 0 ? 0.72 : 0.42) * (1 - 0.35 * s + open) * (1 + 0.08 * Math.sin(age * 0.9 - s * 9));
                        for (int j = 0; j <= columns; j++) {
                            double a = j * Math.PI * 2 / columns + s * 1.5 + age * 0.12;
                            points[i][j] = at.add(circle(a, r)).add(0, height * up * (s - open * 0.12), 0);
                            colors[i][j] = Painter.argb(Painter.mix(layer == 0 ? 0x2C7CF0 : 0x9CF0FF, 0xFFFFFF, (float) (s * s * 0.9)), alpha * (layer == 0 ? 0.75F : 0.9F));
                        }
                    }
                    p.sheet(points, colors, -age * 0.12F);
                }
                p.sprite(Tex.GLOW, at.add(0, height * up * 0.5, 0), radius * 2.2F, 0, 0x2C8CFF, 0.4F * alpha);
                if (t < 0.7F && now(0.9F)) for (int i = 0; i < 3; i++) {
                    Vec3 out = circle(Fx.RANDOM.nextFloat() * 6.28, 0.05 + 0.12 * Fx.RANDOM.nextFloat());
                    Fx.drop(at.add(0, height * up * 0.95, 0), out.add(0, 0.16, 0), 24, 0.12F);
                    Fx.foam(at.add(0, height * up, 0), out.scale(0.7), 12, 0.35F, 0.8F, 0.4F);
                }
            });
            for (int i = 0; i < 18; i++) Fx.foam(at.add(circle(i * 0.35, radius * 0.6)), circle(i * 0.35, 0.1).add(0, 0.05, 0), 18, 0.4F, 0.9F, 0.45F);
        } else {
            Fx.add(life, (p, age, t) -> {
                float up = Fx.easeOut((age - 3) / 5), alpha = Math.min(1, (1 - t) * 2.5F);
                if (age < 3) return;
                for (int layer = 0; layer < 3; layer++)
                    WindFx.funnel(p, at, height * up * (1 - layer * 0.1), radius * (0.85 - layer * 0.22), radius * (0.6 - layer * 0.17), 1.4, 0.12, age * 2, 0.05F + layer * 0.02F, layer == 0 ? 0xE83C08 : layer == 1 ? 0xFF9420 : 0xFFF0A8, alpha);
                p.beam(at, at.add(0, height * up * 1.15, 0), radius * 1.3F, radius * 0.4F, 0xFF7A1C, 0.85F * alpha, 0);
                p.beam(at, at.add(0, height * up, 0), radius * 0.5F, radius * 0.15F, 0xFFF0B0, alpha, 0);
                if (t < 0.75F && now(1)) for (int i = 0; i < 4; i++) {
                    Vec3 out = circle(Fx.RANDOM.nextFloat() * 6.28, radius * 0.6 * Math.sqrt(Fx.RANDOM.nextFloat()));
                    Fx.flame(at.add(out).add(0, Fx.RANDOM.nextFloat() * height * 0.6, 0), out.scale(0.03).add(0, 0.16 + Fx.RANDOM.nextFloat() * 0.16, 0), 14 + Fx.RANDOM.nextInt(10), 0.55F * radius, 0.25F, Fx.RANDOM.nextFloat() * 1.3F, 0.95F);
                }
            });
            for (int i = 0; i < 14; i++) Fx.spark(at.add(0, 0.2, 0), circle(i * 0.45, 0.12).add(0, 0.25 + Fx.RANDOM.nextFloat() * 0.2, 0), 26, 0.05F, 0xFFC85A, 0.025F);
        }
        Fx.shake(at, 0.7F, 18);
    }

    /** A crystal comes down from the sky and breaks. */
    static void shardfall(Vec3 at, int life, int seed) {
        double a = seed * 2.4;
        Vec3 way = new Vec3(Math.cos(a) * 0.28, -1, Math.sin(a) * 0.28).normalize();
        float length = 1.7F + seed % 3 * 0.4F;
        int rgb = seed % 2 == 0 ? 0xC88CFF : 0xFFC868;
        Fx.add(9, (p, age, t) -> {
            Vec3 tip = at.subtract(way.scale((1 - t) * 13));
            p.beam(tip.subtract(way.scale(length * 3.5)), tip, 0, 0.45F, rgb, 0, 0.8F);
            p.crystal(tip.subtract(way.scale(length)), way, length, length * 0.2F, age * 0.2F, rgb, 0.97F);
            p.crystal(tip.subtract(way.scale(length)), way.scale(-1), length * 0.6F, length * 0.2F, age * 0.2F, rgb, 0.97F);
            p.sprite(Tex.GLOW, tip, 0.9F, 0, rgb, 0.6F);
        });
        Fx.add(life, (p, age, t) -> {
            if (age < 9) return;
            float end = Math.min(1, (life - age) / 6);
            p.crystal(at.subtract(way.scale(length * 0.8)), way, length * end, length * 0.2F, seed, rgb, 0.95F * end);
            p.crystal(at.subtract(way.scale(length * 0.8)), way.scale(-1), length * 0.6F * end, length * 0.2F, seed, rgb, 0.95F * end);
            p.disc(Tex.RING, at.add(0, 0.1, 0), UP, (age - 8) * 0.22F, 0, rgb, Math.max(0, 1 - (age - 8) / 10));
        });
        Fx.add(10, (p, age, t) -> {
            if (age < 9 || !now(1)) return;
            for (int i = 0; i < 5; i++) EarthFx.stone(at.add(0, 0.2, 0), Fx.randomDirection().scale(0.16).add(0, 0.2, 0), 20, 0.12F, true);
            Fx.flash(at.add(0, 0.4, 0), 1.6F, 8, rgb, 0xFFFFFF);
        });
    }

    // ---- around somebody

    /** Rings of light climb the body, with something of the element that heals. */
    static void heal(School school, int id, Vec3 at, float height, int life) {
        Entity target = entity(id);
        float wide = target == null ? 0.6F : target.getBbWidth() * 0.6F + 0.35F;
        Fx.add(life, (p, age, t) -> {
            Vec3 feet = target == null ? at : target.getPosition(p.partial);
            boolean own = target != null && ownEyes(target);
            float alpha = Fx.fade(t) * Math.min(1, age / 4) * (own ? 0.45F : 1);
            for (int i = 0; i < 3; i++) {
                float s = (age / life * 1.5F + i / 3F) % 1;
                p.disc(Tex.RING, feet.add(0, 0.05 + s * height * (own ? 0.5 : 1.1), 0), UP, wide * (1.1F - 0.25F * s), age * 0.1F, i == 1 ? school.core : school.color, alpha * Mth.sin(s * Mth.PI));
            }
            if (!own) for (int strand = 0; strand < 2; strand++) {
                Vec3 last = null;
                for (int i = 0; i <= 14; i++) {
                    double s = i / 14.0, a = s * 6.5 - age * 0.35 + strand * Math.PI;
                    Vec3 now = feet.add(circle(a, wide * (1 - 0.3 * s))).add(0, s * height * 1.1, 0);
                    float glow = (float) Math.sin(s * Math.PI) * alpha;
                    if (last != null) p.beam(last, now, 0.06F, 0.06F, strand == 0 ? school.core : 0xFFF4B0, glow, glow);
                    last = now;
                }
            }
            p.sprite(Tex.GLOW, feet.add(0, height * 0.5, 0), height * 0.9F, 0, school.color, 0.28F * alpha);
            if (age < life - 8 && now(0.55F)) {
                Vec3 out = circle(Fx.RANDOM.nextFloat() * 6.28, wide);
                mote(school, feet.add(out).add(0, 0.1 + Fx.RANDOM.nextFloat() * height * 0.4, 0), new Vec3(0, 0.07, 0), 18, 0.13F);
                cross(feet.add(out.scale(0.8)).add(0, 0.2 + Fx.RANDOM.nextFloat() * height * (own ? 0.3 : 0.7), 0), school);
            }
        });
        Fx.sigil(school, at.add(0, 0.05, 0), UP, wide * 1.7F, life);
    }

    /** little cross that rises: anybody understands it */
    private static void cross(Vec3 at, School school) {
        float size = 0.07F + Fx.RANDOM.nextFloat() * 0.05F;
        Fx.add(20, (p, age, t) -> {
            Vec3 now = at.add(0, age * 0.035, 0), r = p.right.scale(size), u = p.up.scale(size);
            float alpha = Fx.fade(t) * Math.min(1, age / 3);
            for (int k = 0; k < 2; k++) {
                int rgb = k == 0 ? school.color : 0xFFFFFF;
                p.beam(now.subtract(r), now.add(r), size * (k == 0 ? 0.8F : 0.35F), size * (k == 0 ? 0.8F : 0.35F), rgb, alpha, alpha);
                p.beam(now.subtract(u), now.add(u), size * (k == 0 ? 0.8F : 0.35F), size * (k == 0 ? 0.8F : 0.35F), rgb, alpha, alpha);
            }
        });
    }

    /** The armours: every element turns around the body in its own way. */
    static void aura(School school, int id, float radius, int life) {
        Fx.add(life, (p, age, t) -> {
            Entity entity = entity(id);
            if (entity == null || !entity.isAlive()) return;
            boolean own = ownEyes(entity);
            float grow = Fx.easeOut(age / 10), end = Math.min(1, (life - age) / 10), alpha = grow * end;
            // about to end: it blinks
            if (life - age < 50) alpha *= 0.65F + 0.35F * Mth.sin(age * 0.8F);
            Vec3 feet = entity.getPosition(p.partial);
            double h = entity.getBbHeight();
            Fx.drawSigil(p, Tex.sigil(school.ordinal()), school, feet.add(0, 0.05, 0), UP, (radius + 0.35F) * grow, age, 0.5F * alpha);
            int n = school == School.EARTH ? 10 : 6;
            for (int i = 0; i < n; i++) {
                int row = i % 2;
                double a = i * Math.PI * 2 / n + age * (row == 0 ? 0.06 : -0.045), y = h * (own ? 0.1 + row * 0.18 : 0.3 + row * 0.38) + 0.07 * Math.sin(age * 0.13 + i * 2);
                Vec3 out = circle(a, 1), at = feet.add(out.scale(radius * (2 - grow))).add(0, y, 0);
                switch (school) {
                    case FIRE -> {
                        p.rock(at, 0.17F * grow, age * 0.05F + i, age * 0.07F);
                        p.sprite(Tex.GLOW, at, 0.42F, 0, 0xFF6A14, 0.7F * alpha);
                        if (now(0.12F)) Fx.flame(at, new Vec3(0, 0.05, 0), 14, 0.2F, 0.06F, 0.6F, own ? 0.4F : 0.9F);
                    }
                    case ICE -> {
                        p.crystal(at.subtract(0, 0.2, 0), UP.add(out.scale(0.15)).normalize(), 0.62F * grow, 0.1F, age * 0.05F, 0xBFE9FF, 0.92F * alpha);
                        p.crystal(at.subtract(0, 0.2, 0), UP.scale(-1), 0.25F * grow, 0.1F, age * 0.05F, 0x8CD0F8, 0.92F * alpha);
                        if (now(0.06F)) Fx.puff(at, new Vec3(0, -0.02, 0), 22, 0.12F, 0.3F, 0xFFFFFF, 0x8CD0F8, own ? 0.15F : 0.35F, 0);
                    }
                    case LIGHTNING -> {
                        p.sprite(Tex.GLOW, at, 0.26F, 0, school.color, alpha);
                        p.sprite(Tex.GLOW, at, 0.1F, 0, 0xFFFFFF, alpha);
                        Vec3 other = feet.add(circle(a + Math.PI * 2 / n * 2, radius)).add(0, h * (own ? 0.1 + (1 - row) * 0.18 : 0.3 + (1 - row) * 0.38), 0);
                        if (((int) (age / 3) + i) % 3 == 0) p.bolt(at, other, 0.014F, school.color, school.core, 0.9F * alpha, (long) (age / 2) + i * 13, 0);
                    }
                    case PLANT -> {
                        // a ring of thorny branch
                        Vec3 next = feet.add(circle(a + Math.PI * 2 / 3 * (row == 0 ? 1 : -1), radius)).add(0, h * (own ? 0.1 + row * 0.18 : 0.3 + row * 0.38) + 0.1 * Math.sin(age * 0.1 + i), 0);
                        PlantFx.branch(p, at, next, feet.add(0, y, 0), radius, 0.055F * grow);
                        if (now(0.05F)) PlantFx.leaf(at, new Vec3(0, -0.01, 0), 22, 0.12F, i % 3 == 0);
                    }
                    case EARTH -> {
                        Vec3 up = UP.scale(0.95).add(out.scale(0.1)).normalize();
                        int rgb = i % 3 == 0 ? 0xFFFFFF : 0x8CF4F0;
                        p.crystal(at, up, 0.3F * grow, 0.15F, i, rgb, 0.95F * alpha);
                        p.crystal(at, up.scale(-1), 0.36F * grow, 0.15F, i, rgb, 0.95F * alpha);
                        if (now(0.03F)) star(at.add(out.scale(0.1)), Vec3.ZERO, 9, 0.24F);
                    }
                    default -> star(p, at, 0.2F, age * 0.05F, school.color, alpha);
                }
            }
            if (!own) p.sprite(Tex.GLOW, feet.add(0, h * 0.5, 0), radius * 1.7F, 0, school == School.EARTH ? 0x7CF0F0 : school.color, 0.2F * alpha);
        });
    }

    /** Ball of light made of hexagons; at a place, or around somebody. */
    static void dome(School school, int id, Vec3 place, float radius, int life) {
        boolean time = school == School.ARCANE && radius > 5;
        Fx.add(life, (p, age, t) -> {
            Entity entity = id == 0 ? null : entity(id);
            if (id != 0 && entity == null) return;
            boolean own = entity != null && ownEyes(entity);
            Vec3 at = entity == null ? place : entity.getPosition(p.partial).add(0, entity.getBbHeight() * 0.5, 0);
            float r = radius * Fx.easeOut(age / 10), alpha = Math.min(1, (life - age) / 10) * (own ? 0.35F : 1);
            int rows = radius > 5 ? 9 : 6, columns = radius > 5 ? 26 : 14;
            Vec3 view = p.camera.subtract(at).normalize();
            boolean inside = p.camera.distanceTo(at) < r;
            for (int i = 0; i < rows * 2; i++)
                for (int j = 0; j < columns; j++) {
                    double turn = age * 0.006, a = (j + (i & 1) * 0.5) * Math.PI * 2 / columns + turn, half = Math.PI / columns, b = (i + 0.5) * Math.PI / rows / 2 - Math.PI / 2, tall = Math.PI / rows / 4;
                    if (entity == null && b < -0.12) continue;
                    Vec3 d = dir(a, b);
                    // only the rim is seen from outside; from inside, a soft glimmer
                    float rim = 1 - Math.abs((float) d.dot(view)), wave = 0.5F + 0.5F * Mth.sin(age * 0.16F + i * 0.8F + Mth.sin(j * 1.3F) * 2), glow = alpha * (inside ? 0.1F + 0.2F * wave : 0.1F + 0.7F * rim * rim * (0.6F + 0.4F * wave));
                    Vec3 v0 = at.add(dir(a - half * 0.92, b - tall).scale(r)), v1 = at.add(dir(a + half * 0.92, b - tall).scale(r)), v2 = at.add(dir(a + half * 0.92, b + tall).scale(r)), v3 = at.add(dir(a - half * 0.92, b + tall).scale(r)),
                            top = at.add(dir(a, b + tall * 2.1).scale(r)), low = at.add(dir(a, b - tall * 2.1).scale(r));
                    float line = Math.min(0.05F, radius * 0.012F);
                    p.beam(v0, v3, line, line, school.color, glow, glow);
                    p.beam(v3, top, line, line, school.color, glow, glow);
                    p.beam(top, v2, line, line, school.color, glow, glow);
                    if (wave > 0.93F && !own) {
                        int c = Painter.argb(school.core, glow * 0.35F);
                        p.face(Tex.WATER, v0, v1, v2, v3, 0, 0, 0.5F, 0.25F, c, c, c, c);
                    }
                }
            if (!own && !inside) p.sprite(Tex.GLOW, at, r * 1.35F, 0, school.color, 0.2F * alpha);
            if (time) clock(p, place.add(0, 0.12, 0), r * 0.92F, age, alpha);
            if (now(0.5F) && age < life - 12) {
                Vec3 d = Fx.randomDirection();
                Vec3 spot = at.add(new Vec3(d.x, Math.abs(d.y), d.z).scale(r * (radius > 5 ? Fx.RANDOM.nextFloat() : 1)));
                if (school == School.ICE) for (int k = 0; k < 3; k++) Fx.puff(spot.add(Fx.randomDirection()), Fx.randomDirection().scale(0.01), 30, 0.05F, 0.05F, 0xFFFFFF, 0xC0ECFF, 0.9F, 0.0006F);
                else mote(school, spot, d.scale(0.01), 24, 0.16F);
            }
        });
    }

    private static Vec3 dir(double a, double b) {
        return new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b));
    }

    /** a clock on the floor whose hands go slower and slower */
    private static void clock(Painter p, Vec3 at, float r, float age, float alpha) {
        for (int i = 0; i < 12; i++) {
            Vec3 d = circle(i * Math.PI / 6, r);
            p.beam(at.add(d.scale(i % 3 == 0 ? 0.76 : 0.85)), at.add(d.scale(0.95)), 0.12F, 0.12F, 0xFFD8F6, 0.9F * alpha, 0.9F * alpha);
        }
        double hand = 5 * Math.log(1 + age * 0.09);
        for (int i = 0; i < 2; i++) {
            Vec3 d = circle(-hand * (i == 0 ? 1 : 0.0833 * 3), r * (i == 0 ? 0.72 : 0.45));
            p.beam(at.subtract(d.scale(0.12)), at.add(d), 0.3F, 0.1F, 0xF040C0, 0.9F * alpha, 0.9F * alpha);
            p.beam(at.subtract(d.scale(0.12)), at.add(d), 0.1F, 0.04F, 0xFFFFFF, alpha, alpha);
        }
        p.sprite(Tex.GLOW, at.add(0, 0.1, 0), 0.9F, 0, 0xF040C0, alpha);
    }

    static void ring(School school, Vec3 at, Vec3 way, float radius, int life) {
        Vec3 normal = way.normalize();
        Fx.add(life, (p, age, t) -> {
            float r = radius * (0.35F + 0.65F * Fx.easeOut(t));
            p.disc(Tex.RING, at, normal, r, age * 0.1F, school.color, 1 - t);
            p.disc(Tex.RING, at.add(normal.scale(0.12)), normal, r * 0.82F, -age * 0.1F, school.core, (1 - t) * 0.8F);
        });
        Vec3 x = Painter.side(normal), y = normal.cross(x);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
            mote(school, at.add(out.scale(radius * 0.5)), out.scale(radius * 0.05).add(normal.scale(0.14)), life + 5, 0.2F);
        }
    }

    /** A hole in the air: dark inside, with a rim that burns. */
    static void portal(School school, Vec3 at, Vec3 way, float radius, int life) {
        Vec3 normal = way.normalize(), x = Painter.side(normal), y = normal.cross(x);
        Fx.add(life, (p, age, t) -> {
            float r = radius * Fx.easeOut(age / 5) * Math.min(1, (life - age) / 5);
            for (int i = 0; i < 4; i++) p.disc(Tex.PUFF, at.add(normal.scale(i * 0.02 - 0.03)), normal, r * 1.05F, age * 0.1F * (i - 1.5F), i < 2 ? 0x12021E : 0x3C0A5C, 0.9F);
            for (int arm = 0; arm < 3; arm++) {
                Vec3 last = null;
                for (int i = 0; i <= 16; i++) {
                    double s = i / 16.0, a = arm * Math.PI * 2 / 3 + s * 4.2 - age * 0.5;
                    Vec3 now = at.add(x.scale(Math.cos(a) * r * s)).add(y.scale(Math.sin(a) * r * s));
                    if (last != null) p.beam(last, now, 0.05F * r, 0.05F * r, arm == 0 ? school.core : school.color, (float) s, (float) s);
                    last = now;
                }
            }
            p.disc(Tex.RING, at, normal, r * 1.12F, age * 0.2F, school.color, 1);
            p.disc(Tex.RING, at, normal, r * 1.02F, -age * 0.2F, school.core, 0.9F);
            p.disc(Tex.sigil(school.ordinal()), at.subtract(normal.scale(0.1)), normal, r * 1.45F, age * 0.06F, school.color, 0.7F);
            if (now(0.8F) && r > radius * 0.7F) {
                double a = Fx.RANDOM.nextFloat() * 6.28;
                Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                mote(school, at.add(out.scale(r * 1.1)), out.scale(0.03).add(normal.scale(Fx.RANDOM.nextGaussian() * 0.05)), 14, 0.12F * Math.min(2, radius));
            }
        });
    }

    static void mist(int id, int life) {
        Fx.add(life, (p, age, t) -> {
            if (!(entity(id) instanceof LivingEntity entity) || !entity.isAlive() || age > life - 10 || !now(0.6F)) return;
            Vec3 feet = entity.getPosition(p.partial);
            boolean own = ownEyes(entity);
            for (int i = 0; i < 2; i++) {
                Vec3 out = circle(Fx.RANDOM.nextFloat() * 6.28, 0.3 * Fx.RANDOM.nextFloat());
                Fx.puff(feet.add(out).add(0, (own ? 0.5 : 1.8) * Fx.RANDOM.nextFloat(), 0), out.scale(0.05).add(0, 0.006, 0), 20 + Fx.RANDOM.nextInt(12), 0.45F, 0.95F, 0xF4FCFF, 0x6CC0E8, own ? 0.12F : 0.34F, 0);
            }
            if (now(0.3F)) Fx.drop(feet.add(circle(Fx.RANDOM.nextFloat() * 6.28, 0.4)).add(0, 0.8, 0), new Vec3(0, 0.05, 0), 14, 0.06F);
        });
        if (entity(id) instanceof LivingEntity entity) for (int i = 0; i < 34; i++) {
            Vec3 out = Fx.randomDirection();
            Fx.puff(entity.position().add(0, 1, 0).add(out.scale(0.3)), out.scale(0.09), 24 + Fx.RANDOM.nextInt(12), 0.5F, 1.2F, 0xFFFFFF, 0x6CC0E8, 0.4F, 0);
        }
    }
}
