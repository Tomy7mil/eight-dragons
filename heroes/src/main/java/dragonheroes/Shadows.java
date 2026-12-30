package dragonheroes;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Rogues are not to be seen while they crouch, until they strike or are hit. Others only while something hides them. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Shadows {
    /** ticks to crouch before, and to wait after having been found out */
    private static final int AFTER = 8, WAIT = 50;
    /** what a blow out of hiding is worth, against those that are not huge */
    private static final float STAB = 2.5F, STAB_HUGE = 1.5F;

    /** Counted down tick by tick, never compared with the time of a world: another one may be younger. */
    private static final class State {
        int crouched, wait, cloak;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private Shadows() {
    }

    /** Whether this player cannot be seen right now, armour and all. Known on both sides. */
    public static boolean hidden(Player player) {
        return player.getData(Content.HIDDEN);
    }

    private static State state(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), _ -> new State());
    }

    /** Hides somebody for some time, crouching or not. */
    public static void cloak(ServerPlayer player, int ticks) {
        State state = state(player);
        state.wait = 0;
        state.cloak = Math.max(state.cloak, ticks);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State state = state(player);
        if (state.wait > 0) state.wait--;
        if (state.cloak > 0) state.cloak--;
        boolean could = player.isAlive() && !player.isSpectator();
        boolean can = could && player.isCrouching() && state.wait == 0 && Traits.vocation(player) == Vocation.ROGUE;
        state.crouched = can ? state.crouched + 1 : 0;
        boolean now = could && (state.crouched >= AFTER || state.cloak > 0), before = hidden(player);
        if (now && (!before || player.tickCount % 10 == 0)) player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 25, 0, true, false, false));
        if (now == before) return;
        player.setData(Content.HIDDEN, now);
        if (now) {
            for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(40), m -> m.getTarget() == player && m.distanceToSqr(player) > 9)) mob.setTarget(null);
            player.level().sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY(0.4), player.getZ(), 18, 0.3, 0.4, 0.3, 0.01);
            player.level().playSound(null, player, Chimes.STEALTH, SoundSource.PLAYERS, 0.7F, 1);
        } else player.removeEffect(MobEffects.INVISIBILITY);
    }

    private static void reveal(ServerPlayer player) {
        State state = state(player);
        state.crouched = state.cloak = 0;
        state.wait = WAIT;
        if (!hidden(player)) return;
        player.setData(Content.HIDDEN, false);
        player.removeEffect(MobEffects.INVISIBILITY);
    }

    @SubscribeEvent
    public static void onStrike(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player || !hidden(player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        event.setAmount(event.getAmount() * (event.getEntity().getMaxHealth() < 100 ? STAB : STAB_HUGE));
        Fx.critical(player.level(), event.getEntity());
        Dealings.teach(player, "sneak", 3);
        reveal(player);
    }

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getInflictedDamage() > 0 && event.getSource().getEntity() != null) reveal(player);
    }

    @SubscribeEvent
    public static void onLook(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player && hidden(player)) event.modifyVisibility(0.06);
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        STATES.clear();
    }
}
