package dragonaether.item;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.block.Works;
import dragonaether.portal.Crossing;
import dragonaether.portal.SnowFrame;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** A flint of ice against iron: its spark opens a frame of eternal ice, turns water to ice, and elsewhere leaves a fire that is cold. The charge does the same once. */
public class IceLighterItem extends ToldItem {
    public IceLighterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Direction.Axis first = context.getHorizontalDirection().getClockWise().getAxis();
        if (!possible(level, pos, first)) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            ItemStack stack = context.getItemInHand();
            if (!spark(server, pos, first, player)) return InteractionResult.FAIL;
            level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
            if (player instanceof ServerPlayer p) CriteriaTriggers.PLACED_BLOCK.trigger(p, pos, stack);
            if (stack.isDamageableItem()) stack.hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
            else stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean possible(Level level, BlockPos pos, Direction.Axis first) {
        BlockState there = level.getBlockState(pos);
        return there.getFluidState().is(Fluids.WATER) && there.is(Blocks.WATER) || there.isAir() && (Works.WHITE_FIRE.get().defaultBlockState().canSurvive(level, pos) || SnowFrame.around(level, pos, first) != null);
    }

    /** What the spark does at a place. @return whether it has done anything */
    public static boolean spark(ServerLevel level, BlockPos pos, Direction.Axis first, @Nullable Player by) {
        BlockState there = level.getBlockState(pos);
        level.playSound(null, pos, Content.LIGHTER.get(), SoundSource.BLOCKS, 1, level.getRandom().nextFloat() * 0.3F + 0.85F);
        if (there.is(Blocks.WATER)) {
            if (!there.getFluidState().isSource()) return false;
            level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
            return true;
        }
        if (!there.isAir()) return false;
        if (Crossing.light(level, pos, first)) return true;
        if (SnowFrame.around(level, pos, first) != null && level.dimension() != Level.OVERWORLD && !DragonAether.here(level)) {
            // in the Nether the ice only sweats
            if (by != null) by.sendOverlayMessage(Component.translatable("message." + DragonAether.ID + ".too_warm"));
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.4F);
            return false;
        }
        BlockState fire = Works.WHITE_FIRE.get().defaultBlockState();
        if (!fire.canSurvive(level, pos)) return false;
        level.setBlock(pos, fire, Block.UPDATE_ALL);
        return true;
    }
}
