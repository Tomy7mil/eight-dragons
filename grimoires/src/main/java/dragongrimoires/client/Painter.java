package dragongrimoires.client;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import dragongrimoires.DragonGrimoires;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Collects the geometry of all spell effects of a frame, in world coordinates, and submits one batch per texture.
 * Colours are 0xRRGGBB plus an alpha from 0 to 1.
 */
final class Painter {
    static final int SOFT = 0, SOLID = 1, ADDITIVE = 2;

    enum Tex {
        /** soft: keep their own colour, also in daylight */
        SIGIL_FIRE(SOFT), SIGIL_ICE(SOFT), SIGIL_LIGHTNING(SOFT), SIGIL_WATER(SOFT), SIGIL_PLANT(SOFT), SIGIL_EARTH(SOFT), SIGIL_WIND(SOFT), SIGIL_ARCANE(SOFT), RING(SOFT), FLAME(SOFT), PUFF(SOFT), WING(SOFT), ICE(SOFT), WATER(SOFT), DROP(SOFT), WIND(SOFT), CURL(SOFT),
        METEOR(SOLID), BOOK(SOLID), LEAF(SOLID), PETAL(SOLID), BARK(SOLID), FLESH(SOLID), STONE(SOLID), GEM(SOLID), PLUME(SOLID),
        /** additive: pure light */
        GLOW(ADDITIVE), BEAM(ADDITIVE);

        final int style;
        private RenderType type;

        Tex(int style) {
            this.style = style;
        }

        RenderType type() {
            if (this.type == null) {
                Identifier texture = DragonGrimoires.id("textures/effect/" + this.name().toLowerCase(java.util.Locale.ROOT) + ".png");
                this.type = this.style != SOLID ? emissive(texture, this.style == ADDITIVE) : RenderTypes.entityCutout(texture);
            }
            return this.type;
        }

        static Tex sigil(int school) {
            return values()[SIGIL_FIRE.ordinal() + school];
        }
    }

