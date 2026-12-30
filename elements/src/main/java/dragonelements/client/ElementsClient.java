package dragonelements.client;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.event.CollectDragonSkullModelEvent;
import com.iafenvoy.iceandfire.render.entity.DragonBaseEntityRenderer;
import com.iafenvoy.iceandfire.render.item.armor.BasicArmorRenderer;
import com.iafenvoy.iceandfire.render.item.armor.ScaleArmorRenderer;
import com.iafenvoy.iceandfire.render.model.animator.FireDragonTabulaModelAnimator;
import com.iafenvoy.iceandfire.render.model.animator.IceDragonTabulaModelAnimator;
import com.iafenvoy.iceandfire.render.model.armor.ArmorMeshParts;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import com.iafenvoy.uranus.client.render.armor.IArmorRendererBase;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import dragonelements.DragonElements;
import dragonelements.arcane.ArcaneElement;
import dragonelements.earth.EarthElement;
import dragonelements.plant.PlantElement;
import dragonelements.water.WaterElement;
import dragonelements.wind.WindElement;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

@Mod(value = DragonElements.ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = DragonElements.ID, value = Dist.CLIENT)
public final class ElementsClient {
    private static final Identifier WATER_DRAGON = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "waterdragon/waterdragon_ground");
    private static final Identifier PLANT_DRAGON = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "plantdragon/plantdragon_ground");
    private static final Identifier EARTH_DRAGON = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "earthdragon/earthdragon_ground");
    private static final Identifier WIND_DRAGON = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "winddragon/winddragon_ground");

    private static final Identifier ARCANE_DRAGON = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "arcanedragon/arcanedragon_ground");

    public ElementsClient(IEventBus bus) {
        var dragons = DependentDeferredRegister.createEntityRenderers(IceAndFire.MOD_ID);
        dragons.registerRenderer(WaterElement.DRAGON, context -> new DragonBaseEntityRenderer<>(context, () -> TabulaModelHandlerHelper.getModel(WATER_DRAGON, new MemorizeSupplier<>(WaterAnimator::new))));
        dragons.registerRenderer(PlantElement.DRAGON, context -> new DragonBaseEntityRenderer<>(context, () -> TabulaModelHandlerHelper.getModel(PLANT_DRAGON, new MemorizeSupplier<>(PlantAnimator::new))));
        dragons.registerRenderer(EarthElement.DRAGON, context -> new DragonBaseEntityRenderer<>(context, () -> TabulaModelHandlerHelper.getModel(EARTH_DRAGON, new MemorizeSupplier<>(EarthAnimator::new))));
        dragons.registerRenderer(WindElement.DRAGON, context -> new DragonBaseEntityRenderer<>(context, () -> TabulaModelHandlerHelper.getModel(WIND_DRAGON, new MemorizeSupplier<>(WindAnimator::new))));
        dragons.registerRenderer(ArcaneElement.DRAGON, context -> new ArcaneDragonRenderer(context, () -> TabulaModelHandlerHelper.getModel(ARCANE_DRAGON, new MemorizeSupplier<>(ArcaneAnimator::new))));
        dragons.register(bus);
        var renderers = DependentDeferredRegister.createEntityRenderers(DragonElements.ID);
        renderers.registerRenderer(WaterElement.CHARGE, context -> new OrbRenderer<>(context, "water_orb", "water_orb", 0x90A0E0FF));
        renderers.registerRenderer(PlantElement.CHARGE, context -> new OrbRenderer<>(context, "seed", "seed_leaves", 0xFFFFFFFF));
        renderers.registerRenderer(PlantElement.BRAMBLE, BrambleRenderer::new);
        renderers.registerRenderer(EarthElement.CHARGE, BoulderRenderer::new);
        renderers.registerRenderer(EarthElement.SPIKE, SpikeRenderer::new);
        renderers.registerRenderer(EarthElement.QUAKE, QuakeRenderer::new);
        renderers.registerRenderer(WindElement.CHARGE, context -> new OrbRenderer<>(context, "wind_orb", "wind_orb", 0xA0E8FFFF));
        renderers.registerRenderer(WindElement.TORNADO, TornadoRenderer::new);
        renderers.registerRenderer(ArcaneElement.CHARGE, context -> new OrbRenderer<>(context, "arcane_orb", "arcane_orb", 0xA0D0A0FF));
        renderers.registerRenderer(ArcaneElement.SINGULARITY, SingularityRenderer::new);
        renderers.registerRenderer(ArcaneElement.STAR, ArcaneStarRenderer::new);
        renderers.register(bus);
        var particles = DependentDeferredRegister.createParticleProviders(DragonElements.ID);
        particles.registerSpriteRegistration(WaterElement.PARTICLE, WaterParticle::factory);
        particles.registerSpriteRegistration(PlantElement.PARTICLE, LeafParticle::factory);
        particles.registerSpriteRegistration(EarthElement.PARTICLE, RockParticle::factory);
        particles.registerSpriteRegistration(WindElement.PARTICLE, GustParticle::factory);
        particles.registerSpriteRegistration(ArcaneElement.PARTICLE, StarParticle::factory);
        particles.register(bus);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void armor(RegisterClientExtensionsEvent event) {
        ScaleArmorRenderer.register(WaterElement.SET.type, inner -> WaterArmorModels.scales(ArmorMeshParts.deformation(inner)));
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> WaterArmorModels.dragonsteel(ArmorMeshParts.deformation(inner), inner)),
                WaterElement.SET.armor.values().stream().map(i -> i.get()).toArray(Item[]::new));
        ScaleArmorRenderer.register(PlantElement.SET.type, inner -> PlantArmorModels.scales(ArmorMeshParts.deformation(inner)));
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> PlantArmorModels.dragonsteel(ArmorMeshParts.deformation(inner), inner)),
                PlantElement.SET.armor.values().stream().map(i -> i.get()).toArray(Item[]::new));
        ScaleArmorRenderer.register(EarthElement.SET.type, inner -> EarthArmorModels.scales(ArmorMeshParts.deformation(inner)));
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> EarthArmorModels.dragonsteel(ArmorMeshParts.deformation(inner), inner)),
                EarthElement.SET.armor.values().stream().map(i -> i.get()).toArray(Item[]::new));
        ScaleArmorRenderer.register(WindElement.SET.type, inner -> WindArmorModels.scales(ArmorMeshParts.deformation(inner)));
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> WindArmorModels.dragonsteel(ArmorMeshParts.deformation(inner), inner)),
                WindElement.SET.armor.values().stream().map(i -> i.get()).toArray(Item[]::new));
        ScaleArmorRenderer.register(ArcaneElement.SET.type, inner -> ArcaneArmorModels.scales(ArmorMeshParts.deformation(inner)));
        IArmorRendererBase.register(new BasicArmorRenderer(inner -> ArcaneArmorModels.dragonsteel(ArmorMeshParts.deformation(inner), inner)),
                ArcaneElement.SET.armor.values().stream().map(i -> i.get()).toArray(Item[]::new));
    }

    @SubscribeEvent
    public static void skull(CollectDragonSkullModelEvent event) {
        event.register(WaterElement.SET.type, WATER_DRAGON, new MemorizeSupplier<>(WaterAnimator::new));
        event.register(PlantElement.SET.type, PLANT_DRAGON, new MemorizeSupplier<>(PlantAnimator::new));
        event.register(EarthElement.SET.type, EARTH_DRAGON, new MemorizeSupplier<>(EarthAnimator::new));
        event.register(WindElement.SET.type, WIND_DRAGON, new MemorizeSupplier<>(WindAnimator::new));
        event.register(ArcaneElement.SET.type, ARCANE_DRAGON, new MemorizeSupplier<>(ArcaneAnimator::new));
    }

    /** The poses of the ice dragon, with the model of the water dragon. */
    private static final class WaterAnimator extends IceDragonTabulaModelAnimator {
        private WaterAnimator() {
            super(() -> "water");
        }
    }

    /** The poses of the fire dragon, with the model of the plant dragon. */
    private static final class PlantAnimator extends FireDragonTabulaModelAnimator {
        private PlantAnimator() {
            super(() -> "plant");
        }
    }

    /** The poses of the fire dragon, with the model of the earth dragon. */
    private static final class EarthAnimator extends FireDragonTabulaModelAnimator {
        private EarthAnimator() {
            super(() -> "earth");
        }
    }

    /** The poses of the walking dragons, with the model of the wind dragon. */
    private static final class WindAnimator extends FireDragonTabulaModelAnimator {
        private WindAnimator() {
            super(() -> "wind");
        }
    }

    /** The poses of the walking dragons, with the model of the arcane dragon. */
    private static final class ArcaneAnimator extends FireDragonTabulaModelAnimator {
        private ArcaneAnimator() {
            super(() -> "arcane");
        }
    }
}
