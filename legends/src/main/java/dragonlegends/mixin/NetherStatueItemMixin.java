package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragonlegends.client.Remade;
import net.minecraft.client.model.object.statue.CopperGolemStatueModel;
import net.minecraft.client.renderer.special.CopperGolemStatueSpecialRenderer;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The statue in a hand or in a slot. */
@Mixin(CopperGolemStatueSpecialRenderer.class)
abstract class NetherStatueItemMixin {
    @Shadow
    @Final
    private CopperGolemStatueModel model;

    @ModifyExpressionValue(method = "submit*", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/special/CopperGolemStatueSpecialRenderer;texture:Lnet/minecraft/resources/Identifier;", opcode = Opcodes.GETFIELD))
    private Identifier remade(Identifier old) {
        return Remade.skin(this.model.root(), old);
    }
}
