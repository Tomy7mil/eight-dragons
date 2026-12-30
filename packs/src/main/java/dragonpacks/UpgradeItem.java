package dragonpacks;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

public class UpgradeItem extends Item {
    public final Upgrade upgrade;

    public UpgradeItem(Properties properties, Upgrade upgrade) {
        super(properties);
        this.upgrade = upgrade;
    }

    public static boolean on(ItemStack stack) {
        return !stack.has(ModContent.OFF);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        PackItem.wrap(Component.translatable("upgrade." + DragonPacks.ID + "." + this.upgrade.id()).getString()).forEach(l -> tooltip.accept(Component.literal(l).withStyle(ChatFormatting.GRAY)));
        if (this.upgrade.switchable) tooltip.accept(Component.translatable("tooltip." + DragonPacks.ID + (on(stack) ? ".on" : ".off")).withStyle(on(stack) ? ChatFormatting.GREEN : ChatFormatting.RED));
        tooltip.accept(Component.translatable("tooltip." + DragonPacks.ID + ".upgrade").withStyle(ChatFormatting.DARK_GRAY));
    }
}
