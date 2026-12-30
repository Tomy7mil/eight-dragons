package dragondungeons.item;

import dragondungeons.block.WaystoneBlock;
import dragondungeons.seal.SealBlockEntity;
import dragondungeons.seal.Seals;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Pulls who holds it out of the dungeon, if they are left in peace for two seconds. */
public class RopeItem extends TipItem {
    public RopeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && Seals.at(level, player.blockPosition()) == null) {
            player.sendOverlayMessage(Component.translatable("message.dragon_dungeons.no_dungeon"));
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 40;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel server && entity instanceof Player player && Seals.at(level, player.blockPosition()) instanceof SealBlockEntity seal) {
            WaystoneBlock.carry(server, player, seal.outside(), net.minecraft.world.phys.Vec3.atCenterOf(seal.centre()));
            stack.consume(1, player);
        }
        return stack;
    }
}
