package dragonaether.client;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.block.LiquidAether;
import dragonaether.block.Works;
import dragonaether.mob.Creatures;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientResourceLoadFinishedEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

/** What only a client needs. */
@Mod(value = DragonAether.ID, dist = Dist.CLIENT)
public final class AetherClient {
    public AetherClient(IEventBus bus) {
        var particles = DependentDeferredRegister.createParticleProviders(DragonAether.ID);
        particles.registerSpriteRegistration(Content.RISING_SNOW, Speck.of(Speck.Way.UP));
        particles.registerSpriteRegistration(Content.DAWN_MOTE, Speck.of(Speck.Way.DAWN));
        particles.registerSpriteRegistration(Content.DUSK_MOTE, Speck.of(Speck.Way.DUSK));
        particles.registerSpriteRegistration(Content.ANIMA, Speck.of(Speck.Way.ANIMA));
        particles.registerSpriteRegistration(Content.WHITE_FLAME, Speck.of(Speck.Way.FLAME));
        particles.registerSpriteRegistration(Content.COLD_MIST, Speck.of(Speck.Way.MIST));
        particles.registerSpriteRegistration(Content.WHIRL, Speck.of(Speck.Way.WHIRL));
        particles.register(bus);
        bus.addListener(RegisterEvent.class, AetherClient::register);
        bus.addListener(RegisterFluidModelsEvent.class, event -> event.register(LiquidAether.SOURCE, new FluidModel.Unbaked(new Material(DragonAether.id("block/liquid_aether_still")), new Material(DragonAether.id("block/liquid_aether_flow")), null, (FluidTintSource) _ -> ForShaders.sea())));
        ForShaders.init();
        Twins.bodies();
        FrostView.init(bus);
        bus.addListener(EntityRenderersEvent.CreateSkullModels.class, event -> event.registerSkullModel(dragonaether.block.Skulls.KIND, ModelLayers.WITHER_SKELETON_SKULL, DragonAether.id("textures/entity/hoar_skull.png")));
        // not sooner: the table of colours is a resource like any other
        NeoForge.EVENT_BUS.addListener(ClientResourceLoadFinishedEvent.class, event -> {
            if (event.isInitial()) Dyed.wear();
        });
    }

    private static void register(RegisterEvent event) {
        event.register(ClientRegistries.SPRITE_SOURCE_TYPE, helper -> helper.register(DragonAether.id("dyed"), Dyed.CODEC));
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> helper.register(Works.DAYSTAR_ENTITY.getId(), (BlockEntityRendererProvider<dragonaether.block.DaystarBlockEntity, DaystarRenderer.State>) _ -> new DaystarRenderer()));
        event.register(ClientRegistries.ENTITY_RENDERER, helper -> {
            Twins.renderers(helper::register);
            helper.register(Creatures.SOLSTICE.getId(), (EntityRendererProvider<dragonaether.boss.Solstice>) SolsticeRenderer::new);
            helper.register(Creatures.HOUR.getId(), (EntityRendererProvider<dragonaether.boss.Hour>) HourRenderer::new);
            helper.register(Creatures.HAIL_BALL.getId(), (EntityRendererProvider<dragonaether.mob.HailBall>) context -> new ThrownItemRenderer<>(context, 3, true));
            helper.register(Creatures.FROST_SHOT.getId(), (EntityRendererProvider<dragonaether.mob.FrostShot>) context -> new ThrownItemRenderer<>(context, 0.75F, true));
        });
    }
}
