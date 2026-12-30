package dragongrimoires.client;

import dragongrimoires.School;
import dragongrimoires.client.Painter.Tex;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Short lived visual effects. */
final class Fx {
    @FunctionalInterface
    interface Drawing {
        /** @param age ticks since the effect started, with partial ticks; @param t the same from 0 to 1 */
        void draw(Painter painter, float age, float t);
    }

    private static final List<Fx> ACTIVE = new ArrayList<>(), ADDED = new ArrayList<>();
    static final Random RANDOM = new Random();
    static float shake;

    private final int life;
    private final Drawing drawing;
    private int age;

    private Fx(int life, Drawing drawing) {
        this.life = life;
        this.drawing = drawing;
    }

    static void add(int life, Drawing drawing) {
        if (ACTIVE.size() + ADDED.size() < 6000) ADDED.add(new Fx(life, drawing));
    }

    static void tick() {
        shake *= 0.82F;
        for (Iterator<Fx> i = ACTIVE.iterator(); i.hasNext(); ) {
            Fx fx = i.next();
            if (++fx.age >= fx.life) i.remove();
        }
        ACTIVE.addAll(ADDED);
        ADDED.clear();
    }

    static void clear() {
        ACTIVE.clear();
        ADDED.clear();
    }

    static void drawAll(Painter painter) {
        for (Fx fx : ACTIVE) {
            float age = fx.age + painter.partial;
            if (age < fx.life) fx.drawing.draw(painter, age, age / fx.life);
        }
    }

