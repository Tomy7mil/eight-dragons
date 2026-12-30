package dragonrealms.bond.client;

import dragonheroes.client.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Quiet plates for the orders: dark, with one thin line around, so that the words and pictures on them count and not the frame. */
final class Slate {
    static final int LIT = 0xFFFFF0C8, TEXT = 0xFFE4DAC6, FAINT = 0xFFB4A890;

    private Slate() {
    }

    static void plate(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean on, boolean hover) {
        int fill = on ? 0xFA503A1A : hover ? 0xF83A2C1C : 0xF41A1410, edge = on ? 0xFFD8B060 : hover ? 0xB0C09850 : 0x50C8A868;
        // without its four corners it looks softer
        g.fill(x + 1, y, x + w - 1, y + h, fill);
        g.fill(x, y + 1, x + 1, y + h - 1, fill);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, fill);
        g.fill(x + 2, y, x + w - 2, y + 1, edge);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, edge);
        g.fill(x, y + 2, x + 1, y + h - 2, edge);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, edge);
        g.fill(x + 1, y + 1, x + 2, y + 2, edge);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, edge);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, edge);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, edge);
    }

    /** A plate with a word in it. */
    static void button(GuiGraphicsExtractor g, Component text, int x, int y, int w, int h, boolean on, boolean hover) {
        plate(g, x, y, w, h, on, hover);
        Ui.fitted(g, text, x + w / 2F, y + h / 2F - 3, w - 8, on || hover ? LIT : TEXT);
    }

    static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
