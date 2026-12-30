package dragonelements.water;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonEggEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonBreath;
import com.iafenvoy.iceandfire.registry.IafAttributes;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import com.iafenvoy.iceandfire.registry.IafEntities;
import dragonelements.DragonElements;
import dragonelements.ElementSet;
import krelox.spartanfire.SpartanFire;
import krelox.spartanfire.trait.ElementBonusTrait;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/** Water: beats fire and earth, loses to ice and lightning. */
@EventBusSubscriber(modid = DragonElements.ID)
public final class WaterElement {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, DragonElements.id("dragon_water"));

    public static final DeferredHolder<MobEffect, SoakedEffect> SOAKED = DragonElements.EFFECTS.register("soaked", SoakedEffect::new);
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, WaterParticleType> PARTICLE = DragonElements.PARTICLES.register("dragon_water", () -> new WaterParticleType(1));
    public static final DeferredHolder<EntityType<?>, EntityType<WaterDragonEntity>> DRAGON = IafEntities.REGISTRY.register("water_dragon",
            id -> EntityType.Builder.<WaterDragonEntity>of(WaterDragonEntity::new, MobCategory.CREATURE).sized(0.78F, 1.2F).clientTrackingRange(256).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<WaterChargeEntity>> CHARGE = DragonElements.ENTITIES.register("water_dragon_charge",
            id -> EntityType.Builder.<WaterChargeEntity>of(WaterChargeEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<StructureType<?>, StructureType<WaterCaveStructure>> CAVE = DragonElements.STRUCTURES.register("water_dragon_cave", () -> () -> WaterCaveStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CAVE_PIECE = DragonElements.PIECES.register("water_dragon_cave", () -> WaterCaveStructure.CavePiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<WaterRoostStructure>> ROOST = DragonElements.STRUCTURES.register("water_dragon_roost", () -> () -> WaterRoostStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ROOST_PIECE = DragonElements.PIECES.register("water_dragon_roost", () -> WaterRoostStructure.Piece::new);

    public static final ElementSet SET = new ElementSet("water", "tide_lily", "soaked", List.of(
            new ElementSet.Color("abyssal", ChatFormatting.DARK_BLUE), new ElementSet.Color("turquoise", ChatFormatting.DARK_AQUA),
            new ElementSet.Color("coral", ChatFormatting.RED), new ElementSet.Color("pearl", ChatFormatting.WHITE)), true,
            level -> WaterElement.DRAGON.get().create(level, EntitySpawnReason.BREEDING), DRAGON,
            new TideAbility(true, 120, 3F, 3.5), new TideAbility(false, 200, 6F, 5));

    private WaterElement() {
    }

    public static void init() {
        SpartanFire.TRAITS.register("water_bonus", () -> new ElementBonusTrait(DragonElement.WATER));
        SpartanFire.TRAITS.register("tide_1", () -> new TideTrait(120, 3F, 3.5).setLevel(1));
        SpartanFire.TRAITS.register("tide_2", () -> new TideTrait(200, 6F, 5).setLevel(2));
        DragonBreath.register(SET.type, new WaterBreath());
        DragonEggEntity.register(SET.type, (egg, level, pos, hatched) -> {
            boolean valid = level.getFluidState(pos).is(FluidTags.WATER);
            if (valid) egg.setDragonAge(egg.getDragonAge() + 1);
            if (hatched) level.playLocalSound(egg.getX(), egg.getY(), egg.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, egg.getSoundSource(), 2.5F, 0.8F, false);
            return valid;
        });
    }

    public static DamageSource damage(Entity cause) {
        return new IafDamageTypes.CustomEntityDamageSource(cause.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE), cause);
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(DRAGON.get(), IceDragonEntity.bakeAttributes().build());
    }

    @SubscribeEvent
    public static void moreAttributes(EntityAttributeModificationEvent event) {
        event.add(DRAGON.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);
    }

    /** Whoever is soaked suffers more from ice and lightning. */
    @SubscribeEvent
    public static void soakedDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!target.hasEffect(SOAKED)) return;
        DragonElement element = DragonElement.of(event.getSource());
        if (element == DragonElement.ICE || element == DragonElement.LIGHTNING) event.setAmount(event.getAmount() * 1.25F);
    }
}
