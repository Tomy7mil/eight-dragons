package dragondeep;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** The Echo: the world behind the frames of the ancient cities, where everything that was ever heard comes to rest. */
@Mod(DragonDeep.ID)
public final class DragonDeep {
    public static final String ID = "dragon_deep";
    public static final ResourceKey<Level> ECHO = ResourceKey.create(Registries.DIMENSION, id("echo"));

    public DragonDeep(IEventBus bus, ModContainer container) {
        dragondeep.mob.Creatures.register(bus);
        Content.register(bus);
        dragondeep.world.EchoFeature.register(bus);
        dragondeep.world.EchoStructure.register(bus);
        dragondeep.magic.DeepSpells.register();
        dragondeep.portal.MapDoors.register();
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.LOCAL, Config.SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    public static boolean here(Level level) {
        return level.dimension() == ECHO;
    }
}
