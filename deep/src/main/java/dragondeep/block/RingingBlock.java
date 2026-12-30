package dragondeep.block;

import dragondeep.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Rings like a glass when something touches it; each place has a note of its own, always from the same five, so that it never sounds wrong. */
public class RingingBlock extends TransparentBlock {
    private static final int[] SCALE = {0, 3, 5, 7, 10, 12, 15, 17, 19, 22, 24};

    public RingingBlock(Properties properties) {
        super(properties);
    }

    public static float pitch(BlockPos pos) {
        return (float) Math.pow(2, (SCALE[Math.floorMod(pos.getX() * 7 + pos.getY() * 5 + pos.getZ() * 3, SCALE.length)] - 12) / 12.0);
    }

    public static void ring(Level level, BlockPos pos, float loud) {
        level.playSound(null, pos, Content.CRYSTAL_RING.get(), SoundSource.BLOCKS, loud, pitch(pos));
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && !entity.isSteppingCarefully() && entity.tickCount % 6 == 0 && entity.getDeltaMovement().horizontalDistanceSqr() > 0.003) ring(level, pos, 0.5F);
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!level.isClientSide()) ring(level, hit.getBlockPos(), 1.5F);
    }
}
