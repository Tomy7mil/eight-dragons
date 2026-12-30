package dragonaether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dragonaether.mob.Kin;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zoglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A zoglin attacks everything but its own kind, and those of the Aether that are dead like it are its kind. */
@Mixin(Zoglin.class)
public abstract class ZoglinMindMixin {
    @WrapOperation(method = "lambda$findNearestValidAttackTarget$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;is(Ljava/lang/Object;)Z"))
    private static boolean dragonAether$kin(LivingEntity who, Object kind, Operation<Boolean> same) {
        return same.call(who, kind) || Kin.stands(who, kind);
    }
}
