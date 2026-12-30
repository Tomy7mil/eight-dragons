package com.iafenvoy.iceandfire.event.handler;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.effect.FrozenStatusEffect;
import com.iafenvoy.iceandfire.registry.IafMobEffects;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Vanilla only tells a client about the effects of its own player. Clients need to know who is frozen to draw the
 * block of ice around them (FrozenStateRenderer), so this one effect is also sent to everybody tracking the entity.
 */
@EventBusSubscriber(modid = IceAndFire.MOD_ID)
public final class FrozenEffectSync {
    private FrozenEffectSync() {
    }

    private static boolean isFrozen(MobEffectInstance instance) {
        return instance != null && instance.getEffect().value() instanceof FrozenStatusEffect;
    }

    private static void broadcast(LivingEntity entity, Packet<?> packet) {
        if (entity.level() instanceof ServerLevel level)
            level.getChunkSource().sendToTrackingPlayers(entity, (Packet<? super net.minecraft.network.protocol.game.ClientGamePacketListener>) packet);
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (isFrozen(event.getEffectInstance()))
            broadcast(event.getEntity(), new ClientboundUpdateMobEffectPacket(event.getEntity().getId(), event.getEffectInstance(), false));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRemoved(MobEffectEvent.Remove event) {
        if (isFrozen(event.getEffectInstance()))
            broadcast(event.getEntity(), new ClientboundRemoveMobEffectPacket(event.getEntity().getId(), event.getEffectInstance().getEffect()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExpired(MobEffectEvent.Expired event) {
        if (isFrozen(event.getEffectInstance()))
            broadcast(event.getEntity(), new ClientboundRemoveMobEffectPacket(event.getEntity().getId(), event.getEffectInstance().getEffect()));
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof LivingEntity living && event.getEntity() instanceof ServerPlayer player) {
            MobEffectInstance instance = living.getEffect(IafMobEffects.FROZEN);
            if (instance != null)
                player.connection.send(new ClientboundUpdateMobEffectPacket(living.getId(), instance, false));
        }
    }
}
