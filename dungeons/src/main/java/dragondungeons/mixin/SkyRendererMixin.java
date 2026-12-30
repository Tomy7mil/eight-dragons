package dragondungeons.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragondungeons.client.wild.RedSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Paints the sky and the moon red on some nights. */
@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void dragondungeons$sky(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo info) {
        RedSky.paint(state);
    }

    @ModifyExpressionValue(method = "renderMoon", at = @At(value = "NEW", target = "(FFFF)Lorg/joml/Vector4f;"))
    private Vector4f dragondungeons$moon(Vector4f color) {
        return RedSky.moon(color);
    }
}
