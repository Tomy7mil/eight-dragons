package dragonaether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dragonaether.mob.Kin;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.InteractWith;
import net.minecraft.world.entity.ai.behavior.SetEntityLookTarget;
import net.minecraft.world.entity.ai.behavior.SetEntityLookTargetSometimes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** They look at their own kind and walk up to one another as piglins do. */
@Mixin({SetEntityLookTarget.class, SetEntityLookTargetSometimes.class, InteractWith.class})
public abstract class GazeMixin {
    @WrapOperation(method = {"lambda$create$1", "lambda$of$2"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;is(Ljava/lang/Object;)Z"))
    private static boolean dragonAether$kin(LivingEntity who, Object kind, Operation<Boolean> same) {
        return same.call(who, kind) || Kin.stands(who, kind);
    }
}
