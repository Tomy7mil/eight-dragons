package dragonskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dragonskills.effect.SmithSkills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Gear that lasts longer in the hands of a smith. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    @ModifyReturnValue(method = "processDurabilityChange(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)I", at = @At("RETURN"))
    private int dragonskills$wear(int lost, int amount, ServerLevel level, LivingEntity user) {
        return user == null ? lost : SmithSkills.saved((ItemStack) (Object) this, SmithSkills.wear((ItemStack) (Object) this, lost, user), user);
    }
}
