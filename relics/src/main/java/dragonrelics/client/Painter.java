package dragonrelics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import dragonrelics.DragonRelics;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** Collects the geometry of all effects of a frame, in world coordinates, and submits one batch per texture. Colours are 0xRRGGBB and an alpha from 0 to 1. */
final class Painter {
    enum Tex {
        /** keep their own colour, also in daylight */
        RING, PUFF, FLAME, CRYSTAL, WATER, ROCK, LEAF, FEATHER, SOUL, SWORD, CLOCK, SIGIL, NOTE, WING, GEM, PIXIE,
        SPIRIT_FIRE, SPIRIT_ICE, SPIRIT_LIGHTNING, SPIRIT_WATER, SPIRIT_PLANT, SPIRIT_EARTH, SPIRIT_WIND,
        /** pure light */
        GLOW(true), BEAM(true), SPARK(true);

        final boolean light;
        private RenderType type;

        Tex() {
            this(false);
        }

        Tex(boolean light) {
            this.light = light;
        }

        RenderType type() {
            if (this.type == null) this.type = emissive(DragonRelics.id("textures/effect/" + this.name().toLowerCase(Locale.ROOT) + ".png"), this.light);
            return this.type;
        }

        static Tex spirit(int element) {
            return values()[SPIRIT_FIRE.ordinal() + Math.min(element, 6)];  // there are no relics of the arcane element
        }
    }

