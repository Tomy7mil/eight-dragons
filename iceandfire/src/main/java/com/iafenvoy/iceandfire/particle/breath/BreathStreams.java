package com.iafenvoy.iceandfire.particle.breath;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.render.dragon.LivingDragon;
import com.iafenvoy.iceandfire.render.misc.Shine;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static com.iafenvoy.iceandfire.particle.breath.BreathMote.Look.*;

/**
 * The streams of fire and ice. The server says with a handful of particles per tick where a breath goes and how far it
 * has come; here it becomes one stream out of the mouth that is on the screen, with a core, a mantle, sparks and what it
 * leaves where it hits.
 */
@EventBusSubscriber(modid = IceAndFire.MOD_ID, value = Dist.CLIENT)
public final class BreathStreams {
    public enum Kind {FIRE, ICE, STORM}

    private static final class Stream {
        private final Kind kind;
        private Vec3 sum = Vec3.ZERO, head = Vec3.ZERO, way = Vec3.ZERO;
        private double most, reach;
        private int quiet, age;
        @Nullable
        private Vec3 hit;

        private Stream(Kind kind) {
            this.kind = kind;
        }
    }

    private static final Map<LivingDragon, Stream> STREAMS = new IdentityHashMap<>();
    /** Dragons that draw breath or breathe now. */
    private static final List<LivingDragon> BREATHING = new ArrayList<>();
    @Nullable
    private static ClientLevel world;

    public static void breathes(LivingDragon dragon) {
        if (!BREATHING.contains(dragon)) BREATHING.add(dragon);
    }

    @Nullable
    private static LivingDragon near(double x, double y, double z) {
        LivingDragon best = null;
        double least = Double.MAX_VALUE;
        for (LivingDragon d : BREATHING) {
            double far = d.dragon().getHeadPosition().distanceTo(new Vec3(x, y, z));
            if (far < least && far < 2.5 + d.size() * 0.6) {
                least = far;
                best = d;
            }
        }
        return best;
    }

    /** From where the server lets a breath begin to where the mouth really is; nothing when no dragon is there. */
    public static Vec3 shift(double x, double y, double z, double vx, double vy, double vz) {
        if (BREATHING.isEmpty() || vx * vx + vy * vy + vz * vz < 0.01) return Vec3.ZERO;
        LivingDragon d = near(x, y, z);
        return d == null ? Vec3.ZERO : d.mouth().subtract(x, y, z);
    }

