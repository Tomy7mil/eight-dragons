package dragondungeons.seal;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Somebody was there when a floor of a dungeon was won, also the last one. Fired on the game bus, once for each player, for other mods. */
public final class SealBrokenEvent extends Event {
    private final ServerPlayer player;
    private final String dungeon;
    private final int floor, strength;

    public SealBrokenEvent(ServerPlayer player, String dungeon, int floor, int strength) {
        this.player = player;
        this.dungeon = dungeon;
        this.floor = floor;
        this.strength = strength;
    }

    public ServerPlayer player() {
        return this.player;
    }

    /** its name, as in {@code structure.dragon_dungeons.<name>} */
    public String dungeon() {
        return this.dungeon;
    }

    public int floor() {
        return this.floor;
    }

    public int strength() {
        return this.strength;
    }
}
