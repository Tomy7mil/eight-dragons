package dragonaether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dragonaether.mob.Kin;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.AnimalMakeLove;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pair of great cattle is a pair as one of hoglins is. */
@Mixin(AnimalMakeLove.class)
public abstract class PairMixin {
    @WrapOperation(method = "hasBreedTargetOfRightType", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/AgeableMob;is(Ljava/lang/Object;)Z"))
    private boolean dragonAether$mate(AgeableMob who, Object kind, Operation<Boolean> same) {
        return same.call(who, kind) || Kin.stands(who, kind);
    }

    @WrapOperation(method = "lambda$findValidBreedPartner$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;is(Ljava/lang/Object;)Z"))
    private boolean dragonAether$kin(LivingEntity who, Object kind, Operation<Boolean> same) {
        return same.call(who, kind) || Kin.stands(who, kind);
    }
}
