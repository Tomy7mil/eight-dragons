package dragonheroes.mixin.client;

import dragonheroes.client.Skin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The windows are dark now: what was written in dark grey is written in pale gold. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class InkMixin {
    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int dragonheroes$ink(int color) {
        return color == 0xFF404040 && Skin.dark() ? 0xFFE0C896 : color;
    }
}
