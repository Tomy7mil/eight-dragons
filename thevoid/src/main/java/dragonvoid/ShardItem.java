package dragonvoid;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A splinter of the last lock. Whoever holds it against the light for long enough goes there again; and in there, back. */
public class ShardItem extends Item {
    private static final int LONG = 60;

    public ShardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer p) p.sendOverlayMessage(Component.translatable(DragonVoid.here(level) ? "message.dragon_void.shard.back" : "message.dragon_void.shard.hold").withColor(0xE05048));
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return LONG;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(user instanceof ServerPlayer player)) return stack;
        player.getCooldowns().addCooldown(stack, 100);
        if (DragonVoid.here(level)) Passage.back(player, false);
        else if (Passage.calm(player)) Passage.take(player);
        else player.sendOverlayMessage(Component.translatable("message.dragon_void.shard.fight").withColor(0xE05048));
        return stack;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        for (int i = 0; i < 3; i++) out.accept(Component.translatable("tooltip.dragon_void.shard." + i).withStyle(i == 0 ? ChatFormatting.DARK_RED : ChatFormatting.GRAY));
    }
}
