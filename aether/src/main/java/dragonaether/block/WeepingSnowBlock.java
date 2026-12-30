package dragonaether.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Snow that was the frame of a portal once, and has not forgotten it. */
public class WeepingSnowBlock extends Block {
    public WeepingSnowBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) != 0) return;
        Direction side = Direction.getRandom(random);
        BlockPos next = pos.relative(side);
        if (side == Direction.UP || level.getBlockState(next).isFaceSturdy(level, next, side.getOpposite())) return;
        double x = side.getStepX() == 0 ? random.nextDouble() : 0.5 + side.getStepX() * 0.6, y = side.getStepY() == 0 ? random.nextDouble() : 0.5 + side.getStepY() * 0.6, z = side.getStepZ() == 0 ? random.nextDouble() : 0.5 + side.getStepZ() * 0.6;
        level.addParticle(ParticleTypes.DRIPPING_OBSIDIAN_TEAR, pos.getX() + x, pos.getY() + y, pos.getZ() + z, 0, 0, 0);
    }
}
