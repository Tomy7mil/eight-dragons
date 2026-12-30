package dragondeep.client;

import dragondeep.noise.Noise;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** How loud one is: a string at the right edge of the screen, over the gift and the craft, that trembles more and more. When it is still, only a thin line is left of it. */
public final class NoiseHud {
    private static final int LONG = 50;
    private static int level = -1;
    private static float shown;
    private static long last;

    private NoiseHud() {
    }

    static void set(int now) {
        level = now;
        if (now < 0) shown = 0;
    }

    private static int tint(float r, float g, float b) {
        return Math.round(Math.min(1, r) * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft game = Minecraft.getInstance();
        if (level < 0 || game.player == null || game.gui.hud.isHidden() || game.player.isSpectator()) return;
        long now = Util.getMillis();
        shown += (level - shown) * Math.min(1, (now - last) / 200F);
        last = now;
        int x = g.guiWidth() - 9, y = Math.max(40, g.guiHeight() - 68 - LONG);
        float loud = shown / Noise.FULL, time = now % 600000 / 50F;
        int colour = loud < 0.3F ? 0x7FE8E0 : loud * Noise.FULL < Noise.WARN ? tint(0.5F + loud * 0.6F, 0.92F, 0.75F) : tint(1, 0.75F - loud * 0.45F, 0.35F);
        int faint = (int) (70 + 150 * Math.min(1, loud * 2.2F));
        for (int i = 0; i < LONG; i++) {
            float hold = Mth.sin((float) Math.PI * (i + 0.5F) / LONG), wave = Mth.sin(i * 0.42F + time * 1.1F) * 0.6F + Mth.sin(i * 0.93F - time * 1.7F) * 0.4F;
            int dx = Math.round(wave * hold * loud * 6);
            g.fill(x + dx, y + i, x + dx + 1, y + i + 1, faint << 24 | colour);
            if (loud > 0.12F) g.fill(x + dx - 1, y + i, x + dx + 2, y + i + 1, faint / 4 << 24 | colour);
        }
        for (int end : new int[]{y - 2, y + LONG}) {
            g.fill(x - 1, end, x + 2, end + 2, faint << 24 | 0xC8B07A);
        }
    }
}
