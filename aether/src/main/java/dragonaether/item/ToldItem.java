package dragonaether.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Something that says below its name what it is good for. */
public class ToldItem extends Item {
    public ToldItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        if (this == Carried.TABLET.get()) figure(lines);
        else lines.accept(Component.translatable(this.getDescriptionId() + ".about").withStyle(ChatFormatting.GRAY));
    }

    /** How the Solstice is called, drawn with little squares: three skulls, three blocks, and one below the middle. */
    public static void figure(Consumer<Component> lines) {
        lines.accept(Component.translatable("text.dragon_aether.figure").withStyle(ChatFormatting.GRAY));
        Component skull = Component.literal(" \u25A0").withColor(0xE6F2FF), sand = Component.literal(" \u25A0").withColor(0x8E99A8), none = Component.literal(" \u25A0").withColor(0x101018);
        lines.accept(Component.literal("  ").append(skull).append(skull).append(skull).append(Component.literal("  ")).append(Component.translatable("text.dragon_aether.figure.skulls").withColor(0xE6F2FF)));
        lines.accept(Component.literal("  ").append(sand).append(sand).append(sand).append(Component.literal("  ")).append(Component.translatable("text.dragon_aether.figure.sand").withColor(0x8E99A8)));
        lines.accept(Component.literal("  ").append(none).append(sand).append(none).append(Component.literal("  ")).append(Component.translatable("text.dragon_aether.figure.last").withStyle(ChatFormatting.DARK_GRAY)));
    }
}
