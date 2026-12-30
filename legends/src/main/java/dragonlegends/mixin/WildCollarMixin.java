package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.renderer.entity.layers.HorseMarkingLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.WolfCollarLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The collar of a wolf and the markings of a horse are drawn with the body itself. */
@Mixin({WolfCollarLayer.class, HorseMarkingLayer.class})
abstract class WildCollarMixin {
    @ModifyArg(method = "submit*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;entityCutout(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"), require = 0)
    private Identifier collar(Identifier old) {
        return Remade.skin(((RenderLayer<?, ?>) (Object) this).getParentModel(), old);
    }

    @ModifyArg(method = "submit*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;entityTranslucent(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"), require = 0)
    private Identifier markings(Identifier old) {
        return Remade.skin(((RenderLayer<?, ?>) (Object) this).getParentModel(), old);
    }
}
