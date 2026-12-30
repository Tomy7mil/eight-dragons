package dragonaether.block;

import dragonaether.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Where the souls that found peace are asleep. It does not hold anybody by the feet: they carry whoever walks over them, and a small light rises from the step. */
public class AnimaSandBlock extends Block {
    public AnimaSandBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel server && entity instanceof LivingEntity && !entity.isSteppingCarefully() && entity.getDeltaMovement().horizontalDistanceSqr() >= 0 && entity.tickCount % 7 == 0 && (entity.xo != entity.getX() || entity.zo != entity.getZ()))
            server.sendParticles(Content.ANIMA.get(), entity.getX(), pos.getY() + 1.05, entity.getZ(), 1, 0.15, 0.02, 0.15, 0.01);
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
        super.fallOn(level, state, pos, entity, distance * 0.5);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 0.4F;
    }
}
