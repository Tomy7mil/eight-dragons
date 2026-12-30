package dragondeep.block;

import dragondeep.noise.Lamps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A light of the Echo that goes out when somebody is loud, or when something comes near that should not be seen. What a player has set up stays on. */
public interface Shy {
    BooleanProperty LIT = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, STEADY = BooleanProperty.create("steady");

    static void shut(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), 140 + level.getRandom().nextInt(160));
    }

    /** Whether it dares to shine again. */
    static void dare(BlockState state, ServerLevel level, BlockPos pos) {
        // one that is dead stays dead
        if (state.getValue(LIT) || state.getValue(STEADY)) return;
        if (Lamps.danger(level, pos)) level.scheduleTick(pos, state.getBlock(), 60 + level.getRandom().nextInt(60));
        else level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
    }
}
