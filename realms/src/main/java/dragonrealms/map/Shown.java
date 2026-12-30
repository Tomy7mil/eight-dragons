package dragonrealms.map;

import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** To whom a player shows the marks that are only for their own eyes otherwise. */
public final class Shown {
    private Shown() {
    }

    public static boolean to(ServerPlayer player, UUID other) {
        return Pins.of(player.level().getServer()).shows(player.getUUID(), other);
    }

    public static void show(ServerPlayer player, UUID other, boolean on) {
        Pins.of(player.level().getServer()).show(player.getUUID(), other, on);
    }

    /** How many there are. */
    public static int count(ServerPlayer player) {
        return Pins.of(player.level().getServer()).own(player.getUUID());
    }
}
