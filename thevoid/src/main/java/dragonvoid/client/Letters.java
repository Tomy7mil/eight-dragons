package dragonvoid.client;

import dragonvoid.Content;
import dragonvoid.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Util;

import java.util.List;
import java.util.Random;

/** What it says. The letters do not hold still: they are torn in strips, some of them are wrong for a moment, and behind each stand two that came too late. */
final class Letters {
    private static final String WRONG = "#%&@$/\\|=+*?!<>[]{}";
    private static List<String> lines = List.of();
    private static int each, said = -1;
    private static long start;

    private Letters() {
    }

    static void show(Net.Words words) {
        lines = words.lines();
        each = Math.max(20, words.ticks());
        start = Util.getMillis();
        said = -1;
    }

    static boolean speaking() {
        return !lines.isEmpty();
    }

    static void render(GuiGraphicsExtractor g) {
        if (lines.isEmpty()) return;
        long now = Util.getMillis();
        float t = (now - start) / 50F;
        int at = (int) (t / each);
        if (at >= lines.size()) {
            lines = List.of();
            return;
        }
        String key = lines.get(at);
        if (at != said) {
            said = at;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Content.WORDS, 0.9F + at * 0.05F, 0.9F));
        }
        // when it ends they turn white
        float white = key.startsWith("falls") ? (at + Math.min(1, (t - at * each) / each)) / lines.size() : 0;
        draw(g, I18n.get("words.dragon_void." + key), t - at * each, each, white, key.equals("name"), now);
    }

    private static void draw(GuiGraphicsExtractor g, String text, float t, float all, float white, boolean great, long now) {
        Font font = Minecraft.getInstance().font;
        Random dice = new Random(now / 70 * 7919L);
        int w = g.guiWidth(), h = g.guiHeight();
        float size = Math.min(great ? 9 : 4.6F, w * (great ? 0.8F : 0.88F) / Math.max(1, font.width(text))), wide = font.width(text) * size, high = 9 * size;
        float x = (w - wide) / 2, y = h * 0.34F - high / 2;
        float leaves = Math.max(0, (t - all + 12) / 12), alpha = Math.min(1, t / 3) * (1 - leaves);
        if (alpha <= 0.02F) return;
        // a breath of dark behind them, so that they can be read against anything
        int band = (int) (120 * alpha);
        for (int i = 0; i < 6; i++) g.fill(0, (int) (y - 6 - i * 3), w, (int) (y + high + 6 + i * 3), band / 6 << 24);
        // lines of a picture that is not received well
        for (int i = 0; i < 5; i++) if (dice.nextInt(3) == 0) {
            int row = (int) (y - 14 + dice.nextInt((int) high + 28)), from = dice.nextInt(w), far = 20 + dice.nextInt(w / 2);
            g.fill(from, row, Math.min(w, from + far), row + 1, (int) (70 * alpha) << 24 | 0xB01018);
        }
        int strips = 5;
        for (int s = 0; s < strips; s++) {
            int top = (int) (y - 8 + (high + 16) * s / strips), end = (int) (y - 8 + (high + 16) * (s + 1) / strips);
            float slip = dice.nextInt(4) == 0 ? (dice.nextFloat() - 0.5F) * size * (5 + 26 * leaves) : (dice.nextFloat() - 0.5F) * 1.2F;
            g.enableScissor(0, top, w, end);
            for (int layer = 0; layer < 3; layer++) {
                float dx = layer == 0 ? -size * (0.9F + dice.nextFloat() * 0.8F) : layer == 1 ? size * (0.8F + dice.nextFloat() * 0.9F) : 0, dy = layer == 2 ? 0 : (dice.nextFloat() - 0.5F) * size;
                int a = (int) (255 * alpha * (layer == 2 ? 1 : 0.42F)), pale = (int) (255 * white);
                int colour = layer == 0 ? 0x5A0008 : layer == 1 ? 0x7A1020 : 0xE01420;
                if (white > 0) colour = blend(colour, layer == 2 ? 0xFFFFFF : 0x8898C0, white);
                word(g, font, text, x + dx + slip, y + dy, size, a << 24 | colour, t, now, layer);
            }
            g.disableScissor();
        }
    }

    /** letter by letter, each with a will of its own */
    private static void word(GuiGraphicsExtractor g, Font font, String text, float x, float y, float size, int colour, float t, long now, int layer) {
        Random dice = new Random(now / 90 * 31 + layer * 17L);
        float at = x;
        for (int i = 0; i < text.length(); i++) {
            String c = text.substring(i, i + 1);
            float step = font.width(c) * size;
            // they come one after the other, faster than one can count
            boolean there = t * 1.7F > i;
            boolean wrong = dice.nextInt(there && t < text.length() ? 7 : 26) == 0, off = dice.nextInt(40) == 0;
            float jx = (dice.nextFloat() - 0.5F) * size * 0.35F, jy = (dice.nextFloat() - 0.5F) * size * 0.5F, turn = (dice.nextFloat() - 0.5F) * 0.07F, grow = 1 + (dice.nextInt(18) == 0 ? 0.35F : 0);
            if (there && !off && !c.isBlank()) {
                g.pose().pushMatrix();
                g.pose().translate(at + step / 2 + jx, y + 4.5F * size + jy);
                g.pose().rotate(turn);
                g.pose().scale(size * grow, size * grow);
                String shown = wrong ? String.valueOf(WRONG.charAt(dice.nextInt(WRONG.length()))) : c;
                g.pose().translate(-font.width(shown) / 2F, -4.5F);
                g.text(font, shown, 0, 0, colour, false);
                g.pose().popMatrix();
            }
            at += step;
        }
    }

    static int blend(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s < 24; s += 8) r |= (int) ((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s;
        return r;
    }
}
