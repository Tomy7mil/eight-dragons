package dragonpacks;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** A player has put packs or chests in order. Fired on the game bus, for other mods. */
public final class TidyEvent extends Event {
    private final ServerPlayer player;

    public TidyEvent(ServerPlayer player) {
        this.player = player;
    }

    public ServerPlayer player() {
        return this.player;
    }
}
