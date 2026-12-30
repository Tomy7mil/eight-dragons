package dragonrelics.client;

import dragonrelics.DragonRelics;
import dragonrelics.ModContent;
import dragonrelics.Relic;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@Mod(value = DragonRelics.ID, dist = Dist.CLIENT)
public final class ClientSetup {
    public ClientSetup(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(DragonRelics.ID);
        renderers.registerRenderer(ModContent.ALTAR_ENTITY, AltarRenderer::new);
        renderers.register(bus);
        var screens = DependentDeferredRegister.createMenuScreens(DragonRelics.ID);
        screens.registerScreen(ModContent.ALTAR_MENU, AltarScreen::new);
        screens.register(bus);
        bus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> Relic.ALL.forEach(r -> ICurioRenderer.register(ModContent.item(r), () -> new WornRenderer(r)))));
        bus.addListener(AddClientReloadListenersEvent.class, event -> event.addListener(DragonRelics.id("sculpts"), (ResourceManagerReloadListener) _ -> ClientRelics.forget()));
    }
}
