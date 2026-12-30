package dragonbeasts;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(DragonBeasts.ID)
public final class DragonBeasts {
    public static final String ID = "dragon_beasts";

    public DragonBeasts(IEventBus bus, ModContainer container) {
        Kits.load();
        Voices.SOUNDS.register(bus);
        container.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
