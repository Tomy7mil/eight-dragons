package dragonelements.arcane;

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
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Arcane: pure magic. It beats no other element and none beats it; its own strength is that it gets through enchantments, and that it feeds
 * the mages. Nobody finds these dragons in the wild: their eggs come from the dragon of the End (see {@link EndGift}).
 */
@EventBusSubscriber(modid = DragonElements.ID)
public final class ArcaneElement {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, DragonElements.id("dragon_arcane"));
    /** the egg hatches on these, or among {@link #NEEDED} crystals */
    public static final TagKey<Block> NEST = TagKey.create(Registries.BLOCK, DragonElements.id("arcane_dragon_nest")), CRYSTALS = TagKey.create(Registries.BLOCK, DragonElements.id("arcane_dragon_crystals"));
    private static final int NEEDED = 4;
    /** how much of the enchantments of the armour still works against this magic, and how much more spells hurt whoever has the wards broken */
    private static final float WARDS_LEFT = 0.5F, SPELLS = 1.15F;

    public static final DeferredHolder<MobEffect, UnwardedEffect> UNWARDED = DragonElements.EFFECTS.register("unwarded", UnwardedEffect::new);
    public static final DeferredHolder<ParticleType<?>, StarParticleType> PARTICLE = DragonElements.PARTICLES.register("dragon_star", () -> new StarParticleType(1));
    public static final DeferredHolder<EntityType<?>, EntityType<ArcaneDragonEntity>> DRAGON = IafEntities.REGISTRY.register("arcane_dragon",
            id -> EntityType.Builder.<ArcaneDragonEntity>of(ArcaneDragonEntity::new, MobCategory.CREATURE).sized(0.78F, 1.2F).clientTrackingRange(256).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<ArcaneChargeEntity>> CHARGE = DragonElements.ENTITIES.register("arcane_dragon_charge",
            id -> EntityType.Builder.<ArcaneChargeEntity>of(ArcaneChargeEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<SingularityEntity>> SINGULARITY = DragonElements.ENTITIES.register("singularity",
            id -> EntityType.Builder.<SingularityEntity>of(SingularityEntity::new, MobCategory.MISC).sized(1, 1).noSave().fireImmune().clientTrackingRange(10).updateInterval(4).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<ArcaneStarEntity>> STAR = DragonElements.ENTITIES.register("arcane_star",
            id -> EntityType.Builder.<ArcaneStarEntity>of(ArcaneStarEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).noSave().fireImmune().clientTrackingRange(8).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final SoundEvent BEAM = sound("beam"), OPEN = sound("open"), BURST = sound("burst"), CHIME = sound("chime");

    public static final ElementSet SET = new ElementSet("arcane", "star_lily", "starlit", StarLilyBlock::new, List.of(
            new ElementSet.Color("midnight", ChatFormatting.DARK_PURPLE), new ElementSet.Color("starlight", ChatFormatting.WHITE),
            new ElementSet.Color("astral", ChatFormatting.AQUA), new ElementSet.Color("nebula", ChatFormatting.LIGHT_PURPLE)), false,
            level -> ArcaneElement.DRAGON.get().create(level, EntitySpawnReason.BREEDING), DRAGON,
            new SingularityAbility(true, 100, 5, 2.6F, 4), new SingularityAbility(false, 160, 9, 3.6F, 7));

    private ArcaneElement() {
    }

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(DragonElements.id("arcane." + name));
    }

    public static void init() {
        SpartanFire.TRAITS.register("arcane_bonus", () -> new ElementBonusTrait(DragonElement.ARCANE));
        SpartanFire.TRAITS.register("singularity_1", () -> new SingularityTrait(100, 5, 2.6F, 4).setLevel(1));
        SpartanFire.TRAITS.register("singularity_2", () -> new SingularityTrait(160, 9, 3.6F, 7).setLevel(2));
        DragonBreath.register(SET.type, new ArcaneBreath());
        DragonEggEntity.register(SET.type, (egg, level, pos, hatched) -> {
            boolean valid = nest(level, pos);
            if (valid) egg.setDragonAge(egg.getDragonAge() + 1);
            if (valid && level instanceof ServerLevel server && egg.tickCount % 12 == 0) {
                double a = egg.tickCount * 0.2;
                server.sendParticles(new StarParticleType(0.5F), egg.getX() + Math.cos(a) * 0.6, egg.getY() + 0.2, egg.getZ() + Math.sin(a) * 0.6, 0, 0, 1, 0, 0.05);
            }
            if (hatched && level instanceof ServerLevel server) {
                server.sendParticles(new StarParticleType(1), egg.getX(), egg.getY() + 0.5, egg.getZ(), 40, 0.4, 0.4, 0.4, 0.12);
                server.playSound(null, pos, CHIME, egg.getSoundSource(), 1.5F, 0.8F);
            }
            return valid;
        });
    }

    private static boolean nest(Level level, BlockPos pos) {
        if (level.getBlockState(pos).is(NEST) || level.getBlockState(pos.below()).is(NEST)) return true;
        int crystals = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) if (level.getBlockState(at).is(CRYSTALS) && ++crystals >= NEEDED) return true;
        return false;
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

    /** Arcane dragons get through half of the enchantments; so does every spell against somebody with the wards broken. */
    @SubscribeEvent
    public static void brokenWards(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        boolean broken = event.getEntity().hasEffect(UNWARDED), spell = source.is(DamageTypeTags.WITCH_RESISTANT_TO);
        if (broken && spell) event.setAmount(event.getAmount() * SPELLS);
        if (source.is(DAMAGE) || broken && (spell || DragonElement.of(source) == DragonElement.ARCANE))
            event.addReductionModifier(DamageContainer.Reduction.ENCHANTMENTS, (container, reduction) -> reduction * WARDS_LEFT);
    }

    /** @return the new singularity, or null if there is no room in the world for it */
    @Nullable
    static SingularityEntity singularity(ServerLevel level, @Nullable LivingEntity owner, Vec3 at, float size, float damage, int life) {
        SingularityEntity hole = SINGULARITY.get().create(level, EntitySpawnReason.TRIGGERED);
        if (hole == null) return null;
        hole.start(owner, at, size, damage, life);
        level.addFreshEntity(hole);
        return hole;
    }
}