    /** A particle of the server: true when it belongs to the stream of a dragon and is spoken for. */
    public static boolean feed(Kind kind, double x, double y, double z, double vx, double vy, double vz) {
        Vec3 way = new Vec3(vx, vy, vz);
        double length = way.length();
        LivingDragon d = length < 0.05 ? null : near(x, y, z);
        if (d == null) return false;
        Stream s = STREAMS.computeIfAbsent(d, k -> new Stream(kind));
        s.head = new Vec3(x, y, z);
        s.sum = s.sum.add(way);
        s.most = Math.max(s.most, length);
        s.quiet = 0;
        return true;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != world) {
            world = client.level;
            STREAMS.clear();
            BREATHING.clear();
        }
        if (world == null || client.isPaused()) return;
        BREATHING.removeIf(d -> d.dragon().isRemoved() || !d.motion.shines());
        STREAMS.entrySet().removeIf(e -> e.getValue().quiet++ > 3 || e.getKey().dragon().isRemoved() || !e.getKey().dragon().isBreathingFire());
        if (STREAMS.isEmpty()) return;
        float plenty = plenty() * Math.min(1, 3F / STREAMS.size());
        STREAMS.forEach((d, s) -> flow(d, s, plenty));
    }

    /** How much of all that the player wants to see, by the setting for particles. */
    public static float plenty() {
        ParticleStatus wish = Minecraft.getInstance().options.particles().get();
        return wish == ParticleStatus.ALL ? 1 : wish == ParticleStatus.DECREASED ? 0.6F : 0.3F;
    }

    private static void flow(LivingDragon d, Stream s, float plenty) {
        if (s.most > 0) {
            Vec3 end = s.head.add(s.sum.normalize().scale(s.most * 1.06));
            Vec3 way = end.subtract(d.mouth());
            s.reach += (way.length() - s.reach) * (s.age == 0 ? 1 : 0.45);
            s.way = s.way.lengthSqr() < 0.01 ? way.normalize() : s.way.lerp(way.normalize(), 0.55).normalize();
            s.sum = Vec3.ZERO;
            s.most = 0;
        }
        s.age++;
        if (s.way.lengthSqr() < 0.01) return;
        Vec3 mouth = d.mouth();
        double reach = Math.max(s.reach, 1.5);
        BlockHitResult hit = d.dragon().level().clip(new ClipContext(mouth, mouth.add(s.way.scale(reach + 1)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, d.dragon()));
        boolean hits = hit.getType() == HitResult.Type.BLOCK;
        if (hits) reach = Math.max(hit.getLocation().distanceTo(mouth), 1);
        float size = d.size();
        s.hit = hits ? hit.getLocation() : null;
        // whoever rides it and looks along the stream has to see what is behind it
        Minecraft client = Minecraft.getInstance();
        slim = client.player != null && client.player.getVehicle() == d.dragon() && client.options.getCameraType().isFirstPerson() ? 0.55F : 1;
        // cold sinks: a stream of ice that ends in the air still covers the ground under it
        if (s.kind == Kind.ICE && !hits && s.age > 8) {
            Vec3 end = mouth.add(s.way.scale(reach * (0.75 + RANDOM.nextDouble() * 0.25)));
            BlockHitResult below = d.dragon().level().clip(new ClipContext(end, end.subtract(0, 1.5 + size * 0.7, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, d.dragon()));
            if (below.getType() == HitResult.Type.BLOCK && !below.isInside()) frost(below, 0.8 + size * 0.4, size, count(0.6F * plenty), count(0.3F * plenty));
        }
        if (s.kind == Kind.FIRE) fire(mouth, s.way, (float) reach, size, plenty, s.age, hits ? hit : null);
        else ice(mouth, s.way, (float) reach, size, plenty, s.age, hits ? hit : null);
    }

    /** The light of a stream itself, behind and between its pieces: from the mouth to where it has come. */
    public static void shine(LivingDragon d, PoseStack stack, SubmitNodeCollector collector, Vec3 eye, float partial) {
        Stream s = STREAMS.get(d);
        if (s == null || s.way.lengthSqr() < 0.01) return;
        float size = d.size(), grown = Math.min(1, (s.age + partial) / 9), fade = Math.clamp(1 - (s.quiet - 2 + partial) / 3, 0, 1);
        double reach = Math.max(s.hit == null ? s.reach : s.hit.distanceTo(d.mouth()), 1.5) * grown;
        Vec3 mouth = d.mouth(), way = s.way;
        Vec3[] at = new Vec3[9];
        for (int i = 0; i < at.length; i++) at[i] = mouth.add(way.scale(reach * i / 8));
        float open = (0.06F * (float) reach + 0.24F * size) * 2.1F, beat = 0.88F + 0.12F * (float) Math.sin((s.age + partial) * 1.9F);
        boolean fire = s.kind == Kind.FIRE;
        float r = fire ? 1 : 0.25F, g = fire ? 0.42F : 0.66F, b = fire ? 0.08F : 1, light = fade * beat;
        collector.submitCustomGeometry(stack, RenderTypes.lightning(), (pose, buffer) -> {
            Shine.ribbon(pose, buffer, at, eye, 0.3F * size, open, r, g, b, 0.75F * light, 0.36F * light);
            Shine.ribbon(pose, buffer, at, eye, 0.13F * size, open * 0.4F, r, Math.min(g + 0.35F, 1), Math.min(b + 0.3F, 1), 0.85F * light, 0.1F * light);
            glow(pose, buffer, d, mouth, eye, 0.75F * size, r, g + 0.1F, b, 0.75F * light);
            if (s.hit != null && grown >= 1) glow(pose, buffer, d, s.hit, eye, open * 0.8F, r, g, b, 0.6F * light);
            // all along the way it falls on the ground
            for (int i = 2; i < at.length; i += 2) shed(pose, buffer, d, at[i], 0.8F * size + open * i / 8, r, g, b, 0.3F * light);
        });
    }

    /** Light around a place, and what of it falls on the ground below. The ball ends where the ground begins. */
    public static void glow(PoseStack.Pose pose, VertexConsumer buffer, LivingDragon d, Vec3 at, Vec3 eye, float radius, float r, float g, float b, float a) {
        double floor = d.under(at.x, at.y, at.z, radius * 2 + 2);
        float high = Double.isNaN(floor) ? 99 : (float) (at.y - floor);
        Shine.ball(pose, buffer, at.add(0, high < 0.6F * radius ? 0.3F * radius : 0, 0), eye, Math.min(radius, Math.max(high * 1.25F, radius * 0.45F)), r, g, b, a);
        shed(pose, buffer, d, at, radius * 1.7F, r, g, b, a * 0.55F);
    }

    private static void shed(PoseStack.Pose pose, VertexConsumer buffer, LivingDragon d, Vec3 at, float radius, float r, float g, float b, float a) {
        double floor = d.under(at.x, at.y, at.z, radius * 1.5 + 1);
        if (!Double.isNaN(floor)) Shine.pool(pose, buffer, new Vec3(at.x, floor + 0.04, at.z), radius, r, g, b, a * Math.clamp(1 - (float) (at.y - floor) / (radius * 2), 0, 1));
    }

    /** How much of the streams is drawn as wide as it is, for the one that is just being made. */
    private static float slim = 1;
    private static final RandomSource RANDOM = RandomSource.create();

    private static float some(float from, float to) {
        return from + RANDOM.nextFloat() * (to - from);
    }

    private static int count(float n) {
        return (int) n + (RANDOM.nextFloat() < n - (int) n ? 1 : 0);
    }

    private static Vec3 spray(Vec3 way, double speed, double spread) {
        return way.add(RANDOM.nextGaussian() * spread, RANDOM.nextGaussian() * spread, RANDOM.nextGaussian() * spread).normalize().scale(speed);
    }

    /** Somewhere on a surface around the place that was hit, or null when there is none. */
    @Nullable
    private static BlockHitResult beside(BlockHitResult hit, double radius) {
        Vec3 n = hit.getDirection().getUnitVec3();
        Vec3 side = Math.abs(n.y) > 0.5 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), other = n.cross(side);
        double a = RANDOM.nextDouble() * Math.PI * 2, r = Math.sqrt(RANDOM.nextDouble()) * radius;
        Vec3 from = hit.getLocation().add(n.scale(0.6)).add(side.scale(Math.cos(a) * r)).add(other.scale(Math.sin(a) * r));
        BlockHitResult ground = world.clip(new ClipContext(from, from.subtract(n.scale(2.2)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, Minecraft.getInstance().player));
        return ground.getType() == HitResult.Type.BLOCK && !ground.isInside() ? ground : null;
    }

    private static void fire(Vec3 mouth, Vec3 way, float reach, float size, float plenty, int age, @Nullable BlockHitResult hit) {
        float speed = reach / 9.2F, open = (0.052F * reach + 0.22F * size) * slim, start = (0.16F * size + 0.09F) * slim;
        // the mantle: tongues that open while they fly
        for (int i = count(7 * plenty); i > 0; i--) {
            Vec3 v = spray(way, speed * some(0.8F, 1.12F), 0.07);
            BreathMote.add(FLAME, mouth.add(v.scale(RANDOM.nextFloat() - 0.6)), v, start, open * some(0.75F, 1.25F), (int) some(11, 17), 0.92F * (0.45F + 0.55F * slim)).air(-0.02F, 0.955F);
        }
        // the heart: white, narrow and quick. Every few ticks a whole ball of it comes up the throat
        for (int i = count(2.4F * plenty); i > 0; i--) {
            Vec3 v = spray(way, speed * 1.2, 0.02);
            BreathMote.add(FLAME, mouth.add(v.scale(RANDOM.nextFloat() - 0.6)), v, start * 0.8F, start * 1.5F, (int) some(7, 9), 1).air(0, 0.99F);
        }
        if (age % 7 == 0) {
            for (int i = 0; i < 3; i++) BreathMote.add(FLAME, mouth, spray(way, speed * some(0.95F, 1.1F), 0.05), start * 1.6F, open * 1.5F, 15, 1).air(-0.02F, 0.96F);
        }
        for (int i = count(1.6F * plenty); i > 0; i--)
            BreathMote.add(EMBER, mouth.add(way.scale(reach * RANDOM.nextFloat() * 0.5)), spray(way, speed * some(0.5F, 1.1F), 0.2), some(0.05F, 0.1F) * (1 + size * 0.12F), 0.02F, (int) some(18, 40), 1).air(some(-0.02F, 0.25F), 0.94F);
        if (slim == 1) for (int i = count(0.7F * plenty); i > 0; i--) {
            float grey = some(0.10F, 0.26F);
            BreathMote.add(SMOKE, mouth.add(way.scale(reach * some(0.55F, 1))).add(0, open * 0.6, 0), new Vec3(way.x * 0.08, 0.06, way.z * 0.08), open * 0.6F, open * 1.4F, (int) some(26, 48), 0.5F).tint(grey, grey * 0.93F, grey * 0.9F).air(-0.05F, 0.95F);
        }
        if (hit == null) return;
        Vec3 n = hit.getDirection().getUnitVec3(), at = hit.getLocation().add(n.scale(0.15 + open * 0.35));
        for (int i = count(3 * plenty); i > 0; i--) {
            Vec3 off = spray(n.scale(0.15), 1, 1);
            Vec3 along = off.subtract(n.scale(off.dot(n))).normalize();
            BreathMote.add(FLAME, at, along.scale(some(0.12F, 0.3F) * (1 + open * 0.4F)).add(n.scale(0.08)), open * 0.45F, open * some(0.7F, 1.1F), (int) some(10, 17), 0.95F).air(-0.12F, 0.9F);
        }
        for (int i = count(2 * plenty); i > 0; i--)
            BreathMote.add(EMBER, at, spray(n, some(0.15F, 0.45F), 0.7), some(0.05F, 0.1F) * (1 + size * 0.12F), 0.03F, (int) some(20, 46), 1).air(0.6F, 0.97F).solid();
    }

    private static void ice(Vec3 mouth, Vec3 way, float reach, float size, float plenty, int age, @Nullable BlockHitResult hit) {
        float speed = reach / 9.6F, open = (0.062F * reach + 0.24F * size) * slim, start = (0.1F * size + 0.06F) * slim;
        for (int i = count(5 * plenty); i > 0; i--) {
            Vec3 v = spray(way, speed * some(0.75F, 1.1F), 0.085);
            BreathMote.add(MIST, mouth.add(v.scale(RANDOM.nextFloat() - 0.6)), v, start, open * some(0.8F, 1.4F), (int) some(14, 24), 0.72F).tint(0.82F, 0.94F, 1).air(0.012F, 0.95F);
        }
        // the heart: a white jet full of splinters
        for (int i = count(2.4F * plenty); i > 0; i--)
            BreathMote.add(MIST, mouth, spray(way, speed * 1.2, 0.02), start * 0.7F, start * 1.6F, (int) some(7, 10), 1).tint(0.9F, 0.97F, 1).air(0, 0.99F);
        for (int i = count(3.2F * plenty); i > 0; i--)
            BreathMote.add(NEEDLE, mouth.add(way.scale(RANDOM.nextFloat() * speed)), spray(way, speed * some(1.25F, 1.7F), 0.06), some(0.15F, 0.28F) * (1 + size * 0.24F), some(0.15F, 0.25F) * (1 + size * 0.22F), (int) some(6, 9), 1).air(0.02F, 0.99F);
        for (int i = count(3.6F * plenty); i > 0; i--)
            BreathMote.add(FLAKE, mouth.add(way.scale(reach * RANDOM.nextFloat() * 0.35)), spray(way, speed * some(0.45F, 1), 0.2), some(0.08F, 0.19F) * (1 + size * 0.17F), some(0.08F, 0.16F) * (1 + size * 0.17F), (int) some(20, 42), 1).air(0.05F, 0.93F);
        // two threads of light that wind around it
        Vec3 up = Math.abs(way.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), right = way.cross(up).normalize(), over = right.cross(way);
        for (int i = plenty > 0.5F ? 0 : 2; i < 4; i++)
            for (int thread = 0; thread < 2; thread++) {
                double a = (age + i / 4.0) * 0.95 + thread * Math.PI;
                Vec3 out = right.scale(Math.cos(a)).add(over.scale(Math.sin(a)));
                BreathMote.add(GLOW, mouth.add(way.scale(speed * (0.4 - i / 4.0))).add(out.scale(start * 0.8)), way.scale(speed).add(out.scale(open * 0.085)), 0.12F * (1 + size * 0.3F), 0.08F * (1 + size * 0.3F), 12, 1).tint(0.45F, 0.93F, 1).air(0, 0.955F);
            }
        if (hit == null) return;
        Vec3 n = hit.getDirection().getUnitVec3(), at = hit.getLocation().add(n.scale(0.1 + open * 0.35));
        for (int i = count(2 * plenty); i > 0; i--) {
            Vec3 off = spray(n.scale(0.1), 1, 1), along = off.subtract(n.scale(off.dot(n))).normalize();
            BreathMote.add(MIST, at, along.scale(some(0.1F, 0.26F) * (1 + open * 0.4F)).add(n.scale(0.03)), open * 0.5F, open * some(0.9F, 1.3F), (int) some(18, 32), 0.64F).tint(0.82F, 0.94F, 1).air(0.01F, 0.92F);
        }
        for (int i = count(2 * plenty); i > 0; i--)
            BreathMote.add(NEEDLE, at, spray(n, some(0.25F, 0.55F), 0.7), 0.13F * (1 + size * 0.1F), 0.08F, (int) some(10, 18), 1).air(0.8F, 0.97F);
        frost(hit, open * 1.5F, size, count(0.7F * plenty), count(0.4F * plenty));
    }

    /** Ferns of frost grow over the ground, and crystals out of it. */
    private static void frost(BlockHitResult hit, double radius, float size, int ferns, int crystals) {
        for (int i = 0; i < ferns; i++) {
            BlockHitResult g = beside(hit, radius);
            if (g == null) continue;
            Vec3 n = g.getDirection().getUnitVec3();
            BreathMote.add(RIME, g.getLocation().add(n.scale(some(0.012F, 0.035F))), Vec3.ZERO, 0, some(0.5F, 1) * (1 + size * 0.08F), (int) some(70, 130), 0.95F).on(n);
        }
        for (int i = 0; i < crystals; i++) {
            BlockHitResult g = beside(hit, radius);
            if (g != null && g.getDirection().getStepY() > 0)
                BreathMote.add(CRYSTAL, g.getLocation(), Vec3.ZERO, 0, some(0.22F, 0.55F) * (1 + size * 0.1F), (int) some(45, 95), 1);
        }
    }

    // ---------------------------------------------------------------- charges

    /** What a charge leaves behind while it flies. */
    public static void trail(Kind kind, Vec3 at, float scale) {
        if (RANDOM.nextFloat() > plenty()) return;
        Vec3 v = new Vec3(RANDOM.nextGaussian() * 0.02, RANDOM.nextGaussian() * 0.02, RANDOM.nextGaussian() * 0.02);
        switch (kind) {
            case FIRE -> {
                BreathMote.add(FLAME, at, v, 0.16F * scale, 0.06F * scale, (int) some(8, 14), 0.95F).air(-0.05F, 0.92F);
                if (RANDOM.nextInt(4) == 0) BreathMote.add(EMBER, at, spray(Vec3.ZERO, 0.08, 1), 0.08F, 0.03F, (int) some(16, 30), 1).air(0.2F, 0.95F);
                if (RANDOM.nextInt(5) == 0) BreathMote.add(SMOKE, at, v, 0.12F * scale, 0.3F * scale, (int) some(18, 34), 0.45F).tint(0.2F, 0.18F, 0.17F).air(-0.03F, 0.94F);
            }
            case ICE -> {
                if (RANDOM.nextInt(3) == 0) BreathMote.add(MIST, at, v, 0.12F * scale, 0.26F * scale, (int) some(14, 24), 0.5F).air(0.01F, 0.92F);
                else BreathMote.add(FLAKE, at, spray(Vec3.ZERO, 0.05, 1), some(0.06F, 0.14F), 0.05F, (int) some(14, 30), 1).air(0.06F, 0.95F);
            }
            case STORM -> {
                if (RANDOM.nextInt(2) == 0) BreathMote.add(SPARK, at, v, 0.1F * scale, 0.06F * scale, (int) some(4, 8), 1);
                BreathMote.add(GLOW, at, v, 0.1F * scale, 0.02F, (int) some(6, 11), 0.5F).tint(0.62F, 0.62F, 1);
            }
        }
    }

    /** A piece of a breath whose dragon this client does not draw, because it is behind the player: it flies by itself. */
    public static void loose(Kind kind, Vec3 at, Vec3 way, float scale) {
        if (RANDOM.nextFloat() > plenty()) return;
        // what the server sends as speed is the place that the breath comes to
        double speed = way.length() / 9.2;
        Vec3 dir = way.normalize(), v = spray(dir, speed * some(0.8F, 1.1F), 0.06);
        if (kind == Kind.FIRE) {
            BreathMote.add(FLAME, at, v, 0.12F * scale, some(0.26F, 0.4F) * scale, (int) some(15, 24), 0.92F).air(-0.02F, 0.97F);
            if (RANDOM.nextInt(4) == 0) BreathMote.add(EMBER, at, spray(dir, speed * some(0.6F, 1), 0.2), some(0.06F, 0.12F), 0.02F, (int) some(20, 40), 1).air(some(0, 0.25F), 0.95F);
        } else {
            BreathMote.add(MIST, at, v, 0.12F * scale, some(0.26F, 0.4F) * scale, (int) some(16, 26), 0.5F).air(0.02F, 0.97F);
            BreathMote.add(FLAKE, at, spray(dir, speed * some(0.7F, 1.1F), 0.12), some(0.06F, 0.14F), 0.05F, (int) some(18, 34), 1).air(0.06F, 0.97F);
        }
    }

    /** What still comes out of a mouth after a breath, or out of the nose of one who sleeps. */
    public static void fume(String type, Vec3 mouth, float size) {
        Vec3 v = new Vec3(RANDOM.nextGaussian() * 0.01, 0.02, RANDOM.nextGaussian() * 0.01);
        switch (type) {
            case "fire" -> BreathMote.add(SMOKE, mouth, v, size * 0.06F, size * 0.26F, (int) some(20, 34), 0.5F).tint(0.32F, 0.3F, 0.3F).air(-0.06F, 0.95F);
            case "ice" -> BreathMote.add(MIST, mouth, v, size * 0.06F, size * 0.24F, (int) some(18, 30), 0.6F).air(0.01F, 0.95F);
            case "lightning" -> BreathMote.add(SPARK, mouth.add(v.scale(size * 4)), Vec3.ZERO, size * 0.07F + 0.04F, size * 0.04F, (int) some(3, 6), 1);
            default -> {
            }
        }
    }

    /** A little of what it breathed, without any force: for the last breath. */
    public static void ember(String type, Vec3 mouth, Vec3 way, float size, float left) {
        switch (type) {
            case "fire" -> {
                BreathMote.add(FLAME, mouth, way, size * 0.13F * (0.5F + left), size * 0.05F, (int) some(9, 16), 0.9F * (0.4F + 0.6F * left)).air(-0.05F, 0.92F);
                fume(type, mouth, size);
            }
            case "ice" -> {
                fume(type, mouth, size);
                BreathMote.add(FLAKE, mouth, spray(way, 0.04, 0.6), 0.05F + size * 0.02F, 0.03F, (int) some(16, 34), 1).air(0.05F, 0.95F);
            }
            default -> BreathMote.add(SPARK, mouth, spray(way, 0.03, 0.6), size * 0.09F + 0.05F, size * 0.04F, (int) some(3, 7), 1);
        }
    }

    /** Clouds of the ground that roll away from where something heavy has fallen. */
    public static void earth(double x, double y, double z, float radius, int color, int count, float force) {
        float r = 0.35F + 0.65F * (color >> 16 & 255) / 255F, g = 0.35F + 0.65F * (color >> 8 & 255) / 255F, b = 0.35F + 0.65F * (color & 255) / 255F, wide = 0.3F + radius * 0.32F;
        // the colours of maps are strong: dust is paler
        float grey = (r + g + b) / 3 * 0.9F + 0.05F;
        for (int i = count(count * plenty()); i > 0; i--) {
            double a = RANDOM.nextDouble() * Math.PI * 2, from = radius * some(0.4F, 1);
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            BreathMote.add(SMOKE, new Vec3(x + out.x * from, y + wide * some(0.3F, 0.8F), z + out.z * from), out.scale(some(0.08F, 0.24F) * (0.5F + force) * (0.6F + radius * 0.25F)).add(0, some(0.01F, 0.06F) * (0.5F + force), 0),
                    wide * 0.6F, wide * some(1.2F, 2.1F), (int) some(26, 64), some(0.6F, 0.9F)).tint((r + grey) / 2, (g + grey) / 2, (b + grey) / 2).air(-0.004F, 0.9F);
        }
    }

    /** A charge bursts. */
    public static void burst(Kind kind, Vec3 at, float size) {
        float plenty = plenty();
        for (int i = count(26 * plenty); i > 0; i--) {
            Vec3 v = spray(Vec3.ZERO, some(0.12F, 0.42F) * size, 1);
            switch (kind) {
                case FIRE -> BreathMote.add(FLAME, at, v, 0.35F * size, some(0.6F, 1.1F) * size, (int) some(10, 20), 1).air(-0.08F, 0.86F);
                case ICE -> BreathMote.add(MIST, at, v, 0.3F * size, some(0.7F, 1.2F) * size, (int) some(16, 32), 0.7F).air(0.03F, 0.86F);
                case STORM -> BreathMote.add(SPARK, at, v, 0.35F * size, 0.2F * size, (int) some(5, 14), 1).air(0, 0.88F);
            }
        }
        for (int i = count(22 * plenty); i > 0; i--) {
            Vec3 v = spray(new Vec3(0, 0.5, 0), some(0.25F, 0.7F) * size, 1);
            switch (kind) {
                case FIRE -> BreathMote.add(EMBER, at, v, some(0.06F, 0.12F), 0.03F, (int) some(25, 60), 1).air(0.7F, 0.97F).solid();
                case ICE -> BreathMote.add(NEEDLE, at, v, some(0.12F, 0.24F), 0.1F, (int) some(14, 28), 1).air(0.8F, 0.97F);
                case STORM -> BreathMote.add(GLOW, at, v, some(0.08F, 0.16F), 0.02F, (int) some(12, 26), 1).tint(0.75F, 0.78F, 1).air(0.5F, 0.95F).solid();
            }
        }
        BreathMote flash = BreathMote.add(GLOW, at, Vec3.ZERO, 1.6F * size, 3.4F * size, 7, 0.85F);
        switch (kind) {
            case FIRE -> flash.tint(1, 0.66F, 0.25F);
            case ICE -> flash.tint(0.7F, 0.93F, 1);
            case STORM -> flash.tint(0.72F, 0.7F, 1);
        }
        if (kind == Kind.FIRE) for (int i = count(9 * plenty); i > 0; i--) {
            float grey = some(0.12F, 0.28F);
            BreathMote.add(SMOKE, at, spray(new Vec3(0, 0.6, 0), some(0.05F, 0.18F) * size, 1), 0.5F * size, 1.3F * size, (int) some(30, 60), 0.6F).tint(grey, grey, grey).air(-0.05F, 0.92F);
        }
        if (kind == Kind.ICE && world != null) {
            BlockHitResult floor = world.clip(new ClipContext(at.add(0, 0.5, 0), at.subtract(0, 3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, Minecraft.getInstance().player));
            if (floor.getType() == HitResult.Type.BLOCK) frost(floor, 2.6 * size, size, count(9 * plenty), count(8 * plenty));
        }
    }

    /** Where a bolt of a storm dragon strikes. */
    public static void strike(Vec3 at, float size) {
        float plenty = plenty();
        for (int i = count(2.2F * plenty); i > 0; i--)
            BreathMote.add(SPARK, at, spray(new Vec3(0, 0.3, 0), some(0.1F, 0.4F), 1), 0.22F * (1 + size * 0.25F), 0.1F * (1 + size * 0.2F), (int) some(4, 10), 1).air(0, 0.9F);
        for (int i = count(3 * plenty); i > 0; i--)
            BreathMote.add(GLOW, at, spray(new Vec3(0, 0.5, 0), some(0.15F, 0.5F), 1), some(0.05F, 0.1F) * (1 + size * 0.1F), 0.01F, (int) some(10, 24), 1).tint(0.8F, 0.84F, 1).air(0.7F, 0.96F).solid();
    }

    private BreathStreams() {
    }
}
