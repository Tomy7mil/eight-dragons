package dragonlegends.mixin;

import dragonlegends.client.Remade;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.renderer.entity.layers.WolfArmorLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Cracks in the new armour of a wolf. */
@Mixin(WolfArmorLayer.class)
abstract class WildCracksMixin {
    @Shadow
    @Final
    private WolfModel adultModel;

    @ModifyArg(method = "maybeRenderCracks", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;wolfArmorCracks(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private Identifier remade(Identifier old) {
        return Remade.skin(this.adultModel, old);
    }
}
