package dragongrimoires.spell;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.School;
import dragongrimoires.SpellEvent;
import dragongrimoires.item.GrimoireItem;
import dragongrimoires.item.MageBonus;
import dragongrimoires.network.Payloads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server side of casting: mana, casting time, channelling and cooldowns. */
@EventBusSubscriber(modid = DragonGrimoires.ID)
public final class CastManager {
    private static final class State {
        Inscription casting;
        /** cast by command: free, and channelled spells stop by themselves */
        boolean forced;
        int ticks;
        float sentMana = -1, sentMax = -1;
        MageBonus bonus;
        final Map<String, Long> readyAt = new HashMap<>();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private CastManager() {
    }

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    public static float power(ServerPlayer player, School school) {
        return (float) player.getAttributeValue(school.power());
    }

    public static void start(ServerPlayer player, String id) {
        State state = state(player);
        if (state.casting != null || player.isSpectator() || !player.isAlive()) return;
        List<Inscription> known = GrimoireItem.knownSpells(player);
        if (known.isEmpty()) {
            tell(player, "no_grimoire");
            return;
        }
        Inscription spell = known.stream().filter(s -> s.id().equals(id)).findFirst().orElse(known.getFirst());
        if (state.readyAt.getOrDefault(spell.id(), 0L) > player.level().getGameTime()) return;
        if (!player.isCreative() && player.getData(ModContent.MANA) < prepare(player, spell).mana) {
            tell(player, "no_mana");
            player.level().playSound(null, player, SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.PLAYERS, 0.4F, 1.6F);
            return;
        }
        begin(player, state, spell, false);
    }

    /** Casts without grimoire, mana or cooldown, unless something else is being cast. */
    public static boolean force(ServerPlayer player, Inscription spell) {
        State state = state(player);
        if (state.casting != null) return false;
        begin(player, state, spell, true);
        return true;
    }

    /** What this casting costs and does, after the skills and artifacts of the player had their say. */
    private static SpellEvent.Prepare prepare(ServerPlayer player, Inscription spell) {
        return NeoForge.EVENT_BUS.post(new SpellEvent.Prepare(player, spell));
    }

    private static void begin(ServerPlayer player, State state, Inscription inscription, boolean forced) {
        Spell spell = inscription.spell();
        state.casting = inscription;
        state.forced = forced;
        state.ticks = 0;
        broadcast(player, inscription, 0);
        player.level().playSound(null, player, spell.castTime >= 20 ? SoundEvents.EVOKER_CAST_SPELL : SoundEvents.ILLUSIONER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, spell.school == School.FIRE ? 0.8F : spell.school == School.ICE ? 1.3F : 1.6F);
    }

    /** The button was let go: only channelled spells care. */
    public static void release(ServerPlayer player) {
        State state = state(player);
        if (state.casting != null && state.casting.spell().channel > 0) finish(player, state, state.ticks > state.casting.castTime());
    }

    private static void finish(ServerPlayer player, State state, boolean cooldown) {
        Inscription spell = state.casting;
        state.casting = null;
        broadcast(player, spell, cooldown ? 1 : 2);
        if (cooldown && !state.forced) {
            int ticks = Math.round(prepare(player, spell).cooldown);
            if (player.isCreative()) ticks = Math.min(ticks, 10);
            state.readyAt.put(spell.id(), player.level().getGameTime() + ticks);
            PacketDistributor.sendToPlayer(player, new Payloads.Cooldown(spell.id(), ticks));
        }
    }

    private static void broadcast(ServerPlayer player, Inscription spell, int phase) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new Payloads.Casting(player.getId(), spell.id(), spell.castTime(), phase));
    }

    private static boolean pay(ServerPlayer player, Inscription spell) {
        if (player.isCreative()) return true;
        float mana = player.getData(ModContent.MANA), price = prepare(player, spell).mana;
        if (mana < price) return false;
        player.setData(ModContent.MANA, mana - price);
        return true;
    }

    private static void tell(ServerPlayer player, String key) {
        player.sendOverlayMessage(Component.translatable("message." + DragonGrimoires.ID + "." + key).withStyle(ChatFormatting.RED));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State state = state(player);
        if (state.bonus == null || player.tickCount % 5 == 0) {
            MageBonus bonus = MageBonus.of(player);
            if (!bonus.equals(state.bonus)) (state.bonus = bonus).apply(player);
        }
        float max = (float) player.getAttributeValue(ModContent.MAX_MANA), mana = player.getData(ModContent.MANA);
        if (state.casting == null && mana < max) mana += (float) player.getAttributeValue(ModContent.MANA_REGEN) / 20;
        mana = Math.min(mana, max);
        player.setData(ModContent.MANA, mana);

        if (state.casting != null) tickCast(player, state);

        mana = player.getData(ModContent.MANA);
        if (max != state.sentMax || Math.abs(mana - state.sentMana) >= 1 || mana == max && state.sentMana != max) {
            state.sentMana = mana;
            state.sentMax = max;
            PacketDistributor.sendToPlayer(player, new Payloads.Mana(mana, max));
        }
    }

    private static void tickCast(ServerPlayer player, State state) {
        Inscription cast = state.casting;
        Spell spell = cast.spell();
        if (!player.isAlive() || player.isSpectator() || !state.forced && !GrimoireItem.knownSpells(player).contains(cast) || state.forced && spell.channel > 0 && state.ticks > 60) {
            finish(player, state, false);
            return;
        }
        state.ticks++;
        int time = cast.castTime();
        if (spell.channel == 0) {
            if (state.ticks < time) return;
            boolean done = (state.forced || player.isCreative() || player.getData(ModContent.MANA) >= prepare(player, cast).mana) && act(player, cast);
            if (done) {
                if (!state.forced) pay(player, cast);
            } else tell(player, "no_target");
            finish(player, state, done);
        } else if (state.ticks >= time && (state.ticks - time) % spell.channel == 0) {
            if (state.forced || pay(player, cast)) act(player, cast);
            else finish(player, state, true);
        }
    }

    /** All the copies of the spell, and its echo. */
    private static boolean act(ServerPlayer player, Inscription cast) {
        Spell spell = cast.spell();
        float power = power(player, spell.school) * prepare(player, cast).power;
        boolean[] done = {false};
        Magic.as(cast.how(0), () -> done[0] = spell.action.cast(player, power));
        if (!done[0]) return false;
        for (int i = 1; i < cast.copies(); i++) {
            How how = cast.how(i);
            Magic.as(how, () -> Magic.later(player.level(), 2 * how.index(), () -> spell.action.cast(player, power)));
        }
        if (cast.has(Rune.ECHO)) for (int i = 0; i < cast.copies(); i++)
            Magic.as(cast.how(i), () -> Magic.later(player.level(), 26, () -> {
                if (player.isAlive()) spell.action.cast(player, power * 0.5F);
            }));
        NeoForge.EVENT_BUS.post(new SpellEvent.Done(player, cast));
        return true;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            STATES.remove(player.getUUID());
            PacketDistributor.sendToPlayer(player, new Payloads.Select(player.getData(ModContent.SELECTED)));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    /** Respawning or changing dimension rebuilds the client player: show it the mana again. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }
}
