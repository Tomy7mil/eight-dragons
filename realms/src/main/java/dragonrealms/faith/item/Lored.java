package dragonrealms.faith.item;

import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Something with a story, and maybe with lines that say what it does. */
public class Lored extends Item {
    public Lored(Properties properties) {
        super(properties);
    }

    static void describe(Item item, Consumer<Component> tooltip) {
        String key = item.getDescriptionId();
        for (int i = 1; Language.getInstance().has(key + ".power" + i); i++) tooltip.accept(Component.translatable(key + ".power" + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        if (Language.getInstance().has(key + ".lore")) tooltip.accept(Component.translatable(key + ".lore").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        describe(this, tooltip);
    }
}
