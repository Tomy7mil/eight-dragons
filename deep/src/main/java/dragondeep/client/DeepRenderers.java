package dragondeep.client;

import dragondeep.DragonDeep;
import dragondeep.mob.Creatures;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import olympus.client.RigRenderer;
import olympus.rig.RigMob;

@EventBusSubscriber(modid = DragonDeep.ID, value = Dist.CLIENT)
public final class DeepRenderers {
    private DeepRenderers() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> helper.register(dragondeep.Content.LIGHTHOUSE_ENTITY.getId(), (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<dragondeep.block.LighthouseBlockEntity, LighthouseRenderer.State>) _ -> new LighthouseRenderer()));
        event.register(ClientRegistries.ENTITY_RENDERER, helper -> {
            for (Creatures.Entry<? extends RigMob> e : Creatures.FOES) helper.register(e.type().getId(), (EntityRendererProvider<RigMob>) context -> new RigRenderer<>(context, e.shadow()));
            for (Creatures.Entry<? extends Mob> e : Creatures.GENTLE) helper.register(e.type().getId(), (EntityRendererProvider<Mob>) context -> new GentleRenderer<>(context, e.shadow()));
        });
    }
}
