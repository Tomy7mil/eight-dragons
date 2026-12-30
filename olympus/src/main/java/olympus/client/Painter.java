package olympus.client;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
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
import olympus.Olympus;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Collects the geometry of all effects of a frame, in world coordinates, and submits one batch per texture.
 * Colours are 0xRRGGBB plus an alpha from 0 to 1.
 */
final class Painter {
    static final int SOFT = 0, SOLID = 1, ADDITIVE = 2;

    enum Tex {
        /** soft: keep their own colour, also in daylight */
        BAND(SOFT), NORTH_BAND(SOFT), FLOOR(SOFT), NORTH_FLOOR(SOFT), SIGIL(SOFT), NORTH_SIGIL(SOFT), RING(SOFT), CRACKS(SOFT), WEB(SOFT), FLAME(SOFT), PUFF(SOFT), SLASH(SOFT), WATER(SOFT), WIND(SOFT), SOUL(SOFT), SIGNS(SOFT),
        ROCK(SOLID), MARBLE(SOLID), GOLD(SOLID), BRONZE(SOLID), SNAKE(SOLID), TENTACLE(SOLID), FEATHER(SOLID), CHAIN(SOLID),
        /** additive: pure light */
        GLOW(ADDITIVE), BEAM(ADDITIVE), LAVA(ADDITIVE);

        final int style;
        private RenderType type;

        Tex(int style) {
            this.style = style;
        }

        RenderType type() {
            if (this.type == null) {
                Identifier texture = Olympus.id("textures/effect/" + this.name().toLowerCase(java.util.Locale.ROOT) + ".png");
                this.type = this.style != SOLID ? emissive(texture, this.style == ADDITIVE) : RenderTypes.entityCutout(texture);
            }
            return this.type;
        }
    }

