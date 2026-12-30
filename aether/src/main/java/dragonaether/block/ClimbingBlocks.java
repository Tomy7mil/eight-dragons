package dragonaether.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.FellFromLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The two plants on which one can climb: the fringe that hangs down, and the spiral that goes up. */
public final class ClimbingBlocks {
    private static final VoxelShape HANGS = Block.column(10, 5, 16), HANGS_LONG = Block.column(12, 0, 16), STANDS = Block.column(8, 0, 15), STANDS_LONG = Block.column(8, 0, 16);

    private ClimbingBlocks() {
    }

    private static int bonemealed(RandomSource random) {
        int n = 1;
        for (float chance = 1; random.nextFloat() < chance; chance *= 0.83F) n++;
        return n;
    }

    private abstract static class Head extends GrowingPlantHeadBlock {
        Head(Properties properties, Direction way, VoxelShape shape) {
            super(properties, way, shape, false, 0.1);
        }

        @Override
        protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
            return bonemealed(random);
        }

        @Override
        protected boolean canGrowInto(BlockState state) {
            return state.isAir();
        }
    }

    public static class Fringe extends Head {
        public Fringe(Properties properties) {
            super(properties, Direction.DOWN, HANGS);
        }

        @Override
        protected Block getBodyBlock() {
            return Groves.FRINGE_BODY.get();
        }

        @Override
        protected FellFromLocation getFellFromLocation(BlockState state, Level level, BlockPos pos, LivingEntity mob) {
            return FellFromLocation.WEEPING_VINES;
        }
    }

    public static class FringeBody extends GrowingPlantBodyBlock {
        public FringeBody(Properties properties) {
            super(properties, Direction.DOWN, HANGS_LONG, false);
        }

        @Override
        protected GrowingPlantHeadBlock getHeadBlock() {
            return Groves.FRINGE.get();
        }

        @Override
        protected FellFromLocation getFellFromLocation(BlockState state, Level level, BlockPos pos, LivingEntity mob) {
            return FellFromLocation.WEEPING_VINES;
        }
    }

    public static class Spiral extends Head {
        public Spiral(Properties properties) {
            super(properties, Direction.UP, STANDS);
        }

        @Override
        protected Block getBodyBlock() {
            return Groves.SPIRAL_BODY.get();
        }

        @Override
        protected FellFromLocation getFellFromLocation(BlockState state, Level level, BlockPos pos, LivingEntity mob) {
            return FellFromLocation.TWISTING_VINES;
        }
    }

    public static class SpiralBody extends GrowingPlantBodyBlock {
        public SpiralBody(Properties properties) {
            super(properties, Direction.UP, STANDS_LONG, false);
        }

        @Override
        protected GrowingPlantHeadBlock getHeadBlock() {
            return Groves.SPIRAL.get();
        }

        @Override
        protected FellFromLocation getFellFromLocation(BlockState state, Level level, BlockPos pos, LivingEntity mob) {
            return FellFromLocation.TWISTING_VINES;
        }
    }
}
