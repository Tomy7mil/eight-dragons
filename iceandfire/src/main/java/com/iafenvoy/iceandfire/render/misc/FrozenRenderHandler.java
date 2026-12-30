package com.iafenvoy.iceandfire.render.misc;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.registry.IafMobEffects;
import com.google.common.reflect.TypeToken;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Draws the block of ice around frozen entities. */
@EventBusSubscriber(modid = IceAndFire.MOD_ID, value = Dist.CLIENT)
public final class FrozenRenderHandler {
    private static final ContextKey<Integer> FROZEN_TICKS = new ContextKey<>(Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "frozen_ticks"));

    private FrozenRenderHandler() {
    }

    @SubscribeEvent
    public static void registerModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {
        }, (entity, state) -> {
            MobEffectInstance frozen = entity.getEffect(IafMobEffects.FROZEN);
            state.setRenderData(FROZEN_TICKS, frozen == null ? null : frozen.getDuration());
        });
    }

    @SubscribeEvent
    public static void render(RenderLivingEvent.Post<?, ?, ?> event) {
        LivingEntityRenderState state = event.getRenderState();
        Integer ticks = state.getRenderData(FROZEN_TICKS);
        if (ticks != null && !state.isInvisible)
            FrozenStateRenderer.render(state.boundingBoxWidth, state.boundingBoxHeight, event.getPoseStack(), event.getSubmitNodeCollector(), state.lightCoords, ticks);
    }
}
