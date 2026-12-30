package dragonheroes.mixin;

import dragonheroes.Blood;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Some get hungry sooner than others. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float dragon_heroes$hunger(float amount) {
        return amount * Blood.hunger((Player) (Object) this);
    }
}
