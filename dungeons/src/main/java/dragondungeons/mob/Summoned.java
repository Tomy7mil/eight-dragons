package dragondungeons.mob;

import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/** A creature that another one may have called: whoever counts a wave counts it too. */
public interface Summoned {
    /** @return who called it, or null if nobody did or if that one is gone */
    @Nullable
    Mob summoner();
}
