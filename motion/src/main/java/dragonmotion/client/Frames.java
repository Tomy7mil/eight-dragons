package dragonmotion.client;

import dragonmotion.DragonMotion;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** The beat of the animations. */
@EventBusSubscriber(modid = DragonMotion.ID, value = Dist.CLIENT)
final class Frames {
    private Frames() {
    }

    @SubscribeEvent
    static void onFrame(RenderFrameEvent.Pre event) {
        Motion.frame++;
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getGameTime() % 200 == 0) Motion.sweep();
    }

    /** Models and pictures are new ones: what was measured on the old ones is worth nothing. */
    @SubscribeEvent
    static void onReload(AddClientReloadListenersEvent event) {
        event.addListener(DragonMotion.id("measures"), (ResourceManagerReloadListener) _ -> {
            Grips.clear();
            Bend.forget();
        });
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        Motion.clear();
    }
}
