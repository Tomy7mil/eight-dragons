package dragongrimoires;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import dragongrimoires.client.ClientSetup;
import org.slf4j.Logger;

/** Spell grimoires, mana, wands and robes of fire, ice and lightning. */
@Mod(DragonGrimoires.ID)
public final class DragonGrimoires {
    public static final String ID = "dragon_grimoires";
    public static final Logger LOG = LogUtils.getLogger();

    public DragonGrimoires(IEventBus bus) {
        ModContent.register(bus);
        if (FMLEnvironment.getDist().isClient()) ClientSetup.register(bus);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
