package dragonrealms.friends;

import dragonheroes.Chimes;
import dragonrealms.date.Dates;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Whatever touches another player waits for their yes. A question goes away by itself; whoever has said no is not asked the same for a good while, and whoever does not want to be
 * asked at all says so once in the settings.
 */
public final class Asks {
    /** ticks: to answer; before the same can be asked again after a no, and after no answer */
    static final int TIME = 600, REFUSED = 12000, MISSED = 1200;
    private static final int NEAR = 32;

    /** @param far whether it may also be asked, and answered, from anywhere; yes: gets both when they are there and have agreed */
    private record Question(int id, UUID from, UUID to, String kind, int until, boolean far, java.util.function.BiConsumer<ServerPlayer, ServerPlayer> yes) {
    }

    private record Subject(UUID from, UUID to, String kind) {
    }

    private static final List<Question> OPEN = new ArrayList<>();
    /** until when, in ticks of the server */
    private static final Map<Subject, Integer> CLOSED = new HashMap<>();
    private static final Set<UUID> QUIET = new HashSet<>();
    private static int count;

    private Asks() {
    }

    static void clear() {
        OPEN.clear();
        CLOSED.clear();
        QUIET.clear();
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("friend.dragon_realms." + key, with);
    }

    private static int now(ServerPlayer player) {
        return player.level().getServer().getTickCount();
    }

    static void quiet(ServerPlayer player, boolean on) {
        if (on) QUIET.add(player.getUUID());
        else QUIET.remove(player.getUUID());
        // what has been asked before goes too
        if (on) for (Question q : List.copyOf(OPEN)) if (q.to.equals(player.getUUID())) drop(player.level().getServer(), q);
    }

    public static boolean quiet(ServerPlayer player) {
        return QUIET.contains(player.getUUID());
    }

    /** Why that cannot be asked now, or null if it can. */
    @Nullable
    static Component bar(ServerPlayer from, ServerPlayer to, String kind) {
        if (quiet(to)) return text("bar.quiet");
        Integer until = CLOSED.get(new Subject(from.getUUID(), to.getUUID(), kind));
        if (until != null && until > now(from)) return text("bar.refused");
        // three times no is no to everything
        if (CLOSED.entrySet().stream().filter(e -> e.getKey().from.equals(from.getUUID()) && e.getKey().to.equals(to.getUUID()) && e.getValue() > now(from) + MISSED).count() >= 3) return text("bar.refused");
        if (open(from, to) != null) return text("bar.asked");
        for (Question q : OPEN) if (q.to.equals(to.getUUID())) return text("bar.busy");
        if (to.isSpectator() || !to.isAlive() || to.isSleeping() || Duel.on(to) || Barter.on(to) || Dates.in(to) != null && !kind.equals("toast") || Friends.fights(to)) return text("bar.busy");
        return null;
    }

    @Nullable
    private static Question open(ServerPlayer from, ServerPlayer to) {
        for (Question q : OPEN) if (q.from.equals(from.getUUID()) && q.to.equals(to.getUUID())) return q;
        return null;
    }

    /** What that player has been asked by the other one and has not answered yet: its number and its text, or null. */
    @Nullable
    static Object[] waiting(ServerPlayer to, ServerPlayer from) {
        Question q = open(from, to);
        return q == null ? null : new Object[]{q.id, line(from, q.kind, LINES.getOrDefault(q.id, new Object[0]))};
    }

    private static final Map<Integer, Object[]> LINES = new HashMap<>();

    private static Component line(ServerPlayer from, String kind, Object... more) {
        Object[] all = new Object[more.length + 1];
        all[0] = from.getDisplayName();
        System.arraycopy(more, 0, all, 1, more.length);
        return text("ask." + kind, all);
    }

    /**
     * Asks another player.
     *
     * @param kind what about: {@code friend.dragon_realms.ask.<kind>} is what they read, with the name of who asks and then what is in {@code more}
     * @param yes  what happens if they agree and both are still there
     * @return what the one who asks is told: that it has been asked, or why not
     */
    public static Component ask(ServerPlayer from, ServerPlayer to, String kind, boolean far, java.util.function.BiConsumer<ServerPlayer, ServerPlayer> yes, Object... more) {
        Component bar = bar(from, to, kind);
        if (bar != null) return bar;
        Question q = new Question(++count, from.getUUID(), to.getUUID(), kind, now(from) + TIME, far, yes);
        OPEN.add(q);
        LINES.put(q.id, more);
        FriendNet.send(to, new FriendNet.Question(q.id, from.level() == to.level() ? from.getId() : -1, kind, line(from, kind, more), TIME));
        Chimes.tell(to, Chimes.WHISTLE, 0.5F, 1.3F);
        return text("asked", to.getDisplayName());
    }

    static void answer(ServerPlayer player, int id, boolean yes) {
        for (Question q : List.copyOf(OPEN)) if (q.id == id && q.to.equals(player.getUUID())) {
            forget(q);
            FriendNet.send(player, new FriendNet.Settled(id));
            ServerPlayer from = player.level().getServer().getPlayerList().getPlayer(q.from);
            if (from == null) return;
            if (!yes) {
                CLOSED.put(new Subject(q.from, q.to, q.kind), now(player) + REFUSED);
                from.sendOverlayMessage(text("no", player.getDisplayName()).withColor(0xE9D8B0));
                return;
            }
            if (!stands(q, from, player)) {
                player.sendOverlayMessage(text("gone").withColor(0xE9D8B0));
                return;
            }
            dragonrealms.Safely.run("What two players have agreed to", () -> q.yes.accept(from, player));
            return;
        }
        FriendNet.send(player, new FriendNet.Settled(id));
    }

    private static boolean stands(Question q, ServerPlayer from, ServerPlayer to) {
        return from.isAlive() && to.isAlive() && !from.isSpectator() && !to.isSpectator() && (q.far || from.level() == to.level() && from.distanceToSqr(to) < NEAR * NEAR);
    }

    private static void forget(Question q) {
        OPEN.remove(q);
        LINES.remove(q.id);
    }

    private static void drop(MinecraftServer server, Question q) {
        forget(q);
        ServerPlayer to = server.getPlayerList().getPlayer(q.to);
        if (to != null) FriendNet.send(to, new FriendNet.Settled(q.id));
    }

    static void tick(MinecraftServer server) {
        if (OPEN.isEmpty()) return;
        int now = server.getTickCount();
        for (Question q : List.copyOf(OPEN)) {
            ServerPlayer from = server.getPlayerList().getPlayer(q.from), to = server.getPlayerList().getPlayer(q.to);
            if (from == null || to == null || !stands(q, from, to)) {
                drop(server, q);
                continue;
            }
            if (now < q.until) continue;
            drop(server, q);
            CLOSED.put(new Subject(q.from, q.to, q.kind), now + MISSED);
            from.sendOverlayMessage(text("silent", to.getDisplayName()).withColor(0xE9D8B0));
        }
        CLOSED.values().removeIf(until -> until < now);
    }

    static void gone(ServerPlayer player) {
        for (Question q : List.copyOf(OPEN)) if (q.from.equals(player.getUUID()) || q.to.equals(player.getUUID())) drop(player.level().getServer(), q);
        QUIET.remove(player.getUUID());
    }
}
