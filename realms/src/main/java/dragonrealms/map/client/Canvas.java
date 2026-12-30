package dragonrealms.map.client;

import com.mojang.blaze3d.platform.NativeImage;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * A sheet of paper on the screen that can be pushed about and looked at from closer or farther away. What is on it is painted on another thread, a bit
 * larger than what is seen; until the new painting is dry the old one is shown, moved and stretched.
 */
public final class Canvas {
    /** Whatever can be painted: see {@link WorldPainter} and {@link PlanPainter}. */
    public interface Painting {
        int[] paint(int x0, int z0, int w, int h, double scale);
    }

    /** A painting that has dried. */
    private static final class Dry {
        final Identifier id = DragonRealms.id("painted/canvas_" + count++);
        final TextureResources resources;
        final int x0, z0, w, h, stamp;
        final double scale;

        Dry(int[] pixels, int x0, int z0, int w, int h, double scale, int stamp) {
            this.x0 = x0;
            this.z0 = z0;
            this.w = w;
            this.h = h;
            this.scale = scale;
            this.stamp = stamp;
            try (NativeImage image = new NativeImage(w, h, false)) {
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) image.setPixel(x, y, pixels[y * w + x]);
                this.resources = TextureResources.from2dImage(this.id::toString, image);
            }
            Minecraft.getInstance().getTextureManager().registerProvider(this.id, new ExternalTextureProvider(this.resources));
        }

