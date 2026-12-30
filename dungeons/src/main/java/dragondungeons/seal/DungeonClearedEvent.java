package dragondungeons.seal;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Somebody was there when the last seal of a dungeon fell. Fired on the game bus, once for each player, for other mods. */
public final class DungeonClearedEvent extends Event {
    private final ServerPlayer player;
    private final String dungeon;
    private final int rank;

    public DungeonClearedEvent(ServerPlayer player, String dungeon, int rank) {
        this.player = player;
        this.dungeon = dungeon;
        this.rank = rank;
    }

    public ServerPlayer player() {
        return this.player;
    }

    /** its name, as in {@code structure.dragon_dungeons.<name>} */
    public String dungeon() {
        return this.dungeon;
    }

    public int rank() {
        return this.rank;
    }
}
