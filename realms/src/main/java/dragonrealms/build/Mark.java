package dragonrealms.build;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.List;

/**
 * A sign, a signpost or a board that belongs to a place, and where it goes.
 *
 * @param group  of several with the same number the first one that finds room is enough
 * @param at     its lowest block, or the middle one of these
 * @param facing where its face looks; of those that stick out of a wall, away from the wall
 * @param text   id of the building or of the words on it
 * @param arms   of a signpost: where its arms point
 */
public record Mark(Sort sort, int group, BlockPos at, Direction facing, String text, List<Arm> arms) {
    public enum Sort {
        /** arms with names on a post, three blocks high */
        POST,
        /** a board with a roof, three blocks broad and two high: news, or the name of the place */
        BOARD, WELCOME,
        /** hangs over a door */
        TRADE,
        /** the great sign of the tavern */
        TAVERN,
        /** says who may not come in */
        PLATE
    }

    /** @param turn degrees as the game counts them: 0 is the south, 90 the west */
    public record Arm(String to, float turn) {
    }
}
