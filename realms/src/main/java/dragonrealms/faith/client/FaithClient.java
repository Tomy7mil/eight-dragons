package dragonrealms.faith.client;

import dragonrealms.DragonRealms;
import dragonrealms.faith.FaithContent;
import dragonrealms.faith.item.Flask;
import dragonrealms.faith.item.Garment;
import dragonrealms.faith.item.Tome;
import dragonrealms.faith.mob.Imp;
import dragonrealms.faith.mob.Knight;
import dragonrealms.faith.mob.Sign;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** What only a client needs of the faiths. */
@Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
public final class FaithClient {
    public FaithClient(IEventBus bus) {
        FaithContent.reader = () -> Minecraft.getInstance().player;
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(DragonRealms.ID);
        renderers.registerRenderer(FaithContent.SHRINE, _ -> new BellRenderer());
        renderers.register(bus);
        bus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> FaithContent.SYMBOLS.forEach((faith, item) -> ICurioRenderer.register(item.get(), () -> new Suits.Symbol("symbol_" + faith.id())))));
    }

    @SubscribeEvent
    public static void renderers(RegisterEvent event) {
        event.register(ClientRegistries.ENTITY_RENDERER, helper -> {
            FaithContent.KNIGHTS.forEach((order, type) -> helper.register(type.getId(), (EntityRendererProvider<Knight>) context -> new RigRenderer<>(context, order.width * 0.6F)));
            helper.register(FaithContent.IMP.getId(), (EntityRendererProvider<Imp>) context -> new RigRenderer<>(context, 0.35F));
            helper.register(FaithContent.SIGN.getId(), (EntityRendererProvider<Sign>) SignRenderer::new);
            helper.register(FaithContent.FLASK.getId(), (EntityRendererProvider<Flask.Shot>) ThrownItemRenderer::new);
        });
        event.register(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, helper -> helper.register(DragonRealms.id("held"), HeldRenderer.Unbaked.CODEC));
    }

    /** The key has been up since the last time that it did something: who keeps it down has not asked again. */
    private static boolean released = true;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!Minecraft.getInstance().options.keyUse.isDown()) released = true;
    }

    /** A book that rests does nothing when it is used: it says so. */
    @SubscribeEvent
    public static void resting(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.player == null || event.getHand() != InteractionHand.MAIN_HAND && mc.player.getMainHandItem().getItem() instanceof Tome) return;
        boolean asked = released;
        released = false;
        ItemStack stack = mc.player.getItemInHand(event.getHand());
        if (asked && stack.getItem() instanceof Tome && mc.player.getCooldowns().isOnCooldown(stack) && !mc.player.isUsingItem())
            mc.gui.hud.setOverlayMessage(Component.translatable("message." + DragonRealms.ID + ".book.rests", Math.round(100 * (1 - mc.player.getCooldowns().getCooldownPercent(stack, 0)))), false);
    }

    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new Suits.Armor(), BuiltInRegistries.ITEM.stream().filter(i -> i instanceof Garment).toArray(Item[]::new));
    }
}
