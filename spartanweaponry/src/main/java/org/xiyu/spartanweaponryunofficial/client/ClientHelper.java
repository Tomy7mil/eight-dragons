package org.xiyu.spartanweaponryunofficial.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.object.skull.PiglinHeadModel;
import net.minecraft.client.model.object.skull.SkullModel;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
// TODO: ItemProperties removed in 26.1 - item models are now data-driven
// import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.HudLayer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.xiyu.spartanweaponryunofficial.client.particle.DamageModifiedParticle;
import org.xiyu.spartanweaponryunofficial.init.ModParticles;
import org.xiyu.spartanweaponryunofficial.inventory.QuiverArrowMenu;
import org.xiyu.spartanweaponryunofficial.inventory.QuiverBoltMenu;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;
import org.xiyu.spartanweaponryunofficial.api.ModToolActions;
import org.xiyu.spartanweaponryunofficial.api.ModelOverrides;
import org.xiyu.spartanweaponryunofficial.api.WeaponTraits;
import org.xiyu.spartanweaponryunofficial.api.oil.OilEffect;
import org.xiyu.spartanweaponryunofficial.block.ExtendedSkullBlock;
import org.xiyu.spartanweaponryunofficial.capability.CuriosHelper;
import org.xiyu.spartanweaponryunofficial.client.color.OilTintSource;
import org.xiyu.spartanweaponryunofficial.client.gui.HudCrosshair;
import org.xiyu.spartanweaponryunofficial.client.gui.HudLoadState;
import org.xiyu.spartanweaponryunofficial.client.gui.HudOilUses;
import org.xiyu.spartanweaponryunofficial.client.gui.HudQuiverAmmo;
import org.xiyu.spartanweaponryunofficial.client.gui.container.QuiverArrowScreen;
import org.xiyu.spartanweaponryunofficial.client.gui.container.QuiverBoltScreen;
import org.xiyu.spartanweaponryunofficial.client.inventory.ClientOilCoatingTooltip;
import org.xiyu.spartanweaponryunofficial.client.inventory.ClientQuiverTooltip;
import org.xiyu.spartanweaponryunofficial.client.model.*;
import org.xiyu.spartanweaponryunofficial.client.renderer.entity.*;
import org.xiyu.spartanweaponryunofficial.init.ModBlockEntities;
import org.xiyu.spartanweaponryunofficial.init.ModEntities;
import org.xiyu.spartanweaponryunofficial.init.ModItems;
import org.xiyu.spartanweaponryunofficial.init.ModMenus;
import org.xiyu.spartanweaponryunofficial.inventory.tooltip.OilCoatingTooltip;
import org.xiyu.spartanweaponryunofficial.inventory.tooltip.QuiverTooltip;
import org.xiyu.spartanweaponryunofficial.item.*;
import org.xiyu.spartanweaponryunofficial.util.ItemStackDataHelper;
import org.xiyu.spartanweaponryunofficial.util.Log;
import org.xiyu.spartanweaponryunofficial.util.OilHelper;

@EventBusSubscriber(modid = ModSpartanWeaponry.ID, value = Dist.CLIENT)
public class ClientHelper {

    // Holds the last opened config screen instance for Discord button injection
    public static net.minecraft.client.gui.screens.Screen lastConfigScreen = null;