    private static EntityRenderPipelineVariant variant(boolean additive) {
        // seen from both sides and without hiding what is behind it
        return new EntityRenderPipelineVariant(additive ? "olympus_glow" : "olympus_soft",
                new ColorTargetState(additive ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT), new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false),
                EntityRenderPipelineVariant.Lighting.NONE, true, false, false, false, false, true, false, false, additive);
    }

    private static final EntityRenderPipelineVariant GLOW_VARIANT = variant(true), SOFT_VARIANT = variant(false);

    private static RenderType emissive(Identifier texture, boolean additive) {
        return RenderType.create(additive ? "olympus_glow" : "olympus_soft",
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

    /** What tells where a blow is going to land. */
    private static final java.util.Set<Tex> WARNINGS = java.util.EnumSet.of(Tex.BAND, Tex.NORTH_BAND, Tex.FLOOR, Tex.NORTH_FLOOR, Tex.SIGIL, Tex.NORTH_SIGIL);

    void submit(PoseStack pose, SubmitNodeCollector collector) {
        boolean pack = ShaderPack.on();
        this.batches.forEach((tex, batch) -> collector.submitCustomGeometry(pose, tex.type(), (p, buffer) -> {
            // a pack bleaches thin colours in the sun: there a warning gets a dark ground under it and covers more, so that it is seen on pale stone too
            boolean strong = pack && WARNINGS.contains(tex);
            if (strong) draw(batch, p, buffer, -0.012F, argb -> coat(argb, 0.16F, 1.5F));
            draw(batch, p, buffer, 0, strong ? argb -> coat(argb, 1, 1.5F) : argb -> argb);
        }));
    }

    private static void draw(Batch batch, PoseStack.Pose p, com.mojang.blaze3d.vertex.VertexConsumer buffer, float lift, java.util.function.IntUnaryOperator colour) {
        FloatArrayList d = batch.data;
        for (int i = 0, n = batch.colors.size(); i < n; i++) {
            int o = i * 8;
            buffer.addVertex(p.pose(), d.getFloat(o), d.getFloat(o + 1) + lift, d.getFloat(o + 2)).setColor(colour.applyAsInt(batch.colors.getInt(i))).setUv(d.getFloat(o + 3), d.getFloat(o + 4))
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(d.getFloat(o + 5), d.getFloat(o + 6), d.getFloat(o + 7));
        }
    }

    private static int coat(int argb, float light, float cover) {
        return argb(mix(0, argb, light), Math.min(1, (argb >>> 24) / 255F * cover));
    }

    static int argb(int rgb, float alpha) {
        return Math.clamp((int) (alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int a, int b, float t) {
        t = Math.clamp(t, 0F, 1F);
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), l = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    private void vertex(Batch batch, Vec3 v, float u, float w, int argb, Vec3 n) {
        FloatArrayList d = batch.data;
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
        if (tex.style != SOLID && down(a, b, d)) {
            this.vertex(batch, a, u0, v0, startArgb, n);
            this.vertex(batch, d, u0, v1, endArgb, n);
            this.vertex(batch, c, u1, v1, endArgb, n);
            this.vertex(batch, b, u1, v0, startArgb, n);
            return;
        }
        this.vertex(batch, a, u0, v0, startArgb, n);
        this.vertex(batch, b, u1, v0, startArgb, n);
        this.vertex(batch, c, u1, v1, endArgb, n);
        this.vertex(batch, d, u0, v1, endArgb, n);
    }

    /** like quad, but the colour changes along u instead of v */
    void sweep(Tex tex, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, int argb0, int argb1) {
        Batch batch = this.batches.computeIfAbsent(tex, t -> new Batch());
        Vec3 n = new Vec3(0, 1, 0);
        if (down(a, b, d)) {
            this.vertex(batch, a, u0, 0, argb0, n);
            this.vertex(batch, d, u0, 1, argb0, n);
            this.vertex(batch, c, u1, 1, argb1, n);
            this.vertex(batch, b, u1, 0, argb1, n);
            return;
        }
        this.vertex(batch, a, u0, 0, argb0, n);
        this.vertex(batch, b, u1, 0, argb1, n);
        this.vertex(batch, c, u1, 1, argb1, n);
        this.vertex(batch, d, u0, 1, argb0, n);
    }

    /** A shader pack goes by the order of the corners and not by the normal: what lies the other way round it takes for the underside, and paints it black. */
    private static boolean down(Vec3 a, Vec3 b, Vec3 d) {
        return b.subtract(a).cross(d.subtract(a)).y < 0;
    }

    private void plane(Tex tex, Vec3 at, Vec3 x, Vec3 y, float size, float roll, int argb) {
        float c = Mth.cos(roll) * size, s = Mth.sin(roll) * size;
        Vec3 u = x.scale(c).add(y.scale(s)), v = y.scale(c).subtract(x.scale(s));
        this.quad(tex, at.subtract(u).subtract(v), at.add(u).subtract(v), at.add(u).add(v), at.subtract(u).add(v), 0, 0, 1, 1, argb, argb);
    }

    /** one of the pictures of signs.png, which stand side by side; upright towards the camera, or flat on the floor */
    void sign(int which, Vec3 at, float size, boolean floor, int rgb, float alpha) {
        if (alpha <= 0.004F) return;
        int n = olympus.Sign.values().length, c = argb(rgb, alpha);
        Vec3 x = (floor ? new Vec3(1, 0, 0) : this.right).scale(size), y = (floor ? new Vec3(0, 0, 1) : new Vec3(0, -1, 0)).scale(size);
        this.quad(Tex.SIGNS, at.subtract(x).subtract(y), at.add(x).subtract(y), at.add(x).add(y), at.subtract(x).add(y), which / (float) n, 0, (which + 1) / (float) n, 1, c, c);
    }

    /** links from a to b, hanging in the middle */
    void chain(Vec3 a, Vec3 b, double slack, int light) {
        double length = a.distanceTo(b);
        int n = Math.clamp((int) (length * 1.6), 2, 40);
        Vec3 last = a;
        for (int i = 1; i <= n; i++) {
            double k = i / (double) n;
            Vec3 next = a.lerp(b, k).add(0, -4 * slack * k * (1 - k), 0), d = next.subtract(last), side = side(d.normalize()).scale(0.17), up = d.normalize().cross(side);
            float u = (float) (length / n * 1.4);
            for (Vec3 s : new Vec3[]{side, up}) this.quad(Tex.CHAIN, last.subtract(s), last.add(s), next.add(s), next.subtract(s), 0, i * u, 1, i * u + u, argb(light, 1), argb(light, 1));
            last = next;
        }
    }

    /** faces the camera */
    void sprite(Tex tex, Vec3 at, float size, float roll, int rgb, float alpha) {
        if (size > 0) {
            // who stands inside of a cloud, or in the breath of a dragon, must still see
            float near = Math.clamp((float) (this.camera.distanceTo(at) - 0.7) / (size * 2 + 1.6F), 0, 1);
            alpha *= near * near;
        }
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
        // what passes right before one's eyes is a glimmer and no wall of light
        Vec3 way = b.subtract(a);
        double part = way.lengthSqr() < 1.0E-6 ? 0 : Math.clamp(this.camera.subtract(a).dot(way) / way.lengthSqr(), 0, 1);
        float near = Math.clamp((float) (this.camera.distanceTo(a.add(way.scale(part))) - 0.3) / (Math.max(widthA, widthB) * 2.5F + 1), 0.12F, 1);
        alphaA *= near;
        alphaB *= near;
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

    /** A pointed shard, spike or tooth with four sides. */
    void spike(Tex tex, Vec3 base, Vec3 direction, float height, float radius, float roll, int rgb, float alpha) {
        if (height <= 0.01F) return;
        Vec3 x = side(direction), y = direction.cross(x), tip = base.add(direction.scale(height));
        for (int i = 0; i < 4; i++) {
            float a0 = roll + i * Mth.HALF_PI, a1 = a0 + Mth.HALF_PI;
            Vec3 o0 = x.scale(Mth.cos(a0) * radius).add(y.scale(Mth.sin(a0) * radius)), o1 = x.scale(Mth.cos(a1) * radius).add(y.scale(Mth.sin(a1) * radius));
            this.quad(tex, base.add(o0), base.add(o1), tip, tip, 0, 1, 0.5F, 0, argb(rgb, alpha), argb(rgb, alpha));
        }
    }

    /** A box with any turn: x, y and z are its half sides. */
    void box(Tex tex, Vec3 at, Vec3 x, Vec3 y, Vec3 z, int rgb, float alpha) {
        int c = argb(rgb, alpha);
        Vec3 a = at.subtract(x).subtract(y).subtract(z), X = x.scale(2), Y = y.scale(2), Z = z.scale(2);
        float w = (float) Math.min(1, x.length() * 1.5), h = (float) Math.min(1, y.length() * 1.5), d = (float) Math.min(1, z.length() * 1.5);
        this.quad(tex, a.add(X), a, a.add(Y), a.add(X).add(Y), 0, 0, w, h, c, c);
        this.quad(tex, a.add(Z), a.add(X).add(Z), a.add(X).add(Y).add(Z), a.add(Y).add(Z), 0, 0, w, h, c, c);
        this.quad(tex, a, a.add(Z), a.add(Y).add(Z), a.add(Y), 0, 0, d, h, c, c);
        this.quad(tex, a.add(X).add(Z), a.add(X), a.add(X).add(Y), a.add(X).add(Y).add(Z), 0, 0, d, h, c, c);
        this.quad(tex, a.add(Y), a.add(Y).add(Z), a.add(X).add(Y).add(Z), a.add(X).add(Y), 0, 0, d, w, c, c);
        this.quad(tex, a.add(Z), a, a.add(X), a.add(X).add(Z), 0, 0, d, w, c, c);
    }

    /** A stone that tumbles. */
    void stone(Tex tex, Vec3 at, float size, float spinX, float spinY, int rgb) {
        size *= Math.clamp((float) (this.camera.distanceTo(at) - 0.6) / (size * 3 + 0.8F), 0.08F, 1);
        this.box(tex, at, new Vec3(size, 0, 0).xRot(spinX).yRot(spinY), new Vec3(0, size * 0.75, 0).xRot(spinX).yRot(spinY), new Vec3(0, 0, size * 0.9).xRot(spinX).yRot(spinY), rgb, 1);
    }

    /** A round tube through points, thinner or thicker at each. */
    void tube(Tex tex, Vec3[] points, float[] radius, int sides, int rgb, float alpha) {
        Vec3 before = null;
        Vec3[] ring = null;
        for (int i = 0; i < points.length; i++) {
            Vec3 along = points[Math.min(i + 1, points.length - 1)].subtract(points[Math.max(i - 1, 0)]).normalize();
            Vec3 x = before == null ? side(along) : before.subtract(along.scale(before.dot(along))).normalize(), y = along.cross(x);
            Vec3[] now = new Vec3[sides + 1];
            for (int j = 0; j <= sides; j++) {
                float a = j * Mth.TWO_PI / sides;
                now[j] = points[i].add(x.scale(Mth.cos(a) * radius[i])).add(y.scale(Mth.sin(a) * radius[i]));
            }
            if (ring != null) for (int j = 0; j < sides; j++) this.quad(tex, ring[j + 1], ring[j], now[j], now[j + 1], j / (float) sides, i % 4 / 4F, (j + 1) / (float) sides, i % 4 / 4F + 0.25F, argb(rgb, alpha), argb(rgb, alpha));
            ring = now;
            before = x;
        }
    }

    interface Height {
        double at(double x, double z);
    }

    /** Part of a flat ring around a point, u along the arc: a0 to a1 in radians, from the inner to the outer radius. */
    void sector(Tex tex, Vec3 at, Height floor, double inner, double outer, double a0, double a1, float repeat, float flow, int argbIn, int argbOut) {
        if (outer <= inner) return;
        int steps = Math.max(2, (int) Math.ceil((a1 - a0) / 0.19));
        for (int i = 0; i < steps; i++) {
            double b0 = a0 + (a1 - a0) * i / steps, b1 = a0 + (a1 - a0) * (i + 1) / steps;
            float u0 = repeat * i / steps + flow, u1 = repeat * (i + 1) / steps + flow;
            this.quad(tex, polar(at, floor, inner, b0), polar(at, floor, inner, b1), polar(at, floor, outer, b1), polar(at, floor, outer, b0), u0, 0, u1, 1, argbIn, argbOut);
        }
    }

    private static Vec3 polar(Vec3 at, Height floor, double r, double a) {
        double x = at.x + Math.cos(a) * r, z = at.z + Math.sin(a) * r;
        return new Vec3(x, floor == null ? at.y : floor.at(x, z), z);
    }
}
