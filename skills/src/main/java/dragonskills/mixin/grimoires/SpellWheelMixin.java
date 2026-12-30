package dragonskills.mixin.grimoires;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragongrimoires.client.SpellWheel;
import dragonskills.effect.MageSkills;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shows what spells cost to this player. */
@Mixin(value = SpellWheel.class, remap = false)
abstract class SpellWheelMixin {
    @ModifyExpressionValue(method = "describe", at = @At(value = "INVOKE", target = "Ldragongrimoires/spell/Inscription;mana()I"))
    private int dragonskills$price(int mana) {
        return Minecraft.getInstance().player == null ? mana : MageSkills.price(Minecraft.getInstance().player, mana);
    }
}
