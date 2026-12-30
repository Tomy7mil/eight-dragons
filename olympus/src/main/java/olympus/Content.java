package olympus;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import olympus.boss.Boss;
import olympus.boss.BossKind;
import olympus.boss.BossTrigger;
import olympus.boss.Defeated;
import olympus.effect.Frozen;
import olympus.block.Masonry;
import olympus.entity.Apparition;
import olympus.entity.Figure;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.item.Treasure;
import olympus.mob.Guardian;
import olympus.world.LairStructure;

/** Creatures and effects. */
@EventBusSubscriber(modid = Olympus.ID)
public final class Content {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Olympus.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Olympus.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Missile>> MISSILE = ENTITIES.register("missile",
            id -> EntityType.Builder.<Missile>of(Missile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Zone>> ZONE = ENTITIES.register("zone",
            id -> EntityType.Builder.<Zone>of(Zone::new, MobCategory.MISC).sized(1, 0.5F).clientTrackingRange(8).updateInterval(1).noSave().fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<EntityType<?>, EntityType<Apparition>> APPARITION = ENTITIES.register("apparition",
            id -> EntityType.Builder.<Apparition>of(Apparition::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(8).updateInterval(4).noSave().fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<EntityType<?>, EntityType<Figure>> FIGURE = ENTITIES.register("figure",
            id -> EntityType.Builder.<Figure>of(Figure::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(1).noSave().fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<MobEffect, Frozen> PETRIFIED = EFFECTS.register("petrified", () -> new Frozen(0xB8B2A8, "petrified", true)), TIMELESS = EFFECTS.register("timeless", () -> new Frozen(0xE8B04A, "timeless", false));

    static {
        for (BossKind kind : BossKind.values()) kind.type = ENTITIES.register(kind.id(), id -> {
            EntityType.Builder<Boss> builder = EntityType.Builder.of(kind.factory, MobCategory.MISC).sized(kind.width, kind.height).eyeHeight(kind.height * 0.86F).clientTrackingRange(10).updateInterval(2);
            return (kind.theme == Theme.FIRE || kind.theme == Theme.BLOOD || kind == BossKind.CERBERUS || kind == BossKind.HADES || kind == BossKind.LOKI ? builder.fireImmune() : builder).build(ResourceKey.create(Registries.ENTITY_TYPE, id));
        });
        for (Guardian.Kind kind : Guardian.Kind.values()) kind.type = ENTITIES.register(kind.id(), id -> {
            EntityType.Builder<Guardian> builder = EntityType.Builder.<Guardian>of((type, level) -> new Guardian(type, level, kind), MobCategory.MONSTER).sized(kind.width, kind.height).clientTrackingRange(8);
            return (kind.theme == Theme.FIRE ? builder.fireImmune() : builder).build(ResourceKey.create(Registries.ENTITY_TYPE, id));
        });
    }

    private Content() {
    }

    static void register(IEventBus bus) {
        Masonry.register(bus);
        Treasure.register(bus);
        ENTITIES.register(bus);
        EFFECTS.register(bus);
        LairStructure.TYPES.register(bus);
        LairStructure.PIECES.register(bus);
        Defeated.REGISTER.register(bus);
        BossTrigger.REGISTER.register(bus);
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        for (BossKind kind : BossKind.values()) event.put(kind.type.get(), Boss.attributes(kind).build());
        for (Guardian.Kind kind : Guardian.Kind.values()) event.put(kind.type.get(), Guardian.attributes(kind).build());
    }
}
