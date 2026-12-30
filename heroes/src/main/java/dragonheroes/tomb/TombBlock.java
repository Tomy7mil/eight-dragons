package dragonheroes.tomb;

import dragonheroes.Config;
import dragonheroes.Content;
import dragonheroes.DragonHeroes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import java.util.function.BiConsumer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** The grave of a hero: keeps what they had until they come back. Nothing breaks it. */
public class TombBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape ALONG = Block.box(1, 0, 3, 15, 15, 13), ACROSS = Block.box(3, 0, 1, 13, 15, 15);

    public TombBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG : ACROSS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TombBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TombBlockEntity tomb)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            if (tomb.belongsTo(server) || !Config.TOMB_OWN.get() || server.isCreative()) tomb.giveBack(server);
            else server.sendOverlayMessage(Component.translatable("message." + DragonHeroes.ID + ".tomb.other", tomb.name()).withColor(0xC8C0B0));
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Nothing blows it up. Hardness alone is not enough: an explosion chooses its blocks before it kills, so the tomb of its own victim would stand
     * where there was only air to clear away.
     */
    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    }

    /** Whoever takes it away on purpose, in creative mode, does not want it back. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server) Graves.of(server).drop(pos);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource dice) {
        if (dice.nextInt(3) == 0) level.addParticle(dice.nextInt(4) == 0 ? ParticleTypes.SOUL : ParticleTypes.SMALL_FLAME, pos.getX() + 0.15 + dice.nextDouble() * 0.7, pos.getY() + 0.3 + dice.nextDouble() * 0.5, pos.getZ() + 0.15 + dice.nextDouble() * 0.7, 0, 0.015, 0);
    }
}
