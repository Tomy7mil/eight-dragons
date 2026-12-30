package dragonaether.mixin;

import dragonaether.mob.HailBall;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hail bursts, and breaks nothing. */
@Mixin(LargeFireball.class)
public abstract class HailMixin {
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void dragonAether$burst(ServerLevel level, CallbackInfo info) {
        if (!((Object) this instanceof HailBall hail)) return;
        hail.burst(level);
        info.cancel();
    }
}
