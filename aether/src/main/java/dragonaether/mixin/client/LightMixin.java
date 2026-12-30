package dragonaether.mixin.client;

import dragonaether.DragonAether;
import dragonaether.client.ForShaders;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** With a shader pack: see {@link ForShaders}. The light of the server is another one and stays as it is. */
@Mixin(LevelLightEngine.class)
public abstract class LightMixin {
    @Shadow
    @Final
    protected LevelHeightAccessor levelHeightAccessor;

    @Inject(method = "getLayerListener", at = @At("HEAD"), cancellable = true)
    private void dragonAether$day(LightLayer layer, CallbackInfoReturnable<LayerLightEventListener> found) {
        if (layer == LightLayer.SKY && ForShaders.on() && this.levelHeightAccessor instanceof ClientLevel level && level.dimension() == DragonAether.AETHER) found.setReturnValue(ForShaders.SKY);
    }
}
