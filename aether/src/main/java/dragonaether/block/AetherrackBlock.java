package dragonaether.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Bone meal on it brings the ground of a grove over from next to it. */
public class AetherrackBlock extends Block implements BonemealableBlock {
    public AetherrackBlock(Properties properties) {
        super(properties);
    }

    private static List<Block> around(LevelReader level, BlockPos pos) {
        List<Block> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) if (level.getBlockState(p).getBlock() instanceof GroveFloorBlock floor) all.add(floor);
        return all;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return !level.getBlockState(pos.above()).isSolidRender() && !around(level, pos).isEmpty();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        List<Block> floors = around(level, pos);
        if (!floors.isEmpty()) level.setBlockAndUpdate(pos, floors.get(random.nextInt(floors.size())).defaultBlockState());
    }

    @Override
    public Type getType() {
        return Type.NEIGHBOR_SPREADER;
    }
}
