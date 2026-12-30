package dragonheroes.client;

import dragonheroes.DragonHeroes;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;

/** The common look of all windows. Whoever puts a pack of textures of their own over it gets the letters of that pack. */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class Skin {
    private static final Identifier WINDOW = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");
    private static boolean dark = true;

    private Skin() {
    }

    /** Whether the windows are the dark ones that come with this mod. */
    public static boolean dark() {
        return dark && Minecraft.getInstance().gui.screen() != null;
    }

    @SubscribeEvent
    public static void onReload(AddClientReloadListenersEvent event) {
        event.addListener(DragonHeroes.id("skin"), (ResourceManagerReloadListener) manager -> dark = manager.getResource(WINDOW).map(r -> !r.sourcePackId().equals("vanilla") && !r.sourcePackId().startsWith("file/")).orElse(false));
    }
}
