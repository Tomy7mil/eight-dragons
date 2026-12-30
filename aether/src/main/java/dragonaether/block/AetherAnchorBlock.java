package dragonaether.block;

import dragonaether.DragonAether;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The anchor of the Aether: filled with starstone. Where it cannot hold anybody it says so, instead of blowing up in their face. */
public class AetherAnchorBlock extends RespawnAnchorBlock {
    public AetherAnchorBlock(Properties properties) {
        super(properties);
    }

    private static boolean fuel(ItemStack stack) {
        return stack.is(Works.STARSTONE.get().asItem());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (fuel(stack) && state.getValue(CHARGE) < MAX_CHARGES) {
            charge(player, level, pos, state);
            stack.consume(1, player);
            return InteractionResult.SUCCESS;
        }
        return hand == InteractionHand.MAIN_HAND && fuel(player.getItemInHand(InteractionHand.OFF_HAND)) && state.getValue(CHARGE) < MAX_CHARGES ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(CHARGE) > 0 && level instanceof ServerLevel server && !canSetSpawn(server, pos)) {
            player.sendOverlayMessage(Component.translatable("message." + DragonAether.ID + ".anchor"));
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }
}
