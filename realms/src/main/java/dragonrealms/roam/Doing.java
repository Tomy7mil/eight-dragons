package dragonrealms.roam;

import dragonrealms.people.Busy;
import net.minecraft.server.level.ServerLevel;

/** One thing that somebody of a party does with the whole body, in every tick until it is over. */
interface Doing {
    /** @return whether there is still something to do */
    boolean tick(ServerLevel level, Wanderer who);

    /** Is over, or something else is more important. */
    default void end(Wanderer who) {
    }

    /** In one or two words, for those who go along. */
    default Busy busy(Wanderer who) {
        return Busy.NOTHING;
    }

    /** Whether a fight ends it: afterwards somebody has to give it out again. */
    default boolean fragile() {
        return true;
    }
}
