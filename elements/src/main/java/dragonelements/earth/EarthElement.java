package dragonelements.earth;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonEggEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonBreath;
import com.iafenvoy.iceandfire.registry.IafAttributes;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import com.iafenvoy.iceandfire.registry.IafEntities;
import dragonelements.DragonElements;
import dragonelements.ElementSet;
import dragonelements.GroundBurstEntity;
import krelox.spartanfire.SpartanFire;
import krelox.spartanfire.trait.ElementBonusTrait;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundCollection;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Earth: beats lightning and wind, loses to water and plant. */
@EventBusSubscriber(modid = DragonElements.ID)
public final class EarthElement {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, DragonElements.id("dragon_earth"));
    /** the egg hatches on top of these */
    public static final TagKey<Block> NEST = TagKey.create(Registries.BLOCK, DragonElements.id("earth_dragon_nest"));

    public static final DeferredHolder<MobEffect, FracturedEffect> FRACTURED = DragonElements.EFFECTS.register("fractured", FracturedEffect::new);
    public static final DeferredHolder<ParticleType<?>, RockParticleType> PARTICLE = DragonElements.PARTICLES.register("dragon_rock", () -> new RockParticleType(1));
    public static final DeferredHolder<EntityType<?>, EntityType<EarthDragonEntity>> DRAGON = IafEntities.REGISTRY.register("earth_dragon",
            id -> EntityType.Builder.<EarthDragonEntity>of(EarthDragonEntity::new, MobCategory.CREATURE).sized(0.78F, 1.2F).clientTrackingRange(256).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<EarthChargeEntity>> CHARGE = DragonElements.ENTITIES.register("earth_dragon_charge",
            id -> EntityType.Builder.<EarthChargeEntity>of(EarthChargeEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<SpikeEntity>> SPIKE = DragonElements.ENTITIES.register("stone_spike",
            id -> EntityType.Builder.<SpikeEntity>of(SpikeEntity::new, MobCategory.MISC).sized(0.6F, 1.6F).noSave().clientTrackingRange(8).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<QuakeEntity>> QUAKE = DragonElements.ENTITIES.register("quake",
            id -> EntityType.Builder.<QuakeEntity>of(QuakeEntity::new, MobCategory.MISC).sized(1, 1).noSave().clientTrackingRange(8).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<StructureType<?>, StructureType<EarthCaveStructure>> CAVE = DragonElements.STRUCTURES.register("earth_dragon_cave", () -> () -> EarthCaveStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CAVE_PIECE = DragonElements.PIECES.register("earth_dragon_cave", () -> EarthCaveStructure.CavePiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<EarthRoostStructure>> ROOST = DragonElements.STRUCTURES.register("earth_dragon_roost", () -> () -> EarthRoostStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ROOST_PIECE = DragonElements.PIECES.register("earth_dragon_roost", () -> EarthRoostStructure.Piece::new);

    public static final ElementSet SET = new ElementSet("earth", "stone_lily", "petrified", List.of(
            new ElementSet.Color("terracotta", ChatFormatting.GOLD), new ElementSet.Color("granite", ChatFormatting.GRAY),
            new ElementSet.Color("geode", ChatFormatting.DARK_PURPLE), new ElementSet.Color("malachite", ChatFormatting.DARK_AQUA)), false,
            level -> EarthElement.DRAGON.get().create(level, EntitySpawnReason.BREEDING), DRAGON,
            new QuakeAbility(true, 120, 3F, 3.5F), new QuakeAbility(false, 200, 6F, 5F));

    private EarthElement() {
    }

    public static void init() {
        SpartanFire.TRAITS.register("earth_bonus", () -> new ElementBonusTrait(DragonElement.EARTH));
        SpartanFire.TRAITS.register("quake_1", () -> new QuakeTrait(120, 3F, 3.5F).setLevel(1));
        SpartanFire.TRAITS.register("quake_2", () -> new QuakeTrait(200, 6F, 5F).setLevel(2));
        DragonBreath.register(SET.type, new EarthBreath());
        DragonEggEntity.register(SET.type, (egg, level, pos, hatched) -> {
            boolean valid = level.getBlockState(pos.below()).is(NEST) || level.getBlockState(pos).is(NEST);
            if (valid) egg.setDragonAge(egg.getDragonAge() + 1);
            if (hatched) level.playLocalSound(egg.getX(), egg.getY(), egg.getZ(), sound(SoundEvents.DRIPSTONE_BLOCK), egg.getSoundSource(), 2.5F, 0.8F, false);
            return valid;
        });
    }

    public static DamageSource damage(Entity cause) {
        return new IafDamageTypes.CustomEntityDamageSource(cause.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE), cause);
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(DRAGON.get(), FireDragonEntity.bakeAttributes().build());
    }

    @SubscribeEvent
    public static void moreAttributes(EntityAttributeModificationEvent event) {
        event.add(DRAGON.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);
    }

    /** Water and roots go in through the cracks. */
    @SubscribeEvent
    public static void fracturedDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!target.hasEffect(FRACTURED)) return;
        DragonElement element = DragonElement.of(event.getSource());
        if (element == DragonElement.WATER || element == DragonElement.PLANT) event.setAmount(event.getAmount() * 1.25F);
    }

    /** The sound of a block of stone when it breaks. */
    static SoundEvent sound(BlockSoundCollection<Optional<Holder<SoundEvent>>> block) {
        return block.breakSound().map(Holder::value).orElse(SoundEvents.MACE_SMASH_GROUND);
    }

    static void spike(ServerLevel level, @Nullable LivingEntity owner, @Nullable LivingEntity spared, double x, double y, double z, float size, int delay, float damage, int hold) {
        GroundBurstEntity.grow(SPIKE.get(), level, owner, spared, x, y, z, size, delay, damage, hold);
    }

    /** Throws somebody into the air, less if it is hard to push. */
    static void lift(LivingEntity target, double speed) {
        double left = speed * (1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (left <= 0.01) return;
        target.setDeltaMovement(target.getDeltaMovement().x, Math.max(target.getDeltaMovement().y, left), target.getDeltaMovement().z);
        target.syncVelocity = true;
    }
}
