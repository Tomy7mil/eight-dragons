package olympus.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** The mirror of Perseus and the Aegis. What they do when they stop a blow is in {@link Boons}. */
public class MirrorItem extends ShieldItem {
    public final Gift gift;

    public MirrorItem(Properties properties, Gift gift) {
        super(properties);
        this.gift = gift;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.getDescriptionId());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        Treasure.describe(this.gift, stack, tooltip);
    }
}
