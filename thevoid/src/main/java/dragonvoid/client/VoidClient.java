package dragonvoid.client;

import dragonvoid.Content;
import dragonvoid.DragonVoid;
import dragonvoid.Net;
import dragonvoid.mob.Crawler;
import dragonvoid.mob.Husk;
import dragonvoid.mob.Shade;
import dragonvoid.mob.TheVoid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;
import olympus.client.RigRenderer;

@Mod(value = DragonVoid.ID, dist = Dist.CLIENT)
public final class VoidClient {
    public VoidClient(IEventBus bus) {
        Net.words = Letters::show;
        Net.gloom = Gloom::set;
        // neither in there nor over the last scene
        dragonheroes.client.Quiet.dread = () -> Gloom.here() || Finale.on();
        dragondeep.client.Night.also = Gloom::here;
        Net.taken = Gloom::take;
        Net.finale = tale -> Minecraft.getInstance().gui.setScreen(new Finale(tale));
        bus.addListener(RegisterEvent.class, event -> event.register(ClientRegistries.ENTITY_RENDERER, helper -> {
            helper.register(Content.THE_VOID.getId(), (EntityRendererProvider<TheVoid>) context -> new VoidRenderer<>(context, 5));
            helper.register(Content.HUSK.getId(), (EntityRendererProvider<Husk>) context -> new VoidRenderer<>(context, 4));
            helper.register(Content.CRAWLER.getId(), (EntityRendererProvider<Crawler>) context -> new RigRenderer<>(context, 0.7F));
            helper.register(Content.SHADE.getId(), (EntityRendererProvider<Shade>) context -> new RigRenderer<>(context, 0));
        }));
        // no book and no planks on the way there
        bus.addListener(RegisterDimensionTransitionScreenEvent.class, event -> {
            event.registerIncomingEffect(DragonVoid.VOID, Abyss::new);
            event.registerOutgoingEffect(DragonVoid.VOID, Abyss::new);
        });
        bus.addListener(RegisterHudLayersEvent.class, event -> {
            event.registerAboveAll(DragonVoid.id("dark"), Gloom::render);
            event.registerAboveAll(DragonVoid.id("words"), Letters::render);
        });
        NeoForge.EVENT_BUS.addListener(ViewportEvent.RenderFog.class, Gloom::fog);
        NeoForge.EVENT_BUS.addListener(ViewportEvent.ComputeFogColor.class, Gloom::colour);
        NeoForge.EVENT_BUS.addListener(ViewportEvent.ComputeCameraAngles.class, Gloom::shake);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, _ -> {
            Gloom.tick();
            VoidMusic.look();
            Finale.again();
        });
    }
}
