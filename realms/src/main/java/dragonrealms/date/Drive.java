package dragonrealms.date;

import dragonrealms.people.Citizen;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** What moves the body of somebody for a while instead of their own head: an evening at a table, a dance, an embrace. A fight or a fright ends it at once. */
public interface Drive {
    /** @return false when they are their own again */
    boolean tick(ServerLevel level, Citizen who);

    /** A player has clicked on them meanwhile. */
    default void touched(ServerPlayer by, Citizen who) {
    }
}
