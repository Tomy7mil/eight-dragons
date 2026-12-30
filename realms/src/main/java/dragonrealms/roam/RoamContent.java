package dragonrealms.roam;

import dragonrealms.DragonRealms;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What those who are out in the world add to the game. */
public final class RoamContent {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonRealms.ID);
    /** noSave: the parties in {@link Parties} bring them back */
    public static final DeferredHolder<EntityType<?>, EntityType<Wanderer>> WANDERER = TYPES.register("wanderer",
            id -> EntityType.Builder.<Wanderer>of(Wanderer::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(10).updateInterval(2).noSave().noSummon().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    private RoamContent() {
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        ModLoadingContext.get().getActiveContainer().registerConfig(ModConfig.Type.LOCAL, RoamConfig.SPEC, "dragon_realms-roam.toml");
        bus.addListener(EntityAttributeCreationEvent.class, event -> event.put(WANDERER.get(), Wanderer.traits().build()));
        Speech.register();
    }
}
