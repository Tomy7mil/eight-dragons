package dragonaether.mob;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.block.LiquidAether;
import dragonaether.boss.Hour;
import dragonaether.boss.Solstice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import olympus.rig.Rig;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Registers who lives in the Aether. The strength is that of their twins in the Nether: the levels of the heroes raise it. */
public final class Creatures {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonAether.ID);
    private static final Map<DeferredHolder<EntityType<?>, ? extends EntityType<? extends LivingEntity>>, Supplier<AttributeSupplier.Builder>> STRENGTH = new LinkedHashMap<>();

    // each one with the measures of its twin
    public static final DeferredHolder<EntityType<?>, EntityType<Cowling>> COWLING = one("cowling", EntityType.Builder.<Cowling>of(Cowling::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.79F).passengerAttachments(2.0125F).ridingOffset(-0.7F).clientTrackingRange(8), Cowling::attributes);
    public static final DeferredHolder<EntityType<?>, EntityType<CowlingBrute>> COWLING_BRUTE = one("cowling_brute", EntityType.Builder.<CowlingBrute>of(CowlingBrute::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.79F).passengerAttachments(2.0125F).ridingOffset(-0.7F).clientTrackingRange(8).notInPeaceful(), CowlingBrute::attributes);
    public static final DeferredHolder<EntityType<?>, EntityType<ZombifiedCowling>> ZOMBIFIED_COWLING = one("zombified_cowling", EntityType.Builder.<ZombifiedCowling>of(ZombifiedCowling::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.79F).passengerAttachments(2).ridingOffset(-0.7F).clientTrackingRange(8).notInPeaceful(), ZombifiedCowling::attributes);
    public static final DeferredHolder<EntityType<?>, EntityType<Aurochs>> AUROCHS = one("aurochs", EntityType.Builder.<Aurochs>of(Aurochs::new, MobCategory.MONSTER).sized(1.3964844F, 1.4F).passengerAttachments(1.49375F).clientTrackingRange(8).notInPeaceful(), Hoglin::createAttributes);
    public static final DeferredHolder<EntityType<?>, EntityType<ZombifiedAurochs>> ZOMBIFIED_AUROCHS = one("zombified_aurochs", EntityType.Builder.<ZombifiedAurochs>of(ZombifiedAurochs::new, MobCategory.MONSTER).sized(1.3964844F, 1.4F).passengerAttachments(1.49375F).clientTrackingRange(8).notInPeaceful(), Zoglin::createAttributes);
    public static final DeferredHolder<EntityType<?>, EntityType<IceBlaze>> ICE_BLAZE = one("ice_blaze", EntityType.Builder.<IceBlaze>of(IceBlaze::new, MobCategory.MONSTER).sized(0.6F, 1.8F).clientTrackingRange(8).notInPeaceful(), Blaze::createAttributes);
    public static final DeferredHolder<EntityType<?>, EntityType<IceSlime>> ICE_SLIME = one("ice_slime", EntityType.Builder.<IceSlime>of(IceSlime::new, MobCategory.MONSTER).sized(0.52F, 0.52F).eyeHeight(0.325F).spawnDimensionsScale(4).clientTrackingRange(10).notInPeaceful(), MagmaCube::createAttributes);
    public static final DeferredHolder<EntityType<?>, EntityType<Snowstrider>> SNOWSTRIDER = one("snowstrider", EntityType.Builder.<Snowstrider>of(Snowstrider::new, MobCategory.CREATURE).sized(0.9F, 1.7F).clientTrackingRange(10), Strider::createAttributes);
    public static final DeferredHolder<EntityType<?>, EntityType<Skyray>> SKYRAY = one("skyray", EntityType.Builder.<Skyray>of(Skyray::new, MobCategory.MONSTER).sized(4, 4).eyeHeight(2.6F).passengerAttachments(4.0625F).ridingOffset(0.5F).clientTrackingRange(10).notInPeaceful(), Ghast::createAttributes);
    public static final DeferredHolder<EntityType<?>, EntityType<HoarSkeleton>> HOAR_SKELETON = one("hoar_skeleton", EntityType.Builder.<HoarSkeleton>of(HoarSkeleton::new, MobCategory.MONSTER).sized(0.7F, 2.4F).eyeHeight(2.1F).ridingOffset(-0.875F).clientTrackingRange(8).notInPeaceful(), WitherSkeleton::createAttributes);
    public static final DeferredHolder<EntityType<?>, EntityType<Solstice>> SOLSTICE = one("solstice", EntityType.Builder.<Solstice>of(Solstice::new, MobCategory.MONSTER).sized(1.7F, 5.4F).eyeHeight(4.9F).clientTrackingRange(10).updateInterval(1).fireImmune(), Solstice::attributes);

    public static final DeferredHolder<EntityType<?>, EntityType<FrostShot>> FROST_SHOT = thing("frost_shot", EntityType.Builder.<FrostShot>of(FrostShot::new, MobCategory.MISC).noLootTable().sized(0.3125F, 0.3125F).clientTrackingRange(4).updateInterval(10));
    public static final DeferredHolder<EntityType<?>, EntityType<HailBall>> HAIL_BALL = thing("hail_ball", EntityType.Builder.<HailBall>of(HailBall::new, MobCategory.MISC).noLootTable().sized(1, 1).clientTrackingRange(4).updateInterval(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Hour>> HOUR = TYPES.register("hour", id -> EntityType.Builder.<Hour>of(Hour::new, MobCategory.MISC).noLootTable().noSummon().sized(1.3F, 3.4F).clientTrackingRange(8).updateInterval(10).fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    static {
        // the calves were creatures of their own until version 27: they are small cowlings now
        TYPES.addAlias(DragonAether.id("cowling_calf"), DragonAether.id("cowling"));
        Content.ITEMS.addAlias(DragonAether.id("cowling_calf_spawn_egg"), DragonAether.id("cowling_spawn_egg"));
    }

    private Creatures() {
    }

    /** A creature, its strength and its egg. */
    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> one(String name, EntityType.Builder<T> builder, Supplier<AttributeSupplier.Builder> strength) {
        DeferredHolder<EntityType<?>, EntityType<T>> type = thing(name, builder);
        STRENGTH.put(type, strength);
        Content.ITEMS.registerItem(name + "_spawn_egg", p -> new SpawnEggItem(p.spawns(type.get())));
        return type;
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> thing(String name, EntityType.Builder<T> builder) {
        return TYPES.register(name, id -> builder.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    }

    public static void register(IEventBus bus) {
        Rig.home(DragonAether.ID, DragonAether.class);
        TYPES.register(bus);
        bus.addListener(EntityAttributeCreationEvent.class, event -> STRENGTH.forEach((type, strength) -> event.put(type.get(), strength.get().build())));
        bus.addListener(RegisterSpawnPlacementsEvent.class, event -> {
            // where, and in what light, as it is written for each of their twins
            place(event, COWLING, SpawnPlacementTypes.ON_GROUND, Creatures::herds);
            place(event, COWLING_BRUTE, SpawnPlacementTypes.NO_RESTRICTIONS, Creatures::spawns);
            place(event, ZOMBIFIED_COWLING, SpawnPlacementTypes.ON_GROUND, Creatures::herds);
            place(event, HOAR_SKELETON, SpawnPlacementTypes.ON_GROUND, Monster::checkMonsterSpawnRules);
            place(event, AUROCHS, SpawnPlacementTypes.ON_GROUND, Creatures::herds);
            place(event, ZOMBIFIED_AUROCHS, SpawnPlacementTypes.ON_GROUND, Creatures::spawns);
            place(event, ICE_SLIME, SpawnPlacementTypes.ON_GROUND, Creatures::anywhere);
            place(event, ICE_BLAZE, SpawnPlacementTypes.ON_GROUND, Creatures::spawns);
            place(event, SKYRAY, SpawnPlacementTypes.ON_GROUND, Skyray::checkGhastSpawnRules);
            place(event, SNOWSTRIDER, (level, pos, _) -> level.getFluidState(pos).is(LiquidAether.TAG), Snowstrider::spawns);
        });
    }

    private static <T extends Mob> void place(RegisterSpawnPlacementsEvent event, DeferredHolder<EntityType<?>, EntityType<T>> type, SpawnPlacementType where, SpawnPlacements.SpawnPredicate<T> when) {
        event.register(type.get(), where, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, when, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static boolean anywhere(EntityType<? extends Mob> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL;
    }

    /** Not on the crowns of the trees. */
    private static boolean herds(EntityType<? extends Mob> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && !level.getBlockState(pos.below()).is(dragonaether.block.Groves.DAWN.frond.get());
    }

    /** As in the Nether: whatever the light is like. */
    private static boolean spawns(EntityType<? extends Mob> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }
}
