package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.data.SeaSerpentType;
import com.iafenvoy.iceandfire.data.TrollType;
import com.iafenvoy.iceandfire.particle.*;
import com.iafenvoy.iceandfire.particle.breath.BreathMote;
import com.iafenvoy.iceandfire.particle.breath.BreathStreams;
import com.iafenvoy.iceandfire.render.block.*;
import com.iafenvoy.iceandfire.render.entity.*;
import com.iafenvoy.iceandfire.render.item.*;
import com.iafenvoy.iceandfire.render.item.armor.BasicArmorRenderer;
import com.iafenvoy.iceandfire.render.item.armor.ScaleArmorRenderer;
import com.iafenvoy.iceandfire.render.model.animator.FireDragonTabulaModelAnimator;
import com.iafenvoy.iceandfire.render.model.animator.IceDragonTabulaModelAnimator;
import com.iafenvoy.iceandfire.render.model.animator.LightningTabulaDragonAnimator;
import com.iafenvoy.iceandfire.render.model.armor.*;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import com.iafenvoy.uranus.client.render.DynamicItemRenderer;
import com.iafenvoy.uranus.client.render.armor.IArmorRendererBase;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/**
 * Client-only. Since 26.4 entity/block entity renderers and particle providers are client registries
 * (ClientRegistries.ENTITY_RENDERER / BLOCK_ENTITY_RENDERER / PARTICLE_PROVIDER) instead of registration events.
 */
public final class IafRenderers {
    public static final DependentDeferredRegister.EntityRenderers ENTITY_RENDERERS = DependentDeferredRegister.createEntityRenderers(IceAndFire.MOD_ID);
    public static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS = DependentDeferredRegister.createBlockEntityRenderers(IceAndFire.MOD_ID);
    public static final DependentDeferredRegister.ParticleProviders PARTICLE_PROVIDERS = DependentDeferredRegister.createParticleProviders(IceAndFire.MOD_ID);

