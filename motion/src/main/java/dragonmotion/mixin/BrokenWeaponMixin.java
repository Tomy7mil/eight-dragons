package dragonmotion.mixin;

import dragonmotion.combat.Dual;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class BrokenWeaponMixin {
    // the splinters are those of the weapon that broke, not of the one in the main hand
    @ModifyVariable(method = "onEquippedItemBroken", at = @At("HEAD"), argsOnly = true)
    private EquipmentSlot dragonMotion$broken(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND && Dual.lent((LivingEntity) (Object) this) ? EquipmentSlot.OFFHAND : slot;
    }
}
