package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dragonlegends.client.Remade;
import net.minecraft.client.model.object.statue.CopperGolemStatueModel;
import net.minecraft.client.renderer.blockentity.CopperGolemStatueBlockRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A golem of copper that has turned into a statue still is the same one. */
@Mixin(CopperGolemStatueBlockRenderer.class)
abstract class NetherStatueMixin {
    @ModifyExpressionValue(method = "submit*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/golem/CopperGolemOxidationLevel;texture()Lnet/minecraft/resources/Identifier;"))
    private Identifier remade(Identifier old, @Local CopperGolemStatueModel model) {
        return Remade.skin(model.root(), old);
    }
}
