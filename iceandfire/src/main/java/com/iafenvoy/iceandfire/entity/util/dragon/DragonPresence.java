package com.iafenvoy.iceandfire.entity.util.dragon;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** The body of a dragon as the client sees it move: weight, steps, wings and breath. A server knows nothing of it. */
public interface DragonPresence {
    final class Maker {
        @Nullable
        public static Function<DragonBaseEntity, DragonPresence> client;
    }

    /** Once per tick, after the dragon has moved. */
    void tick();

    /** Where its mouth is on the screen. */
    Vec3 mouth();

    /** What light is left in its eyes: 1 while it lives, 0 when it has died. */
    float sight();

    /** Whether it closes its eyes for something that it does just now. */
    boolean shutsEyes();
}
