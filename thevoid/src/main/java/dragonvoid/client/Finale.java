package dragonvoid.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonvoid.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The end of the story: what happened, who was there, and a morning. */
final class Finale extends Screen {
    private record Line(Component text, float size, int colour, float gap) {
    }

    private static final int PALE = 0xF2EEE2, GOLD = 0xE8C878, SOFT = 0xA8A49A;
    /** seconds: of each sentence at the beginning, and of what comes after the names */
    private static final float SAY = 4.2F, LAST = 15;
    private final Net.Finale tale;
    private final List<Line> names = new ArrayList<>();
    private VoidMusic music;
    private long start, held;
    private boolean done;
    /** Put aside by another screen, such as the one that stands there while the way home is loaded. It comes back when that one has gone. */
    private static Finale aside;

    Finale(Net.Finale tale) {
        super(Component.empty());
        this.tale = tale;
        this.list("heroes", tale.heroes(), 1.7F, PALE);
        this.list("friends", tale.friends(), 1.15F, PALE);
        this.list("family", tale.family(), 1.15F, PALE);
        this.names.add(new Line(text("numbers"), 1, GOLD, 16));
        int[] n = {tale.days(), of(0), of(1), of(2), of(3), of(4), of(5)};
        for (int i = 0; i < n.length; i++) if (n[i] > 0) this.names.add(new Line(text(n[i] == 1 ? "one" + i : "n" + i, String.format("%,d", n[i]).replace(',', '.')), 1.15F, PALE, 4));
    }

    private int of(int i) {
        return i < this.tale.numbers().size() ? this.tale.numbers().get(i) : 0;
    }

    private void list(String head, List<Component> all, float size, int colour) {
        if (all.isEmpty()) return;
        this.names.add(new Line(text(head), 1, GOLD, this.names.isEmpty() ? 0 : 34));
        for (int i = 0; i < all.size(); i++) this.names.add(new Line(all.get(i), size, colour, i == 0 ? 8 : 4));
        this.names.add(new Line(Component.empty(), 1, colour, 22));
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("finale.dragon_void." + key, args);
    }

    @Override
    protected void init() {
        if (this.start != 0) return;
        this.start = Util.getMillis();
        this.music = VoidMusic.dawn();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void removed() {
        if (!this.done) aside = this;
    }

    static boolean on() {
        return aside != null || Minecraft.getInstance().gui.screen() instanceof Finale;
    }

    /** Every tick of the game. */
    static void again() {
        Minecraft game = Minecraft.getInstance();
        if (aside == null) return;
        Finale it = aside;
        if (game.level == null || game.player == null) {
            aside = null;
            if (it.music != null) it.music.leave();
        } else if (game.gui.screen() == null) {
            aside = null;
            game.gui.setScreen(it);
            if (it.music != null && !game.getSoundManager().isActive(it.music)) it.music = VoidMusic.dawn();
        }
    }

    private void leave() {
        if (this.done) return;
        this.done = true;
        if (this.music != null) this.music.leave();
        ClientPacketDistributor.sendToServer(new Net.Seen());
    }

    @Override
    public void tick() {
        // a finger that stays on Escape
        if (InputConstants.isKeyDown(InputConstants.KEY_ESCAPE)) {
            if (++this.held > 24) this.end();
        } else this.held = 0;
        if ((Util.getMillis() - this.start) / 1000F > this.rolls() + LAST) this.end();
    }

    private void end() {
        this.leave();
        Minecraft.getInstance().gui.setScreen(null);
    }

    private float height() {
        float y = 0;
        for (Line l : this.names) y += l.gap + 10 * l.size;
        return y;
    }

    /** when the names have gone by */
    private float rolls() {
        return SAY * 5 + 1 + (this.height() + this.height * 0.9F) / 19;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        float t = (Util.getMillis() - this.start) / 1000F, end = this.rolls(), dawn = Math.clamp((t - end + 8) / 14, 0F, 1F);
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        // night, that turns into morning from below
        for (int i = 0; i < this.height; i += 2) {
            float low = i / (float) this.height, light = Math.clamp(dawn * 1.5F - (1 - low) * 0.9F, 0F, 1F);
            int c = Letters.blend(Letters.blend(0x05060C, 0x24365E, Math.min(1, dawn * 1.2F) * (0.3F + 0.7F * low)), Letters.blend(0xD8909A, 0xF4B070, Math.clamp((low - 0.45F) / 0.5F, 0F, 1F)), light * low);
            g.fill(0, i, this.width, i + 2, 0xFF000000 | c);
        }
        Random dice = new Random(77);
        for (int i = 0; i < 150; i++) {
            int x = dice.nextInt(this.width), y = (int) (dice.nextInt(1000) / 1000F * this.height * 0.9F), when = dice.nextInt(30);
            float shine = Math.clamp((t - 9 - when * 0.35F) / 3, 0F, 1F) * (0.45F + 0.4F * Mth.sin(t * (1 + dice.nextFloat()) + i)) * (1 - dawn * 0.9F);
            // one of them is warm
            if (shine > 0.02F) g.fill(x, y, x + 1 + (i % 23 == 0 ? 1 : 0), y + 1 + (i % 23 == 0 ? 1 : 0), (int) (255 * Math.min(1, shine)) << 24 | (i == 23 ? 0xFFC060 : 0xDCE6FF));
        }
        for (int i = 0; i < 5; i++) this.centre(g, text("" + i), this.height * 0.46F, i == 0 ? 1.7F : 1.25F, PALE, fade(t - 1 - i * SAY, SAY));
        float y = this.height + 6 - (t - SAY * 5 - 1) * 19;
        for (Line l : this.names) {
            y += l.gap;
            float edge = Math.min(Math.clamp((this.height - y) / 40, 0F, 1F), Math.clamp(y / 40, 0F, 1F));
            this.centre(g, l.text, y, l.size, l.colour, edge);
            y += 10 * l.size;
        }
        this.centre(g, text("last0"), this.height * 0.4F, 1.5F, PALE, fade(t - end, 5));
        this.centre(g, text("fin"), this.height * 0.38F, 4, PALE, fade(t - end - 5, LAST - 5.2F));
        this.centre(g, text("thanks"), this.height * 0.38F + 50, 1.1F, GOLD, fade(t - end - 6.5F, LAST - 6.7F));
        if (t < 7) this.centre(g, text("skip"), this.height - 16, 0.8F, SOFT, fade(t - 2, 5) * 0.7F);
        if (this.held > 2) g.fill(this.width / 2 - 24, this.height - 6, (int) (this.width / 2 - 24 + 48 * Math.min(1, this.held / 24F)), this.height - 4, 0xFFE8C878);
    }

    private static float fade(float t, float all) {
        return Math.min(Math.clamp(t / 0.9F, 0F, 1F), Math.clamp((all - t) / 0.9F, 0F, 1F));
    }

    private void centre(GuiGraphicsExtractor g, Component text, float y, float size, int colour, float alpha) {
        if (alpha < 0.03F) return;
        float fit = Math.min(size, this.width * 0.92F / Math.max(1, this.font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(this.width / 2F, y);
        g.pose().scale(fit, fit);
        g.text(this.font, text, -this.font.width(text) / 2, 0, (int) (255 * alpha) << 24 | colour, false);
        g.pose().popMatrix();
    }
}
