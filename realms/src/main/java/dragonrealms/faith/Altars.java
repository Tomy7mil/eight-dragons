package dragonrealms.faith;

import dragonheroes.Race;
import dragonrealms.faith.block.Fitting;
import dragonrealms.faith.block.Role;
import dragonrealms.realm.Faith;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/**
 * The pieces of the temples, for those who build them. All of them look to the north until they are turned with {@link Fitting#FACING}, and are placed by one block:
 * confessional, statue, crucifix, candelabra, pulpit and bell are drawn up to two blocks high (leave air over them), and the pentagram three by three around its block, on the floor.
 */
public final class Altars {
    private Altars() {
    }

    /** @param role altar, font, confessional, bell, pentagram, pulpit, brazier, statue; also candelabra, crucifix, glass (a thin pane that fills its block; ask for "glass", "glass2" or "glass3") */
    public static BlockState block(Faith faith, String role) {
        return block(faith, role, Direction.NORTH, Race.HUMAN);
    }

    public static BlockState block(Faith faith, String role, Direction facing) {
        return block(faith, role, facing, Race.HUMAN);
    }

    /** @param god whose old god it is; only for {@link Faith#OLD} */
    public static BlockState block(Faith faith, String role, Direction facing, Race god) {
        BlockState state = FaithContent.fitting(faith, role.toLowerCase(Locale.ROOT)).defaultBlockState().setValue(Fitting.FACING, facing);
        return state.hasProperty(Fitting.GOD) ? state.setValue(Fitting.GOD, god.ordinal()) : state;
    }

    public static boolean isAltar(BlockState state, Faith faith) {
        return state.getBlock() instanceof Fitting f && f.role == Role.ALTAR && f.faith == faith;
    }
}
