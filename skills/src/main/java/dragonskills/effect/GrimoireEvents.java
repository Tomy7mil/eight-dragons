package dragonskills.effect;

import dragongrimoires.SpellEvent;
import dragongrimoires.spell.CastManager;
import dragongrimoires.spell.Magic;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

/** Cheaper and faster spells, and experience for casting them. Only loaded together with Dragon Grimoires. */
public final class GrimoireEvents {
    private GrimoireEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, SpellEvent.Prepare.class, event -> {
            event.mana = MageSkills.price(event.caster(), Math.round(event.mana));
            event.cooldown = MageSkills.cooldown(event.caster(), Math.round(event.cooldown));
            if (MageWay.free(event.caster())) event.mana = event.cooldown = 0;
        });
        NeoForge.EVENT_BUS.addListener(SpellEvent.Done.class, event -> {
            MageSkills.onCast(event.caster(), event.inscription().mana());
            var spell = event.inscription().spell();
            MageWay.onCast(event.caster(), spell.channel > 0, () -> Magic.later(event.caster().level(), 14, () -> {
                if (event.caster().isAlive()) spell.cast(event.caster(), CastManager.power(event.caster(), spell.school) * event.inscription().strength() * 0.5F);
            }));
        });
    }
}
