package olympus.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import olympus.boss.Boss;
import olympus.boss.BossKind;
import org.jspecify.annotations.Nullable;

/** The trophy of a boss, a small living image on a pedestal, or a creature that once looked into the eyes of Medusa. */
public class StatueBlock extends BaseEntityBlock {
    public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
    private static final VoxelShape TROPHY = Block.box(2, 0, 2, 14, 16, 14), STATUE = Block.box(3, 0, 3, 13, 16, 13);

    /** the creature, by the name of its rig */
    public final String who;
    @Nullable
    public final BossKind boss;

    public StatueBlock(Properties properties, String who, @Nullable BossKind boss) {
        super(properties);
        this.who = who;
        this.boss = boss;
        this.registerDefaultState(this.stateDefinition.any().setValue(ROTATION, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(ROTATION, Mth.floor((context.getRotation() + 180) * 16 / 360F + 0.5) & 15);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 16));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.boss == null ? STATUE : TROPHY;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StatueBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() && this.boss != null ? createTickerHelper(type, Masonry.STATUE.get(), (_, _, _, statue) -> statue.tick()) : null;
    }

    /** the image shows one of its attacks */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (this.boss == null) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            level.blockEvent(pos, this, 1, level.getRandom().nextInt(64));
            if (this.boss.type.get().create(level, EntitySpawnReason.TRIGGERED) instanceof Boss boss) level.playSound(null, pos, boss.voice(), SoundSource.BLOCKS, 0.5F, Math.min(2, boss.pitch() * 1.5F));
            else level.playSound(null, pos, olympus.Sounds.STONE_PLACE, SoundSource.BLOCKS, 1, 1);
        }
        return InteractionResult.SUCCESS;
    }
}
