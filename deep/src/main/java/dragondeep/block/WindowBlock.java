package dragondeep.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A window behind which there is still light. In some of them somebody stands, until one looks from close by. */
public class WindowBlock extends LampBlock {
    public static final BooleanProperty WHO = BooleanProperty.create("who"), LOW = BooleanProperty.create("low");

    public WindowBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LIT, true).setValue(STEADY, false).setValue(WHO, false).setValue(LOW, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WHO, LOW);
    }

    /** Whoever stood there has gone. After a long while there may be somebody again. */
    public static void leave(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(WHO, false), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
    }
}
