package dragondungeons;

import dragondungeons.mob.Creatures;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** Dungeons with many floors, each harder than the last, and the creatures that live in them. */
@Mod(DragonDungeons.ID)
public final class DragonDungeons {
    public static final String ID = "dragon_dungeons";

    public DragonDungeons(IEventBus bus, net.neoforged.fml.ModContainer container) {
        Creatures.register(bus);
        Content.register(bus);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.LOCAL, Config.SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
