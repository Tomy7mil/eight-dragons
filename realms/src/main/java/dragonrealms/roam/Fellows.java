package dragonrealms.roam;

import dragonheroes.Chimes;
import dragonrealms.people.Deed;
import dragonrealms.people.Minds;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Players who go along with a party: one goal for all, everybody looks after everybody, and what there is in the end is shared. How it goes on is the business of {@link Outing}. */
final class Fellows {
    /** what each player has on the screen now */
    private static final Map<UUID, RoamNet.Panel> PANELS = new HashMap<>();
    private static final Map<UUID, RoamNet.Near> NEARS = new HashMap<>();
    /** seconds since a player was close enough to the others, or in the game at all */
    private static final Map<UUID, Integer> APART = new HashMap<>();

    private Fellows() {
    }

    static void clear() {
        PANELS.clear();
        NEARS.clear();
        APART.clear();
    }

    /** The party that a player goes with, or null. */
    @Nullable
    static Party of(ServerPlayer player) {
        for (Party p : Parties.of(player.level()).all()) if (p.fellow(player.getUUID())) return p;
        return null;
    }

    /** One player joins, and with them whoever walks at their side. */
    static void join(ServerPlayer player, Guide g) {
        for (ServerPlayer p : g.level.players()) {
            if (p != player && (p.isSpectator() || p.distanceToSqr(player) > 24 * 24 || of(p) != null || g.party.foe(p.getUUID()))) continue;
            g.party.fellows.put(p.getUUID(), 0);
            APART.remove(p.getUUID());
            Speech.tell(p, g.party.goal != null ? "joined.escort" : "joined", 0xA8E8A0, g.party.first().shortName(), Speech.purpose(g.party));
            Chimes.tell(p, Chimes.BOND);
            dragonheroes.Chronicle.learn(p, "travellers");
            Meetings.One o = g.meetings.one(p);
            o.stage = Meetings.Stage.KNOWN;
            o.mood = Meetings.Mood.WARM;
            g.outing().join(p, p == player);
        }
        for (Wanderer w : g.folk) Minds.remember(player, w.soul(), Deed.COMPANY);
        g.meetings.met(player, "fellow", null);
        Parties.of(g.level).setDirty();
    }

    static void leave(ServerPlayer player, Party p, @Nullable String key) {
        p.fellows.remove(player.getUUID());
        APART.remove(player.getUUID());
        if (p.guide != null && p.guide.outing != null) p.guide.outing.gone(player.getUUID());
        hide(player);
        if (key != null) Speech.tell(player, key, 0xD8C8A8);
        Parties.of(player.level()).setDirty();
    }

    /** Nothing more on the screen. */
    static void hide(ServerPlayer player) {
        panel(player, RoamNet.Panel.NOTHING);
        near(player, RoamNet.Near.NOTHING);
    }

    static void panel(ServerPlayer player, RoamNet.Panel panel) {
        RoamNet.Panel was = PANELS.put(player.getUUID(), panel);
        if (!panel.equals(was) && (was != null || !panel.phases().isEmpty())) send(player, panel);
    }

    static void near(ServerPlayer player, RoamNet.Near near) {
        RoamNet.Near was = NEARS.put(player.getUUID(), near);
        if (!near.equals(was) && (was != null || !near.equals(RoamNet.Near.NOTHING))) send(player, near);
    }

    static void send(ServerPlayer player, CustomPacketPayload what) {
        PacketDistributor.sendToPlayer(player, what);
    }

    /** Somebody has come into the game, or into another world: the screen knows nothing yet. */
    static void fresh(ServerPlayer player) {
        PANELS.remove(player.getUUID());
        NEARS.remove(player.getUUID());
    }

    /** Whoever does a part of it is counted. */
    static void helped(ServerPlayer player, int much) {
        Party p = of(player);
        if (p == null || much <= 0 || p.guide == null || p.stage != Party.Stage.WORK && (p.stage != Party.Stage.GO || p.goal != null || p.purpose == Purpose.WANDER) || p.guide.head == null || p.guide.head.distanceToSqr(player) > 64 * 64) return;
        p.fellows.merge(player.getUUID(), much, Integer::sum);
        p.count(Party.Tally.GOT, much);
        p.guide.outing().helped(player, much);
    }

    /** What a player says with the key, or answers. */
    static void say(ServerPlayer player, RoamNet.Say say) {
        Party p = of(player);
        if (p == null || p.guide == null || !player.isAlive() || player.isSpectator()) return;
        if (say.question() != 0) p.guide.outing().answer(player, say.question(), say.what());
        else if (say.what() >= 0 && say.what() < RoamNet.Word.values().length) p.guide.outing().word(player, RoamNet.Word.values()[say.what()], say.entity() < 0 ? null : player.level().getEntity(say.entity()));
    }

    /** Once in a second for a party with bodies. */
    static void tick(Guide g) {
        Party p = g.party;
        for (UUID id : List.copyOf(p.fellows.keySet())) {
            ServerPlayer player = g.level.getServer().getPlayerList().getPlayer(id);
            if (player == null) {
                // out of the game: they have not forgotten who was with them when that player is soon back
                if (APART.merge(id, 1, Integer::sum) > 300) {
                    p.fellows.remove(id);
                    APART.remove(id);
                    g.outing().gone(id);
                }
                continue;
            }
            if (!player.isAlive() || player.level() != g.level || player.isSpectator()) {
                leave(player, p, "lost");
                continue;
            }
            double far = g.head == null ? 0 : g.head.distanceTo(player);
            int apart = far > 64 ? APART.merge(id, 1, Integer::sum) : 0;
            if (apart == 0) APART.remove(id);
            if (apart == 25) Speech.tell(player, "wait.far", 0xE8C878, p.first().shortName());
            if (apart > 200 || far > Parties.GO) leave(player, p, "lost");
        }
        if (p.fellows.isEmpty() && g.outing != null) {
            g.outing.close();
            g.outing = null;
        }
        Outing.help(g);
    }

    /** Whether they wait for somebody who has only just gone, or who has just come back. */
    static boolean expects(ServerLevel level, Party p) {
        if (p.fellows.isEmpty()) return false;
        boolean any = false;
        for (UUID id : List.copyOf(p.fellows.keySet())) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.level() == level && player.isAlive() && p.flat(player.position()) < Parties.GO) any = true;
            else if (APART.merge(id, 1, Integer::sum) > 60) {
                p.fellows.remove(id);
                APART.remove(id);
                if (player != null) hide(player);
            }
        }
        return any || !p.fellows.isEmpty();
    }

    /** Their bodies are gone: nobody walks with somebody whom one cannot see. @param stops the whole world stops: they go on together the next time */
    static void shut(Guide g, boolean stops) {
        if (!stops) for (UUID id : List.copyOf(g.party.fellows.keySet())) if (g.level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player && !player.hasDisconnected()) leave(player, g.party, g.party.folk.isEmpty() ? null : "lost");
        if (g.outing != null) g.outing.close();
        g.outing = null;
    }
}
