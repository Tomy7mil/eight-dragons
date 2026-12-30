package dragonrealms;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** Villages, walled cities and hamlets of every lineage, and the people who live there. */
@Mod(DragonRealms.ID)
public final class DragonRealms {
    public static final String ID = "dragon_realms";

    public DragonRealms(IEventBus bus, ModContainer container) {
        Content.register(bus);
        dragonrealms.people.People.register(bus);
        dragonrealms.faith.FaithContent.register(bus);
        dragonrealms.build.Builds.register(bus);
        dragonrealms.crime.Pleas.register(bus);
        dragonrealms.crime.Errands.register(bus);
        dragonrealms.bond.BondContent.register(bus);
        dragonrealms.accord.Courts.register(bus);
        dragonrealms.roam.RoamContent.register(bus);
        dragonrealms.tale.Cast.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("dragon_packs")) dragonrealms.compat.PacksLink.init();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
