package dragonrealms.crime.client;

import dragonrealms.DragonRealms;
import dragonrealms.crime.Pockets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

@Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
public final class LawClient {
    public LawClient(IEventBus bus) {
        var screens = DependentDeferredRegister.createMenuScreens(DragonRealms.ID);
        screens.registerScreen(Pockets.MENU, PocketScreen::new);
        screens.register(bus);
        RealmPage.start();
    }
}
