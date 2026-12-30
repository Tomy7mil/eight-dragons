package dragondeep.block;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.noise.Noise;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A flower that is shy of noise: it opens and shines when nobody makes any, and shuts itself when somebody runs by. */
public class BloomBlock extends PlantBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public BloomBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(OPEN, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        this.listen(state, level, pos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        this.listen(state, level, pos);
    }

    private void listen(BlockState state, ServerLevel level, BlockPos pos) {
        boolean quiet = !DragonDeep.here(level) || Noise.quiet(level, pos);
        if (quiet != state.getValue(OPEN)) level.setBlock(pos, state.setValue(OPEN, quiet), Block.UPDATE_CLIENTS);
        if (!quiet) level.scheduleTick(pos, this, 100 + level.getRandom().nextInt(80));
    }

    /** Somebody has been loud close to it. */
    public static void shut(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(OPEN, false), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), 160 + level.getRandom().nextInt(120));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(OPEN) && random.nextInt(9) == 0) level.addParticle(Content.MOTE.get(), pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, (random.nextDouble() - 0.5) * 0.02, 0.02, (random.nextDouble() - 0.5) * 0.02);
    }
}
