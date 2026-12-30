package dragonrealms.mixin.client;

import dragonrealms.date.client.Cine;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Evenings and embraces are seen from the side, as in a play. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot, float roll);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "alignWithEntity(F)V", at = @At("TAIL"))
    private void dragonRealms$cine(float partial, CallbackInfo ci) {
        Cine.Shot shot = Cine.shot(partial);
        if (shot == null) return;
        this.setRotation(shot.yaw(), shot.pitch(), 0);
        this.setPosition(shot.at());
        this.detached = true;
    }
}
