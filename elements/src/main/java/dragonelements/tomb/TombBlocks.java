package dragonelements.tomb;

import com.iafenvoy.iceandfire.item.block.DreadBaseBlock;
import com.iafenvoy.iceandfire.item.block.util.DragonProof;
import com.iafenvoy.iceandfire.item.block.util.DreadBlock;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The stones of the mausoleums. Those that a mausoleum was built of cannot be broken by hand, as in the one of ice; what somebody places, somebody can take away. */
public final class TombBlocks {
    public static final List<DeferredBlock<? extends Block>> MASONRY = new ArrayList<>();
    public static final DeferredBlock<Bars> BARS;
    public static final DeferredBlock<Lock> LOCK;

    static {
        for (Tomb tomb : Tomb.values()) for (String kind : new String[]{"bricks", "cracked_bricks", "carved", "tiles"}) MASONRY.add(IafBlocks.register("mausoleum_" + tomb.getSerializedName() + "_" + kind, () -> new DreadBaseBlock(false)));
        BARS = IafBlocks.register("mausoleum_bars", Bars::new);
        LOCK = IafBlocks.register("mausoleum_lock", Lock::new);
    }

    private TombBlocks() {
    }

    public static void init() {
    }

    public static final class Bars extends IronBarsBlock implements DragonProof, DreadBlock {
        Bars() {
            super(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS));
            this.registerDefaultState(this.defaultBlockState().setValue(UNBREAKABLE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(UNBREAKABLE);
        }

        @Override
        public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return state.getValue(UNBREAKABLE) ? 0 : super.getDestroyProgress(state, player, level, pos);
        }
    }

    /** Opens with the key of the Gravemaster, as the wooden gate of the mausoleum of ice, and takes the bars around it along. */
    public static final class Lock extends Block implements DragonProof, DreadBlock {
        Lock() {
            super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1, 1000000).sound(BlockSoundSets.METAL).noLootTable());
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(IafItems.DREAD_KEY.get())) {
                if (hand == InteractionHand.MAIN_HAND && !level.isClientSide()) {
                    player.sendOverlayMessage(Component.translatable("message.dragon_elements.mausoleum_locked", IafItems.DREAD_KEY.get().getDefaultInstance().getHoverName()));
                    level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1, 0.8F);
                }
                return InteractionResult.SUCCESS;
            }
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            stack.consume(1, player);
            Deque<BlockPos> next = new ArrayDeque<>(List.of(pos));
            Set<BlockPos> seen = new HashSet<>(next);
            while (!next.isEmpty()) {
                BlockPos at = next.poll();
                level.destroyBlock(at, false);
                for (Direction side : Direction.values()) {
                    BlockPos beside = at.relative(side);
                    if (beside.distSqr(pos) < 9 && level.getBlockState(beside).is(BARS.get()) && level.getBlockState(beside).getValue(UNBREAKABLE) && seen.add(beside)) next.add(beside);
                }
            }
            level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1, 0.7F);
            level.playSound(null, pos, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1, 0.8F);
            return InteractionResult.SUCCESS;
        }
    }
}
