package olympus;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import olympus.mixin.RangedAttributeAccessor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/** Bosses of Greek mythology, their lairs, their summoning books and their treasures, made for Ice and Fire and its companion mods. */
@Mod(Olympus.ID)
public final class Olympus {
    public static final String ID = "olympus_wrath";
    private static final double MOST_HEALTH = 16384;

    public Olympus(IEventBus bus) {
        Content.register(bus);
        // others may have raised it further
        if (Attributes.MAX_HEALTH.value() instanceof RangedAttribute health && health.getMaxValue() < MOST_HEALTH) ((RangedAttributeAccessor) health).olympus$setMaxValue(MOST_HEALTH);
        if (FMLEnvironment.getDist().isClient()) olympus.client.ClientSetup.register(bus);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
