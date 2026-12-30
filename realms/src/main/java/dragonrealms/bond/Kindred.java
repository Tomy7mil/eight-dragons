package dragonrealms.bond;

import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/** The body of a {@link Soul}: never saved with the world. */
public interface Kindred {
    /** on the server, or null */
    @Nullable
    Soul bond();

    Mob entity();
}
