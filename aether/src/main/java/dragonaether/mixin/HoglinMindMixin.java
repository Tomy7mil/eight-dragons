package dragonaether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dragonaether.mob.Kin;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.hoglin.HoglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Wherever a hoglin asks "is that a piglin, is that one of us", the creatures of the Aether that stand for them count too. */
@Mixin(HoglinAi.class)
public abstract class HoglinMindMixin {
    @WrapOperation(method = {"onHitTarget", "maybeRetaliate"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;is(Ljava/lang/Object;)Z"))
    private static boolean dragonAether$kin(LivingEntity who, Object kind, Operation<Boolean> same) {
        return same.call(who, kind) || Kin.stands(who, kind);
    }
}
