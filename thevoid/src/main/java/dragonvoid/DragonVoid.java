package dragonvoid;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** The end: what was there before the first block. Zeus, Odin and Hondura were not enemies, they were three locks; whoever has broken them all is fetched by what they held back. */
@Mod(DragonVoid.ID)
public final class DragonVoid {
    public static final String ID = "dragon_void";
    public static final ResourceKey<Level> VOID = ResourceKey.create(Registries.DIMENSION, id("void"));

    public DragonVoid(IEventBus bus, ModContainer container) {
        olympus.rig.Rig.home(ID, DragonVoid.class);
        Content.register(bus);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.LOCAL, Config.SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    public static boolean here(Level level) {
        return level.dimension() == VOID;
    }
}
