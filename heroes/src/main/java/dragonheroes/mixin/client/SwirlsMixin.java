package dragonheroes.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The swirls of one's own effects are born around the head, that is, right before the eyes. In first person they are left out; everybody else still sees them. */
@Mixin(LivingEntity.class)
abstract class SwirlsMixin {
    @WrapWithCondition(method = "tickEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private boolean dragonheroes$notBeforeTheEyes(Level level, ParticleOptions what, double x, double y, double z, double dx, double dy, double dz) {
        Minecraft game = Minecraft.getInstance();
        return (Object) this != game.player || !game.options.getCameraType().isFirstPerson();
    }
}