    private static EntityRenderPipelineVariant variant(boolean additive) {
        // seen from both sides and without hiding what is behind it
        return new EntityRenderPipelineVariant(additive ? "dragon_grimoires_glow" : "dragon_grimoires_soft",
                new ColorTargetState(additive ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT), new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false),
                EntityRenderPipelineVariant.Lighting.NONE, true, false, false, false, false, true, false, false, additive);
    }

    private static final EntityRenderPipelineVariant GLOW_VARIANT = variant(true), SOFT_VARIANT = variant(false);

    private static RenderType emissive(Identifier texture, boolean additive) {
        return RenderType.create(additive ? "dragon_grimoires_glow" : "dragon_grimoires_soft",
                RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(additive ? GLOW_VARIANT : SOFT_VARIANT, stage)))
                        .withTexture("Sampler0", texture).sortOnUpload().createRenderSetup());
    }

    private static final class Batch {
        /** x y z u v nx ny nz */
        final FloatArrayList data = new FloatArrayList();
        final IntArrayList colors = new IntArrayList();
    }

    private final Map<Tex, Batch> batches = new EnumMap<>(Tex.class);
    final Vec3 camera, right, up;
    final float partial;
    private final Random random = new Random();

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
                int o = i * 8;
                buffer.addVertex(p.pose(), d.getFloat(o), d.getFloat(o + 1), d.getFloat(o + 2)).setColor(batch.colors.getInt(i)).setUv(d.getFloat(o + 3), d.getFloat(o + 4))
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(d.getFloat(o + 5), d.getFloat(o + 6), d.getFloat(o + 7));
            }
        }));
    }

    static int argb(int rgb, float alpha) {
        return Math.clamp((int) (alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int a, int b, float t) {
        t = Math.clamp(t, 0F, 1F);
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), l = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    private Vec3 centre = Vec3.ZERO;
    private float zoom = 1;

    /** Makes everything drawn from now on bigger, around a point. */
    void zoom(Vec3 centre, float factor) {
        this.centre = centre;
        this.zoom = factor;
    }

    private void vertex(Batch batch, Vec3 v, float u, float w, int argb, Vec3 n) {
        FloatArrayList d = batch.data;
        if (this.zoom != 1) v = this.centre.add(v.subtract(this.centre).scale(this.zoom));
        d.add((float) (v.x - this.camera.x));
        d.add((float) (v.y - this.camera.y));
        d.add((float) (v.z - this.camera.z));
        d.add(u);
        d.add(w);
        d.add((float) n.x);
        d.add((float) n.y);
        d.add((float) n.z);
        batch.colors.add(argb);
    }

    void quad(Tex tex, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, int startArgb, int endArgb) {
        Batch batch = this.batches.computeIfAbsent(tex, t -> new Batch());
        Vec3 n = tex.style != SOLID ? new Vec3(0, 1, 0) : b.subtract(a).cross(d.subtract(a)).normalize();
        this.vertex(batch, a, u0, v0, startArgb, n);
        this.vertex(batch, b, u1, v0, startArgb, n);
        this.vertex(batch, c, u1, v1, endArgb, n);
        this.vertex(batch, d, u0, v1, endArgb, n);
    }

    /** Evenly lit surface where every corner has its own colour: a and b at v0, d and c at v1. */
    void face(Tex tex, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, int ca, int cb, int cc, int cd) {
        Batch batch = this.batches.computeIfAbsent(tex, t -> new Batch());
        Vec3 n = new Vec3(0, 1, 0);
        if (c.subtract(a).cross(d.subtract(b)).dot(this.camera.subtract(a)) >= 0) {
            this.vertex(batch, a, u0, v0, ca, n);
            this.vertex(batch, b, u1, v0, cb, n);
            this.vertex(batch, c, u1, v1, cc, n);
            this.vertex(batch, d, u0, v1, cd, n);
        } else {        // the game darkens the back of a face: always show the front
            this.vertex(batch, d, u0, v1, cd, n);
            this.vertex(batch, c, u1, v1, cc, n);
            this.vertex(batch, b, u1, v0, cb, n);
            this.vertex(batch, a, u0, v0, ca, n);
        }
    }

    /** like quad, but the colour changes along u instead of v */
    void sweep(Tex tex, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, int argb0, int argb1) {
        Batch batch = this.batches.computeIfAbsent(tex, t -> new Batch());
        Vec3 n = new Vec3(0, 1, 0);
        this.vertex(batch, a, u0, 0, argb0, n);
        this.vertex(batch, b, u1, 0, argb1, n);
        this.vertex(batch, c, u1, 1, argb1, n);
        this.vertex(batch, d, u0, 1, argb0, n);
    }

    /** Surface of water over a grid of points, every one with its own colour; the texture flows along the first index. */
    void sheet(Vec3[][] points, int[][] argb, float flow) {
        Batch batch = this.batches.computeIfAbsent(Tex.WATER, t -> new Batch());
        Vec3 n = new Vec3(0, 1, 0);
        float start = Mth.positiveModulo(flow, 1) * 0.5F;       // the texture holds two copies of the pattern
        for (int i = 0; i + 1 < points.length; i++)
            for (int j = 0; j + 1 < points[i].length; j++) {
                float v = start + i % 4 / 8F, u = j % 4 / 4F;
                this.vertex(batch, points[i][j], u, v, argb[i][j], n);
                this.vertex(batch, points[i][j + 1], u + 0.25F, v, argb[i][j + 1], n);
                this.vertex(batch, points[i + 1][j + 1], u + 0.25F, v + 0.125F, argb[i + 1][j + 1], n);
                this.vertex(batch, points[i + 1][j], u, v + 0.125F, argb[i + 1][j], n);
            }
    }

    private void plane(Tex tex, Vec3 at, Vec3 x, Vec3 y, float size, float roll, int argb) {
        float c = Mth.cos(roll) * size, s = Mth.sin(roll) * size;
        Vec3 u = x.scale(c).add(y.scale(s)), v = y.scale(c).subtract(x.scale(s));
        this.quad(tex, at.subtract(u).subtract(v), at.add(u).subtract(v), at.add(u).add(v), at.subtract(u).add(v), 0, 0, 1, 1, argb, argb);
    }

    /** faces the camera */
    void sprite(Tex tex, Vec3 at, float size, float roll, int rgb, float alpha) {
        if (size > 0 && alpha > 0.004F) this.plane(tex, at, this.right, this.up, size, roll, argb(rgb, alpha));
    }

    /** faces along a normal */
    void disc(Tex tex, Vec3 at, Vec3 normal, float size, float roll, int rgb, float alpha) {
        if (size <= 0 || alpha <= 0.004F) return;
        Vec3 x = side(normal);
        this.plane(tex, at, x, normal.cross(x), size, roll, argb(rgb, alpha));
    }

    static Vec3 side(Vec3 axis) {
        return (Math.abs(axis.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).cross(axis).normalize();
    }

    /** A strip from a to b that always shows its width to the camera. */
    void beam(Vec3 a, Vec3 b, float widthA, float widthB, int rgb, float alphaA, float alphaB) {
        Vec3 along = b.subtract(a);
        if (along.lengthSqr() < 1.0E-6) return;
        Vec3 across = along.cross(a.subtract(this.camera));
        across = across.lengthSqr() < 1.0E-8 ? this.right : across.normalize();
        Vec3 wa = across.scale(widthA), wb = across.scale(widthB);
        this.quad(Tex.BEAM, a.subtract(wa), a.add(wa), b.add(wb), b.subtract(wb), 0, 0, 1, 1, argb(rgb, alphaA), argb(rgb, alphaB));
    }

    /** Jagged lightning with side branches; the same seed gives the same shape. */
    void bolt(Vec3 from, Vec3 to, float thickness, int rgb, int core, float alpha, long seed, int depth) {
        this.random.setSeed(seed * 341873128712L + depth);
        double length = from.distanceTo(to);
        int steps = Math.clamp((int) (length * 1.6), 3, 34);
        Vec3 direction = to.subtract(from).normalize(), x = side(direction), y = direction.cross(x);
        double sway = Math.min(0.55, 0.1 + length * 0.035);
        Vec3 last = from;
        double ox = 0, oy = 0;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps, taper = Math.sin(Math.PI * Math.min(t, 0.999)) * 0.8 + 0.2;
            ox = ox * 0.5 + this.random.nextGaussian() * sway * 0.8;
            oy = oy * 0.5 + this.random.nextGaussian() * sway * 0.8;
            Vec3 next = i == steps ? to : from.lerp(to, t).add(x.scale(ox * taper)).add(y.scale(oy * taper));
            this.beam(last, next, thickness * 5F, thickness * 5F, rgb, alpha * 0.55F, alpha * 0.55F);
            this.beam(last, next, thickness * 1.6F, thickness * 1.6F, core, alpha, alpha);
            if (depth > 0 && i < steps && this.random.nextFloat() < 0.28F) {
                Vec3 side = direction.scale(0.6 + this.random.nextDouble()).add(x.scale(this.random.nextGaussian())).add(y.scale(this.random.nextGaussian())).normalize();
                long branch = this.random.nextLong();
                Vec3 end = next.add(side.scale(Math.min(length * 0.25, 2.5) * (0.4 + this.random.nextDouble() * 0.6)));
                long keep = this.random.nextLong();
                this.bolt(next, end, thickness * 0.55F, rgb, core, alpha * 0.8F, branch, depth - 1);
                this.random.setSeed(keep);
            }
            last = next;
        }
    }

    /** Six-sided ice crystal with a pointed tip. */
    void crystal(Vec3 base, Vec3 direction, float height, float radius, float roll, int rgb, float alpha) {
        if (height <= 0.01F) return;
        Vec3 x = side(direction), y = direction.cross(x), tip = base.add(direction.scale(height)), neck = base.add(direction.scale(height * 0.62));
        for (int i = 0; i < 6; i++) {
            float a0 = roll + i * Mth.TWO_PI / 6, a1 = roll + (i + 1) * Mth.TWO_PI / 6;
            Vec3 o0 = x.scale(Mth.cos(a0)).add(y.scale(Mth.sin(a0))), o1 = x.scale(Mth.cos(a1)).add(y.scale(Mth.sin(a1)));
            // facets catch the light differently
            int color = argb(mix(rgb, 0xFFFFFF, i % 3 * 0.3F), alpha);
            float u = i % 3 / 3F;
            this.quad(Tex.ICE, base.add(o0.scale(radius * 0.8)), base.add(o1.scale(radius * 0.8)), neck.add(o1.scale(radius)), neck.add(o0.scale(radius)), u, 1, u + 1 / 3F, 0.35F, color, color);
            this.quad(Tex.ICE, neck.add(o0.scale(radius)), neck.add(o1.scale(radius)), tip, tip, u, 0.35F, u + 1 / 3F, 0, color, color);
        }
    }

    /** Lumpy rock made of small flat faces. */
    void rock(Vec3 at, float radius, float spinX, float spinY) {
        int n = 4;
        for (int face = 0; face < 6; face++)
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++) {
                    Vec3 a = rockPoint(face, i, j, n), b = rockPoint(face, i + 1, j, n), c = rockPoint(face, i + 1, j + 1, n), d = rockPoint(face, i, j + 1, n);
                    this.quad(Tex.METEOR, at.add(a.xRot(spinX).yRot(spinY).scale(radius)), at.add(b.xRot(spinX).yRot(spinY).scale(radius)), at.add(c.xRot(spinX).yRot(spinY).scale(radius)),
                            at.add(d.xRot(spinX).yRot(spinY).scale(radius)), i / (float) n, j / (float) n, (i + 1) / (float) n, (j + 1) / (float) n, -1, -1);
                }
    }

    private static Vec3 rockPoint(int face, int i, int j, int n) {
        double u = i * 2.0 / n - 1, v = j * 2.0 / n - 1;
        Vec3 p = switch (face) {
            case 0 -> new Vec3(u, v, 1);
            case 1 -> new Vec3(-u, v, -1);
            case 2 -> new Vec3(1, v, -u);
            case 3 -> new Vec3(-1, v, u);
            case 4 -> new Vec3(u, 1, -v);
            default -> new Vec3(u, -1, v);
        };
        double bump = 1 + 0.16 * Math.sin(p.x * 5.1 + p.y * 3.3) * Math.cos(p.z * 4.7 - p.y * 2.1);
        return p.normalize().scale(bump);
    }
}
