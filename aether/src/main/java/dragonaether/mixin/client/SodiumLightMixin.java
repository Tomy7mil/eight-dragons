package dragonaether.mixin.client;

import dragonaether.DragonAether;
import dragonaether.client.ForShaders;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Iris comes with Sodium, which copies the light of each piece of land for itself and leaves out that of the sky under a vault. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.cloned.ClonedChunkSection", remap = false)
public abstract class SodiumLightMixin {
    @Inject(method = "copyLightData", at = @At("RETURN"), require = 0, remap = false)
    private static void dragonAether$day(Level level, SectionPos pos, CallbackInfoReturnable<DataLayer[]> copied) {
        DataLayer[] light = copied.getReturnValue();
        if (light != null && light.length > LightLayer.SKY.ordinal() && ForShaders.on() && level.dimension() == DragonAether.AETHER) light[LightLayer.SKY.ordinal()] = ForShaders.even();
    }
}
