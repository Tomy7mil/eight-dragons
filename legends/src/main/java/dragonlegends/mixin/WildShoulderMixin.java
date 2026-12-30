package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragonlegends.client.Remade;
import net.minecraft.client.model.animal.parrot.ParrotModel;
import net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A parrot on a shoulder is the same parrot. */
@Mixin(ParrotOnShoulderLayer.class)
abstract class WildShoulderMixin {
    @Shadow
    @Final
    private ParrotModel model;

    @ModifyExpressionValue(method = "submitOnShoulder*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ParrotRenderer;getVariantTexture(Lnet/minecraft/world/entity/animal/parrot/Parrot$Variant;)Lnet/minecraft/resources/Identifier;"))
    private Identifier remade(Identifier old) {
        return Remade.skin(this.model, old);
    }
}
