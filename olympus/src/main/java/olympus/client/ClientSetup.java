package olympus.client;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import olympus.Content;
import olympus.Olympus;
import olympus.block.Masonry;
import olympus.boss.Boss;
import olympus.boss.BossKind;
import olympus.entity.Apparition;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.item.ArmorItem;
import olympus.item.Gift;
import olympus.item.Treasure;
import olympus.mob.Guardian;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@EventBusSubscriber(modid = Olympus.ID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void renderers(RegisterEvent event) {
        event.register(ClientRegistries.ENTITY_RENDERER, helper -> {
            for (BossKind kind : BossKind.values()) helper.register(kind.type.getId(), (EntityRendererProvider<Boss>) context -> new RigRenderer<>(context, kind.width * 0.6F));
            for (Guardian.Kind kind : Guardian.Kind.values()) helper.register(kind.type.getId(), (EntityRendererProvider<Guardian>) context -> new RigRenderer<>(context, kind.width * 0.6F));
            helper.register(Content.MISSILE.getId(), (EntityRendererProvider<Missile>) MissileRenderer::new);
            helper.register(Content.APPARITION.getId(), (EntityRendererProvider<Apparition>) ApparitionRenderer::new);
            helper.register(Content.FIGURE.getId(), (EntityRendererProvider<olympus.entity.Figure>) FigureRenderer::new);
            // painted by ClientEffects
            helper.register(Content.ZONE.getId(), (EntityRendererProvider<Zone>) NoopRenderer::new);
        });
        event.register(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, helper -> helper.register(Olympus.id("thrown"), Thrown.CODEC));
        event.register(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, helper -> helper.register(Olympus.id("held"), HeldRenderer.Unbaked.CODEC));
    }

    /** Called by the mod itself, on clients only. */
    public static void register(IEventBus bus) {
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Olympus.ID);
        renderers.registerRenderer(Masonry.STATUE, _ -> new StatueRenderer());
        renderers.registerRenderer(Masonry.ALTAR_ENTITY, AltarRenderer::new);
        renderers.register(bus);
        bus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> {
            for (Gift gift : Gift.values()) if (gift.slot != null) ICurioRenderer.register(Treasure.GIFTS.get(gift).get(), () -> new Suits.Relic(gift.id()));
        }));
    }

    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        for (boolean divine : new boolean[]{false, true}) event.registerItem(new Suits.Armor(), BuiltInRegistries.ITEM.stream().filter(i -> i instanceof ArmorItem armor && armor.divine == divine).toArray(Item[]::new));
    }
}
