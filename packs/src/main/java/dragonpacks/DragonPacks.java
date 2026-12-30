package dragonpacks;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/** Backpacks that are worn on the back, from a leather satchel to the scales of a dragon, with upgrades. */
@Mod(DragonPacks.ID)
public final class DragonPacks {
    public static final String ID = "dragon_packs";
    /** the Curios slot */
    public static final String SLOT = "backpack";

    public DragonPacks(IEventBus bus, ModContainer container) {
        ModContent.register(bus);
        container.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
