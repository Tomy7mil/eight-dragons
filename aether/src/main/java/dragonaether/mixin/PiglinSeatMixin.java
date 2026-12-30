package dragonaether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dragonaether.mob.Kin;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A calf climbs on the back of a young aurochs, as a young piglin on that of a young hoglin. */
@Mixin(Piglin.class)
public abstract class PiglinSeatMixin {
    @WrapOperation(method = "startRiding", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;is(Ljava/lang/Object;)Z"))
    private boolean dragonAether$seat(Entity who, Object kind, Operation<Boolean> same) {
        return same.call(who, kind) || Kin.stands(who, kind);
    }
}
