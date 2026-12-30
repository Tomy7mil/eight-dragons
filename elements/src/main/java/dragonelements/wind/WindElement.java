package dragonelements.wind;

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
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Wind: beats fire and ice, loses to lightning and earth. */
@EventBusSubscriber(modid = DragonElements.ID)
public final class WindElement {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, DragonElements.id("dragon_wind"));
    /** the egg hatches on top of these, under the open sky */
    public static final TagKey<Block> NEST = TagKey.create(Registries.BLOCK, DragonElements.id("wind_dragon_nest"));

    public static final DeferredHolder<MobEffect, AdriftEffect> ADRIFT = DragonElements.EFFECTS.register("adrift", AdriftEffect::new);
    public static final DeferredHolder<ParticleType<?>, GustParticleType> PARTICLE = DragonElements.PARTICLES.register("dragon_gust", () -> new GustParticleType(1));
    public static final DeferredHolder<EntityType<?>, EntityType<WindDragonEntity>> DRAGON = IafEntities.REGISTRY.register("wind_dragon",
            id -> EntityType.Builder.<WindDragonEntity>of(WindDragonEntity::new, MobCategory.CREATURE).sized(0.78F, 1.2F).clientTrackingRange(256).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<WindChargeEntity>> CHARGE = DragonElements.ENTITIES.register("wind_dragon_charge",
            id -> EntityType.Builder.<WindChargeEntity>of(WindChargeEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<TornadoEntity>> TORNADO = DragonElements.ENTITIES.register("tornado",
            id -> EntityType.Builder.<TornadoEntity>of(TornadoEntity::new, MobCategory.MISC).sized(1, 2).noSave().clientTrackingRange(10).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<StructureType<?>, StructureType<WindCaveStructure>> CAVE = DragonElements.STRUCTURES.register("wind_dragon_cave", () -> () -> WindCaveStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CAVE_PIECE = DragonElements.PIECES.register("wind_dragon_cave", () -> WindCaveStructure.CavePiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<WindRoostStructure>> ROOST = DragonElements.STRUCTURES.register("wind_dragon_roost", () -> () -> WindRoostStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ROOST_PIECE = DragonElements.PIECES.register("wind_dragon_roost", () -> WindRoostStructure.Piece::new);

    public static final ElementSet SET = new ElementSet("wind", "breeze_lily", "windswept", List.of(
            new ElementSet.Color("cirrus", ChatFormatting.WHITE), new ElementSet.Color("dusk", ChatFormatting.LIGHT_PURPLE),
            new ElementSet.Color("zephyr", ChatFormatting.GREEN), new ElementSet.Color("tempest", ChatFormatting.DARK_GRAY)), false,
            level -> WindElement.DRAGON.get().create(level, EntitySpawnReason.BREEDING), DRAGON,
            new GaleAbility(true, 100, 1.5F, 2.4F), new GaleAbility(false, 160, 2.5F, 3.4F));

    private WindElement() {
    }

    public static void init() {
        SpartanFire.TRAITS.register("wind_bonus", () -> new ElementBonusTrait(DragonElement.WIND));
        SpartanFire.TRAITS.register("gale_1", () -> new GaleTrait(100, 1.5F, 2.4F).setLevel(1));
        SpartanFire.TRAITS.register("gale_2", () -> new GaleTrait(160, 2.5F, 3.4F).setLevel(2));
        DragonBreath.register(SET.type, new WindBreath());
        DragonEggEntity.register(SET.type, (egg, level, pos, hatched) -> {
            boolean valid = (level.getBlockState(pos.below()).is(NEST) || level.getBlockState(pos).is(NEST)) && level.canSeeSky(pos.above());
            if (valid) egg.setDragonAge(egg.getDragonAge() + 1);
            if (hatched) level.playLocalSound(egg.getX(), egg.getY(), egg.getZ(), SoundEvents.WIND_CHARGE_BURST.value(), egg.getSoundSource(), 2.5F, 1.3F, false);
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

    /** Nobody can take cover in the air: rocks and lightning hit harder. */
    @SubscribeEvent
    public static void adriftDamage(LivingIncomingDamageEvent event) {
        if (!event.getEntity().hasEffect(ADRIFT)) return;
        DragonElement element = DragonElement.of(event.getSource());
        if (element == DragonElement.LIGHTNING || element == DragonElement.EARTH) event.setAmount(event.getAmount() * 1.25F);
    }

    /** Pushes somebody, less if it is hard to push. */
    static void blow(LivingEntity target, Vec3 speed) {
        double left = 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (left <= 0.01) return;
        target.setDeltaMovement(target.getDeltaMovement().scale(0.4).add(speed.scale(left)));
        target.resetFallDistance();
        target.syncVelocity = true;
    }

    static TornadoEntity tornado(ServerLevel level, @Nullable LivingEntity owner, @Nullable LivingEntity target, Vec3 at, float size, float damage, int life) {
        TornadoEntity tornado = TORNADO.get().create(level, EntitySpawnReason.TRIGGERED);
        if (tornado == null) return null;
        tornado.start(owner, target, at, size, damage, life);
        level.addFreshEntity(tornado);
        return tornado;
    }
}
