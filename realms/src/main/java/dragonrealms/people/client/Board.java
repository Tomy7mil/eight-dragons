package dragonrealms.people.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/** Dark boards with a line of gold, as in the screens of Dragon Heroes, whose pictures and letters they use. */
final class Board {
    static final int GOLD = 0xFFE8C878, PALE = 0xFFE9E0CE, DIM = 0xFF9A9082, GOOD = 0xFF8AD87A, BAD = 0xFFE87A6A, OFF = 0xFF6A6258;
    static final float SMALL = 0.75F;
    static final Identifier RUNE = picture("rune"), HALO = picture("halo");
    private static final Identifier PANEL = picture("panel"), HOVER = picture("panel_hover"), DIVIDER = picture("divider");
    private static final FontDescription SERIF = new FontDescription.Resource(Identifier.fromNamespaceAndPath("dragon_heroes", "title"));

    private Board() {
    }

    private static Identifier picture(String name) {
        return Identifier.fromNamespaceAndPath("dragon_heroes", "textures/gui/" + name + ".png");
    }

    static Font font() {
        return Minecraft.getInstance().font;
    }

    /** 96x96 with corners of 24, at half its size. */
    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover) {
        int c = Math.min(12, Math.min(w, h) / 2);
        int[] dx = {x, x + c, x + w - c, x + w}, dy = {y, y + c, y + h - c, y + h}, s = {0, 24, 72, 96};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            if (dx[i + 1] <= dx[i] || dy[j + 1] <= dy[j]) continue;
            g.blit(GuiPipeline.TEXTURED, hover ? HOVER : PANEL, dx[i], dy[j], s[i], s[j], dx[i + 1] - dx[i], dy[j + 1] - dy[j], s[i + 1] - s[i], s[j + 1] - s[j], 96, 96);
        }
    }

    /** A calm dark ground with a line as thin as a hair around it, for windows with much to read. */
    static void sheet(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fillGradient(x, y, x + w, y + h, 0xEC16110F, 0xF20E0A09);
        g.outline(x, y, w, h, 0x90B08A48);
    }

    static void image(GuiGraphicsExtractor g, Identifier texture, int x, int y, int w, int h, int color) {
        g.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, w, h, 1, 1, 1, 1, color);
    }

    static void divider(GuiGraphicsExtractor g, int x, int y, int w) {
        image(g, DIVIDER, x, y, w, 7, 0xFFFFFFFF);
    }

    static void write(GuiGraphicsExtractor g, FormattedCharSequence text, float x, float y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(font(), text, 0, 0, color);
        g.pose().popMatrix();
    }

    static void small(GuiGraphicsExtractor g, Component text, float x, float y, int color) {
        write(g, text.getVisualOrderText(), x, y, SMALL, color);
    }

    /** Smaller still if there is no room. */
    static void fitted(GuiGraphicsExtractor g, Component text, float x, float y, float room, int color) {
        float scale = Math.min(SMALL, room / Math.max(1, font().width(text)));
        write(g, text.getVisualOrderText(), x, y + (SMALL - scale) * 4, scale, color);
    }

    static void right(GuiGraphicsExtractor g, Component text, float right, float y, int color) {
        small(g, text, right - font().width(text) * SMALL, y, color);
    }

    static float title(GuiGraphicsExtractor g, Component text, float x, float y, float scale, int color) {
        Component serif = Component.empty().append(text).withStyle(s -> s.withFont(SERIF));
        write(g, serif.getVisualOrderText(), x, y, scale, color);
        return font().width(serif) * scale;
    }

    static float titleWidth(Component text, float scale) {
        return font().width(Component.empty().append(text).withStyle(s -> s.withFont(SERIF))) * scale;
    }

    static void click(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch, 0.25F));
    }

    /** A button with a text and, under it or beside it, what it costs. */
    static final class Press extends AbstractWidget {
        private final Runnable action;
        @Nullable
        private final Component hint;
        java.util.function.BooleanSupplier chosen = () -> false;

        Press(int x, int y, int w, int h, Component text, @Nullable Component hint, boolean open, Runnable action) {
            super(x, y, w, h, text);
            this.action = action;
            this.hint = hint;
            this.active = open;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            boolean on = this.active && (this.isHighlighted() || this.chosen.getAsBoolean());
            panel(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), on);
            float y = this.getY() + this.getHeight() / 2F - 3, room = this.getWidth() - 14, side = 0;
            if (this.hint != null) {
                side = Math.min(room * 0.45F, font().width(this.hint) * SMALL * 0.9F);
                float scale = side / Math.max(1, font().width(this.hint));
                write(g, this.hint.getVisualOrderText(), this.getX() + this.getWidth() - 7 - side, y + (SMALL - scale) * 4, scale, this.active ? DIM : OFF);
                side += 5;
            }
            fitted(g, this.getMessage(), this.getX() + 7, y, room - side, !this.active ? OFF : on ? 0xFFFFF0C8 : GOLD);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            this.action.run();
        }

        @Override
        public void playDownSound(SoundManager sounds) {
            click(1.1F);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