    /**
     * Registers the NeoForge ConfigurationScreen extension point (client-only).
     * Called from ModSpartanWeaponry constructor behind a dist check.
     */
    public static void registerConfigScreen(ModContainer modContainer) {
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, (container, parent) -> {
            ConfigurationScreen screen = new ConfigurationScreen(container, parent);
            lastConfigScreen = screen;
            return screen;
        });
    }

    // 26.4: HUD layers no longer receive a DeltaTracker, read it from the Minecraft instance instead
    public static final HudLayer LOAD_STATE = graphics -> HudLoadState.render(graphics, Minecraft.getInstance().getDeltaTracker());
    public static final HudLayer QUIVER_AMMO = graphics -> HudQuiverAmmo.render(graphics, Minecraft.getInstance().getDeltaTracker());
    public static final HudLayer OIL_USES = graphics -> HudOilUses.render(graphics, Minecraft.getInstance().getDeltaTracker());
    public static final HudLayer NEW_CROSSHAIR = graphics -> HudCrosshair.render(graphics, Minecraft.getInstance().getDeltaTracker());

    /**
     * 26.4: entity/block entity renderers, menu screens, particle providers and item tint source types are
     * client registries (ClientRegistries.*) filled through RegisterEvent instead of dedicated registration events.
     */
    @SubscribeEvent
    public static void registerClientRegistries(RegisterEvent ev) {
        ev.register(ClientRegistries.ITEM_TINT_SOURCE_TYPE, helper ->
                helper.register(Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "oil"), OilTintSource.MAP_CODEC));
        ev.register(ClientRegistries.ENTITY_RENDERER, ClientHelper::registerEntityRenders);
        ev.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper ->
                helper.register(ModBlockEntities.EXTENDED_SKULL_TYPE.getId(), (BlockEntityRendererProvider<net.minecraft.world.level.block.entity.SkullBlockEntity, net.minecraft.client.renderer.blockentity.state.SkullBlockRenderState>) SkullBlockRenderer::new));
        ev.register(ClientRegistries.MENU_SCREEN, helper -> {
            helper.register(ModMenus.QUIVER_ARROW.getId(), (MenuScreens.ScreenConstructor<QuiverArrowMenu, QuiverArrowScreen>) QuiverArrowScreen::new);
            helper.register(ModMenus.QUIVER_BOLT.getId(), (MenuScreens.ScreenConstructor<QuiverBoltMenu, QuiverBoltScreen>) QuiverBoltScreen::new);
        });
        ev.register(ClientRegistries.PARTICLE_PROVIDER, helper -> {
            registerSpriteParticle(helper, ModParticles.DAMAGE_BOOSTED, DamageModifiedParticle.DamageBoostedProvider::new);
            registerSpriteParticle(helper, ModParticles.DAMAGE_REDUCED, DamageModifiedParticle.DamageReducedProvider::new);
            registerSpriteParticle(helper, ModParticles.OIL_DAMAGE_BOOSTED, DamageModifiedParticle.OilDamageBoostedProvider::new);
        });
    }

    private static void registerSpriteParticle(RegisterEvent.RegisterHelper<ParticleProvider<?>> helper,
                                               DeferredHolder<ParticleType<?>, SimpleParticleType> holder,
                                               ParticleResources.SpriteParticleRegistration<SimpleParticleType> registration) {
        helper.register(holder.getId(), ParticleResources.instantiateSpriteParticleRegistration(holder.get(), registration));
    }

    private static <E extends Entity> void registerEntityRenderer(RegisterEvent.RegisterHelper<EntityRendererProvider<?>> helper,
                                                                  DeferredHolder<EntityType<?>, ? extends EntityType<? extends E>> holder,
                                                                  EntityRendererProvider<E> provider) {
        helper.register(holder.getId(), provider);
    }

    public static void registerCurioRenders() {
        if (CuriosHelper.LOADED) CurioRenderer.register();
    }

    /* TODO: ItemProperties removed in 26.1 - item models are now data-driven
    public static void registerMeleeWeaponPropertyOverrides(SwordBaseItem meleeWeapon) {
        ItemProperties.register(meleeWeapon, ModelOverrides.BLOCKING, (stack, world, living, value) ->
                meleeWeapon.canPerformAction(stack, ModToolActions.MELEE_BLOCK) && living != null && living.isUsingItem() && living.getUseItem() == stack ? 1.0f : 0.0f);
        Item weapon = meleeWeapon.getAsItem();
        ItemProperties.register(weapon, ModelOverrides.THROWING, (stack, world, living, value) ->
        {
            if (living == null || !meleeWeapon.hasWeaponTrait(WeaponTraits.THROWABLE.get()) || !stack.is(living.getUseItem().getItem()))
                return 0.0f;
            return living.getTicksUsingItem() > 0 ? 1.0f : 0.0f;
        });
    }

    public static void registerHeavyCrossbowPropertyOverrides(HeavyCrossbowItem crossbow) {
        ItemProperties.register(crossbow, ModelOverrides.PULL, (stack, world, living, value) ->
        {
            if (living != null //&& stack.getItem() == crossbow
            )
                return crossbow.isLoaded(stack) ? 0.0f : (float) (crossbow.getLoadingTicks(stack, living)) / crossbow.getFullLoadTicks(stack, world);
            return 0.0f;
        });
        ItemProperties.register(crossbow, ModelOverrides.PULLING, (stack, world, living, value) ->
                living != null && living.isUsingItem() && living.getUseItem() == stack ? 1.0f : 0.0f);
        ItemProperties.register(crossbow, ModelOverrides.CHARGED, (stack, world, living, value) ->
                crossbow.isLoaded(stack) ? 1.0f : 0.0f);
    }

    public static void registerLongbowPropertyOverrides(LongbowItem longbow) {
        ItemProperties.register(longbow, ModelOverrides.PULLING, (stack, world, living, value) ->
                living != null && living.isUsingItem() && living.getUseItem() == stack ? 1.0f : 0.0f);
        ItemProperties.register(longbow, ModelOverrides.PULL, (stack, world, shooter, value) ->
                shooter != null && shooter.getUseItem() == stack ? longbow.getNockProgress(stack, shooter) : 0.0f);
    }

    public static void registerThrowingWeaponPropertyOverrides(ThrowingWeaponItem throwingWeapon) {
//		Log.debug("Registering Throwing Weapon Property Overrides for item: \"" + throwingWeapon.getRegistryName().toString() + "\"");
        ItemProperties.register(throwingWeapon, ModelOverrides.THROWING, (stack, world, living, value) ->
        {
            if (living == null || !stack.is(living.getUseItem().getItem())) return 0.0f;
            return living.getTicksUsingItem() > 0 ? 1.0f : 0.0f;
        });
        ItemProperties.register(throwingWeapon, ModelOverrides.EMPTY, (stack, world, living, value) ->
        {
            Level level = world != null ? world : Minecraft.getInstance().level;
            return ItemStackDataHelper.getTag(stack).getInt(ThrowingWeaponItem.NBT_AMMO_USED) == throwingWeapon.getMaxAmmo(stack, level) ? 1 : 0;
        });
    }

    public static void registerQuiverPropertyOverrides(QuiverBaseItem quiver) {
        ItemProperties.register(quiver, ModelOverrides.ARROW, (stack, world, living, value) ->
                quiver.getAmmoCount(stack));
    }
    */
	
