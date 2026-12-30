package dragonrealms.bond;

import dragonheroes.Chimes;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Questions between two players: one asks, the other one answers yes or no. Forgotten when the world closes. */
final class Vows {
    /** @param answer gets the one who was asked, and what they said */
    private record Question(UUID to, long until, BiConsumer<ServerPlayer, Boolean> answer) {
    }

    private static final Map<Integer, Question> OPEN = new HashMap<>();
    private static int count;

    private Vows() {
    }

    static void clear() {
        OPEN.clear();
    }

    static void ask(ServerPlayer to, String what, net.minecraft.network.chat.Component line, BiConsumer<ServerPlayer, Boolean> answer) {
        OPEN.entrySet().removeIf(e -> e.getValue().until < to.level().getGameTime());
        int id = ++count;
        OPEN.put(id, new Question(to.getUUID(), to.level().getGameTime() + 2400, answer));
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(to, new BondNet.Ask(id, what, line));
        Chimes.tell(to, Chimes.BOND);
    }

    static void answer(ServerPlayer player, int id, boolean yes) {
        Question q = OPEN.remove(id);
        if (q != null && q.to.equals(player.getUUID())) q.answer.accept(player, yes);
    }

    /** With the ring in the hand, to another player. */
    static void propose(ServerPlayer player, ServerPlayer to) {
        player.sendOverlayMessage(Kinship.propose(player, to).copy().withColor(0xE8C878));
    }
}
