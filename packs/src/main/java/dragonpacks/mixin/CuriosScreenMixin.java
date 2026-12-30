package dragonpacks.mixin;

import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.theillusivec4.curios.client.screen.CuriosScreen;
import top.theillusivec4.curios.client.screen.button.RenderButton;

/** The eye that hides what is worn lies on the corner of its slot. Who comes with something in the hand wants to put it there, and not to close the eye without noticing. */
@Mixin(CuriosScreen.class)
abstract class CuriosScreenMixin {
    @Redirect(method = "clickedButton", at = @At(value = "INVOKE", target = "Ltop/theillusivec4/curios/client/screen/button/RenderButton;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"), require = 0)
    private boolean dragonpacks$eye(RenderButton eye, MouseButtonEvent event, boolean twice) {
        return ((CuriosScreen) (Object) this).getMenu().getCarried().isEmpty() && eye.mouseClicked(event, twice);
    }
}