    static Vec3 randomDirection() {
        return new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian(), RANDOM.nextGaussian()).normalize();
    }

    static float easeOut(float t) {
        t = 1 - Math.clamp(t, 0F, 1F);
        return 1 - t * t * t;
    }

    /** 1 at the start, soft fade at the end */
    static float fade(float t) {
        return Math.clamp((1 - t) * 1.6F, 0F, 1F);
    }

    static void shake(Vec3 at, float strength, float range) {
        var player = Minecraft.getInstance().player;
        if (player != null) shake = Math.max(shake, strength * Math.max(0, 1 - (float) player.position().distanceTo(at) / range));
    }

    // ---- building blocks

    /** Soft particle: starts hot, takes the colour of the school and grows or shrinks while it slows down. */
    static void puff(Vec3 at, Vec3 motion, int life, float from, float to, int hot, int cold, float alpha, float gravity) {
        float roll = RANDOM.nextFloat() * Mth.TWO_PI, spin = (RANDOM.nextFloat() - 0.5F) * 0.15F;
        add(life, (p, age, t) -> {
            double way = (1 - Math.pow(0.9, age)) / 0.1;
            Vec3 pos = at.add(motion.scale(way)).add(0, -gravity * age * age * 0.5, 0);
            p.sprite(Tex.PUFF, pos, Mth.lerp(easeOut(t), from, to), roll + spin * age, Painter.mix(hot, cold, t * 1.8F), alpha * fade(t));
        });
    }

    private static final int[] FLAME = {0xFFF4B8, 0xFFC438, 0xFF7A14, 0xD83008, 0x7A1406, 0x2A1614};

    /** Flame that cools down on its way: pale yellow, orange, red and at last smoke. */
    static void flame(Vec3 at, Vec3 motion, int life, float from, float to, float heat, float alpha) {
        float roll = RANDOM.nextFloat() * Mth.TWO_PI, spin = (RANDOM.nextFloat() - 0.5F) * 0.2F, lift = 0.0025F + RANDOM.nextFloat() * 0.003F;
        add(life, (p, age, t) -> {
            double way = (1 - Math.pow(0.9, age)) / 0.1;
            Vec3 pos = at.add(motion.scale(way)).add(0, lift * age * age, 0);
            float c = Math.clamp(heat + t * (FLAME.length - 1.01F - heat), 0F, FLAME.length - 1.01F);
            int color = Painter.mix(FLAME[(int) c], FLAME[(int) c + 1], c % 1);
            float size = Mth.lerp(easeOut(t), from, to);
            p.sprite(Tex.FLAME, pos, size, roll + spin * age, color, alpha * fade(t));
            if (t < 0.45F) p.sprite(Tex.GLOW, pos, size * 1.1F, 0, 0xFF6A10, 0.10F * alpha * (1 - t / 0.45F));
        });
    }

    /** Tiny bright spark that leaves a line behind. */
    static void spark(Vec3 at, Vec3 motion, int life, float width, int rgb, float gravity) {
        add(life, (p, age, t) -> {
            Vec3 now = at.add(motion.scale(age)).add(0, -gravity * age * age * 0.5, 0);
            float before = Math.max(0, age - 1.6F);
            Vec3 tail = at.add(motion.scale(before)).add(0, -gravity * before * before * 0.5, 0);
            p.beam(tail, now, 0, width, rgb, 0, fade(t));
        });
    }

    static void flash(Vec3 at, float size, int life, int rgb, int core) {
        add(life, (p, age, t) -> {
            p.sprite(Tex.GLOW, at, size * (0.7F + 0.5F * easeOut(t)), 0, rgb, (1 - t) * (1 - t) * 0.6F);
            p.sprite(Tex.GLOW, at, size * 0.45F, 0, core, (1 - t) * (1 - t));
        });
    }

    static void ring(Vec3 at, Vec3 normal, float size, int life, int rgb) {
        add(life, (p, age, t) -> p.disc(Tex.RING, at, normal, size * easeOut(t), age * 0.02F, rgb, (1 - t) * 0.9F));
    }

    // ---- effects sent by the server

    static void sigil(School school, Vec3 at, Vec3 normal, float size, int life) {
        Tex tex = Tex.sigil(school.ordinal());
        add(life, (p, age, t) -> drawSigil(p, tex, school, at, normal, size * easeOut(age / 7), age, Math.min(1, (life - age) / 8)));
    }

    /** Two copies of the circle turning against each other, the second one floating a little above. */
    static void drawSigil(Painter p, Tex tex, School school, Vec3 at, Vec3 normal, float size, float age, float alpha) {
        float pulse = 0.85F + 0.15F * Mth.sin(age * 0.35F);
        p.disc(tex, at, normal, size, age * 0.035F, school.color, alpha * pulse);
        p.disc(tex, at.add(normal.scale(0.06 + size * 0.03)), normal, size * 0.62F, -age * 0.06F, school.core, alpha * 0.55F * pulse);
        p.disc(Tex.GLOW, at, normal, size * 1.15F, 0, school.color, alpha * 0.14F);
    }

    static void impact(School school, Vec3 at, float size, int life) {
        flash(at, size * 1.7F, Math.max(5, life / 2), school.color, school.core);
        ring(at, randomDirection(), size * 1.3F, life, school.color);
        int n = (int) (10 + size * 12);
        for (int i = 0; i < n; i++) {
            Vec3 d = randomDirection();
            switch (school) {
                case FIRE -> {
                    for (int k = 0; k < 2; k++) flame(at.add(d.scale(size * 0.2)), d.scale(size * (0.03 + 0.11 * RANDOM.nextFloat())).add(0, 0.03, 0), life + RANDOM.nextInt(10), size * 0.2F, size * (0.28F + RANDOM.nextFloat() * 0.2F), RANDOM.nextFloat() * 2F, 0.95F);
                    spark(at, d.scale(0.12 + size * 0.09 * RANDOM.nextFloat()).add(0, 0.1, 0), life + 6, 0.05F, 0xFFC85A, 0.03F);
                }
                case ICE -> {
                    puff(at, d.scale(size * 0.1 * RANDOM.nextFloat()), life + RANDOM.nextInt(8), size * 0.25F, size * 0.6F, 0xFFFFFF, 0x4FA8E8, 0.35F, 0.002F);
                    chip(at, d.scale(0.1 + size * 0.1 * RANDOM.nextFloat()).add(0, 0.08, 0), life + 8, 0.12F + RANDOM.nextFloat() * 0.12F);
                }
                case WATER -> {
                    drop(at.add(d.scale(size * 0.15)), d.scale(0.06 + size * 0.1 * RANDOM.nextFloat()).add(0, 0.09 + size * 0.03, 0), life + 6 + RANDOM.nextInt(8), 0.07F + RANDOM.nextFloat() * 0.09F);
                    drop(at, d.scale(0.1 + size * 0.13 * RANDOM.nextFloat()).add(0, 0.12, 0), life + 6, 0.05F + RANDOM.nextFloat() * 0.05F);
                    foam(at, d.scale(size * 0.09 * RANDOM.nextFloat()), life + RANDOM.nextInt(6), size * 0.2F, size * 0.5F, 0.4F);
                }
                case EARTH -> {
                    EarthFx.stone(at.add(d.scale(size * 0.12)), d.scale(0.08 + size * 0.07 * RANDOM.nextFloat()).add(0, 0.1 + size * 0.02, 0), life + 10 + RANDOM.nextInt(10), 0.07F + size * 0.03F + RANDOM.nextFloat() * 0.07F, i % 4 == 0);
                    if (i % 2 == 0) puff(at, d.scale(size * 0.09 * RANDOM.nextFloat()), life + 6 + RANDOM.nextInt(8), size * 0.22F, size * 0.55F, 0xE8C894, 0x7A5636, 0.36F, 0.001F);
                }
                case WIND -> {
                    WindFx.curl(at.add(d.scale(size * 0.2)), d.scale(size * (0.05 + 0.09 * RANDOM.nextFloat())).add(0, 0.03, 0), life + 4 + RANDOM.nextInt(8), size * 0.12F + 0.1F, size * 0.3F + 0.15F, 0.75F);
                    if (i % 4 == 0) WindFx.feather(at, d.scale(0.08 + size * 0.06 * RANDOM.nextFloat()).add(0, 0.1, 0), life + 16 + RANDOM.nextInt(14), 0.16F + RANDOM.nextFloat() * 0.12F);
                    if (i % 2 == 0) spark(at, d.scale(0.12 + size * 0.09 * RANDOM.nextFloat()), life, 0.04F, 0xE8FFFF, 0);
                }
                case PLANT -> {
                    PlantFx.leaf(at.add(d.scale(size * 0.15)), d.scale(0.07 + size * 0.07 * RANDOM.nextFloat()).add(0, 0.08, 0), life + 10 + RANDOM.nextInt(10), 0.14F + size * 0.03F + RANDOM.nextFloat() * 0.1F, i % 4 == 0);
                    puff(at, d.scale(size * 0.08 * RANDOM.nextFloat()), life + RANDOM.nextInt(6), size * 0.18F, size * 0.42F, 0xD8FF7C, 0x2E8A18, 0.3F, 0);
                    if (i % 3 == 0) spark(at, d.scale(0.1 + size * 0.06 * RANDOM.nextFloat()), life, 0.04F, 0xFFF08C, 0.01F);
                }
                case ARCANE -> {
                    GreaterFx.star(at.add(d.scale(size * 0.12)), d.scale(size * (0.03 + 0.07 * RANDOM.nextFloat())), life + RANDOM.nextInt(12), 0.12F + size * 0.05F + RANDOM.nextFloat() * 0.08F);
                    if (i % 2 == 0) spark(at, d.scale(0.1 + size * 0.09 * RANDOM.nextFloat()), life, 0.04F, i % 4 == 0 ? 0xFFD8F6 : 0xB46CFF, 0);
                    if (i % 3 == 0) puff(at, d.scale(size * 0.06 * RANDOM.nextFloat()), life + 6, size * 0.2F, size * 0.5F, 0xF8A0E8, 0x4C1C9C, 0.3F, 0);
                }
                case LIGHTNING -> {
                    spark(at, d.scale(0.2 + size * 0.14 * RANDOM.nextFloat()), Math.max(5, life - 2), 0.05F, 0xE8D0FF, 0.01F);
                    if (i % 4 == 0) {
                        long seed = RANDOM.nextLong();
                        Vec3 end = at.add(d.scale(size * 1.2));
                        add(life / 2 + 2, (p, age, t) -> p.bolt(at, end, 0.025F, school.color, school.core, 1 - t, seed + (long) (age / 2), 0));
                    }
                }
            }
        }
    }

    /** Drop of water that flies in an arc. */
    static void drop(Vec3 at, Vec3 motion, int life, float size) {
        int color = Painter.mix(0x3C9CFF, 0xC8FFF8, RANDOM.nextFloat());
        add(life, (p, age, t) -> {
            Vec3 now = at.add(motion.scale(age)).add(0, -0.021 * age * age, 0);
            float before = Math.max(0, age - 1.2F);
            p.beam(at.add(motion.scale(before)).add(0, -0.021 * before * before, 0), now, 0, size * 0.9F, color, 0, 0.55F * fade(t));
            p.sprite(Tex.DROP, now, size * (1 - t * 0.5F), 0, color, fade(t));
        });
    }

    static void foam(Vec3 at, Vec3 motion, int life, float from, float to, float alpha) {
        puff(at, motion, life, from, to, 0xFFFFFF, 0x4AA8F0, alpha, 0.003F);
    }

    /** Ball of water around an entity that follows it and trembles. */
    static void bubble(int entityId, float size, int life) {
        add(life, (p, age, t) -> {
            Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(entityId);
            if (entity == null) return;
            float grow = easeOut(age / 7) * (1 + 0.12F * Math.max(0, age - life + 8) / 8);
            Vec3 at = entity.getPosition(p.partial).add(0, entity.getBbHeight() * 0.5, 0);
            ball(p, at, size * grow, age, 1);
            if (RANDOM.nextFloat() < 0.4F && !Minecraft.getInstance().isPaused()) {
                Vec3 d = randomDirection();
                drop(at.add(d.scale(size)), d.scale(0.02), 14, 0.05F);
            }
        });
    }

    /** The rim is deep blue, the middle almost clear, with a gleam in the upper corner. */
    static void ball(Painter p, Vec3 at, float size, float age, float alpha) {
        int rows = 10, columns = 16;
        Vec3[][] points = new Vec3[rows + 1][columns + 1];
        int[][] colors = new int[rows + 1][columns + 1];
        Vec3 view = p.camera.subtract(at).normalize();
        for (int i = 0; i <= rows; i++)
            for (int j = 0; j <= columns; j++) {
                double a = i * Math.PI / rows, b = j * Math.PI * 2 / columns + age * 0.03;
                Vec3 d = new Vec3(Math.sin(a) * Math.cos(b), Math.cos(a), Math.sin(a) * Math.sin(b));
                double wobble = 1 + 0.045 * Math.sin(age * 0.45 + d.y * 4 + Math.cos(b * 2) * 2);
                float rim = 1 - Math.abs((float) d.dot(view));
                points[i][j] = at.add(d.scale(size * wobble));
                colors[i][j] = Painter.argb(Painter.mix(0x8CE8FF, 0x2C7CF0, rim), alpha * (0.16F + 0.74F * rim * rim));
            }
        p.sheet(points, colors, age * 0.02F);
        Vec3 gleam = at.add(p.up.scale(size * 0.5)).subtract(p.right.scale(size * 0.45)).add(view.scale(size * 0.75));
        p.sprite(Tex.DROP, gleam, size * 0.16F, 0.7F, 0xFFFFFF, 0.9F * alpha);
        p.sprite(Tex.DROP, gleam.subtract(p.up.scale(size * 0.2)).subtract(p.right.scale(size * 0.12)), size * 0.07F, 0, 0xFFFFFF, 0.8F * alpha);
        p.sprite(Tex.GLOW, at, size * 1.5F, 0, 0x2C8CFF, 0.2F * alpha);
    }

    /** Splinter of ice that tumbles and falls. */
    static void chip(Vec3 at, Vec3 motion, int life, float size) {
        Vec3 axis = randomDirection(), other = Painter.side(axis);
        float spin = 0.2F + RANDOM.nextFloat() * 0.4F;
        add(life, (p, age, t) -> {
            Vec3 pos = at.add(motion.scale(age)).add(0, -0.025 * age * age, 0);
            Vec3 direction = axis.scale(Mth.cos(spin * age)).add(other.scale(Mth.sin(spin * age)));
            p.crystal(pos, direction, size * (1 - t * t), size * 0.28F, 0, 0xBFE9FF, 0.9F);
        });
    }

    static void bolt(School school, Vec3 a, Vec3 b, float thickness, int life) {
        long seed = RANDOM.nextLong();
        add(life, (p, age, t) -> p.bolt(a, b, thickness * (1 - t * 0.5F), school.color, school.core, t < 0.35F ? 1 : 1 - (t - 0.35F) / 0.65F, seed + (long) (age / 2.5F), 2));
        flash(a, thickness * 9, life, school.color, school.core);
    }

    static void strike(Vec3 at, float size, int life) {
        School school = School.LIGHTNING;
        long seed = RANDOM.nextLong();
        Vec3 sky = at.add(RANDOM.nextGaussian() * 4, 26 + size * 5, RANDOM.nextGaussian() * 4);
        add(life, (p, age, t) -> {
            float flicker = t < 0.5F ? 1 : (age % 3 < 1.5F ? 1 : 0.4F) * (1 - t) * 2;
            for (int i = 0; i < (size > 2 ? 3 : 1); i++)
                p.bolt(sky.add(i * 1.5 - (size > 2 ? 1.5 : 0), 0, i * 0.7), at, 0.09F + size * 0.05F, school.color, school.core, flicker, seed + i * 77 + (long) (age / 4), 2);
        });
        flash(at.add(0, 0.6, 0), size * 3.2F, life, school.color, school.core);
        ring(at.add(0, 0.08, 0), new Vec3(0, 1, 0), size * 2.4F, life + 4, school.color);
        impact(school, at.add(0, 0.4, 0), size * 0.8F, life);
        shake(at, size * 0.8F, 14 + size * 9);
    }

    /** Ice spike: shoots out of the ground, stands for a while and crumbles. */
    static void spike(Vec3 at, Vec3 direction, float height, int life) {
        float roll = RANDOM.nextFloat() * 3, radius = height * 0.15F;
        Vec3 side = Painter.side(direction), other = direction.cross(side);
        float a = RANDOM.nextFloat() * Mth.TWO_PI;
        Vec3 lean = direction.add(side.scale(Math.cos(a) * 0.45)).add(other.scale(Math.sin(a) * 0.45)).normalize(), lean2 = direction.subtract(side.scale(Math.cos(a) * 0.55)).normalize();
        add(life, (p, age, t) -> {
            float grow = age < 5 ? easeOut(age / 4) * (age < 4 ? 1.12F : 1.12F - (age - 4) * 0.12F) : 1;
            float end = Math.clamp((life - age) / 6, 0F, 1F);
            Vec3 base = at.subtract(direction.scale(0.25 + (1 - end) * height * 0.5));
            p.crystal(base, direction, height * grow, radius, roll, 0x9FDCFF, 0.88F * end);
            p.crystal(base, lean, height * 0.6F * grow, radius * 0.75F, roll + 1, 0x7CC6F5, 0.88F * end);
            p.crystal(base, lean2, height * 0.45F * grow, radius * 0.65F, roll + 2, 0xB8E8FF, 0.88F * end);
            p.sprite(Tex.GLOW, at.add(direction.scale(height * 0.35)), height * 0.6F, 0, School.ICE.color, 0.28F * end);
        });
        for (int i = 0; i < 4; i++) {
            Vec3 d = randomDirection();
            puff(at, new Vec3(d.x * 0.08, 0.06 + RANDOM.nextFloat() * 0.08, d.z * 0.08), 18 + RANDOM.nextInt(8), 0.3F, 0.8F, 0xFFFFFF, 0x6FB8E8, 0.3F, 0);
            chip(at, new Vec3(d.x * 0.12, 0.2 + RANDOM.nextFloat() * 0.15, d.z * 0.12), 16, 0.18F);
        }
        shake(at, 0.35F, 12);
    }

    static void shockwave(School school, Vec3 at, float size, int life) {
        Vec3 up = new Vec3(0, 1, 0), low = at.add(0, 0.12, 0);
        ring(low, up, size, life, school.color);
        ring(low.add(0, 0.1, 0), up, size * 0.7F, life, school.core);
        int n = (int) (size * 9);
        for (int i = 0; i < n; i++) {
            double a = i * Mth.TWO_PI / n + RANDOM.nextFloat() * 0.2;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            if (school == School.FIRE) {
                flame(low.add(out.scale(0.5)), out.scale(size * (0.07 + RANDOM.nextFloat() * 0.04)).add(0, 0.02 + RANDOM.nextFloat() * 0.05, 0), life + RANDOM.nextInt(10), 0.45F, 1.0F, RANDOM.nextFloat(), 0.95F);
            } else if (school == School.WATER) {
                drop(low, out.scale(size / life * (0.5 + RANDOM.nextFloat() * 0.5)).add(0, 0.16 + RANDOM.nextFloat() * 0.14, 0), life + 4, 0.1F + RANDOM.nextFloat() * 0.08F);
                foam(low.add(out.scale(0.4)), out.scale(size * 0.085), life + RANDOM.nextInt(6), 0.3F, 0.75F, 0.22F);
            } else if (school == School.EARTH) {
                EarthFx.stone(low, out.scale(size / life * (0.5 + RANDOM.nextFloat() * 0.6)).add(0, 0.1 + RANDOM.nextFloat() * 0.14, 0), life + 8, 0.07F + RANDOM.nextFloat() * 0.09F, i % 6 == 0);
                puff(low.add(out.scale(0.4)), out.scale(size * 0.09), life + 4 + RANDOM.nextInt(8), 0.3F, 0.95F, 0xD8B888, 0x7A5636, 0.3F, 0);
                if (i % 3 == 0) EarthFx.fang(at.add(out.scale(size * (0.35 + 0.6 * RANDOM.nextFloat()))), new Vec3(0, 1, 0).add(out.scale(0.7)), 0.4F + RANDOM.nextFloat() * 0.6F, life + 8, i);
            } else if (school == School.WIND) {
                Vec3 round = out.add(-out.z * 0.7, 0, out.x * 0.7);
                WindFx.curl(low.add(out.scale(0.5)), round.scale(size * (0.07 + RANDOM.nextFloat() * 0.03)).add(0, 0.01 + RANDOM.nextFloat() * 0.03, 0), life + RANDOM.nextInt(8), 0.25F, 0.75F, 0.7F);
                puff(low, out.scale(size * 0.1), life + 4, 0.25F, 0.8F, 0xFFFFFF, 0xA8DCE4, 0.28F, 0);
                if (i % 6 == 0) WindFx.feather(low, out.scale(size / life * 0.8).add(0, 0.12, 0), life + 16, 0.22F);
            } else if (school == School.PLANT) {
                PlantFx.leaf(low, out.scale(size / life * (0.6 + RANDOM.nextFloat() * 0.6)).add(0, 0.05 + RANDOM.nextFloat() * 0.1, 0), life + 10, 0.16F + RANDOM.nextFloat() * 0.12F, i % 3 == 0);
                if (i % 3 == 0) PlantFx.thorn(at.add(out.scale(size * (0.35 + 0.6 * RANDOM.nextFloat()))), out, 0.5F + RANDOM.nextFloat() * 0.6F, life + 8);
            } else spark(low, out.scale(size / life * 1.1), life, 0.06F, school.core, 0);
        }
        shake(at, size * 0.45F, size * 6);
    }

    static void wings(School school, int entityId, int life) {
        boolean wind = school == School.WIND;
        add(life, (p, age, t) -> {
            Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(entityId);
            if (entity == null) return;
            float open = easeOut(age / 8) * Math.clamp((life - age) / 14, 0F, 1F);
            if (p.camera.distanceToSqr(entity.getEyePosition(p.partial)) < 0.3) return;   // first person: would only cover the view
            float yaw = entity instanceof net.minecraft.world.entity.LivingEntity living ? Mth.rotLerp(p.partial, living.yBodyRotO, living.yBodyRot) : entity.getYRot(p.partial);
            Vec3 forward = Vec3.directionFromRotation(0, yaw), right = Vec3.directionFromRotation(0, yaw + 90), up = new Vec3(0, 1, 0);
            Vec3 back = entity.getPosition(p.partial).add(0, 1.25, 0).subtract(forward.scale(0.28));
            float flap = Mth.sin(age * 0.42F) * 0.45F;
            for (int side = -1; side <= 1; side += 2) {
                double a = 0.35 + flap;
                Vec3 out = right.scale(side * Math.cos(a)).add(up.scale(Math.sin(a) * 0.55)).subtract(forward.scale(0.35 + Math.sin(a) * 0.35)).normalize();
                Vec3 tall = up.scale(0.95).subtract(forward.scale(0.25));
                Vec3 mid = out.scale(1.35 * open), tip = mid.add(out.scale(1.2 * open)).add(up.scale(-flap * 0.55 * open));
                Vec3 h = tall.scale(1.35 * open), l = tall.scale(-1.15 * open);
                for (int layer = 0; layer < 2; layer++) {
                    // red hot feathers, with a smaller and brighter set on top
                    float k = layer == 0 ? 1 : 0.72F;
                    int root = Painter.argb(wind ? layer == 0 ? 0xD8F8F8 : 0xFFFFFF : layer == 0 ? 0xFF8A1E : 0xFFF0B0, 0.95F * open), middle = Painter.argb(wind ? layer == 0 ? 0x9CE4EC : 0xF0FFFF : layer == 0 ? 0xF25A0C : 0xFFB83A, (layer == 0 ? 0.92F : 0.75F) * open),
                            end = Painter.argb(wind ? layer == 0 ? 0x4CA8C0 : 0xB0ECF0 : layer == 0 ? 0xB81E04 : 0xFF7A14, (layer == 0 ? 0.8F : 0.25F) * open);
                    Vec3 o = back.subtract(forward.scale(layer * 0.04)), m = o.add(mid.scale(k)), e = o.add(tip.scale(k)), hi = h.scale(k), lo = l.scale(k);
                    p.sweep(Tex.WING, o.add(hi), m.add(hi), m.add(lo), o.add(lo), 0, 0.5F, root, middle);
                    p.sweep(Tex.WING, m.add(hi), e.add(hi), e.add(lo), m.add(lo), 0.5F, 1, middle, end);
                }
                if (RANDOM.nextFloat() < 0.3F && open > 0.8F && !Minecraft.getInstance().isPaused())
                {
                    Vec3 from = back.add(out.scale(0.6 + RANDOM.nextFloat() * 1.8)).subtract(0, RANDOM.nextFloat() * 0.8, 0);
                    if (!wind) flame(from, new Vec3(0, -0.04, 0), 14, 0.16F, 0.05F, 1, 0.9F);
                    else if (RANDOM.nextInt(5) == 0) WindFx.feather(from, new Vec3(0, -0.03, 0), 24, 0.16F);
                    else WindFx.curl(from, forward.scale(-0.05), 10, 0.1F, 0.2F, 0.5F);
                }
            }
            p.sprite(Tex.GLOW, back, 1.6F * open, 0, wind ? school.color : 0xFF7A1E, 0.22F * open);
        });
    }

    /** Body of the caster turned into lightning from a to b. */
    static void blink(Vec3 a, Vec3 b, int life) {
        School school = School.LIGHTNING;
        for (int i = 0; i < 3; i++) {
            Vec3 h = new Vec3(0, 0.4 + i * 0.6, 0);
            bolt(school, a.add(h), b.add(h), 0.06F, life);
        }
        for (Vec3 end : new Vec3[]{a, b}) {
            impact(school, end.add(0, 1, 0), 1, life);
            sigil(school, end.add(0, 0.06, 0), new Vec3(0, 1, 0), 1.4F, life + 6);
        }
    }
}
