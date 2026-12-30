package dragonmotion.client;

import dragonmotion.DragonMotion;
import dragonmotion.combat.Kinds;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;

/** Two weapons: a small blade on each side of the bar below the crosshair, bright on the side of the hand that strikes next. */
@EventBusSubscriber(modid = DragonMotion.ID, value = Dist.CLIENT)
public final class Turns {
    private static final Identifier LEFT = DragonMotion.id("hand_left"), RIGHT = DragonMotion.id("hand_right");
    private static final int NEXT = 0xFFFFFFFF, OTHER = 0xFF4A4A4A;

    private Turns() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.CROSSHAIR, DragonMotion.id("turns"), Turns::render);
    }

    private static void render(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gui.hud.isHidden() || !mc.options.getCameraType().isFirstPerson() || player.isSpectator() || mc.options.attackIndicator().get() != AttackIndicatorStatus.CROSSHAIR || !Kinds.dual(player)) return;
        // only while there is a fight
        if (Motion.of(player).ctx.guard < 0.05F && player.getAttackStrengthScale(0) >= 1) return;
        boolean right = Combat.rightNext(player);
        int x = graphics.guiWidth() / 2, y = graphics.guiHeight() / 2 + 7;
        graphics.blitSprite(GuiPipeline.CROSSHAIR, LEFT, x - 17, y, 7, 7, right ? OTHER : NEXT);
        graphics.blitSprite(GuiPipeline.CROSSHAIR, RIGHT, x + 10, y, 7, 7, right ? NEXT : OTHER);
    }
}
