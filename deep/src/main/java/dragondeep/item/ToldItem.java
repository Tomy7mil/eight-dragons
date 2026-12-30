package dragondeep.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Says what it is and what it is good for. */
public class ToldItem extends Item {
    private final ChatFormatting colour;

    public ToldItem(Properties properties) {
        this(properties, ChatFormatting.GRAY);
    }

    public ToldItem(Properties properties, ChatFormatting colour) {
        super(properties);
        this.colour = colour;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.translatable(this.getDescriptionId() + ".about").withStyle(this.colour));
    }
}
