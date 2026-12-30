package dragonrealms.friends;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Whoever follows somebody, or comes because they have been called, sees where they are, also behind walls, until they are there or have had enough of it. */
public final class Leads {
    private static final class Lead {
        final UUID to;
        /** come once, or stay with them */
        final boolean stays;
        final int until;
        int near;

        Lead(UUID to, boolean stays, int until) {
            this.to = to;
            this.stays = stays;
            this.until = until;
        }
    }

    private static final Map<UUID, Lead> ALL = new HashMap<>();

    private Leads() {
    }

    static void clear() {
        ALL.clear();
    }

    static dragonrealms.people.Talk.Choice choice(ServerPlayer player, ServerPlayer other) {
        Lead mine = ALL.get(player.getUUID());
        if (mine != null && mine.to.equals(other.getUUID())) return Friends.choice("unfollow", Asks.text("follow.off"), null, true, false, () -> {
            stop(player);
            return null;
        });
        return Friends.ask(player, other, "follow", Asks.text("follow"), null, (a, b) -> begin(b, a, true));
    }

    /** @param who goes, or stays with, the other one */
    private static void begin(ServerPlayer who, ServerPlayer to, boolean stays) {
        ALL.put(who.getUUID(), new Lead(to.getUUID(), stays, who.level().getServer().getTickCount() + (stays ? 24000 : 9600)));
        show(who, to);
    }

    /** From wherever one is: asks somebody to come. @return what is said to the one who calls */
    public static Component call(ServerPlayer player, ServerPlayer other) {
        return Asks.ask(player, other, "call", true, (a, b) -> {
            begin(b, a, false);
            a.sendOverlayMessage(Asks.text("call.comes", b.getDisplayName()).withColor(0xE9D8B0));
        });
    }

    private static void show(ServerPlayer who, ServerPlayer to) {
        FriendNet.send(who, new FriendNet.Lead(who.level() == to.level() ? to.getId() : -1, to.getGameProfile().name(), who.level() == to.level() ? to.blockPosition() : BlockPos.ZERO));
    }

    static void stop(ServerPlayer who) {
        if (ALL.remove(who.getUUID()) != null) FriendNet.send(who, new FriendNet.Lead(-1, "", BlockPos.ZERO));
    }

    static void gone(ServerPlayer player) {
        ALL.remove(player.getUUID());
    }

    /** Once a second. */
    static void tick(MinecraftServer server) {
        for (var e : List.copyOf(ALL.entrySet())) {
            ServerPlayer who = server.getPlayerList().getPlayer(e.getKey()), to = server.getPlayerList().getPlayer(e.getValue().to);
            Lead lead = e.getValue();
            if (who == null) {
                ALL.remove(e.getKey());
                continue;
            }
            if (to == null || !to.isAlive() || to.isSpectator() || !who.isAlive() || server.getTickCount() > lead.until || !lead.stays && who.level() == to.level() && who.distanceToSqr(to) < 36 && ++lead.near > 2) {
                stop(who);
                continue;
            }
            show(who, to);
        }
    }
}
