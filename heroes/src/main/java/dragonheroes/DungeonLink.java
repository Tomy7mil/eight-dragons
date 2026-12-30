package dragonheroes;

import dragondungeons.seal.DungeonClearedEvent;
import dragondungeons.seal.SealBrokenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The only class that touches Dragon Dungeons; not loaded without it. */
final class DungeonLink {
    private DungeonLink() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(SealBrokenEvent.class, event -> {
            Dealings.teach(event.player(), "seal", 15 + 3 * event.strength());
            if (!Dealings.PATH) Gestas.did(event.player(), "seal", 1);
        });
        NeoForge.EVENT_BUS.addListener(DungeonClearedEvent.class, event -> Gestas.did(event.player(), "dungeon", 1));
    }
}
