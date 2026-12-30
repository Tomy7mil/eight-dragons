package dragonheroes.tale;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** What the mod with the people does for the story: it knows where they live, and gives a body to those who are told of. See {@link Tales#cast}. */
public interface Cast {
    /**
     * @param state one of {@link Aim}
     * @param name  of the place, or empty
     */
    record Spot(int state, @Nullable BlockPos at, String name) {
        public static final Spot LOOKING = new Spot(Aim.LOOKING, null, ""), NOWHERE = new Spot(Aim.NOWHERE, null, "");
    }

    /** The closest place with people, or something in it. @param what tavern, board, temple, ruler or nothing */
    Spot realm(ServerPlayer player, String what);

    /** Asked once a second for as long as this player has to speak with somebody of the story: keeps them close. */
    Spot call(ServerPlayer player, Story.Scene scene);
}
