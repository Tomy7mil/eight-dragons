package dragonpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonpacks.DragonPacks;
import dragonpacks.network.Payloads;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@EventBusSubscriber(modid = DragonPacks.ID, value = Dist.CLIENT)
public final class PackKeys {
    private static final KeyMapping.Category CATEGORY = com.iafenvoy.iceandfire.registry.IafKeyMappings.CATEGORY;
    static final KeyMapping OPEN = new KeyMapping("key." + DragonPacks.ID + ".open", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY);
    static final KeyMapping DRINK = new KeyMapping("key." + DragonPacks.ID + ".drink", InputConstants.Type.KEYBOARD, InputConstants.KEY_U, CATEGORY);

    private PackKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
        event.register(DRINK);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (!mc.isPaused()) Sway.tickAll();
        while (OPEN.consumeClick()) if (mc.gui.screen() == null) ClientPacketDistributor.sendToServer(new Payloads.Open());
        while (DRINK.consumeClick()) if (mc.gui.screen() == null) ClientPacketDistributor.sendToServer(new Payloads.Drink());
    }
}
