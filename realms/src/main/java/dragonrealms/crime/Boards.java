package dragonrealms.crime;

import dragonrealms.build.Atlas;
import dragonrealms.faith.Devotion;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** What one reads on the notice board of a place: its map, its rules and what it asks for. */
public final class Boards {
    private static final double REACH = 8;
    /** the board that each player looked at last */
    private static final Map<UUID, Sight> BEFORE = new HashMap<>();

    private record Sight(BlockPos board, Realm realm) {
    }

    private Boards() {
    }

    static void clear() {
        BEFORE.clear();
    }

    /** Somebody has a look at a board. @param board its middle block below */
    public static void open(ServerPlayer player, Realm realm, BlockPos board) {
        Realms.of(player.level()).meet(realm);
        BEFORE.put(player.getUUID(), new Sight(board.immutable(), realm));
        send(player, realm, true);
    }

    /** @param errand the one that was pressed, or zero for a look at the map */
    static void read(ServerPlayer player, long errand) {
        Sight sight = BEFORE.get(player.getUUID());
        boolean before = sight != null && sight.board.closerToCenterThan(player.position(), REACH);
        // some boards stand a bit outside the place
        Realm realm = before ? sight.realm : Realms.of(player.level()).at(player.position());
        if (realm == null) return;
        if (errand != 0 && before) Errands.press(player, realm, errand);
        send(player, realm, before);
    }

    private static void send(ServerPlayer player, Realm realm, boolean board) {
        Realms.Standing now = Realms.of(player.level()).standing(realm, player);
        long left = now.leave() - player.level().getGameTime();
        int leave = !realm.kind().walled() || Devotion.of(player).in(realm.faith()) ? -1 : left > 0 ? (int) (left / 1000) + 1 : 0;
        PacketDistributor.sendToPlayer(player, new Payloads.Plan(board, realm.name(), realm.kind().ordinal(), realm.faith().ordinal(), realm.race().ordinal(), realm.centre(), now.regard(), now.bounty(), leave, dragonrealms.realm.Pardon.days(now, player.level().getGameTime()),
                Optional.ofNullable(Atlas.of(player.level(), realm)), board ? Errands.offers(player, realm) : List.of()));
    }
}
