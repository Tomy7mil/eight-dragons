package olympus.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import olympus.item.Gift;
import olympus.item.WornItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Unique
    private static final VoxelShape olympus$SURFACE = Block.column(16, 0, 15);

    /** The shoes of Loki run over the sea. Whoever crouches sinks into it as always, and fire stays fire. */
    @ModifyReturnValue(method = "canStandOnFluid", at = @At("RETURN"))
    private boolean olympus$overTheSea(boolean can, FluidState fluid) {
        return can || (Object) this instanceof Player player && !player.isShiftKeyDown() && !fluid.is(FluidTags.LAVA) && WornItem.has(player, Gift.LOKI_SHOES);
    }

    /** Just above the water, so that whoever stands there does not count as being in it. */
    @ModifyReturnValue(method = "getLiquidCollisionShape", at = @At("RETURN"))
    private VoxelShape olympus$surface(VoxelShape shape) {
        return (Object) this instanceof Player ? olympus$SURFACE : shape;
    }
}
