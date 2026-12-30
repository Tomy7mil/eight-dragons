package olympus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeHudOverlayEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import olympus.Content;
import olympus.Olympus;
import olympus.boss.BossKind;
import olympus.item.Gift;
import olympus.item.Powers;
import olympus.item.WornItem;
import olympus.net.Payloads;

/** The bar of a boss, the stone and the lost time over the eyes, and the second leap of the sandals. */
@EventBusSubscriber(modid = Olympus.ID, value = Dist.CLIENT)
public final class OlympusHud {
    private static final Identifier BAR = Olympus.id("textures/gui/boss_bar.png"), NORTH_BAR = Olympus.id("textures/gui/north_bar.png"), STONE = Olympus.id("textures/gui/petrified.png"), TIME = Olympus.id("textures/gui/timeless.png");
    static final int EMBLEM = 24;
    private static float stone, time, shown = 1;
    private static boolean held, leapt;

    private OlympusHud() {
    }

    @SubscribeEvent
    public static void layers(RegisterHudLayersEvent event) {
        event.registerBelowAll(Olympus.id("curses"), OlympusHud::curses);
    }

    private static void curses(GuiGraphicsExtractor g) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        stone += ((player.hasEffect(Content.PETRIFIED) ? 1 : 0) - stone) * 0.12F;
        time += ((player.hasEffect(Content.TIMELESS) ? 1 : 0) - time) * 0.12F;
        if (Minecraft.getInstance().gui.hud.isHidden()) return;
        if (stone > 0.01F) g.blit(GuiPipeline.TEXTURED, STONE, 0, 0, 0, 0, g.guiWidth(), g.guiHeight(), 256, 256, 256, 256, Painter.argb(0xFFFFFF, stone));
        if (time > 0.01F) g.blit(GuiPipeline.TEXTURED, TIME, 0, 0, 0, 0, g.guiWidth(), g.guiHeight(), 256, 256, 256, 256, Painter.argb(0xFFFFFF, time));
    }

    /** Which boss a bar belongs to is said by its name. */
    @SubscribeEvent
    public static void bar(CustomizeHudOverlayEvent.BossEventProgress event) {
        if (!(event.getBossEvent().getName().getContents() instanceof TranslatableContents name) || !name.getKey().startsWith("entity." + Olympus.ID + ".")) return;
        BossKind kind = BossKind.byId(name.getKey().substring(("entity." + Olympus.ID + ".").length()));
        if (kind == null) return;
        event.setCanceled(true);
        event.setIncrement(36);
        GuiGraphicsExtractor g = event.getGuiGraphics();
        Identifier frame = kind.north() ? NORTH_BAR : BAR;
        var font = Minecraft.getInstance().font;
        int x = g.guiWidth() / 2 - 110, y = event.getY() - 8;
        float now = event.getBossEvent().getProgress();
        // what was just lost stays for a moment, pale
        shown = now > shown ? now : Math.max(now, shown - Math.max(0.0008F, (shown - now) * 0.025F));
        int full = Mth.ceil(188 * now), lost = Mth.ceil(188 * shown);
        g.blit(GuiPipeline.TEXTURED, frame, x, y + 8, 0, 0, 220, 22, 256, 128);
        if (lost > full) g.blit(GuiPipeline.TEXTURED, frame, x + 16 + full, y + 16, full, 32, lost - full, 6, 256, 128, 0xFFF4E4C0);
        g.blit(GuiPipeline.TEXTURED, frame, x + 16, y + 16, 0, 32, full, 6, 256, 128, 0xFF000000 | kind.theme.color);
        g.blit(GuiPipeline.TEXTURED, frame, x + 16, y + 16, 0, 40, full, 6, 256, 128, 0xFF000000 | kind.theme.core);
        g.blit(GuiPipeline.TEXTURED, frame, x, y + 8, 0, 56, 220, 22, 256, 128);
        g.centeredText(font, event.getBossEvent().getName(), g.guiWidth() / 2, y, 0xFF000000 | Painter.mix(kind.theme.core, kind.theme.color, 0.25F));
    }

    @SubscribeEvent
    public static void leap(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        boolean jump = player.input.keyPresses.jump(), pressed = jump && !held;
        held = jump;
        if (player.onGround() || player.isInWater()) leapt = false;
        if (!pressed || leapt || player.onGround() || !Powers.canLeap(player) || player.getAbilities().mayfly && !player.isCreative() || !WornItem.has(player, Gift.HERMES_SANDALS)) return;
        leapt = true;
        Vec3 v = player.getDeltaMovement(), push = player.getLookAngle().multiply(0.28, 0, 0.28);
        boolean walking = player.input.hasForwardImpulse();
        player.setDeltaMovement(v.x + (walking ? push.x : 0), 0.62, v.z + (walking ? push.z : 0));
        ClientPacketDistributor.sendToServer(new Payloads.Leap());
    }
}
