package dragondeep.compat;

import dragondeep.DragonDeep;
import dragonrelics.Guests;
import dragonrelics.Relic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The relics of the Echo: they are kept with all others, and what has to do with sounds is done here. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Relics {
    /** the blows that a resonant heart remembers */
    private static final Map<UUID, Float> KEPT = new HashMap<>();
    private static final float LEAST = 2;

    private Relics() {
    }

    /** What is left of the noise of somebody who wears the slippers of moss. */
    public static float hush(Player player) {
        return Relic.MOSS_SLIPPERS.on(player) ? 1 - Relic.MOSS_SLIPPERS.a(player) : 1;
    }

    @SubscribeEvent
    public static void onStruck(LivingDamageEvent.Post event) {
        LivingEntity player = event.getEntity();
        if (!Guests.wears(player) || event.getSource().getEntity() == null || !Relic.RESONANT_HEART.on(player)) return;
        float was = KEPT.getOrDefault(player.getUUID(), 0F), most = Relic.RESONANT_HEART.b(player), now = Math.min(most, was + event.getInflictedDamage() * Relic.RESONANT_HEART.a(player));
        KEPT.put(player.getUUID(), now);
        if (was < most && now >= most) player.level().playSound(null, player, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1, 1.4F);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBlow(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getDirectEntity() instanceof LivingEntity player) || !Guests.wears(player) || !(player.level() instanceof ServerLevel level) || event.getEntity() == player || player instanceof ServerPlayer striker && striker.getAttackStrengthScale(0.5F) < 0.8F && event.getNewDamage() < 1) return;
        float kept = KEPT.getOrDefault(player.getUUID(), 0F);
        if (kept < LEAST || !Relic.RESONANT_HEART.on(player)) return;
        KEPT.remove(player.getUUID());
        event.setNewDamage(event.getNewDamage() + kept);
        level.playSound(null, player, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2F, 0.8F);
        Payloads.fx(level, FxKind.IMPACT, Theme.SOUL, event.getEntity().getBoundingBox().getCenter(), 1 + kept * 0.08F, 14);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        KEPT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onGone(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && Guests.of(event.getEntity()) != null) KEPT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        KEPT.clear();
    }
}
