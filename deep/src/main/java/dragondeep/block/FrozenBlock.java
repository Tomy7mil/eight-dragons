package dragondeep.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Something dark stands in this crystal, as tall as a grown man: head and shoulders above, the rest below. */
public class FrozenBlock extends RingingBlock {
    public static final BooleanProperty LOW = WindowBlock.LOW;

    public FrozenBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LOW, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOW);
    }
}
