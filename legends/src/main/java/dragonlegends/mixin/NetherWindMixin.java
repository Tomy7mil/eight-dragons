package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragonlegends.client.Remade;
import net.minecraft.client.model.monster.breeze.BreezeModel;
import net.minecraft.client.renderer.entity.layers.BreezeWindLayer;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The storm around a breeze has a new shape, and needs its own picture. */
@Mixin(BreezeWindLayer.class)
abstract class NetherWindMixin {
    @Shadow
    @Final
    private BreezeModel model;

    @ModifyExpressionValue(method = "submit*", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/BreezeWindLayer;TEXTURE_LOCATION:Lnet/minecraft/resources/Identifier;", opcode = Opcodes.GETSTATIC))
    private Identifier remade(Identifier old) {
        return Remade.skin(this.model, old);
    }
}
