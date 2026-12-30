package olympus.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shapes 3 and 4 are the urns of the North. Breaks at the first blow, or when an arrow finds it. Those of the ruins still keep what somebody left in them. */
public class AmphoraBlock extends Block {
    public static final IntegerProperty SHAPE = IntegerProperty.create("shape", 0, 4);
    public static final BooleanProperty FULL = BooleanProperty.create("full");
    private static final VoxelShape OUTLINE = Shapes.or(Block.box(3, 0, 3, 13, 10, 13), Block.box(5, 10, 5, 11, 16, 11));

    public AmphoraBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SHAPE, 0).setValue(FULL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHAPE, FULL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(SHAPE, context.getLevel().getRandom().nextInt(3));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level.isClientSide()) return;
        level.playSound(null, hit.getBlockPos(), SoundEvents.DECORATED_POT_SHATTER, SoundSource.BLOCKS, 1, 1);
        level.destroyBlock(hit.getBlockPos(), true, projectile);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
        super.fallOn(level, state, pos, entity, distance);
        if (!level.isClientSide() && distance > 1.5) level.destroyBlock(pos, true, entity);
    }
}