    /** Seen from both sides, and without hiding what is behind. */
    private static EntityRenderPipelineVariant variant(boolean light) {
        return new EntityRenderPipelineVariant(light ? "dragon_relics_light" : "dragon_relics_soft", new ColorTargetState(light ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT),
                new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false), EntityRenderPipelineVariant.Lighting.NONE, true, false, false, false, false, true, false, false, light);
    }

    private static final EntityRenderPipelineVariant LIGHT = variant(true), SOFT = variant(false);

    private static RenderType emissive(Identifier texture, boolean light) {
        return RenderType.create(light ? "dragon_relics_light" : "dragon_relics_soft", RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(light ? LIGHT : SOFT, stage)))
                .withTexture("Sampler0", texture).sortOnUpload().createRenderSetup());
    }

    private static final class Batch {
        /** x y z u v */
        final FloatArrayList data = new FloatArrayList();
        final IntArrayList colors = new IntArrayList();
    }

    private final Map<Tex, Batch> batches = new EnumMap<>(Tex.class);
    private final Random random = new Random();
    final Vec3 camera, right, up;
    final float partial;

    Painter(Vec3 camera, Vec3 right, Vec3 up, float partial) {
        this.camera = camera;
        this.right = right;
        this.up = up;
        this.partial = partial;
    }

    void submit(PoseStack pose, SubmitNodeCollector collector) {
        this.batches.forEach((tex, batch) -> collector.submitCustomGeometry(pose, tex.type(), (p, buffer) -> {
            FloatArrayList d = batch.data;
            for (int i = 0, n = batch.colors.size(); i < n; i++) {
                int o = i * 5;
                buffer.addVertex(p.pose(), d.getFloat(o), d.getFloat(o + 1), d.getFloat(o + 2)).setColor(batch.colors.getInt(i)).setUv(d.getFloat(o + 3), d.getFloat(o + 4))
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
            }
        }));
    }

    static int argb(int rgb, float alpha) {
        return Math.clamp((int) (alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int a, int b, float t) {
        t = Math.clamp(t, 0F, 1F);
        return (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(t, a & 255, b & 255);
    }

    private void vertex(Batch batch, Vec3 v, float u, float w, int argb) {
        FloatArrayList d = batch.data;
        d.add((float) (v.x - this.camera.x));
        d.add((float) (v.y - this.camera.y));
        d.add((float) (v.z - this.camera.z));
        d.add(u);
        d.add(w);
        batch.colors.add(argb);
    }

    /** a and b at v0, c and d at v1. */
    void quad(Tex tex, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, int start, int end) {
        Batch batch = this.batches.computeIfAbsent(tex, _ -> new Batch());
        this.vertex(batch, a, u0, v0, start);
        this.vertex(batch, b, u1, v0, start);
        this.vertex(batch, c, u1, v1, end);
        this.vertex(batch, d, u0, v1, end);
    }

    private void plane(Tex tex, Vec3 at, Vec3 x, Vec3 y, float size, float roll, int argb) {
        float c = Mth.cos(roll) * size, s = Mth.sin(roll) * size;
        Vec3 u = x.scale(c).add(y.scale(s)), v = y.scale(c).subtract(x.scale(s));
        this.quad(tex, at.subtract(u).add(v), at.add(u).add(v), at.add(u).subtract(v), at.subtract(u).subtract(v), 0, 0, 1, 1, argb, argb);
    }

    /** Faces the camera. */
    void sprite(Tex tex, Vec3 at, float size, float roll, int rgb, float alpha) {
        if (size > 0 && alpha > 0.004F) this.plane(tex, at, this.right, this.up, size, roll, argb(rgb, alpha));
    }

    void glow(Vec3 at, float size, int rgb, float alpha) {
        this.sprite(Tex.GLOW, at, size, 0, rgb, alpha);
    }

    /** Lies across a normal. */
    void disc(Tex tex, Vec3 at, Vec3 normal, float size, float roll, int rgb, float alpha) {
        if (size <= 0 || alpha <= 0.004F) return;
        Vec3 x = side(normal);
        this.plane(tex, at, x, normal.cross(x), size, roll, argb(rgb, alpha));
    }

    static Vec3 side(Vec3 axis) {
        return (Math.abs(axis.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).cross(axis).normalize();
    }

    /** Stands upright on two points of the floor. */
    void wall(Tex tex, Vec3 a, Vec3 b, float height, float u0, float u1, int rgb, float low, float high) {
        this.quad(tex, a.add(0, height, 0), b.add(0, height, 0), b, a, u0, 0, u1, 1, argb(rgb, high), argb(rgb, low));
    }

    /** A strip that always shows its width to the camera. */
    void strip(Tex tex, Vec3 a, Vec3 b, float widthA, float widthB, float v0, float v1, int colorA, int colorB) {
        Vec3 along = b.subtract(a);
        if (along.lengthSqr() < 1.0E-7) return;
        Vec3 across = along.cross(a.subtract(this.camera));
        across = across.lengthSqr() < 1.0E-8 ? this.right : across.normalize();
        Vec3 wa = across.scale(widthA), wb = across.scale(widthB);
        this.quad(tex, a.subtract(wa), a.add(wa), b.add(wb), b.subtract(wb), 0, v0, 1, v1, colorA, colorB);
    }

    void beam(Vec3 a, Vec3 b, float widthA, float widthB, int rgb, float alphaA, float alphaB) {
        this.strip(Tex.BEAM, a, b, widthA, widthB, 0, 1, argb(rgb, alphaA), argb(rgb, alphaB));
    }

    /** Jagged lightning with side branches; the same seed gives the same shape. */
    void bolt(Vec3 from, Vec3 to, float thickness, int rgb, int core, float alpha, long seed, int depth) {
        this.random.setSeed(seed * 341873128712L + depth);
        double length = from.distanceTo(to), sway = Math.min(0.5, 0.08 + length * 0.035);
        int steps = Math.clamp((int) (length * 1.7), 3, 30);
        Vec3 direction = to.subtract(from).normalize(), x = side(direction), y = direction.cross(x), last = from;
        double ox = 0, oy = 0;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps, taper = Math.sin(Math.PI * Math.min(t, 0.999)) * 0.8 + 0.2;
            ox = ox * 0.5 + this.random.nextGaussian() * sway * 0.8;
            oy = oy * 0.5 + this.random.nextGaussian() * sway * 0.8;
            Vec3 next = i == steps ? to : from.lerp(to, t).add(x.scale(ox * taper)).add(y.scale(oy * taper));
            this.beam(last, next, thickness * 0.42F, thickness * 0.42F, rgb, alpha * 0.55F, alpha * 0.55F);
            this.beam(last, next, thickness * 0.14F, thickness * 0.14F, core, alpha, alpha);
            if (depth > 0 && i < steps && this.random.nextFloat() < 0.3F) {
                Vec3 aside = direction.scale(0.6 + this.random.nextDouble()).add(x.scale(this.random.nextGaussian())).add(y.scale(this.random.nextGaussian())).normalize();
                Vec3 end = next.add(aside.scale(Math.min(length * 0.25, 2.2) * (0.4 + this.random.nextDouble() * 0.6)));
                long branch = this.random.nextLong(), keep = this.random.nextLong();
                this.bolt(next, end, thickness * 0.55F, rgb, core, alpha * 0.8F, branch, depth - 1);
                this.random.setSeed(keep);
            }
            last = next;
        }
    }

    /** Pointed prism: ice, stone or gem, after its texture. */
    void crystal(Tex tex, Vec3 base, Vec3 direction, float height, float radius, float roll, int sides, int rgb, float alpha) {
        if (height <= 0.01F) return;
        Vec3 x = side(direction), y = direction.cross(x), tip = base.add(direction.scale(height)), neck = base.add(direction.scale(height * 0.6));
        for (int i = 0; i < sides; i++) {
            float a0 = roll + i * Mth.TWO_PI / sides, a1 = roll + (i + 1) * Mth.TWO_PI / sides;
            Vec3 o0 = x.scale(Mth.cos(a0)).add(y.scale(Mth.sin(a0))), o1 = x.scale(Mth.cos(a1)).add(y.scale(Mth.sin(a1)));
            // the sides catch the light differently
            float lit = (float) (o0.add(o1).normalize().dot(new Vec3(0.4, 0.8, 0.45)) * 0.5 + 0.5);
            int color = argb(mix(mix(rgb, 0x101828, 0.35F), 0xFFFFFF, lit * 0.55F), alpha);
            this.quad(tex, neck.add(o0.scale(radius)), neck.add(o1.scale(radius)), base.add(o1.scale(radius * 0.8)), base.add(o0.scale(radius * 0.8)), 0, 0.4F, 1, 1, color, color);
            this.quad(tex, tip, tip, neck.add(o1.scale(radius)), neck.add(o0.scale(radius)), 0, 0, 1, 0.4F, color, color);
        }
    }

    /** Rounded surface around a point, brighter at its rim. */
    void bubble(Vec3 at, float radius, float height, float turn, int rgb, float alpha) {
        int n = 14, m = 8;
        for (int j = 0; j < m; j++) for (int i = 0; i < n; i++) {
            Vec3 a = ball(i, j, n, m, turn), b = ball(i + 1, j, n, m, turn), c = ball(i + 1, j + 1, n, m, turn), d = ball(i, j + 1, n, m, turn);
            Vec3 look = this.camera.subtract(at).normalize();
            float edge = 1 - (float) Math.abs(a.add(c).normalize().dot(look));
            int color = argb(mix(rgb, 0xFFFFFF, edge * 0.3F), alpha * (0.12F + edge * edge * 0.9F));
            Vec3 size = new Vec3(radius, height, radius);
            this.quad(Tex.WATER, at.add(a.multiply(size)), at.add(b.multiply(size)), at.add(c.multiply(size)), at.add(d.multiply(size)), i % 4 / 4F, j % 4 / 4F, i % 4 / 4F + 0.25F, j % 4 / 4F + 0.25F, color, color);
        }
    }

    private static Vec3 ball(int i, int j, int n, int m, float turn) {
        float a = turn + i * Mth.TWO_PI / n, b = j * Mth.PI / m;
        return new Vec3(Mth.cos(a) * Mth.sin(b), Mth.cos(b), Mth.sin(a) * Mth.sin(b));
    }
}
