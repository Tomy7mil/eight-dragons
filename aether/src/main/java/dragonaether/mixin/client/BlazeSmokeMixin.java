package dragonaether.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dragonaether.mob.IceBlaze;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Nothing smokes or crackles on an ice blaze. */
@Mixin(Blaze.class)
public abstract class BlazeSmokeMixin {
    @WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private boolean dragonAether$smoke(Level level, ParticleOptions smoke, double x, double y, double z, double a, double b, double c) {
        return !((Object) this instanceof IceBlaze);
    }

    @WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
    private boolean dragonAether$crackle(Level level, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean delay) {
        return !((Object) this instanceof IceBlaze);
    }
}
