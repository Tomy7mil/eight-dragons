package dragonlegends.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dragonlegends.client.Remade;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** What is drawn over a new body, like wool, collars and clothes, has new skins too. */
@Mixin(RenderLayer.class)
abstract class WildOverlayMixin {
    @ModifyVariable(method = "renderColoredCutoutModel", at = @At("HEAD"), argsOnly = true)
    private static Identifier remade(Identifier old, @Local(argsOnly = true) Model<?> model) {
        return model instanceof EntityModel<?> body ? Remade.skin(body, old) : old;
    }
}
