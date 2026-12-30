package dragonpacks.client;

import com.google.common.reflect.TypeToken;
import dragonpacks.DragonPacks;
import dragonpacks.ModContent;
import dragonpacks.Pack;
import dragonpacks.PackItem;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@Mod(value = DragonPacks.ID, dist = Dist.CLIENT)
public final class ClientSetup {
    public ClientSetup(IEventBus bus) {
        var screens = DependentDeferredRegister.createMenuScreens(DragonPacks.ID);
        screens.registerScreen(ModContent.MENU, PackScreen::new);
        screens.register(bus);
        bus.addListener(RegisterClientTooltipComponentFactoriesEvent.class, event -> event.register(PackItem.Preview.class, PackTooltip::new));
        bus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> Pack.ALL.forEach(p -> ICurioRenderer.register(ModContent.item(p), () -> new WornRenderer(p)))));
        bus.addListener(AddClientReloadListenersEvent.class, event -> event.addListener(DragonPacks.id("sculpts"), (ResourceManagerReloadListener) Sculpt::load));
        // the cape of the skin would hang through the pack
        bus.addListener(RegisterRenderStateModifiersEvent.class, event -> event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {
        }, (LivingEntity wearer, LivingEntityRenderState state) -> {
            if (state instanceof AvatarRenderState avatar && avatar.showCape && WornRenderer.shown(wearer)) avatar.showCape = false;
        }));
    }
}
