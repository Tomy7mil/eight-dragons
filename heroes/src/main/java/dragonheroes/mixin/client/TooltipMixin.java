package dragonheroes.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dragonheroes.client.Brief;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** The text of a thing gets as broad as it must so that it does not run out of the screen at the top. */
@Mixin(Tooltip.class)
abstract class TooltipMixin {
    @Shadow
    @Final
    private @Nullable Component title;
    @Shadow
    @Final
    private List<Component> messages;
    @Shadow
    @Final
    private ItemStack item;

    /** The creative inventory puts its text together by itself; here everybody meets. What has been made short already stays as it is. */
    @ModifyVariable(method = "createForObject", at = @At("HEAD"), argsOnly = true)
    private static List<Component> dragonheroes$brief(List<Component> lines, @Local(argsOnly = true) ItemStack item) {
        return item.isEmpty() ? lines : Brief.shape(item, lines, Minecraft.getInstance().hasShiftDown());
    }

    @WrapOperation(method = "toCharSequence", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/Tooltip;splitTooltip(Lnet/minecraft/client/Minecraft;Lnet/minecraft/network/chat/Component;)Ljava/util/List;"))
    private List<FormattedCharSequence> dragonheroes$asBroadAsItMust(Minecraft minecraft, Component text, Operation<List<FormattedCharSequence>> original) {
        return this.item.isEmpty() ? original.call(minecraft, text) : minecraft.font.split(text, Brief.width(minecraft, this.title, this.messages));
    }
}
