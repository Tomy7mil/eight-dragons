package dragonrealms.saga;

import dragonrealms.people.Skill;
import net.minecraft.server.level.ServerPlayer;

/** What a friendly duel between two players teaches both: some, three times a day. */
public final class Spars {
    private Spars() {
    }

    public static void taught(ServerPlayer player, boolean won) {
        if (Mentor.may(player, "duel", 3)) Skill.teach(player, "spar", won ? 20 : 14);
    }
}
