package dragonheroes.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dragonheroes.client.Brief;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** The slots of every screen ask here for the text of what lies in them. */
@Mixin(Screen.class)
abstract class ScreenMixin {
    @ModifyReturnValue(method = "getTooltipFromItem", at = @At("RETURN"))
    private static List<Component> dragonheroes$brief(List<Component> lines, Minecraft minecraft, ItemStack stack) {
        return Brief.shape(stack, lines, minecraft.hasShiftDown());
    }
}
