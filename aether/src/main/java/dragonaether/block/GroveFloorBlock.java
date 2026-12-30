package dragonaether.block;

import dragonaether.world.Grove;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The floor of one of the two groves: it dies under a stone that lies on it, and bone meal lets plants grow around. */
public class GroveFloorBlock extends Block implements BonemealableBlock {
    private final boolean dawn;

    public GroveFloorBlock(boolean dawn, Properties properties) {
        super(properties);
        this.dawn = dawn;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockState(pos.above()).isSolidRender()) level.setBlockAndUpdate(pos, Ground.AETHERRACK.get().defaultBlockState());
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return level.getBlockState(pos.above()).isAir() && level.isInsideBuildHeight(pos.above());
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        for (int i = 0; i < 24; i++) {
            BlockPos at = pos.offset(random.nextInt(3) + random.nextInt(3) - 2, 1 + random.nextInt(2) - random.nextInt(2), random.nextInt(3) + random.nextInt(3) - 2);
            BlockState plant = Grove.plant(this.dawn, random);
            if (level.isEmptyBlock(at) && level.getBlockState(at.below()).getBlock() instanceof GroveFloorBlock && plant.canSurvive(level, at)) level.setBlock(at, plant, Block.UPDATE_ALL);
        }
    }

    @Override
    public Type getType() {
        return Type.NEIGHBOR_SPREADER;
    }
}
