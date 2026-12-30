package dragonrealms.crime;

import dragondungeons.seal.DungeonClearedEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Only loaded together with Dragon Dungeons. */
final class DungeonLink {
    private DungeonLink() {
    }

    static void listen() {
        NeoForge.EVENT_BUS.addListener(DungeonClearedEvent.class, event -> Errands.cleared(event.player(), event.dungeon()));
    }
}
