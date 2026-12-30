package olympus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.client.Painter.Tex;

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

    /** What a theme throws around: sparks, embers, drops, dust. */
    static void bits(Theme theme, Vec3 at, Vec3 motion, float size) {
        switch (theme) {
            case FIRE, BLOOD -> flame(at, motion, 12 + RANDOM.nextInt(8), size * 0.5F, size * 1.1F, RANDOM.nextFloat() * 1.4F, 0.9F);
            case EARTH -> {
                if (RANDOM.nextInt(3) == 0) rock(at, motion.scale(1.6).add(0, 0.12, 0), 20, size * 0.22F);
                puff(at, motion, 20, size * 0.4F, size * 0.95F, 0xE0CBA0, 0x7E6244, 0.36F, 0);
            }
            case VENOM -> puff(at, motion, 16, size * 0.5F, size * 0.9F, theme.core, theme.color, 0.6F, 0.004F);
            case WATER -> {
                spark(at, motion.scale(0.8).add(0, 0.1, 0), 14, 0.035F, theme.core, 0.03F);
                puff(at, motion, 14, size * 0.4F, size, 0xFFFFFF, theme.color, 0.4F, 0.003F);
            }
            case THUNDER, STORM, GOLD, TIME -> {
                spark(at, motion.scale(1.2), 12, 0.03F, theme.core, 0.008F);
                puff(at, motion, 12, size * 0.4F, size * 0.8F, theme.core, theme.color, 0.45F, 0);
            }
            default -> puff(at, motion, 18, size * 0.5F, size * 1.1F, theme.core, theme.color, 0.5F, -0.002F);
        }
    }

    static void rock(Vec3 at, Vec3 motion, int life, float size) {
        float sx = RANDOM.nextFloat() * 6, sy = RANDOM.nextFloat() * 6;
        add(life, (p, age, t) -> p.stone(Tex.ROCK, at.add(motion.scale(age)).add(0, -0.02 * age * age, 0), size * Math.min(1, (1 - t) * 3), sx + age * 0.3F, sy + age * 0.2F, 0xFFFFFF));
    }

    static void sigil(Theme theme, Vec3 at, float size, int life) {
        // no Greek sun opens under a god of the North
        Tex seal = ClientEffects.north(theme, at) ? Tex.NORTH_SIGIL : Tex.SIGIL;
        add(life, (p, age, t) -> {
            float alpha = Math.min(1, (life - age) / 8), s = size * easeOut(age / 8);
            p.disc(seal, at, new Vec3(0, 1, 0), s, age * 0.02F, theme.color, alpha);
            p.disc(seal, at.add(0, 0.04, 0), new Vec3(0, 1, 0), s * 0.98F, age * 0.02F, theme.core, alpha * 0.35F);
        });
    }
}
