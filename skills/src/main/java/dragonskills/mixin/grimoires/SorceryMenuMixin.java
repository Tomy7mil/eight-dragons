package dragonskills.mixin.grimoires;

import dragongrimoires.table.SorceryMenu;
import dragonskills.Progress;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Working at the sorcery table teaches; turning its pages does not. */
@Mixin(value = SorceryMenu.class, remap = false)
abstract class SorceryMenuMixin {
    @Inject(method = "clickMenuButton", at = @At(value = "RETURN", ordinal = 4))
    private void dragonskills$taught(Player player, int button, CallbackInfoReturnable<Boolean> done) {
        if (done.getReturnValueZ()) Progress.gain(player, "sorcery", 8);
    }
}
