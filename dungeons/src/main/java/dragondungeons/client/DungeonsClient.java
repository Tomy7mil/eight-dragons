package dragondungeons.client;

import dragondungeons.Content;
import dragondungeons.DragonDungeons;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** What only a client needs, besides the creatures. */
@Mod(value = DragonDungeons.ID, dist = Dist.CLIENT)
public final class DungeonsClient {
    public DungeonsClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(DragonDungeons.ID);
        renderers.registerRenderer(Content.SEAL_ENTITY, _ -> new SealRenderer());
        renderers.registerRenderer(Content.CHEST_ENTITY, _ -> new ChestRenderer());
        renderers.register(bus);
    }
}
