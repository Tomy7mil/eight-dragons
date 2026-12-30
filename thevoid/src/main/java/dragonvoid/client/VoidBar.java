package dragonvoid.client;

import dragonvoid.DragonVoid;
import dragonvoid.mob.TheVoid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeHudOverlayEvent;
import org.jspecify.annotations.Nullable;

import java.util.Random;

/** What is left of it: blood between two jaws, with a tooth for every phase that is still to come. Painted by tools/void_art/bar.py. */
@EventBusSubscriber(modid = DragonVoid.ID, value = Dist.CLIENT)
final class VoidBar {
    private static final Identifier ART = DragonVoid.id("textures/gui/bar.png");
    private static final float[] STEPS = {0.82F, 0.62F, 0.42F, 0.18F};
    private static final int WIDE = 256, X = 24, Y = 19, LONG = 208, HIGH = 8;
    private static float shown = 1, last = 1, pain, open;

    private VoidBar() {
    }

    private static @Nullable TheVoid it() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) for (Entity e : mc.level.entitiesForRendering()) if (e instanceof TheVoid it) return it;
        return null;
    }

    @SubscribeEvent
    public static void bar(CustomizeHudOverlayEvent.BossEventProgress event) {
        if (!(event.getBossEvent().getName().getContents() instanceof TranslatableContents name) || !name.getKey().equals("entity." + DragonVoid.ID + ".the_void")) return;
        event.setCanceled(true);
        event.setIncrement(46);
        GuiGraphicsExtractor g = event.getGuiGraphics();
        TheVoid it = it();
        boolean bare = it != null && it.bare();
        float now = event.getBossEvent().getProgress(), t = Util.getMillis() / 50F;
        shown = now > shown ? now : Math.max(now, shown - Math.max(0.0007F, (shown - now) * 0.02F));
        if (now < last - 0.0004F) pain = Math.min(1, pain + 0.25F + (last - now) * 20);
        last = now;
        pain = Math.max(0, pain - 0.05F);
        // while nothing can hurt it, and while its head lies on the floor, one sees it here too
        String move = it == null ? null : it.playing();
        boolean weak = "stun".equals(move), shut = "phase".equals(move) || "shed".equals(move) || "emerge".equals(move) && it.animator.time < 84;
        open += ((weak ? 1 : 0) - open) * 0.12F;
        Random dice = new Random((long) (t * 0.7F) * 31L);
        float shake = pain * 1.6F + (shut ? 1.2F : 0), size = Math.clamp((g.guiWidth() - 240) / (float) WIDE, 0.72F, 1);
        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth() / 2F + (dice.nextFloat() - 0.5F) * shake, event.getY() - 9 + (dice.nextFloat() - 0.5F) * shake);
        g.pose().scale(size, size);
        g.pose().translate(-WIDE / 2F, 0);
        int full = Mth.ceil(LONG * now), lost = Mth.ceil(LONG * shown), run = (int) (t * (bare ? 1.6F : 0.5F));
        strip(g, 0, LONG, 104, 0, -1);
        if (lost > full) strip(g, full, lost - full, 96, 0, -1);
        int beat = (int) (200 + 55 * Math.sin(t * (bare ? 0.45F : 0.22F)));
        strip(g, 0, full, bare ? 88 : 80, run, shut ? 0xFF55505C : weak ? 0xFFFFFFFF : 0xFF000000 | beat << 16 | beat << 8 | beat);
        // the border between what is there and what is not burns
        if (full > 0 && full < LONG) g.fill(X + full - 1, Y, X + full, Y + HIGH, bare ? 0xFFFFF0E0 : 0xFFFF9A7A);
        g.blit(GuiPipeline.TEXTURED, ART, 0, 0, 0, bare ? 40 : 0, WIDE, 40, 256, 128);
        for (float step : STEPS) g.blit(GuiPipeline.TEXTURED, ART, X + Math.round(LONG * step) - 4, Y - 4, now > step ? 0 : 9, 112, 9, 16, 256, 128);
        if (open > 0.05F) for (int i = 0; i < 2; i++) g.fill(X, i == 0 ? Y - 1 : Y + HIGH, X + LONG, i == 0 ? Y : Y + HIGH + 1, (int) (200 * open * (0.6 + 0.4 * Math.sin(t * 0.8))) << 24 | 0xFFE8D0);
        name(g, event.getBossEvent().getName().getString(), t, bare, dice);
        g.pose().popMatrix();
    }

    /** a piece of one of the four fillings, which are the same at both ends */
    private static void strip(GuiGraphicsExtractor g, int from, int width, int v, int run, int colour) {
        while (width > 0) {
            int u = Math.floorMod(from + run, 128), w = Math.min(width, 128 - u);
            g.blit(GuiPipeline.TEXTURED, ART, X + from, Y, u, v, w, HIGH, 256, 128, colour);
            from += w;
            width -= w;
        }
    }

    /** the letters stand apart, and do not quite hold still */
    private static void name(GuiGraphicsExtractor g, String text, float t, boolean bare, Random dice) {
        Font font = Minecraft.getInstance().font;
        String name = text.toUpperCase(java.util.Locale.ROOT);
        float gap = 5, wide = -gap;
        for (int i = 0; i < name.length(); i++) wide += font.width(name.substring(i, i + 1)) + gap;
        for (int layer = 0; layer < 3; layer++) {
            float x = WIDE / 2F - wide / 2;
            for (int i = 0; i < name.length(); i++) {
                String c = name.substring(i, i + 1);
                float off = layer == 2 ? 0 : (layer == 0 ? -1 : 1) * (0.6F + (dice.nextInt(12) == 0 ? 1.4F : 0)), dy = (float) Math.sin(t * 0.13 + i * 1.7) * 0.6F;
                g.pose().pushMatrix();
                g.pose().translate(x + off, 34 + dy);
                g.text(font, c, 0, 0, layer == 0 ? 0xB0400008 : layer == 1 ? 0xB0901018 : bare ? 0xFFF4E8DC : 0xFFE0202A, layer == 2);
                g.pose().popMatrix();
                x += font.width(c) + gap;
            }
        }
    }
}
