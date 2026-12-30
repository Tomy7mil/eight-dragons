package dragonmotion;

import dragonmotion.client.SettingsScreen;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;

/** Movement, combat and dual wielding animations and visible hands, made for Ice and Fire and its companion mods. */
@Mod(DragonMotion.ID)
public final class DragonMotion {
    public static final String ID = "dragon_motion";

    public DragonMotion(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SYNCED, Settings.RULES);
        if (FMLEnvironment.getDist().isClient()) SettingsScreen.register(container);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
