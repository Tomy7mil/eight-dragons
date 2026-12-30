package dragonrelics.effect;

import dragongrimoires.SpellEvent;
import dragongrimoires.spell.CastManager;
import dragongrimoires.spell.Inscription;
import dragonrelics.Cooldowns;
import dragonrelics.Relic;
import dragonrelics.network.FxKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Map;
import java.util.WeakHashMap;

/** What relics do to spells. Only loaded together with Dragon Grimoires. */
public final class GrimoireEvents {
    private static final float ECHO = 0.7F;
    /** The very inscription that is being repeated, so that an echo is weaker and has no echo of its own. */
    private static final Map<ServerPlayer, Inscription> ECHOES = new WeakHashMap<>();

    private GrimoireEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SpellEvent.Prepare.class, event -> {
            event.mana *= 1 - Relic.ARCANE_CIRCLET.a(event.caster());
            event.cooldown *= Cooldowns.haste(event.caster()) * (1 - GearCombat.spellHaste(event.caster()));
            event.power *= 1 + GearCombat.spellPower(event.caster());
            if (ECHOES.get(event.caster()) == event.inscription()) event.power *= ECHO;
        });
        NeoForge.EVENT_BUS.addListener(SpellEvent.Done.class, event -> echo(event.caster(), event.inscription()));
    }

    /** The spell comes out once more, a bit weaker and for free. Those that are held come in pulses and have none. */
    private static void echo(ServerPlayer player, Inscription cast) {
        if (ECHOES.remove(player) == cast || cast.spell().channel > 0 || player.getRandom().nextFloat() >= Relic.ECHO_RING.a(player)) return;
        Power.later(player.level(), 3, () -> {
            Inscription again = new Inscription(cast.id(), cast.level(), cast.runes());
            if (!player.isAlive() || !CastManager.force(player, again)) return;
            ECHOES.put(player, again);
            Power.fx(player.level(), FxKind.ROAR, 0xB48AFF, 0xF4ECFF, null, Power.middle(player), Power.middle(player), 2, 14, player);
            Power.sound(player.level(), player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.8F);
        });
    }
}
