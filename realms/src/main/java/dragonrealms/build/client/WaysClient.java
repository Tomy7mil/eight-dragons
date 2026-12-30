package dragonrealms.build.client;

import dragonrealms.DragonRealms;
import dragonrealms.build.Ways;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** What only a client needs of the signs. */
@Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
public final class WaysClient {
    public WaysClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(DragonRealms.ID);
        renderers.registerRenderer(Ways.ENTITY, _ -> new WayRenderer());
        renderers.register(bus);
    }
}
