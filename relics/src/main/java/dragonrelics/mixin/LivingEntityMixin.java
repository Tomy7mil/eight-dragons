package dragonrelics.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dragonrelics.effect.Movement;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Walking on water and lava, and climbing walls. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Unique
    private static final VoxelShape dragonrelics$SURFACE = Block.column(16, 0, 15);

    @ModifyReturnValue(method = "canStandOnFluid", at = @At("RETURN"))
    private boolean dragonrelics$stand(boolean stands, FluidState fluid) {
        return stands || (Object) this instanceof Player player && Movement.standsOn(player, fluid);
    }

    /** Just above the surface, so that whoever stands there does not count as being in the water. */
    @ModifyReturnValue(method = "getLiquidCollisionShape", at = @At("RETURN"))
    private VoxelShape dragonrelics$surface(VoxelShape shape) {
        return (Object) this instanceof Player ? dragonrelics$SURFACE : shape;
    }

    @ModifyReturnValue(method = "onClimbable", at = @At("RETURN"))
    private boolean dragonrelics$climb(boolean climbs) {
        return climbs || (Object) this instanceof Player player && Movement.climbs(player);
    }
}
