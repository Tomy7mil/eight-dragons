package dragonheroes.client;

import dragonheroes.Content;
import dragonheroes.DragonHeroes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** What only a client has to register. */
@Mod(value = DragonHeroes.ID, dist = Dist.CLIENT)
public final class HeroesClient {
    public HeroesClient(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(DragonHeroes.ID);
        renderers.registerRenderer(Content.TOMB_ENTITY, _ -> new TombRenderer());
        renderers.register(bus);
        Pages.register();
    }
}
