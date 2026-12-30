package dragonrealms.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dragonrealms.bond.Child;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game lets nobody ride on a player, because players are not saved with the world. A baby in somebody's arms may: it is kept in the book of the family anyway. */
@Mixin(Entity.class)
public abstract class CarriedMixin {
    @WrapOperation(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z"))
    private boolean dragonRealms$inArms(EntityType<?> type, Operation<Boolean> can, @Local(argsOnly = true) Entity to) {
        return can.call(type) || (Object) this instanceof Child && to instanceof Player;
    }
}