        void close() {
            Minecraft.getInstance().getTextureManager().release(this.id);
            this.resources.close();
        }
    }

    private record Wet(int[] pixels, int x0, int z0, int w, int h, double scale, int stamp) {
    }

    private static int count;

    /** where it lies on the screen */
    int x, y, w, h;
    /** the middle of what is seen, in blocks */
    public double cx, cz;
    /** blocks for a point of the screen, now and in a moment */
    private double scale = 2, wish = 2;
    private final double least, most;
    private double bx, bz, holdX, holdY;
    private boolean held;
    @Nullable
    private Painting painting;
    private int stamp;
    @Nullable
    private Dry dry;
    @Nullable
    private Dry frame;
    @Nullable
    private CompletableFuture<Wet> brush;

    /** @param least blocks for a point when one looks from as close as possible @param most and from far away */
    public Canvas(double least, double most) {
        this.least = least;
        this.most = most;
    }

    /** points of the painting for one of the screen: so that every one of them is as many whole pixels */
    private static int fine() {
        int gui = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        return gui <= 3 ? gui : gui % 3 == 0 ? 3 : 2;
    }

    public void place(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public int x() {
        return this.x;
    }

    public int y() {
        return this.y;
    }

    public int w() {
        return this.w;
    }

    public int h() {
        return this.h;
    }

    /** @param stamp another one whenever there is something new to paint */
    public void show(Painting painting, int stamp) {
        this.painting = painting;
        this.stamp = stamp;
    }

    public double scale() {
        return this.scale;
    }

    public void scale(double to) {
        this.scale = this.wish = Math.clamp(to, this.least, this.most);
        this.held = false;
    }

    /** Looks at a point, from as far away as is needed to see so many blocks around. */
    public void look(double x, double z, double around) {
        this.cx = x;
        this.cz = z;
        if (around > 0) this.scale(around * 2 / Math.min(this.w, this.h));
    }

    public float px(double wx) {
        return (float) (this.x + this.w / 2.0 + (wx - this.cx) / this.scale);
    }

    public float py(double wz) {
        return (float) (this.y + this.h / 2.0 + (wz - this.cz) / this.scale);
    }

    public double wx(double px) {
        return this.cx + (px - this.x - this.w / 2.0) * this.scale;
    }

    public double wz(double py) {
        return this.cz + (py - this.y - this.h / 2.0) * this.scale;
    }

    public boolean has(double px, double py) {
        return px >= this.x && py >= this.y && px < this.x + this.w && py < this.y + this.h;
    }

    /** Whether something there is on the paper and not on its burnt rim. */
    public boolean on(float px, float py, int rim) {
        return px > this.x + rim && py > this.y + rim && px < this.x + this.w - rim && py < this.y + this.h - rim;
    }

    public void drag(double dx, double dy) {
        this.cx -= dx * this.scale;
        this.cz -= dy * this.scale;
        this.held = false;
        this.wish = this.scale;
    }

    /** What is under the hand stays there. */
    public void zoom(double px, double py, double steps) {
        this.bx = this.wx(px);
        this.bz = this.wz(py);
        this.holdX = px;
        this.holdY = py;
        this.held = true;
        this.wish = Math.clamp(this.wish * Math.pow(0.8, steps), this.least, this.most);
    }

    public void draw(GuiGraphicsExtractor g) {
        if (Math.abs(this.wish - this.scale) > this.scale * 0.002) {
            this.scale += (this.wish - this.scale) * 0.35;
            if (Math.abs(this.wish - this.scale) <= this.scale * 0.004) this.scale = this.wish;
            if (this.held) {
                this.cx = this.bx - (this.holdX - this.x - this.w / 2.0) * this.scale;
                this.cz = this.bz - (this.holdY - this.y - this.h / 2.0) * this.scale;
            }
        }
        this.paint();
        g.fill(this.x, this.y, this.x + this.w, this.y + this.h, 0xFFD6BE8C);
        if (this.dry != null) {
            float much = (float) (this.dry.scale / this.scale);
            int gui = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
            float sx = Math.round(this.px(this.dry.x0 * this.dry.scale) * gui) / (float) gui, sy = Math.round(this.py(this.dry.z0 * this.dry.scale) * gui) / (float) gui;
            g.enableScissor(this.x, this.y, this.x + this.w, this.y + this.h);
            g.pose().pushMatrix();
            g.pose().translate(sx, sy);
            g.pose().scale(much, much);
            Ui.picture(g, this.dry.id, 0, 0, this.dry.w, this.dry.h, 0xFFFFFFFF);
            g.pose().popMatrix();
            g.disableScissor();
        }
    }

    /** The burnt rim of the paper goes over all that has been drawn on it. */
    public void rim(GuiGraphicsExtractor g) {
        if (this.frame == null || this.frame.w != this.w * 2 || this.frame.h != this.h * 2) {
            if (this.frame != null) this.frame.close();
            int fw = this.w * 2, fh = this.h * 2;
            int[] pixels = new int[fw * fh];
            for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++) {
                float edge = Math.min(Math.min(i, fw - 1 - i), Math.min(j, fh - 1 - j)) + (Ink.cloud(i / 9F, j / 9F, 91) - 0.5F) * 9 + (Ink.cloud(i / 3F, j / 3F, 92) - 0.5F) * 3;
                float burnt = Ink.clamp(1 - edge / 17), gone = Ink.clamp(1.4F - edge * 0.5F);
                int color = Ink.mix(0x6A4422, 0x1A1410, gone);
                pixels[j * fw + i] = Math.round(255 * Math.max(burnt * burnt * 0.75F, gone)) << 24 | color;
            }
            this.frame = new Dry(pixels, 0, 0, fw, fh, 1, 0);
        }
        Ui.picture(g, this.frame.id, this.x, this.y, this.w, this.h, 0xFFFFFFFF);
    }

    private void paint() {
        if (this.brush != null && this.brush.isDone()) {
            Wet wet = this.brush.isCompletedExceptionally() ? null : this.brush.join();
            this.brush = null;
            if (wet != null) {
                Dry before = this.dry;
                this.dry = new Dry(wet.pixels, wet.x0, wet.z0, wet.w, wet.h, wet.scale, wet.stamp);
                if (before != null) before.close();
            }
        }
        if (this.brush != null || this.painting == null || this.w <= 0) return;
        int fine = fine();
        // while it is still on its way it is painted as it will be on arrival
        double s = this.wish / fine, tx = this.held && this.wish != this.scale ? this.bx - (this.holdX - this.x - this.w / 2.0) * this.wish : this.cx, tz = this.held && this.wish != this.scale ? this.bz - (this.holdY - this.y - this.h / 2.0) * this.wish : this.cz;
        int vw = this.w * fine, vh = this.h * fine, x0 = Mth.floor(tx / s) - vw / 2, z0 = Mth.floor(tz / s) - vh / 2;
        if (this.dry != null && this.dry.stamp == this.stamp && this.dry.scale == s && x0 >= this.dry.x0 && z0 >= this.dry.z0 && x0 + vw <= this.dry.x0 + this.dry.w && z0 + vh <= this.dry.z0 + this.dry.h) return;
        int more = vw / 5, below = vh / 5, pw = vw + 2 * more, ph = vh + 2 * below, now = this.stamp;
        Painting what = this.painting;
        this.brush = CompletableFuture.supplyAsync(() -> new Wet(what.paint(x0 - more, z0 - below, pw, ph, s), x0 - more, z0 - below, pw, ph, s, now), Util.backgroundExecutor());
        this.brush.whenComplete((_, e) -> {
            if (e != null) org.slf4j.LoggerFactory.getLogger("Dragon Realms").error("A map could not be painted", e);
        });
    }

    public void close() {
        if (this.dry != null) this.dry.close();
        if (this.frame != null) this.frame.close();
        this.dry = this.frame = null;
        this.brush = null;
    }
}
