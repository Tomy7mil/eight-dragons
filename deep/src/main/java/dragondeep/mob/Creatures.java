package dragondeep.mob;

import dragondeep.Content;
import dragondeep.DragonDeep;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import olympus.rig.Rig;
import olympus.rig.RigMob;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Registers who lives in the Echo. The strength is that of the first level: the levels of the heroes raise it. */
public final class Creatures {
    public record Entry<T extends Mob>(DeferredHolder<EntityType<?>, EntityType<T>> type, float shadow, Supplier<AttributeSupplier.Builder> attributes) {
    }

    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonDeep.ID);
    /** monsters that are drawn as those of the dungeons, and the others */
    public static final List<Entry<? extends RigMob>> FOES = new ArrayList<>();
    public static final List<Entry<? extends Mob>> GENTLE = new ArrayList<>();

    public static final DeferredHolder<EntityType<?>, EntityType<Listener>> LISTENER = foe("listener", Listener::new, 1.3F, 2F, 30, 6, 2, 0.31, 0.2);
    public static final DeferredHolder<EntityType<?>, EntityType<BoneGnawer>> BONE_GNAWER = foe("bone_gnawer", BoneGnawer::new, 1.5F, 1.2F, 42, 7, 8, 0.25, 0.7);
    public static final DeferredHolder<EntityType<?>, EntityType<Chorister>> CHORISTER = foe("chorister", Chorister::new, 1, 3.1F, 34, 6, 0, 0.24, 0.1);
    public static final DeferredHolder<EntityType<?>, EntityType<BellGolem>> BELL_GOLEM = foe("bell_golem", BellGolem::new, 1.7F, 3, 72, 9, 10, 0.19, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalUrchin>> CRYSTAL_URCHIN = foe("crystal_urchin", CrystalUrchin::new, 1, 1.1F, 26, 5, 4, 0.27, 0.2);
    public static final DeferredHolder<EntityType<?>, EntityType<StillOne>> STILL_ONE = foe("still_one", StillOne::new, 0.9F, 4.6F, 150, 11, 4, 0.33, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<Hondura>> HONDURA = TYPES.register("hondura", id -> EntityType.Builder.<Hondura>of(Hondura::new, MobCategory.MONSTER).sized(6.8F, 8.6F).eyeHeight(7).clientTrackingRange(10).updateInterval(1).fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<EntityType<?>, EntityType<LampMoth>> LAMP_MOTH = gentle("lamp_moth", LampMoth::new, MobCategory.AMBIENT, 0.7F, 0.6F, () -> Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.FLYING_SPEED, 0.5).add(Attributes.MOVEMENT_SPEED, 0.2));
    public static final DeferredHolder<EntityType<?>, EntityType<BellSnail>> BELL_SNAIL = gentle("bell_snail", BellSnail::new, MobCategory.CREATURE, 1, 1.3F, () -> Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ARMOR, 8).add(Attributes.MOVEMENT_SPEED, 0.08).add(Attributes.KNOCKBACK_RESISTANCE, 0.8));
    public static final DeferredHolder<EntityType<?>, EntityType<Sigh>> SIGH = gentle("sigh", Sigh::new, MobCategory.AMBIENT, 1.3F, 2.4F, () -> Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.1));
    public static final DeferredHolder<EntityType<?>, EntityType<LanternStag>> LANTERN_STAG = gentle("lantern_stag", LanternStag::new, MobCategory.CREATURE, 1.2F, 2.3F, () -> AbstractHorse.createBaseHorseAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.JUMP_STRENGTH, 1).add(Attributes.STEP_HEIGHT, 1.1));

    static {
        FOES.add(new Entry<>(HONDURA, 3.4F, Hondura::attributes));
        for (Entry<? extends Mob> e : java.util.stream.Stream.concat(FOES.stream(), GENTLE.stream()).toList()) Content.ITEMS.registerItem(e.type.getId().getPath() + "_spawn_egg", p -> new SpawnEggItem(p.spawns(e.type.get())));
    }

    private Creatures() {
    }

    private static <T extends DeepCreature> DeferredHolder<EntityType<?>, EntityType<T>> foe(String name, EntityType.EntityFactory<T> factory, float width, float height, double health, double damage, double armor, double speed, double firm) {
        DeferredHolder<EntityType<?>, EntityType<T>> type = TYPES.register(name, id -> EntityType.Builder.of(factory, MobCategory.MONSTER).sized(width, height).clientTrackingRange(8).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
        FOES.add(new Entry<>(type, width * 0.6F, () -> Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.ARMOR, armor).add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FLYING_SPEED, 0.5).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, firm).add(Attributes.STEP_HEIGHT, 1.1)));
        return type;
    }

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> gentle(String name, EntityType.EntityFactory<T> factory, MobCategory category, float width, float height, Supplier<AttributeSupplier.Builder> attributes) {
        DeferredHolder<EntityType<?>, EntityType<T>> type = TYPES.register(name, id -> EntityType.Builder.of(factory, category).sized(width, height).clientTrackingRange(8).updateInterval(3).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
        GENTLE.add(new Entry<>(type, width * 0.6F, attributes));
        return type;
    }

    public static void register(IEventBus bus) {
        Rig.home(DragonDeep.ID, DragonDeep.class);
        TYPES.register(bus);
        bus.addListener(EntityAttributeCreationEvent.class, event -> {
            FOES.forEach(e -> event.put(e.type.get(), e.attributes.get().build()));
            GENTLE.forEach(e -> event.put(e.type.get(), e.attributes.get().build()));
        });
        bus.addListener(RegisterSpawnPlacementsEvent.class, event -> {
            foe(event, LISTENER);
            foe(event, BONE_GNAWER);
            foe(event, CHORISTER);
            foe(event, BELL_GOLEM);
            foe(event, CRYSTAL_URCHIN);
            event.register(BELL_SNAIL.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(LANTERN_STAG.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(LAMP_MOTH.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (_, level, _, pos, dice) -> pos.getY() > 57 && pos.getY() < 110 && dice.nextInt(6) == 0 && level.isEmptyBlock(pos), RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(SIGH.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (_, level, _, pos, dice) -> pos.getY() > 59 && pos.getY() < 90 && dice.nextInt(8) == 0 && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above(2)), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
    }

    private static <T extends DeepCreature> void foe(RegisterSpawnPlacementsEvent event, DeferredHolder<EntityType<?>, EntityType<T>> type) {
        event.register(type.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DeepCreature::spawns, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
