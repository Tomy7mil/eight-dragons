package dragonordeal;

import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundTransferPacket;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Through which address each one came in, to send them there again. */
public final class Doors {
    private record Door(String host, int port) {
    }

    private static final Map<Connection, Door> CAME = Collections.synchronizedMap(new WeakHashMap<>());

    private Doors() {
    }

    public static void came(Connection connection, String host, int port) {
        // other programs hang their own things behind the name
        int end = host.indexOf('\0');
        CAME.put(connection, new Door(end < 0 ? host : host.substring(0, end), port));
    }

    /** They come back by themselves: whoever keeps the door lets them wait until the new world is there. */
    static void again(ServerPlayer player, Component why) {
        Door door = CAME.get(player.connection.getConnection());
        if (door == null || door.host.isBlank()) player.connection.disconnect(why);
        else player.connection.send(new ClientboundTransferPacket(door.host, door.port, Map.of()));
    }
}
