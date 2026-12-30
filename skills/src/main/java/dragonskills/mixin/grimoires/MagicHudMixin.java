package dragonskills.mixin.grimoires;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragongrimoires.client.MagicHud;
import dragonskills.effect.MageSkills;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shows what spells cost to this player. */
@Mixin(value = MagicHud.class, remap = false)
abstract class MagicHudMixin {
    @ModifyExpressionValue(method = "icon", at = @At(value = "INVOKE", target = "Ldragongrimoires/spell/Inscription;mana()I"))
    private static int dragonskills$price(int mana) {
        return Minecraft.getInstance().player == null ? mana : MageSkills.price(Minecraft.getInstance().player, mana);
    }
}
