package dragonrelics.client;

import com.iafenvoy.iceandfire.element.DragonElement;
import dragonrelics.client.Painter.Tex;
import dragonrelics.network.Payloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Draws what the server tells about abilities; see {@link dragonrelics.network.FxKind}. */
public final class Fx {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final List<Fx> ACTIVE = new ArrayList<>();

    private final Payloads.Effect e;
    private final long seed;
    /** height of the floor in each direction, for what comes out of it */
    private final float[] floor = new float[24];
    private int age;

    private Fx(Payloads.Effect effect) {
        this.e = effect;
        this.seed = effect.hashCode() * 31L + System.nanoTime();
    }

    public static void start(Payloads.Effect effect) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || ACTIVE.size() > 220) return;
        Fx fx = new Fx(effect);
        Random random = new Random(fx.seed);
        Vec3 a = effect.a();
        switch (effect.kind()) {
            case SPIKES, SHOCKWAVE, GARDEN, TRAIL -> {
                for (int i = 0; i < fx.floor.length; i++) {
                    Vec3 at = a.add(around(i, fx.floor.length).scale(effect.scale() * (0.35 + 0.6 * (i % 3) / 2.0)));
                    fx.floor[i] = (float) (floorAt(level, at) - a.y);
                }
                if (effect.kind() == dragonrelics.network.FxKind.SHOCKWAVE && effect.scale() > 4) shake(a, effect.scale() * 0.25F);
            }
            case BURST -> particles(level, a, effect.flavor(), 14 + (int) (effect.scale() * 5), effect.scale() * 0.09F, random);
            case REBIRTH -> {
                particles(level, a.add(0, 1, 0), DragonElement.FIRE.ordinal(), 60, 0.35F, random);
                shake(a, 1.6F);
            }
            case ROAR -> shake(a, 2);
            default -> {
            }
        }
        ACTIVE.add(fx);
    }

    static void tick() {
        ACTIVE.removeIf(f -> ++f.age >= f.e.life());
        shaking *= 0.86F;
    }

    static void clear() {
        ACTIVE.clear();
    }

    static void drawAll(Painter p) {
        ACTIVE.forEach(f -> f.draw(p));
    }

    // ---- shaking of the camera

    private static float shaking;

    private static void shake(Vec3 at, float strength) {
        var player = Minecraft.getInstance().player;
        if (player != null) shaking = Math.max(shaking, strength * (float) Math.max(0, 1 - player.position().distanceTo(at) / 24));
    }

    static float shake(float time) {
        return shaking < 0.02F ? 0 : shaking * Mth.sin(time * 2.7F);
    }

    // ---- help

    private static Vec3 around(int i, int n) {
        return new Vec3(Mth.cos(i * Mth.TWO_PI / n), 0, Mth.sin(i * Mth.TWO_PI / n));
    }

    private static double floorAt(ClientLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at.x, at.y + 0.5, at.z);
        for (int i = 0; i < 4; i++, pos = pos.below()) {
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) return pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return at.y;
    }

    private static void particles(ClientLevel level, Vec3 at, int element, int count, float speed, Random random) {
        var type = element < 0 ? ParticleTypes.ENCHANT : switch (DragonElement.values()[element]) {
            case FIRE -> ParticleTypes.FLAME;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case WATER -> ParticleTypes.SPLASH;
            case PLANT -> ParticleTypes.HAPPY_VILLAGER;
            case EARTH -> ParticleTypes.CRIT;
            case WIND -> ParticleTypes.CLOUD;
            case ARCANE -> ParticleTypes.ENCHANT;
        };
        for (int i = 0; i < count; i++) level.addParticle(type, at.x, at.y, at.z, random.nextGaussian() * speed, random.nextGaussian() * speed + speed * 0.5, random.nextGaussian() * speed);
    }

    static float out(float t) {
        t = 1 - Math.clamp(t, 0F, 1F);
        return 1 - t * t * t;
    }

    /** Where the creature of the effect is now, or the place where it began. */
    private Vec3 anchor(Painter p, double height) {
        ClientLevel level = Minecraft.getInstance().level;
        Entity entity = level == null || this.e.entity() < 0 ? null : level.getEntity(this.e.entity());
        return entity == null ? this.e.a() : entity.getPosition(p.partial).add(0, entity.getBbHeight() * height, 0);
    }

    private void draw(Painter p) {
        float t = Math.min(1, (this.age + p.partial) / this.e.life()), time = this.age + p.partial;
        switch (this.e.kind()) {
            case SHOCKWAVE -> this.shockwave(p, t);
            case BURST -> this.burst(p, t);
            case SPIKES -> this.spikes(p, t, time);
            case WAVE -> this.wave(p, t, time);
            case BOLT -> {
                p.bolt(this.e.a(), this.e.b(), this.e.scale() * (1 - t * 0.6F), this.e.color(), this.e.core(), 1 - t * t, this.seed + this.age / 2, 2);
                p.glow(this.e.b(), 0.9F * (1 - t) + 0.2F, this.e.color(), 0.8F * (1 - t));
            }
            case SHOT -> this.shot(p, t, time);
            case BREATH -> this.breath(p, t, time);
            case BLINK -> this.blink(p, t);
            case GAZE -> this.gaze(p, t, time);
            case CHAIN -> this.chain(p, t);
            case REWIND -> this.rewind(p, t);
            case ROAR -> this.roar(p, t);
            case GARDEN -> this.garden(p, t, time);
            case REBIRTH -> this.rebirth(p, t, time);
            case FEATHERS -> this.feathers(p, t);
            case SLASH -> this.slash(p, t);
            case ARROW -> this.arrow(p, t);
            case SHIELD -> {
                Vec3 at = this.anchor(p, 0.5);
                p.bubble(at, 0.85F + t * 0.2F, 1.15F + t * 0.2F, t, this.e.color(), 1 - t);
                p.glow(at, 1.6F, this.e.color(), 0.25F * (1 - t));
            }
            case MEND -> this.mend(p, t, time);
            case TRAIL -> this.trail(p, t, time);
        }
    }

    private void shockwave(Painter p, float t) {
        float radius = this.e.scale() * out(t), fade = 1 - t;
        Vec3 a = this.e.a().add(0, 0.06, 0);
        p.disc(Tex.RING, a, UP, radius, t, this.e.color(), fade * 0.9F);
        p.disc(Tex.RING, a.add(0, 0.02, 0), UP, radius * 0.7F, -t, this.e.core(), fade * 0.6F);
        p.disc(Tex.GLOW, a, UP, radius, 0, this.e.color(), fade * 0.35F);
        // a low wall runs with the wave
        int n = 28;
        float height = Math.min(1.6F, 0.25F + this.e.scale() * 0.12F) * fade;
        Tex tex = this.e.flavor() == DragonElement.WATER.ordinal() ? Tex.WATER : Tex.BEAM;
        for (int i = 0; i < n; i++) {
            Vec3 x = a.add(around(i, n).scale(radius)), y = a.add(around(i + 1, n).scale(radius));
            if (tex == Tex.WATER) {
                p.wall(tex, x, y, height * 1.4F, i % 4 / 4F, i % 4 / 4F + 0.25F, this.e.color(), 0.85F * fade, 0.95F * fade);
                p.wall(tex, x, y, height * 0.5F, i % 4 / 4F, i % 4 / 4F + 0.25F, 0xFFFFFF, 0.35F * fade, 0.5F * fade);
            } else p.quad(Tex.GLOW, x.add(0, height, 0), y.add(0, height, 0), y, x, 0.5F, 0.02F, 0.5F, 0.5F, 0, Painter.argb(this.e.color(), 0.6F * fade));
        }
    }

    private void burst(Painter p, float t) {
        Vec3 at = this.e.entity() < 0 ? this.e.a() : this.anchor(p, 0.5);
        float size = this.e.scale() * (0.35F + 0.65F * out(t)), fade = 1 - t;
        p.glow(at, size * 1.7F, this.e.color(), 0.7F * fade);
        p.glow(at, size * 0.8F * fade, this.e.core(), fade);
        Random random = new Random(this.seed);
        int element = this.e.flavor();
        Tex tex = element < 0 ? Tex.SPARK : switch (DragonElement.values()[element]) {
            case FIRE -> Tex.FLAME;
            case ICE -> Tex.CRYSTAL;
            case WATER -> Tex.WATER;
            case PLANT -> Tex.LEAF;
            case EARTH -> Tex.ROCK;
            case LIGHTNING -> Tex.SPARK;
            case WIND -> Tex.PUFF;
            case ARCANE -> Tex.SPARK;
        };
        int n = 10 + (int) (this.e.scale() * 6);
        for (int i = 0; i < n; i++) {
            Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.8 + 0.25, random.nextGaussian()).normalize();
            float far = size * (0.55F + random.nextFloat() * 0.6F), roll = random.nextFloat() * 6 + t * (random.nextFloat() - 0.5F) * 8;
            Vec3 to = at.add(way.scale(far)).add(0, -t * t * 0.8, 0);
            int color = tex == Tex.ROCK || tex == Tex.LEAF ? 0xFFFFFF : Painter.mix(this.e.core(), this.e.color(), t * 1.6F);
            p.sprite(tex, to, (0.12F + random.nextFloat() * 0.16F) * (0.5F + this.e.scale() * 0.3F) * (tex == Tex.PUFF ? 1.4F : 1) * (1 - t * 0.6F), roll, color, Math.min(1, fade * 1.5F));
            if (tex.light || element == DragonElement.FIRE.ordinal()) p.beam(at.add(way.scale(far * 0.55)), to, 0.02F, 0.06F, this.e.color(), 0, fade * 0.7F);
        }
        p.sprite(Tex.RING, at, size * 1.1F, t * 2, this.e.core(), fade * fade * 0.7F);
    }

    /** Rings of crystals, rocks or thorns, one after another. */
    private void spikes(Painter p, float t, float time) {
        Random random = new Random(this.seed);
        DragonElement element = DragonElement.values()[Math.max(0, this.e.flavor())];
        float radius = this.e.scale(), life = this.e.life();
        int count = Math.min(90, 8 + (int) (radius * radius * 1.6F + radius * 3));
        for (int i = 0; i < count; i++) {
            float share = (float) Math.sqrt((i + 0.5F) / count), angle = i * 2.39996F + random.nextFloat() * 0.5F, begin = share * Math.min(9, life * 0.3F);
            float grow = random.nextFloat() * 0.5F + 0.6F, lean = 0.25F + random.nextFloat() * 0.35F, roll = random.nextFloat() * 6;
            float up = out((time - begin) / 4) * Math.clamp((life - time) / 6, 0F, 1F);
            if (time < begin || up <= 0) continue;
            Vec3 way = new Vec3(Mth.cos(angle), 0, Mth.sin(angle)), base = this.e.a().add(way.scale(share * radius)).add(0, this.floor[Math.floorMod((int) (angle / Mth.TWO_PI * 24), 24)] - 0.08, 0);
            float height = (0.5F + Math.min(1.4F, radius * 0.16F)) * grow * (0.75F + 0.5F * share);
            Vec3 out = way.scale(lean).add(0, 1, 0).normalize();
            switch (element) {
                case ICE -> {
                    p.crystal(Tex.CRYSTAL, base, out, height * up, 0.13F + height * 0.09F, roll, 6, this.e.core(), 0.95F);
                    if (i % 3 == 0) p.glow(base.add(0, height * 0.4, 0), height * 0.9F, this.e.color(), 0.25F * up);
                }
                case PLANT -> {
                    Vec3 last = base;
                    for (int k = 1; k <= 4; k++) {
                        Vec3 next = base.add(out.scale(height * up * k / 4)).add(way.yRot(1.57F).scale(Math.sin(k * 1.6 + roll) * 0.13));
                        p.strip(Tex.LEAF, last, next, 0.07F * (5 - k) / 4, 0.07F * (4 - k) / 4 + 0.012F, 0.4F, 0.6F, Painter.argb(0x5A8A34, 1), Painter.argb(0x7CB844, 1));
                        p.sprite(Tex.LEAF, next, 0.11F * up, roll + k * 2, 0xFFFFFF, 1);
                        last = next;
                    }
                }
                default -> {
                    p.crystal(Tex.ROCK, base, out, height * up * 0.85F, 0.17F + height * 0.13F, roll, 5, 0xFFFFFF, 1);
                    if (i % 3 == 0) p.sprite(Tex.PUFF, base.add(0, 0.15 + t * 0.4, 0), 0.3F + t * 0.4F, roll, 0xB79A74, 0.4F * (1 - t));
                }
            }
        }
    }

    /** The outline of a wave that is about to break: how far ahead and how high. */
    private static final float[][] CURL = {{-1.5F, 0}, {-0.8F, 0.45F}, {-0.3F, 1}, {0.1F, 1.45F}, {0.5F, 1.6F}, {0.85F, 1.45F}, {0.95F, 1.15F}, {0.8F, 0.95F}};

    private void wave(Painter p, float t, float time) {
        Random random = new Random(this.seed);
        float radius = 0.6F + (this.e.scale() - 0.6F) * (0.4F * t + 0.6F * out(t)), high = Math.min(1, t * 5) * Math.min(1, (1 - t) * 2.2F), fade = Math.min(1, (1 - t) * 3);
        int n = 44;
        Vec3[][] at = new Vec3[n + 1][CURL.length];
        for (int i = 0; i <= n; i++) {
            Vec3 way = around(i % n, n);
            float swell = high * (0.85F + 0.15F * Mth.sin(i * 6 * Mth.TWO_PI / n + time * 0.4F)), floor = this.floor[(i % n) * 24 / n];
            for (int k = 0; k < CURL.length; k++) at[i][k] = this.e.a().add(way.scale(Math.max(0.05F, radius + CURL[k][0] * high))).add(0, floor + 0.03 + CURL[k][1] * swell, 0);
        }
        for (int i = 0; i < n; i++) for (int k = 1; k < CURL.length; k++) {
            float u = i % 4 / 4F, v = k * 0.12F - time * 0.03F;
            v -= Mth.floor(v);
            int low = Painter.argb(Painter.mix(this.e.color(), this.e.core(), (k - 1) / 7F), (0.55F + k * 0.05F) * fade), top = Painter.argb(Painter.mix(this.e.color(), this.e.core(), k / 7F), (0.6F + k * 0.05F) * fade);
            p.quad(Tex.WATER, at[i][k], at[i + 1][k], at[i + 1][k - 1], at[i][k - 1], u, v, u + 0.25F, v + 0.12F, top, low);
        }
        for (int i = 0; i < n * 2; i++) {
            Vec3 lip = at[i / 2][4 + i % 3].add(random.nextGaussian() * 0.12, random.nextFloat() * 0.25 * high, random.nextGaussian() * 0.12);
            p.sprite(Tex.PUFF, lip, (0.16F + random.nextFloat() * 0.2F) * high, i + time * 0.1F, 0xF4FDFF, 0.75F * fade);
        }
        p.disc(Tex.RING, this.e.a().add(0, 0.05, 0), UP, radius * 0.85F, t, this.e.core(), 0.5F * fade);
        p.disc(Tex.GLOW, this.e.a().add(0, 0.05, 0), UP, radius, 0, this.e.color(), 0.4F * fade);
    }

    private void shot(Painter p, float t, float time) {
        Vec3 a = this.e.a(), b = this.e.entity() < 0 ? this.e.b() : this.anchor(p, 0.6), side = Painter.side(b.subtract(a).normalize());
        float bend = ((this.seed & 7) - 3.5F) * 0.18F;
        for (int i = 0; i < 7; i++) {
            float s = Math.max(0, t - i * 0.05F), size = this.e.scale() * (1 - i / 8F);
            Vec3 at = a.lerp(b, s).add(side.scale(Math.sin(s * Math.PI) * bend * 2)).add(0, Math.sin(s * Math.PI) * 0.5, 0);
            p.glow(at, size * 1.3F, this.e.color(), 0.7F - i * 0.08F);
            if (i == 0) {
                Tex tex = this.e.flavor() >= 0 ? Tex.spirit(this.e.flavor()) : Tex.SOUL;
                if (this.e.scale() > 0.5F) p.strip(Tex.SWORD, at.subtract(b.subtract(a).normalize().scale(0.7)), at.add(b.subtract(a).normalize().scale(0.5)), 0.16F, 0.16F, 1, 0, -1, -1);
                else p.sprite(tex, at, size * 0.8F, 0, 0xFFFFFF, 1);
                p.glow(at, size * 0.5F, this.e.core(), 0.9F);
            }
        }
        if (t > 0.85F) p.sprite(Tex.RING, b, this.e.scale() * (t - 0.85F) * 14, time, this.e.core(), (1 - t) * 6);
    }

    private void breath(Painter p, float t, float time) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(this.e.entity()) instanceof LivingEntity user)) return;
        Vec3 look = user.getViewVector(p.partial), from = user.getEyePosition(p.partial).add(look.scale(0.5)).add(0, -0.25, 0), side = Painter.side(look), up = look.cross(side);
        float reach = this.e.scale(), on = Math.min(1, t * 6) * Math.min(1, (1 - t) * 5);
        for (int i = 0; i < 46; i++) {
            Random random = new Random(this.seed + i * 77L);
            float s = (time * 0.07F + i / 46F) % 1, a = random.nextFloat() * Mth.TWO_PI, wide = s * reach * 0.42F * (float) Math.sqrt(random.nextFloat());
            Vec3 at = from.add(look.scale(s * reach)).add(side.scale(Mth.cos(a + time * 0.1F) * wide)).add(up.scale(Mth.sin(a + time * 0.1F) * wide)).add(0, s * s * 0.5, 0);
            float size = (0.16F + s * 0.75F) * on;
            p.sprite(Tex.FLAME, at, size, Mth.sin(a + time * 0.2F) * 0.5F, Painter.mix(0xFFFFFF, 0xFF7A3A, s * 1.3F), (1 - s * s) * on);
            if (i % 2 == 0) p.glow(at, size * 1.6F, this.e.color(), 0.28F * (1 - s) * on);
            if (i % 7 == 0) p.sprite(Tex.PUFF, at.add(0, s * 0.8, 0), size * 1.1F, a, 0x3A3030, s * 0.45F * on);
        }
        p.glow(from, 0.8F * on, this.e.core(), 0.9F * on);
    }

    private void blink(Painter p, float t) {
        for (int i = 0; i < 2; i++) {
            Vec3 at = (i == 0 ? this.e.a() : this.e.b()).add(0, 1, 0);
            float size = this.e.scale() * (i == 0 ? 1 - t : out(t)), fade = 1 - t;
            p.sprite(Tex.SIGIL, at, size, (i == 0 ? 1 : -1) * t * 5, this.e.color(), fade);
            p.sprite(Tex.RING, at, this.e.scale() * out(t) * 1.3F, t, this.e.core(), fade * 0.8F);
            p.glow(at, size * 1.8F, this.e.color(), 0.6F * fade);
            for (int k = 0; k < 10; k++) {
                Vec3 way = around(k, 10);
                double height = (k * 0.37 % 1) * 2 - 1 + t;
                p.sprite(Tex.SPARK, at.add(way.scale(0.5 * size + 0.2)).add(0, height, 0), 0.14F * fade, k, this.e.core(), fade);
            }
        }
        p.beam(this.e.a().add(0, 1, 0), this.e.b().add(0, 1, 0), 0.25F * (1 - t), 0.25F * (1 - t), this.e.color(), 0.2F * (1 - t), 0.7F * (1 - t));
    }

    /** Light that comes out of an eye. */
    private void gaze(Painter p, float t, float time) {
        Vec3 a = this.e.a(), b = this.e.b(), axis = b.subtract(a).normalize(), side = Painter.side(axis), up = axis.cross(side);
        float fade = Math.min(1, t * 6) * (1 - t);
        int n = 18;
        for (int i = 0; i < n; i++) {
            float angle = i * Mth.TWO_PI / n + time * 0.05F, wide = this.e.scale() * (0.55F + 0.45F * ((i * 7) % 5) / 4F);
            Vec3 end = b.add(side.scale(Mth.cos(angle) * wide)).add(up.scale(Mth.sin(angle) * wide));
            p.beam(a.add(axis.scale(0.4)), end, 0.04F, this.e.scale() * 0.28F, i % 3 == 0 ? this.e.core() : this.e.color(), 0.75F * fade, 0.05F * fade);
        }
        for (int i = 0; i < 4; i++) {
            float s = (t * 1.6F + i * 0.25F) % 1;
            p.disc(Tex.RING, a.lerp(b, s), axis, this.e.scale() * s, 0, this.e.core(), fade * (1 - s) * 0.9F);
        }
        p.glow(a.add(axis.scale(0.6)), 0.9F, this.e.core(), fade);
    }

    private void chain(Painter p, float t) {
        Vec3 a = this.anchor(p, 0.62), b = this.e.b();
        float reach = Math.min(1, t * 4), fade = Math.min(1, (1 - t) * 3);
        Vec3 end = a.lerp(b, reach);
        double length = a.distanceTo(end);
        int links = Math.max(2, (int) (length * 3.2));
        for (int i = 0; i < links; i++) {
            Vec3 x = a.lerp(end, i / (double) links), y = a.lerp(end, (i + 0.8) / links);
            double sag = Math.sin(Math.PI * i / links) * length * 0.03 * (1 - reach);
            p.strip(Tex.GEM, x.add(0, -sag, 0), y.add(0, -sag, 0), i % 2 == 0 ? 0.07F : 0.03F, i % 2 == 0 ? 0.07F : 0.03F, 0, 1, Painter.argb(this.e.color(), fade), Painter.argb(this.e.color(), fade));
        }
        p.beam(a, end, 0.09F, 0.09F, this.e.color(), 0.35F * fade, 0.55F * fade);
        p.sprite(Tex.SPARK, end, 0.35F * this.e.scale() + 0.1F, t * 9, this.e.core(), fade);
    }

    private void rewind(Painter p, float t) {
        Vec3 at = this.anchor(p, 0.5);
        float fade = Math.min(1, t * 5) * Math.min(1, (1 - t) * 3), size = 1.6F + 0.5F * out(t);
        for (int i = 0; i < 3; i++) {
            Vec3 axis = new Vec3(Mth.sin(i * 2.1F + t * 2), 0.5 + i * 0.35, Mth.cos(i * 2.1F + t * 2)).normalize();
            p.disc(Tex.CLOCK, at, axis, size * (1 - i * 0.2F), -t * (14 - i * 3), i == 0 ? 0xFFFFFF : this.e.color(), fade * 0.9F);
        }
        for (int i = 0; i < 20; i++) {
            float s = (i / 20F + 1 - t) % 1, a = i * 0.9F - t * 9;
            p.sprite(Tex.SPARK, at.add(Mth.cos(a) * (0.5 + s), s * 2.6 - 1.2, Mth.sin(a) * (0.5 + s)), 0.12F, a, this.e.core(), fade * (1 - s));
        }
        p.glow(at, 2.2F, this.e.color(), 0.4F * fade);
    }

    private void roar(Painter p, float t) {
        Vec3 at = this.anchor(p, 0.75);
        for (int i = 0; i < 5; i++) {
            float s = t * 1.7F - i * 0.14F;
            if (s <= 0 || s >= 1) continue;
            float size = this.e.scale() * out(s), fade = (1 - s) * 0.8F;
            p.sprite(Tex.RING, at, size, i + t, i % 2 == 0 ? this.e.color() : this.e.core(), fade);
            p.disc(Tex.RING, at, UP, size, -i, this.e.color(), fade);
        }
        if (this.e.flavor() == DragonElement.WATER.ordinal()) for (int i = 0; i < 14; i++) {
            float s = (t * 1.4F + i / 14F) % 1, a = i * 2.4F + t * 3;
            p.sprite(Tex.NOTE, at.add(Mth.cos(a) * s * 6, Math.sin(s * 5 + i) * 0.7 + s, Mth.sin(a) * s * 6), 0.24F, Mth.sin(t * 12 + i) * 0.4F, i % 2 == 0 ? 0x8AF2FF : 0xFFB8E8, Math.min(1, (1 - s) * 2) * Math.min(1, (1 - t) * 4));
        }
        p.glow(at, 1.4F, this.e.core(), (1 - t) * 0.7F);
    }

    private void garden(Painter p, float t, float time) {
        Random random = new Random(this.seed);
        float radius = this.e.scale(), fade = Math.min(1, (1 - t) * 5), life = this.e.life();
        Vec3 a = this.e.a().add(0, 0.05, 0);
        if (radius > 1) {
            p.disc(Tex.SIGIL, a, UP, radius * out(t * 6), time * 0.01F, 0x7CE04A, 0.55F * fade);
            p.disc(Tex.GLOW, a, UP, radius * 1.1F, 0, 0x6CD848, 0.3F * fade);
        }
        int plants = (int) (6 + radius * radius * 2.2F);
        for (int i = 0; i < plants; i++) {
            float far = radius * (float) Math.sqrt(random.nextFloat()), angle = random.nextFloat() * Mth.TWO_PI, begin = far * 2 + random.nextFloat() * 5, size = 0.1F + random.nextFloat() * 0.12F;
            float up = out((time - begin) / 7) * Math.min(1, (life - time) / 8);
            if (up <= 0) continue;
            Vec3 base = a.add(Mth.cos(angle) * far, this.floor[Math.floorMod((int) (angle / Mth.TWO_PI * 24), 24)], Mth.sin(angle) * far), head = base.add(Mth.sin(time * 0.08F + i) * 0.04, size * 3.2 * up, 0);
            p.strip(Tex.LEAF, base, head, 0.02F, 0.015F, 0.45F, 0.55F, Painter.argb(0x6BA83A, 1), Painter.argb(0x8CD050, 1));
            p.sprite(Tex.LEAF, base.lerp(head, 0.45), size * 0.8F * up, i, 0xFFFFFF, 1);
            if (i % 3 != 0) p.sprite(Tex.GEM, head, size * 0.75F * up, i + time * 0.02F, new int[]{0xFF8AC8, 0xFFE068, 0xFFFFFF, 0xB48AFF}[i % 4], 1);
        }
        for (int i = 0; i < radius * 4; i++) {
            float s = (time * 0.018F + random.nextFloat()) % 1, angle = random.nextFloat() * Mth.TWO_PI, far = radius * random.nextFloat();
            p.sprite(Tex.SPARK, a.add(Mth.cos(angle) * far, s * 2.2, Mth.sin(angle) * far), 0.1F, i, 0xC8FF7A, (1 - s) * fade);
        }
    }

    private void rebirth(Painter p, float t, float time) {
        Vec3 feet = this.anchor(p, 0), at = feet.add(0, 1.1, 0);
        ClientLevel level = Minecraft.getInstance().level;
        float yaw = level != null && level.getEntity(this.e.entity()) instanceof LivingEntity l ? -Mth.lerp(p.partial, l.yBodyRotO, l.yBodyRot) * Mth.DEG_TO_RAD : 0;
        float open = out(t * 3), fade = Math.min(1, (1 - t) * 2.5F), flap = Mth.sin(time * 0.35F) * 0.35F;
        Vec3 ahead = new Vec3(Mth.sin(yaw), 0, Mth.cos(yaw)), aside = new Vec3(ahead.z, 0, -ahead.x), back = at.subtract(ahead.scale(0.35)).add(0, 0.35, 0);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 tip = aside.scale(s * Math.cos(flap)).add(0, Math.sin(flap) + 0.25, 0).add(ahead.scale(-0.25)).normalize().scale(3.4 * open), high = new Vec3(0, 1.9 * open, 0);
            p.quad(Tex.WING, back.add(high), back.add(tip).add(high), back.add(tip).subtract(high.scale(0.7)), back.subtract(high.scale(0.7)), 0, 0, 1, 1, Painter.argb(0xFFFFFF, fade), Painter.argb(0xFFD0A0, fade));
            p.glow(back.add(tip.scale(0.5)), 2.2F * open, this.e.color(), 0.35F * fade);
        }
        for (int i = 0; i < 34; i++) {
            float s = (time * 0.045F + i / 34F) % 1, a = i * 2.4F + time * 0.12F;
            Vec3 to = feet.add(Mth.cos(a) * (1.3 - s * 0.7), s * 3.4, Mth.sin(a) * (1.3 - s * 0.7));
            p.sprite(Tex.FLAME, to, 0.42F * (1 - s * 0.6F), Mth.sin(a) * 0.3F, Painter.mix(0xFFFFFF, 0xFF8040, s), (1 - s) * fade);
        }
        p.disc(Tex.SIGIL, feet.add(0, 0.06, 0), UP, 2.6F * open, time * 0.04F, this.e.color(), fade);
        p.glow(at, 2.8F, this.e.color(), 0.55F * fade);
        p.beam(feet, feet.add(0, 9, 0), 0.9F * fade, 0.2F, this.e.core(), 0.7F * fade, 0);
    }

    private void feathers(Painter p, float t) {
        Random random = new Random(this.seed);
        int n = Math.round(this.e.scale());
        for (int i = 0; i < n; i++) {
            Vec3 way = around(i, n).add(0, (random.nextFloat() - 0.4) * 0.5, 0).normalize();
            Vec3 at = this.e.a().add(way.scale(0.5 + out(t) * 6)).add(0, -t * t * 0.6, 0);
            p.strip(Tex.FEATHER, at.subtract(way.scale(0.4)), at.add(way.scale(0.4)), 0.17F, 0.17F, 1, 0, Painter.argb(0xFFFFFF, Math.min(1, (1 - t) * 3)), Painter.argb(0xFFFFFF, Math.min(1, (1 - t) * 3)));
            p.beam(at.subtract(way.scale(1.5)), at, 0.02F, 0.07F, this.e.color(), 0, 0.8F * (1 - t));
        }
        p.sprite(Tex.RING, this.e.a(), 5 * out(t), 0, this.e.core(), 0.5F * (1 - t));
    }

    private void slash(Painter p, float t) {
        Vec3 a = this.e.a(), look = this.e.b().subtract(a).normalize(), side = Painter.side(look), up = look.cross(side).scale(-1);
        Vec3 tilt = side.scale(0.8).add(up.scale(0.55)).normalize();
        float sweep = out(t * 1.4F) * 2.6F - 1.3F, fade = 1 - t;
        for (int i = 0; i < 14; i++) {
            float s0 = sweep - i * 0.11F, s1 = s0 - 0.11F, w = (1 - i / 14F) * 0.5F * this.e.scale(), r = 1.5F * this.e.scale();
            Vec3 x = look.scale(Mth.cos(s0)).add(tilt.scale(Mth.sin(s0))), y = look.scale(Mth.cos(s1)).add(tilt.scale(Mth.sin(s1)));
            int color = Painter.argb(Painter.mix(this.e.core(), this.e.color(), i / 6F), fade * (1 - i / 14F));
            p.quad(Tex.GLOW, a.add(x.scale(r + w)), a.add(y.scale(r + w)), a.add(y.scale(r - w)), a.add(x.scale(r - w)), 0.5F, 0.1F, 0.5F, 0.9F, color, color);
        }
    }

    private void arrow(Painter p, float t) {
        Vec3 at = this.e.a();
        float fall = Math.min(1, t * 2.4F), after = Math.max(0, (t - 0.42F) / 0.58F);
        Vec3 tip = at.add(0, (1 - fall) * 14, 0);
        if (after < 1 && t < 0.8F) {
            p.beam(tip.add(0, 3.5, 0), tip, 0.02F, 0.09F, this.e.color(), 0, 0.9F * (1 - after));
            p.strip(Tex.FEATHER, tip.add(0, 1.1, 0), tip, 0.09F, 0.09F, 1, 0, Painter.argb(this.e.core(), 1 - after), Painter.argb(this.e.color(), 1 - after));
        }
        if (after > 0) {
            p.disc(Tex.RING, at.add(0, 0.07, 0), UP, 1.7F * out(after), 0, this.e.color(), 1 - after);
            p.glow(at.add(0, 0.2, 0), 0.9F, this.e.color(), 0.7F * (1 - after));
        } else p.disc(Tex.SIGIL, at.add(0, 0.05, 0), UP, 0.8F, t * 8, this.e.color(), 0.5F);
    }

    private void mend(Painter p, float t, float time) {
        Vec3 feet = this.anchor(p, 0);
        float fade = Math.min(1, (1 - t) * 3);
        for (int i = 0; i < 16; i++) {
            float s = (t * 1.3F + i / 16F) % 1, a = i * 2.4F + time * 0.15F;
            p.sprite(i % 2 == 0 ? Tex.SPARK : Tex.GEM, feet.add(Mth.cos(a) * 0.7, s * 2.2, Mth.sin(a) * 0.7), 0.11F * (1 - s * 0.5F), a, i % 3 == 0 ? this.e.core() : this.e.color(), (1 - s) * fade);
        }
        p.disc(Tex.SIGIL, feet.add(0, 0.05, 0), UP, 1.1F * out(t * 3), time * 0.06F, this.e.color(), 0.7F * fade);
        p.glow(feet.add(0, 1, 0), 1.3F, this.e.color(), 0.3F * fade);
    }

    private void trail(Painter p, float t, float time) {
        Vec3 a = this.e.a().add(0, 0.05 + this.floor[0], 0), b = this.e.b().add(0, 0.05 + this.floor[0], 0);
        Random random = new Random(this.seed);
        float fade = Math.min(1, (1 - t) * 2.5F);
        DragonElement element = DragonElement.values()[Math.max(0, this.e.flavor())];
        for (int i = 0; i < 9; i++) {
            Vec3 at = a.lerp(b, i / 9.0).add(random.nextGaussian() * 0.22, 0, random.nextGaussian() * 0.22);
            float size = this.e.scale() * (0.22F + random.nextFloat() * 0.2F), roll = random.nextFloat() * 6;
            switch (element) {
                case FIRE -> {
                    float s = (time * 0.09F + roll) % 1;
                    p.sprite(Tex.FLAME, at.add(0, size * 0.8 + s * 0.25, 0), size * (1.2F - s * 0.5F), 0, Painter.mix(0xFFFFFF, 0xFF7038, s), fade * (1 - s * 0.4F));
                    if (i % 3 == 0) p.disc(Tex.GLOW, at, UP, 0.9F, 0, this.e.color(), 0.5F * fade);
                }
                case ICE -> p.crystal(Tex.CRYSTAL, at, new Vec3(random.nextGaussian() * 0.3, 1, random.nextGaussian() * 0.3).normalize(), size * 1.2F * Math.min(1, t * 9) * fade, size * 0.22F, roll, 5, this.e.core(), 0.9F);
                default -> p.sprite(Tex.PUFF, at.add(0, 0.3 + t * 0.4, 0), size * (1 + t), roll + t * 2, 0xE8FCFF, 0.55F * (1 - t));
            }
        }
    }
}
