package dragonrealms.bond;

import dragonrealms.people.Citizen;
import dragonrealms.people.Said;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Short words that fit what is happening right now. Nobody says the same twice in a row, and small talk waits until it is quiet. */
public final class Quips {
    static final String KEY = "mind.dragon_realms.";
    /** by player: until which game time nobody says anything small */
    private static final Map<UUID, Long> QUIET = new HashMap<>();
    /** by player and kind of remark: until when it has been said */
    private static final Map<String, Long> SAID = new HashMap<>();

    private Quips() {
    }

    static void clear() {
        QUIET.clear();
        SAID.clear();
    }

    /** One of the lines of a list, with something put in. */
    public static Component line(Citizen who, String key, Object... with) {
        return Said.pick(KEY + key, who.getRandom(), with);
    }

    /** Whether there are such words at all. */
    public static boolean has(String key) {
        return Said.count(KEY + key) > 0;
    }

    /** Right now, whatever else is said. */
    public static void tell(Citizen who, String key, Object... with) {
        if (has(key)) Said.tell(who, line(who, key, with));
    }

    /** Over the head, and in the chat as well, as everybody writes there who has seen something: whoever looks somewhere else reads it. */
    public static void write(Citizen who, ServerPlayer to, Component line) {
        Said.tell(who, line);
        Component name = who instanceof Companion c && c.bond() != null ? Component.literal(c.bond().shortName()) : who.getName();
        to.sendSystemMessage(Component.translatable("chat.type.text", name, line).withColor(0xE9DEC4));
    }

    /**
     * Something small, to the one they go with: only if nobody has spoken for a moment and it has not been said lately.
     *
     * @param again ticks until something of this kind is said again to the same player
     */
    public static boolean say(Citizen who, String key, int again, Object... with) {
        ServerPlayer to = who instanceof Companion c ? c.lead() : null;
        if (to == null && who.level() instanceof ServerLevel level && level.getNearestPlayer(who, 24) instanceof ServerPlayer near) to = near;
        return to != null && say(who, to, key, again, with);
    }

    static boolean say(Citizen who, @Nullable ServerPlayer to, String key, int again, Object... with) {
        if (to == null || !BondConfig.CHATTER.get() || !who.awake() || !has(key) || to.distanceToSqr(who) > 24 * 24) return false;
        // not at the table of two others
        if (who.drive != null || dragonrealms.date.Dates.in(to) != null) return false;
        long now = who.level().getGameTime();
        String kind = to.getUUID() + key;
        if (wait(QUIET.get(to.getUUID()), now) || wait(SAID.get(kind), now)) return false;
        if (SAID.size() > 2000) SAID.clear();
        SAID.put(kind, now + again);
        hush(to, 90);
        tell(who, key, with);
        return true;
    }

    /** a clock that has been set back means nothing */
    private static boolean wait(@Nullable Long until, long now) {
        return until != null && until > now && until < now + 200000;
    }

    /** Somebody has said something that matters: the rest listens for so long. */
    public static void hush(ServerPlayer to, int ticks) {
        long until = to.level().getGameTime() + ticks;
        QUIET.merge(to.getUUID(), until, (a, b) -> a > until + 6000 ? b : Math.max(a, b));
    }
}
