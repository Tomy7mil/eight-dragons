package dragonheroes.client;

import dragonheroes.DragonHeroes;
import dragonheroes.Look;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Pose;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What the screens have in common: frames, letters, emblems and the picture of the hero. */
public final class Ui {
    public static final Identifier PANEL = texture("panel"), HOVER = texture("panel_hover"), DIVIDER = texture("divider"), BACKGROUND = texture("background"), LEFT = texture("arrow_left"), RIGHT = texture("arrow_right"), HALO = texture("halo"),
            CIRCLE = texture("circle"), RUNE = texture("rune");
    public static final int GOLD = 0xFFE8C878, PALE = 0xFFE9E0CE, DIM = 0xFF9A9082, GOOD = 0xFF8AD87A, BAD = 0xFFE87A6A, BLUE = 0xFF7AB8FF;
    /** of the small letters */
    public static final float SMALL = 0.75F;
    private static final FontDescription SERIF = new FontDescription.Resource(DragonHeroes.id("title"));

    private Ui() {
    }

    public static Identifier texture(String name) {
        return DragonHeroes.id("textures/gui/" + name + ".png");
    }

    public static MutableComponent text(String key, Object... values) {
        return Component.translatable("gui." + DragonHeroes.ID + "." + key, values);
    }

    public static MutableComponent serif(Component text) {
        return Component.empty().append(text).withStyle(s -> s.withFont(SERIF));
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    // ---- frames

    /** 96x96, corners of 24, drawn at half the size. */
    public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover) {
        int c = Math.min(12, Math.min(w, h) / 2);
        int[] dx = {x, x + c, x + w - c, x + w}, dy = {y, y + c, y + h - c, y + h}, s = {0, 24, 72, 96};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            if (dx[i + 1] <= dx[i] || dy[j + 1] <= dy[j]) continue;
            g.blit(GuiPipeline.TEXTURED, hover ? HOVER : PANEL, dx[i], dy[j], s[i], s[j], dx[i + 1] - dx[i], dy[j + 1] - dy[j], s[i + 1] - s[i], s[j + 1] - s[j], 96, 96);
        }
    }

    public static void picture(GuiGraphicsExtractor g, Identifier texture, int x, int y, int w, int h, int color) {
        g.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, w, h, 1, 1, 1, 1, color);
    }

    public static void divider(GuiGraphicsExtractor g, int x, int y, int w) {
        picture(g, DIVIDER, x, y, w, 7, 0xFFFFFFFF);
    }

    /** Fills the window without stretching. */
    public static void background(GuiGraphicsExtractor g, int w, int h) {
        float scale = Math.max(w / 960F, h / 540F);
        int bw = Math.round(960 * scale), bh = Math.round(540 * scale);
        picture(g, BACKGROUND, (w - bw) / 2, (h - bh) / 2, bw, bh, 0xFFFFFFFF);
    }

    /** A line of light that is full up to a share. */
    public static void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, float share, int color) {
        g.fill(x, y, x + w, y + h, 0xD0100C0C);
        int full = Math.round((w - 2) * Math.clamp(share, 0F, 1F));
        if (full > 0) {
            g.fillGradient(x + 1, y + 1, x + 1 + full, y + h - 1, 0xFF000000 | mix(color, 0xFFFFFF, 0.25F), 0xFF000000 | mix(color, 0, 0.3F));
        }
        g.outline(x, y, w, h, 0xFF6A5230);
    }

    /** Who it is and their level, on something dark, so that it can be read before snow as well. @return where it ends */
    public static float who(GuiGraphicsExtractor g, Component name, int level, float x, float y, int color) {
        Component lv = level > 0 ? text("lv", level) : Component.empty();
        float names = font().width(name) * SMALL, end = x + names + (level > 0 ? 4 + font().width(lv) * SMALL : 0);
        g.fill((int) x - 2, (int) y - 1, (int) Math.ceil(end) + 1, (int) y + 7, 0x78100C0C);
        small(g, name, x, y, color);
        if (level > 0) small(g, lv, x + names + 4, y, 0xFFE8C878);
        return end;
    }

    /** How somebody is: the bar, and in it always the number. */
    public static void life(GuiGraphicsExtractor g, int x, int y, int w, float health, float most, int color) {
        bar(g, x, y, w, 9, most <= 0 ? 0 : health / most, color);
        fitted(g, Component.literal(Math.max(0, (int) Math.ceil(health)) + " / " + (int) Math.ceil(most)), x + w / 2F, y + 1.75F, w - 4, 0xFFFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s <= 16; s += 8) r |= Math.round(((a >> s) & 255) * (1 - t) + ((b >> s) & 255) * t) << s;
        return r;
    }

    // ---- letters

    public static void small(GuiGraphicsExtractor g, Component text, float x, float y, int color) {
        scaled(g, text.getVisualOrderText(), x, y, SMALL, color);
    }

    public static void smallRight(GuiGraphicsExtractor g, Component text, float right, float y, int color) {
        small(g, text, right - font().width(text) * SMALL, y, color);
    }

    public static void smallCentered(GuiGraphicsExtractor g, Component text, float x, float y, int color) {
        small(g, text, x - font().width(text) * SMALL / 2, y, color);
    }

    /** Smaller still if there is no room for it. */
    public static void fitted(GuiGraphicsExtractor g, Component text, float x, float y, float room, int color) {
        float w = font().width(text), scale = Math.min(SMALL, room / Math.max(1, w));
        scaled(g, text.getVisualOrderText(), x - w * scale / 2, y + (SMALL - scale) * 4, scale, color);
    }

    /** From the left, smaller still if there is no room for it. */
    public static void fittedLeft(GuiGraphicsExtractor g, Component text, float x, float y, float room, int color) {
        float scale = Math.min(SMALL, room / Math.max(1, font().width(text)));
        scaled(g, text.getVisualOrderText(), x, y + (SMALL - scale) * 4, scale, color);
    }

    public static void scaled(GuiGraphicsExtractor g, FormattedCharSequence text, float x, float y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(font(), text, 0, 0, color);
        g.pose().popMatrix();
    }

    public static void title(GuiGraphicsExtractor g, Component text, float x, float y, float scale, int color) {
        Component serif = serif(text);
        scaled(g, serif.getVisualOrderText(), x - font().width(serif) * scale / 2, y, scale, color);
    }

    /** Small letters in lines. @return where the next thing may start */
    public static int wrapped(GuiGraphicsExtractor g, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font().split(text, Math.round(width / SMALL))) {
            scaled(g, line, x, y, SMALL, color);
            y += 8;
        }
        return y;
    }

    /** Every text of a numbered list: key.0, key.1... */
    public static List<Component> list(String key) {
        List<Component> all = new ArrayList<>();
        for (int i = 0; Language.getInstance().has(key + "." + i); i++) all.add(Component.translatable(key + "." + i));
        return all;
    }

    public static List<FormattedCharSequence> tooltip(Component... lines) {
        List<FormattedCharSequence> all = new ArrayList<>();
        for (Component line : lines) all.addAll(font().split(line, 190));
        return all;
    }

    /** Something waits behind this button. */
    public static void dot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y + 1, x + 5, y + 4, 0xFF3A2408);
        g.fill(x + 1, y, x + 4, y + 5, 0xFF3A2408);
        g.fill(x + 1, y + 1, x + 4, y + 4, 0xFFFFC83C);
        g.fill(x + 1, y + 1, x + 2, y + 2, 0xFFFFF4C8);
    }

    public static void click(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch, 0.25F));
    }

    // ---- the hero

    /** The own player, turned by some degrees, with a look that may not be the own one yet. */
    public static void hero(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, float size, float degrees, float nod, @Nullable Look look) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Looks.preview = look;
        LivingEntityRenderState state;
        try {
            state = (LivingEntityRenderState) mc.getEntityRenderDispatcher().getRenderer(player).createRenderState(player, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        } finally {
            Looks.preview = null;
        }
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.nameTag = null;
        state.lightCoords = 0xF000F0;
        state.boundingBoxHeight /= state.scale;
        state.scale = 1;
        state.bodyRot = 180 + degrees;
        state.yRot = 0;
        state.xRot = state.pose == Pose.FALL_FLYING ? 0 : nod;
        if (look != null) size *= look.race().scale;
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI), tilt = new Quaternionf().rotateX(0.06F);
        rotation.mul(tilt);
        g.entity(state, size, new Vector3f(0, 0.95F / (look == null ? 1 : look.race().scale), 0), rotation, tilt, x0, y0, x1, y1);
    }
}
