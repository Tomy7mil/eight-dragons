package dragonrelics;

import dragonrelics.effect.GrimoireEvents;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/** Rings, necklaces, bracelets, belts, boots and other artifacts with powers, made for Ice and Fire and its companion mods. */
@Mod(DragonRelics.ID)
public final class DragonRelics {
    public static final String ID = "dragon_relics";

    public DragonRelics(IEventBus bus, ModContainer container) {
        ModContent.register(bus);
        container.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
        if (ModList.get().isLoaded("dragon_grimoires")) GrimoireEvents.register();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
