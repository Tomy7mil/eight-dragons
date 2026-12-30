package dragongrimoires.client;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.item.GrimoireItem;
import dragongrimoires.item.WandItem;
import dragongrimoires.network.Payloads;
import dragongrimoires.spell.Inscription;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/** Keys, mana bar and selected spell. */
@EventBusSubscriber(modid = DragonGrimoires.ID, value = Dist.CLIENT)
public final class MagicHud {
    private static final KeyMapping.Category CATEGORY = com.iafenvoy.iceandfire.registry.IafKeyMappings.CATEGORY;
    static final KeyMapping WHEEL = new KeyMapping("key." + DragonGrimoires.ID + ".wheel", InputConstants.Type.KEYBOARD, InputConstants.KEY_Z, CATEGORY);
    static final KeyMapping CAST = new KeyMapping("key." + DragonGrimoires.ID + ".cast", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CATEGORY);
    private static final Identifier FRAME = DragonGrimoires.id("textures/gui/mana_frame.png"), FILL = DragonGrimoires.id("textures/gui/mana_fill.png"), SLOT = DragonGrimoires.id("textures/gui/spell_slot.png");
    private static boolean casting;

    private MagicHud() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(WHEEL);
        event.register(CAST);
    }

    @SubscribeEvent
    public static void registerLayers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, DragonGrimoires.id("mana"), MagicHud::render);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean open = mc.gui.screen() != null;
        while (WHEEL.consumeClick()) if (!open && !GrimoireItem.knownSpells(mc.player).isEmpty()) mc.gui.setScreen(new SpellWheel());
        // a tap shorter than a tick counts too
        boolean tapped = CAST.consumeClick();
        while (CAST.consumeClick()) ;
        boolean down = (CAST.isDown() || tapped) && !open;
        if (down != casting) {
            casting = down;
            ClientPacketDistributor.sendToServer(new Payloads.Cast(down));
        }
    }

    static Inscription selected(List<Inscription> spells) {
        return spells.stream().filter(s -> s.id().equals(ClientMagic.selected)).findFirst().orElse(spells.isEmpty() ? null : spells.getFirst());
    }

    private static final com.iafenvoy.iceandfire.client.Calm.Slide CORNER = new com.iafenvoy.iceandfire.client.Calm.Slide();

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden()) return;
        List<Inscription> spells = GrimoireItem.knownSpells(mc.player);
        boolean wand = mc.player.getMainHandItem().getItem() instanceof WandItem || mc.player.getOffhandItem().getItem() instanceof WandItem;
        if (spells.isEmpty() && !wand) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean busy = ClientMagic.ownCast() != null || ClientMagic.shownMana < ClientMagic.maxMana - 1, held = wand || mc.player.getMainHandItem().getItem() instanceof GrimoireItem || mc.player.getOffhandItem().getItem() instanceof GrimoireItem;
        float there = CORNER.to(held || busy || com.iafenvoy.iceandfire.client.Calm.fight.getAsBoolean());
        if (there <= 0.01F) return;
        int x = g.guiWidth() - 92, y = g.guiHeight() - 30;
        g.pose().pushMatrix();
        g.pose().translate(0, (1 - there) * 34);

        // mana: 64x10 frame with a 58x4 fill that flows
        g.blit(GuiPipeline.TEXTURED, FRAME, x, y + 13, 0, 0, 64, 10, 64, 10);
        int width = Math.round(58 * Math.clamp(ClientMagic.shownMana / Math.max(1, ClientMagic.maxMana), 0F, 1F));
        if (width > 0) g.blit(GuiPipeline.TEXTURED, FILL, x + 3, y + 16, (mc.player.tickCount + partial) * 0.4F % 64, 0, width, 4, 64, 4);
        String text = Math.round(ClientMagic.shownMana) + "/" + Math.round(ClientMagic.maxMana);
        g.text(mc.font, text, x + 32 - mc.font.width(text) / 2, y + 3, 0xFF9FD4FF);

        Inscription spell = selected(spells);
        int sx = x + 66, sy = y + 1;
        g.blit(GuiPipeline.TEXTURED, SLOT, sx, sy, 0, 0, 24, 24, 24, 24);
        if (spell != null) icon(g, spell, sx + 4, sy + 4, 16, partial);

        g.pose().popMatrix();

        float progress = ClientMagic.ownProgress(partial);
        if (progress >= 0 && ClientMagic.ownCast() != null) {
            // casting bar under the crosshair
            int cx = g.guiWidth() / 2 - 20, cy = g.guiHeight() / 2 + 12, color = 0xFF000000 | ClientMagic.ownCast().spell.school.color;
            g.fill(cx - 1, cy - 1, cx + 41, cy + 3, 0x90000000);
            g.fill(cx, cy, cx + Math.round(40 * progress), cy + 2, color);
        }
    }

    static void icon(GuiGraphicsExtractor g, Inscription spell, int x, int y, int size, float partial) {
        g.blit(spell.spell().icon(), x, y, x + size, y + size, 0, 1, 0, 1);
        // a gem for every rune, and the level
        for (int i = 0; i < spell.runes().size(); i++) g.fill(x + 1 + i * 4, y + size - 3, x + 3 + i * 4, y + size - 1, 0xFF000000 | spell.runes().get(i).color);
        float wait = ClientMagic.cooldown(spell, partial);
        if (wait > 0) g.fill(x, y + size - Mth.ceil(size * wait), x + size, y + size, 0xB0101018);
        else if (ClientMagic.mana < spell.mana() && !Minecraft.getInstance().player.isCreative()) g.fill(x, y, x + size, y + size, 0x90300010);
    }
}
