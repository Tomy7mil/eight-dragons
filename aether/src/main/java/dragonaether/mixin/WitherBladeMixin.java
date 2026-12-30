package dragonaether.mixin;

import dragonaether.effect.Colds;
import dragonaether.mob.HoarSkeleton;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The sword of a hoar skeleton leaves torpor, for as long as that of a wither skeleton leaves withering. */
@Mixin(WitherSkeleton.class)
public abstract class WitherBladeMixin {
    @ModifyArg(method = "doHurtTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"))
    private MobEffectInstance dragonAether$torpor(MobEffectInstance wither) {
        return (Object) this instanceof HoarSkeleton ? new MobEffectInstance(Colds.TORPOR, wither.getDuration(), wither.getAmplifier()) : wither;
    }
}
