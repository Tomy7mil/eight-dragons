package dragonheroes;

import dragonheroes.tale.Tales;
import dragonpacks.TidyEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The only class of the server that touches Dragon Packs; not loaded without it. */
final class PackLink {
    private PackLink() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(TidyEvent.class, event -> Tales.did(event.player(), "tidy", 1));
    }
}
