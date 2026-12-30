package olympus.item;

import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** A weapon with a power of its own on the right button; {@link Powers} says what each one does. */
public class GiftItem extends Item {
    public final Gift gift;

    public GiftItem(Properties properties, Gift gift) {
        super(properties);
        this.gift = gift;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (this.gift == Gift.CHIMERA_BREATH) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel server) {
            int rest = Powers.use(this.gift, server, player, stack);
            if (rest <= 0) return InteractionResult.FAIL;
            if (!player.isCreative()) stack.hurtAndBreak(2, player, hand.asEquipmentSlot());
            player.getCooldowns().addCooldown(stack, player.isCreative() ? Math.min(rest, 20) : rest);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return this.gift == Gift.CHIMERA_BREATH ? 60 : 0;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return this.gift == Gift.CHIMERA_BREATH ? ItemUseAnimation.SPYGLASS : ItemUseAnimation.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (level instanceof ServerLevel server && user instanceof Player player) Powers.breathe(server, player, 60 - left);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        this.rest(stack, user, 60 - left);
        return true;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        this.rest(stack, user, 60);
        return stack;
    }

    /** the longer it burnt, the longer it has to rest */
    private void rest(ItemStack stack, LivingEntity user, int used) {
        if (!(user instanceof Player player) || user.level().isClientSide()) return;
        player.getCooldowns().addCooldown(stack, 10 + used * 2);
        if (!player.isCreative()) stack.hurtAndBreak(1 + used / 10, player, player.getUsedItemHand().asEquipmentSlot());
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        if (attacker instanceof Player player && player.level() instanceof ServerLevel level) Powers.strike(this.gift, level, player, target, stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        Treasure.describe(this.gift, stack, tooltip);
    }
}
