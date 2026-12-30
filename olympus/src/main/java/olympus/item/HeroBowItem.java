package olympus.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** The bows of Heracles and Artemis: they spend one arrow and shoot their own. */
public class HeroBowItem extends BowItem {
    public final Gift gift;

    public HeroBowItem(Properties properties, Gift gift) {
        super(properties);
        this.gift = gift;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int left) {
        if (!(user instanceof Player player)) return false;
        ItemStack arrow = player.getProjectile(stack);
        float draw = getPowerForTime(this.getUseDuration(stack, user) - left);
        if (arrow.isEmpty() && !player.hasInfiniteMaterials() || draw < 0.1F) return false;
        if (!(world instanceof ServerLevel level)) return true;
        Powers.loose(this.gift, level, player, draw);
        if (!player.hasInfiniteMaterials()) arrow.shrink(1);
        stack.hurtAndBreak(1, player, player.getUsedItemHand().asEquipmentSlot());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1, (this.gift == Gift.ARTEMIS_BOW ? 1.1F : 0.7F) + draw * 0.4F);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        Treasure.describe(this.gift, stack, tooltip);
    }
}
