package dragonskills.mixin;

import dragonskills.effect.CookWay;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hunger that comes slower. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float dragonskills$hunger(float amount) {
        return CookWay.hunger((Player) (Object) this, amount);
    }
}
