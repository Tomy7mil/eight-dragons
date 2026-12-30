package dragonarsenal;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import olympus.rig.Rig;

/** What to wear and what to hide behind, for every way of fighting. */
@Mod(DragonArsenal.ID)
public final class DragonArsenal {
    public static final String ID = "dragon_arsenal";

    public DragonArsenal(IEventBus bus) {
        Rig.home(ID, DragonArsenal.class);
        Bows.register(bus);
        Content.register(bus);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
