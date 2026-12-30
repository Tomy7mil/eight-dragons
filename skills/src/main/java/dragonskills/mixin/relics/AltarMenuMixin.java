package dragonskills.mixin.relics;

import dragonskills.Progress;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Working at the altar of relics teaches. By name, because Dragon Relics is built after this mod. */
@Pseudo
@Mixin(targets = "dragonrelics.altar.AltarMenu", remap = false)
abstract class AltarMenuMixin {
    @Inject(method = "clickMenuButton", at = @At("RETURN"))
    private void dragonskills$taught(Player player, int action, CallbackInfoReturnable<Boolean> done) {
        if (done.getReturnValueZ()) Progress.gain(player, "altar", 8);
    }
}
