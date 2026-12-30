package dragonelements.plant;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonEggEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonBreath;
import com.iafenvoy.iceandfire.registry.IafAttributes;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import com.iafenvoy.iceandfire.registry.IafEntities;
import dragonelements.DragonElements;
import dragonelements.ElementSet;
import krelox.spartanfire.SpartanFire;
import krelox.spartanfire.trait.ElementBonusTrait;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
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

import java.util.List;
import java.util.Optional;

/** Plant: beats earth and lightning, loses to fire and ice. */
@EventBusSubscriber(modid = DragonElements.ID)
public final class PlantElement {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, DragonElements.id("dragon_plant"));
    /** the egg hatches on top of these */
    public static final TagKey<Block> NEST = TagKey.create(Registries.BLOCK, DragonElements.id("plant_dragon_nest"));

    public static final DeferredHolder<MobEffect, RootedEffect> ROOTED = DragonElements.EFFECTS.register("rooted", RootedEffect::new);
    public static final DeferredHolder<ParticleType<?>, LeafParticleType> PARTICLE = DragonElements.PARTICLES.register("dragon_leaf", () -> new LeafParticleType(1));
    public static final DeferredHolder<EntityType<?>, EntityType<PlantDragonEntity>> DRAGON = IafEntities.REGISTRY.register("plant_dragon",
            id -> EntityType.Builder.<PlantDragonEntity>of(PlantDragonEntity::new, MobCategory.CREATURE).sized(0.78F, 1.2F).clientTrackingRange(256).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<PlantChargeEntity>> CHARGE = DragonElements.ENTITIES.register("plant_dragon_charge",
            id -> EntityType.Builder.<PlantChargeEntity>of(PlantChargeEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<BrambleEntity>> BRAMBLE = DragonElements.ENTITIES.register("bramble",
            id -> EntityType.Builder.<BrambleEntity>of(BrambleEntity::new, MobCategory.MISC).sized(0.6F, 1.6F).noSave().clientTrackingRange(8).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<StructureType<?>, StructureType<PlantCaveStructure>> CAVE = DragonElements.STRUCTURES.register("plant_dragon_cave", () -> () -> PlantCaveStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CAVE_PIECE = DragonElements.PIECES.register("plant_dragon_cave", () -> PlantCaveStructure.CavePiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<PlantRoostStructure>> ROOST = DragonElements.STRUCTURES.register("plant_dragon_roost", () -> () -> PlantRoostStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ROOST_PIECE = DragonElements.PIECES.register("plant_dragon_roost", () -> PlantRoostStructure.Piece::new);

    public static final ElementSet SET = new ElementSet("plant", "bramble_lily", "overgrown", List.of(
            new ElementSet.Color("verdant", ChatFormatting.DARK_GREEN), new ElementSet.Color("blossom", ChatFormatting.LIGHT_PURPLE),
            new ElementSet.Color("autumn", ChatFormatting.GOLD), new ElementSet.Color("fungal", ChatFormatting.DARK_PURPLE)), false,
            level -> PlantElement.DRAGON.get().create(level, EntitySpawnReason.BREEDING), DRAGON,
            new BrambleAbility(true, 60, 3F, 3, 1F), new BrambleAbility(false, 100, 6F, 5, 2F));

    private PlantElement() {
    }

    public static void init() {
        SpartanFire.TRAITS.register("plant_bonus", () -> new ElementBonusTrait(DragonElement.PLANT));
        SpartanFire.TRAITS.register("bramble_1", () -> new BrambleTrait(60, 3F, 3, 1F).setLevel(1));
        SpartanFire.TRAITS.register("bramble_2", () -> new BrambleTrait(100, 6F, 5, 2F).setLevel(2));
        DragonBreath.register(SET.type, new PlantBreath());
        DragonEggEntity.register(SET.type, (egg, level, pos, hatched) -> {
            boolean valid = level.getBlockState(pos.below()).is(NEST) || level.getBlockState(pos).is(NEST);
            if (valid) egg.setDragonAge(egg.getDragonAge() + 1);
            if (hatched) level.playLocalSound(egg.getX(), egg.getY(), egg.getZ(), sound(SoundEvents.AZALEA_LEAVES), egg.getSoundSource(), 2.5F, 0.8F, false);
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

    /** Whoever is held by roots burns and freezes better. */
    @SubscribeEvent
    public static void rootedDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!target.hasEffect(ROOTED)) return;
        DragonElement element = DragonElement.of(event.getSource());
        if (element == DragonElement.FIRE || element == DragonElement.ICE) event.setAmount(event.getAmount() * 1.25F);
    }

    /** The sound of a block of plants when it breaks. */
    static SoundEvent sound(BlockSoundCollection<Optional<Holder<SoundEvent>>> block) {
        return block.breakSound().map(Holder::value).orElse(SoundEvents.CAVE_VINES_PICK_BERRIES);
    }
}
