package dragonbeasts.mixin;

import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** So that the arrows of each kind of skeleton carry what they always carry. */
@Mixin(AbstractSkeleton.class)
public interface BowAccess {
    @Invoker("getArrow")
    AbstractArrow dragonBeasts$arrow(ItemStack projectile, float power, @Nullable ItemStack weapon);
}
