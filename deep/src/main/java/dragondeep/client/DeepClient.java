package dragondeep.client;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.noise.Payloads;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** What only a client needs. */
@Mod(value = DragonDeep.ID, dist = Dist.CLIENT)
public final class DeepClient {
    public DeepClient(IEventBus bus) {
        var particles = DependentDeferredRegister.createParticleProviders(DragonDeep.ID);
        particles.registerSpriteRegistration(Content.MOTE, MoteParticle::factory);
        particles.registerSpriteRegistration(Content.SHAPE, ShapeParticle::factory);
        particles.registerSpriteRegistration(Content.EYES, EyesParticle::factory);
        particles.registerSpriteRegistration(Content.TRACK, TrackParticle::factory);
        particles.register(bus);
        Payloads.loud = NoiseHud::set;
        dragondeep.client.fear.Director.start();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor.class, Night::fog);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientTickEvent.Post.class, _ -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.level == null || mc.player == null || mc.isPaused() || !DragonDeep.here(mc.level)) return;
            ShapeParticle.look(mc.level, mc.player);
            Night.edges(mc.level, mc.player);
            dragondeep.client.fear.Sights.tick(mc.level, mc.player);
        });
        bus.addListener(RegisterHudLayersEvent.class, event -> event.registerAbove(VanillaHudLayers.HOTBAR, DragonDeep.id("noise"), NoiseHud::render));
    }
}
