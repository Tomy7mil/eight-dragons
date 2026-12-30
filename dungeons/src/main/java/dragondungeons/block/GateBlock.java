package dragondungeons.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A curtain of light that lets nobody through until the floor has been won. */
public class GateBlock extends TransparentBlock {
    public GateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState other, Direction side) {
        return other.is(this) || super.skipRendering(state, other, side);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}
