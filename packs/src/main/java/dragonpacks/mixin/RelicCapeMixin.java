package dragonpacks.mixin;

import dragonpacks.client.WornRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The capes of Dragon Relics, if they are there, stay under the pack and only wave below it. */
@Pseudo
@Mixin(targets = "dragonrelics.client.Cape", remap = false)
abstract class RelicCapeMixin {
    @Shadow
    @Final
    private Vector3f[][] now;
    @Shadow
    @Final
    private LivingEntity wearer;

    @Inject(method = "step", at = @At("TAIL"), require = 0)
    private void dragonpacks$under(CallbackInfo ci) {
        if (!WornRenderer.shown(this.wearer)) return;
        for (Vector3f[] row : this.now) for (Vector3f p : row) p.z = Math.min(p.z, 2.7F + Math.max(0, p.y - 11) * 0.9F);
    }
}
