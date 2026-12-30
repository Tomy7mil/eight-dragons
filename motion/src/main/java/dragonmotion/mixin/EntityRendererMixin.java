package dragonmotion.mixin;

import dragonmotion.client.Glow;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true)
    private void dragonMotion$glow(Entity entity, float partial, CallbackInfoReturnable<Integer> cir) {
        if (!Glow.dark()) cir.setReturnValue(Glow.brighten(cir.getReturnValueI(), entity.getX(), entity.getEyeY(), entity.getZ()));
    }
}