/*	public static void registerMeleeWeaponBlockingPropertyOverrides(Item meleeWeapon)
	{
		ItemProperties.register(meleeWeapon, Const.MODEL, (stack, world, living, value) ->
		{
			return GearData.getModelIndex(stack);
		});
		ItemProperties.register(meleeWeapon, Const.BROKEN_PROPERTY, (stack, world, living, value) ->
		{
			return GearHelper.isBroken(stack) ? 0 : 1;
		});
		ItemProperties.register(meleeWeapon, ModelOverrides.BLOCKING, (stack, world, living, value) ->
		{
			return meleeWeapon.canPerformAction(stack, ModToolActions.MELEE_BLOCK) && living != null && living.isUsingItem() && living.getUseItem() == stack ? 1.0f : 0.0f;
		});
	}*/

    private static void registerEntityRenders(RegisterEvent.RegisterHelper<EntityRendererProvider<?>> helper) {
        Log.info("Registering Entity Renderers!");
        registerEntityRenderer(helper, ModEntities.ARROW_SW, ArrowBaseRenderer::new);
        registerEntityRenderer(helper, ModEntities.ARROW_EXPLOSIVE, rendererProvider ->
                new SimpleArrowRenderer<>(rendererProvider, Identifier.tryBuild(ModSpartanWeaponry.ID, "textures/entity/projectiles/explosive_arrow.png")));
        registerEntityRenderer(helper, ModEntities.BOLT, BoltRenderer::new);
        registerEntityRenderer(helper, ModEntities.BOLT_SPECTRAL, BoltRenderer::new);
        registerEntityRenderer(helper, ModEntities.THROWING_WEAPON, ThrowingWeaponRenderer::new);
        registerEntityRenderer(helper, ModEntities.THROWING_KNIFE, ThrowingWeaponRenderer::new);
        registerEntityRenderer(helper, ModEntities.TOMAHAWK, TomahawkRenderer::new);
        registerEntityRenderer(helper, ModEntities.JAVELIN, JavelinRenderer::new);
        registerEntityRenderer(helper, ModEntities.BOOMERANG, BoomerangRenderer::new);
        registerEntityRenderer(helper, ModEntities.DYNAMITE, ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void registerModelLayers(EntityRenderersEvent.RegisterLayerDefinitions ev) {
        Log.info("Registering Model Layers!");
        ev.registerLayerDefinition(ModelLayers.SMALL_ARROW_QUIVER, SmallArrowQuiverModel::createLayer);
        ev.registerLayerDefinition(ModelLayers.MEDIUM_ARROW_QUIVER, MediumArrowQuiverModel::createLayer);
        ev.registerLayerDefinition(ModelLayers.LARGE_ARROW_QUIVER, LargeArrowQuiverModel::createLayer);

        ev.registerLayerDefinition(ModelLayers.SMALL_BOLT_QUIVER, SmallBoltQuiverModel::createLayer);
        ev.registerLayerDefinition(ModelLayers.MEDIUM_BOLT_QUIVER, MediumBoltQuiverModel::createLayer);
        ev.registerLayerDefinition(ModelLayers.LARGE_BOLT_QUIVER, LargeBoltQuiverModel::createLayer);

        ev.registerLayerDefinition(ModelLayers.BLAZE_HEAD, ExtendedSkullHelper::createBlazeLayer);
        ev.registerLayerDefinition(ModelLayers.ENDERMAN_HEAD, EndermanHeadModel::createLayer);
        ev.registerLayerDefinition(ModelLayers.SPIDER_HEAD, ExtendedSkullHelper::createSpiderLayer);
        ev.registerLayerDefinition(ModelLayers.CAVE_SPIDER_HEAD, ExtendedSkullHelper::createSpiderLayer);
        ev.registerLayerDefinition(ModelLayers.ZOMBIFIED_PIGLIN_HEAD, () -> LayerDefinition.create(PiglinHeadModel.createHeadModel(), 64, 64));
        ev.registerLayerDefinition(ModelLayers.HUSK_HEAD, ExtendedSkullHelper::createHuskLayer);
        ev.registerLayerDefinition(ModelLayers.STRAY_SKULL, ExtendedSkullHelper::createHeadWithHatLayer);
        ev.registerLayerDefinition(ModelLayers.DROWNED_HEAD, ExtendedSkullHelper::createHeadWithHatLayer);
        ev.registerLayerDefinition(ModelLayers.ILLAGER_HEAD, IllagerHeadModel::createLayer);
        ev.registerLayerDefinition(ModelLayers.WITCH_HEAD, WitchHeadModel::createLayer);

        Log.info("Model Layer registration complete!");
    }

    @SubscribeEvent
    public static void registerSkullModels(EntityRenderersEvent.CreateSkullModels ev) {
        // In 26.1, registerSkullModel takes (Type, ModelLayerLocation, texture) for default SkullModel,
        // or (Type, ModelLayerLocation, Function<ModelPart, SkullModelBase>, texture) for custom models.
        // getEntityModelSet() and SkullBlockRenderer.SKIN_BY_TYPE are removed.
        ev.registerSkullModel(ExtendedSkullBlock.Types.BLAZE, ModelLayers.BLAZE_HEAD, Identifier.tryBuild("minecraft", "textures/entity/blaze/blaze.png"));
        ev.registerSkullModel(ExtendedSkullBlock.Types.ENDERMAN, ModelLayers.ENDERMAN_HEAD, EndermanHeadModel::new, Identifier.tryBuild(ModSpartanWeaponry.ID, "textures/entity/skull/enderman_head.png"));
        ev.registerSkullModel(ExtendedSkullBlock.Types.SPIDER, ModelLayers.SPIDER_HEAD, Identifier.tryBuild("minecraft", "textures/entity/spider/spider.png"));
        ev.registerSkullModel(ExtendedSkullBlock.Types.CAVE_SPIDER, ModelLayers.CAVE_SPIDER_HEAD, Identifier.tryBuild("minecraft", "textures/entity/spider/cave_spider.png"));
        ev.registerSkullModel(ExtendedSkullBlock.Types.ZOMBIE_PIGLIN, ModelLayers.ZOMBIFIED_PIGLIN_HEAD, PiglinHeadModel::new, Identifier.tryBuild("minecraft", "textures/entity/piglin/zombified_piglin.png"));
        ev.registerSkullModel(ExtendedSkullBlock.Types.HUSK, ModelLayers.HUSK_HEAD, Identifier.fromNamespaceAndPath("minecraft", "textures/entity/zombie/husk.png"));
        ev.registerSkullModel(ExtendedSkullBlock.Types.STRAY, ModelLayers.STRAY_SKULL, Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "textures/entity/skull/stray_skull.png"));
        ev.registerSkullModel(ExtendedSkullBlock.Types.DROWNED, ModelLayers.DROWNED_HEAD, Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "textures/entity/skull/drowned_head.png"));
        ev.registerSkullModel(ExtendedSkullBlock.Types.ILLAGER, ModelLayers.ILLAGER_HEAD, IllagerHeadModel::new, Identifier.fromNamespaceAndPath("minecraft", "textures/entity/illager/pillager.png"));
        ev.registerSkullModel(ExtendedSkullBlock.Types.WITCH, ModelLayers.WITCH_HEAD, WitchHeadModel::new, Identifier.fromNamespaceAndPath("minecraft", "textures/entity/witch/witch.png"));
    }

    // registerSkullTextures() removed - textures are now registered via registerSkullModel() in 26.1

    @SubscribeEvent
    public static void registerHudOverlays(RegisterHudLayersEvent ev) {
        ev.registerAboveAll(Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "load_state"), unlessHidden(LOAD_STATE));
        ev.registerAboveAll(Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "quiver_ammo"), unlessHidden(QUIVER_AMMO));
        ev.registerAboveAll(Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "oil_uses"), unlessHidden(OIL_USES));
        ev.registerAbove(VanillaHudLayers.CROSSHAIR, Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "crosshair"), unlessHidden(NEW_CROSSHAIR));
    }

    /** F1 hides the vanilla layers one by one, so the ones of mods have to look for themselves. */
    private static HudLayer unlessHidden(HudLayer layer) {
        return graphics -> {
            if (!Minecraft.getInstance().gui.hud.isHidden()) layer.render(graphics);
        };
    }

    @SubscribeEvent
    public static void registerTooltipComponents(RegisterClientTooltipComponentFactoriesEvent ev) {
        ev.register(QuiverTooltip.class, ClientQuiverTooltip::new);
        ev.register(OilCoatingTooltip.class, ClientOilCoatingTooltip::new);
    }
}
