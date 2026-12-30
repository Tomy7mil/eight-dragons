package dragonheroes;

import dragongrimoires.SpellEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

/** The only class that touches Dragon Grimoires; not loaded without it. */
final class GrimoireLink {
    private GrimoireLink() {
    }

    static net.minecraft.world.item.ItemStack scroll(net.minecraft.server.level.ServerPlayer player) {
        return dragongrimoires.item.ScrollItem.of(dragongrimoires.spell.Inscription.random(player.getRandom(), 0, null));
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SpellEvent.Prepare.class, event -> {
            if (Crafts.free(event.caster())) event.mana = 0;
        });
        NeoForge.EVENT_BUS.addListener(SpellEvent.Done.class, event -> Crafts.cast(event.caster()));
    }
}