    // Uranus prefixes every Tabula model lookup with models/tabula/.
    public static final Identifier FIRE_DRAGON = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "firedragon/firedragon_ground");
    public static final Identifier ICE_DRAGON = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "icedragon/icedragon_ground");
    public static final Identifier LIGHTNING_DRAGON = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "lightningdragon/lightningdragon_ground");
    public static final Identifier SEA_SERPENT = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "seaserpent/seaserpent_base");

    public static void register(IEventBus bus) {
        registerEntityRenderers();
        registerBlockEntityRenderers();
        registerParticleRenderers();
        ENTITY_RENDERERS.register(bus);
        BLOCK_ENTITY_RENDERERS.register(bus);
        PARTICLE_PROVIDERS.register(bus);
    }

    private static void registerEntityRenderers() {
        ENTITY_RENDERERS.registerRenderer(IafEntities.FIRE_DRAGON, x -> new DragonBaseEntityRenderer<>(x, () -> TabulaModelHandlerHelper.getModel(FIRE_DRAGON, new MemorizeSupplier<>(FireDragonTabulaModelAnimator::new))));
        ENTITY_RENDERERS.registerRenderer(IafEntities.ICE_DRAGON, manager -> new DragonBaseEntityRenderer<>(manager, () -> TabulaModelHandlerHelper.getModel(ICE_DRAGON, new MemorizeSupplier<>(IceDragonTabulaModelAnimator::new))));
        ENTITY_RENDERERS.registerRenderer(IafEntities.LIGHTNING_DRAGON, manager -> new LightningDragonEntityRenderer(manager, () -> TabulaModelHandlerHelper.getModel(LIGHTNING_DRAGON, new MemorizeSupplier<>(LightningTabulaDragonAnimator::new))));
        ENTITY_RENDERERS.registerRenderer(IafEntities.DRAGON_EGG, DragonEggEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DRAGON_ARROW, DragonArrowEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DRAGON_SKULL, DragonSkullEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.FIRE_DRAGON_CHARGE, manager -> new ChargeEntityRenderer<>(manager, BreathStreams.Kind.FIRE));
        ENTITY_RENDERERS.registerRenderer(IafEntities.ICE_DRAGON_CHARGE, manager -> new ChargeEntityRenderer<>(manager, BreathStreams.Kind.ICE));
        ENTITY_RENDERERS.registerRenderer(IafEntities.LIGHTNING_DRAGON_CHARGE, manager -> new ChargeEntityRenderer<>(manager, BreathStreams.Kind.STORM));
        ENTITY_RENDERERS.registerRenderer(IafEntities.HIPPOGRYPH_EGG, ThrownItemRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.HIPPOGRYPH, HippogryphEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.STONE_STATUE, StoneStatueEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.GORGON, GorgonEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.PIXIE, PixieEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.CYCLOPS, CyclopsEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.SIREN, SirenEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.HIPPOCAMPUS, HippocampusEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DEATH_WORM, DeathWormEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DEATH_WORM_EGG, ThrownItemRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.COCKATRICE, CockatriceEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.COCKATRICE_EGG, ThrownItemRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.STYMPHALIAN_BIRD, StymphalianBirdEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.STYMPHALIAN_FEATHER, StymphalianFeatherEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.STYMPHALIAN_ARROW, StymphalianArrowEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.TROLL, TrollEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.AMPHITHERE, AmphithereEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.AMPHITHERE_ARROW, AmphithereArrowEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.SEA_SERPENT, SeaSerpentEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.SEA_SERPENT_BUBBLES, NothingEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.SEA_SERPENT_ARROW, SeaSerpentArrowEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.CHAIN_TIE, ChainTieEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.PIXIE_CHARGE, NothingEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.TIDE_TRIDENT, TideTridentEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.MOB_SKULL, MobSkullEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DREAD_SCUTTLER, DreadScuttlerEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DREAD_GHOUL, DreadGhoulEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DREAD_BEAST, DreadBeastEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DREAD_THRALL, DreadThrallEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DREAD_LICH, DreadLichEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DREAD_LICH_SKULL, DreadLichSkullEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DREAD_KNIGHT, DreadKnightEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.DREAD_HORSE, DreadHorseEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.HYDRA, HydraEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.HYDRA_BREATH, NothingEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.HYDRA_ARROW, HydraArrowEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.GHOST, GhostEntityRenderer::new);
        ENTITY_RENDERERS.registerRenderer(IafEntities.GHOST_SWORD, GhostSwordEntityRenderer::new);
    }

    private static void registerBlockEntityRenderers() {
        BLOCK_ENTITY_RENDERERS.registerRenderer(IafBlockEntities.PODIUM, PodiumBlockEntityRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(IafBlockEntities.IAF_LECTERN, LecternBlockEntityRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(IafBlockEntities.EGG_IN_ICE, EggInIceBlockEntityRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(IafBlockEntities.PIXIE_HOUSE, PixieHouseBlockEntityRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(IafBlockEntities.PIXIE_JAR, JarBlockEntityRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(IafBlockEntities.DREAD_SPAWNER, DreadSpawnerBlockEntityRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(IafBlockEntities.GHOST_CHEST, ChestRenderer::new);
    }

    private static void registerParticleRenderers() {
        PARTICLE_PROVIDERS.registerSpriteRegistration(IafParticles.BLOOD, BloodParticle::factory);
        PARTICLE_PROVIDERS.registerSpriteRegistration(IafParticles.DRAGON_FLAME, DragonFlameParticle::factory);
        PARTICLE_PROVIDERS.registerSpriteRegistration(IafParticles.DRAGON_FROST, DragonFrostParticle::factory);
        PARTICLE_PROVIDERS.registerSpriteRegistration(IafParticles.BREATH, BreathMote::factory);
        PARTICLE_PROVIDERS.registerSpriteRegistration(IafParticles.DREAD_TORCH, DreadTorchParticle::factory);
        PARTICLE_PROVIDERS.registerProvider(IafParticles.GHOST_APPEARANCE, () -> GhostAppearanceParticle.factory());
        PARTICLE_PROVIDERS.registerSpriteRegistration(IafParticles.HYDRA_BREATH, HydraBreathParticle::factory);
        PARTICLE_PROVIDERS.registerSpriteRegistration(IafParticles.PIXIE_DUST, PixieDustParticle::factory);
        PARTICLE_PROVIDERS.registerSpriteRegistration(IafParticles.SERPENT_BUBBLE, SerpentBubbleParticle::factory);
        PARTICLE_PROVIDERS.registerSpriteRegistration(IafParticles.SIREN_MUSIC, SirenMusicParticle::factory);
    }

    public static void registerArmorRenderers() {
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> DeathWormArmorModel.createMesh(ArmorMeshParts.deformation(inner), 0.0F)), IafItems.DEATHWORM_WHITE_HELMET.get(), IafItems.DEATHWORM_WHITE_CHESTPLATE.get(), IafItems.DEATHWORM_WHITE_LEGGINGS.get(), IafItems.DEATHWORM_WHITE_BOOTS.get());
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> DeathWormArmorModel.createMesh(ArmorMeshParts.deformation(inner), 0.0F)), IafItems.DEATHWORM_YELLOW_HELMET.get(), IafItems.DEATHWORM_YELLOW_CHESTPLATE.get(), IafItems.DEATHWORM_YELLOW_LEGGINGS.get(), IafItems.DEATHWORM_YELLOW_BOOTS.get());
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> DeathWormArmorModel.createMesh(ArmorMeshParts.deformation(inner), 0.0F)), IafItems.DEATHWORM_RED_HELMET.get(), IafItems.DEATHWORM_RED_CHESTPLATE.get(), IafItems.DEATHWORM_RED_LEGGINGS.get(), IafItems.DEATHWORM_RED_BOOTS.get());
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> DragonSteelFireArmorModel.createMesh(ArmorMeshParts.deformation(inner), 0.0F, inner)), IafItems.DRAGONSTEEL_FIRE_HELMET.get(), IafItems.DRAGONSTEEL_FIRE_CHESTPLATE.get(), IafItems.DRAGONSTEEL_FIRE_LEGGINGS.get(), IafItems.DRAGONSTEEL_FIRE_BOOTS.get());
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> DragonSteelIceArmorModel.createMesh(ArmorMeshParts.deformation(inner), 0.0F, inner)), IafItems.DRAGONSTEEL_ICE_HELMET.get(), IafItems.DRAGONSTEEL_ICE_CHESTPLATE.get(), IafItems.DRAGONSTEEL_ICE_LEGGINGS.get(), IafItems.DRAGONSTEEL_ICE_BOOTS.get());
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> DragonSteelLightningArmorModel.createMesh(ArmorMeshParts.deformation(inner), 0.0F, inner)), IafItems.DRAGONSTEEL_LIGHTNING_HELMET.get(), IafItems.DRAGONSTEEL_LIGHTNING_CHESTPLATE.get(), IafItems.DRAGONSTEEL_LIGHTNING_LEGGINGS.get(), IafItems.DRAGONSTEEL_LIGHTNING_BOOTS.get());
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> SilverArmorModel.createMesh(ArmorMeshParts.deformation(inner), 0.0F)), IafItems.SILVER_HELMET.get(), IafItems.SILVER_CHESTPLATE.get(), IafItems.SILVER_LEGGINGS.get(), IafItems.SILVER_BOOTS.get());
        for (DragonColor armor : IafRegistries.DRAGON_COLOR)
            IArmorRendererBase.register(new ScaleArmorRenderer(), armor.helmet.get(), armor.chestplate.get(), armor.leggings.get(), armor.boots.get());
        for (SeaSerpentType seaSerpent : IafRegistries.SEA_SERPENT_TYPE)
            IArmorRendererBase.register(new BasicArmorRenderer(inner -> SeaSerpentArmorModel.createMesh(ArmorMeshParts.deformation(inner), 0.0F)), seaSerpent.helmet.get(), seaSerpent.chestplate.get(), seaSerpent.leggings.get(), seaSerpent.boots.get());
        for (TrollType troll : IafRegistries.TROLL_TYPE)
            IArmorRendererBase.register(new BasicArmorRenderer(inner -> TrollArmorModel.createMesh(ArmorMeshParts.deformation(inner), 0.0F)), troll.helmet.get(), troll.chestplate.get(), troll.leggings.get(), troll.boots.get());
    }

    public static void registerItemRenderers() {
        DynamicItemRenderer.RENDERERS.put(IafItems.DEATHWORM_GAUNTLET_RED.get(), new DeathwormGauntletRenderer());
        DynamicItemRenderer.RENDERERS.put(IafItems.DEATHWORM_GAUNTLET_YELLOW.get(), new DeathwormGauntletRenderer());
        DynamicItemRenderer.RENDERERS.put(IafItems.DEATHWORM_GAUNTLET_WHITE.get(), new DeathwormGauntletRenderer());
        DynamicItemRenderer.RENDERERS.put(IafItems.GORGON_HEAD.get(), new GorgonHeadRenderer());
        DynamicItemRenderer.RENDERERS.put(IafItems.TIDE_TRIDENT.get(), new TideTridentItemRenderer());
        DynamicItemRenderer.RENDERERS.put(IafBlocks.PIXIE_HOUSE_BIRCH.get().asItem(), new MiscItemRenderer());
        DynamicItemRenderer.RENDERERS.put(IafBlocks.PIXIE_HOUSE_OAK.get().asItem(), new MiscItemRenderer());
        DynamicItemRenderer.RENDERERS.put(IafBlocks.PIXIE_HOUSE_DARK_OAK.get().asItem(), new MiscItemRenderer());
        DynamicItemRenderer.RENDERERS.put(IafBlocks.PIXIE_HOUSE_SPRUCE.get().asItem(), new MiscItemRenderer());
        DynamicItemRenderer.RENDERERS.put(IafBlocks.PIXIE_HOUSE_MUSHROOM_RED.get().asItem(), new MiscItemRenderer());
        DynamicItemRenderer.RENDERERS.put(IafBlocks.PIXIE_HOUSE_MUSHROOM_BROWN.get().asItem(), new MiscItemRenderer());
        for (TrollType.BuiltinWeapon weapon : TrollType.BuiltinWeapon.values())
            DynamicItemRenderer.RENDERERS.put(weapon.getItem(), new TrollWeaponRenderer());
    }


    public static void registerModelPredicates() {
        // Item predicates were replaced by data-driven item model properties in 26.1.2.
        // The corresponding item model JSONs are migrated separately; this hook remains for compatibility with the client bootstrap.
    }
}
