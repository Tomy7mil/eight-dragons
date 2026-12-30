package dragondungeons.block;

import dragondungeons.Content;
import dragondungeons.seal.SealBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Stands in the middle of every floor. With a key, the last one begins the whole dungeon again, harder. */
public class SealBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 6, 13);

    public SealBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SealBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Content.SEAL_ENTITY.get(), (_, _, _, seal) -> seal.tick());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Content.KEY)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof SealBlockEntity seal) {
            if (seal.ascend(server)) {
                stack.consume(1, player);
                for (var p : server.players()) if (p.distanceToSqr(player) < 100 * 100) p.sendSystemMessage(Component.translatable("message.dragon_dungeons.ascended", player.getDisplayName(), Component.translatable("structure.dragon_dungeons." + seal.dungeon().getSerializedName()), seal.rank() + 1).withColor(0xFFD060));
                var out = seal.outside();
                WaystoneBlock.place(player, out, net.minecraft.world.phys.Vec3.atCenterOf(seal.centre()));
            } else player.sendOverlayMessage(Component.translatable("message.dragon_dungeons.not_yet"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SealBlockEntity seal && seal.dungeon() != null)
            player.sendOverlayMessage(seal.title().append(" · ").append(Component.translatable("message.dragon_dungeons.rank", seal.rank() + 1)).append(seal.floor() == seal.dungeon().floors - 1 && seal.won() ? Component.literal(" · ").append(Component.translatable("message.dragon_dungeons.use_key")) : Component.empty()));
        return InteractionResult.SUCCESS;
    }
}
