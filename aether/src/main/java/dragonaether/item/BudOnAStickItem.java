package dragonaether.item;

import dragonaether.mob.Snowstrider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** A sprout of dusk that dangles before the beak of a snowstrider: it runs after it, wherever one points. */
public class BudOnAStickItem extends Item {
    public BudOnAStickItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !player.isPassenger() || !(player.getControlledVehicle() instanceof Snowstrider bird) || !bird.boost()) return InteractionResult.PASS;
        ItemStack left = player.getItemInHand(hand).hurtAndConvertOnBreak(1, Items.FISHING_ROD, player, hand.asEquipmentSlot());
        return InteractionResult.SUCCESS_SERVER.heldItemTransformedTo(left);
    }
}
