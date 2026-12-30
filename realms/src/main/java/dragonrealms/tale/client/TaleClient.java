package dragonrealms.tale.client;

import dragonheroes.client.TaleHud;
import dragonrealms.DragonRealms;
import dragonrealms.people.client.PeopleClient;
import dragonrealms.tale.Cast;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** The bodies of those of the story, and room for the panel of an outing above its card. */
@Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
public final class TaleClient {
    public TaleClient(IEventBus bus) {
        var renderers = net.neoforged.neoforge.client.registries.DependentDeferredRegister.createEntityRenderers(DragonRealms.ID);
        renderers.registerRenderer(Cast.TELLER, PeopleClient::people);
        renderers.register(bus);
        try {
            MethodHandle bottom = MethodHandles.publicLookup().findStatic(dragonrealms.roam.client.RoamClient.class, "bottom", MethodType.methodType(int.class));
            TaleHud.above = () -> {
                try {
                    return (int) bottom.invokeExact();
                } catch (Throwable e) {
                    return 0;
                }
            };
        } catch (ReflectiveOperationException _) {
            // there is no such panel
        }
    }
}
