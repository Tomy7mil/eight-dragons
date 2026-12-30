package dragonrelics.mixin;

import dragonrelics.gear.Gear;
import dragonrelics.gear.Temper;
import dragonrelics.gear.Vein;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The name of tempered gear, whatever mod it is from, and how long it lasts. */
@Mixin(ItemStack.class)
public class ItemStackMixin {
    @Inject(method = "getItemName", at = @At("RETURN"), cancellable = true)
    private void dragonrelics$name(CallbackInfoReturnable<Component> info) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.has(Gear.TEMPER)) info.setReturnValue(Gear.name(self, info.getReturnValue()));
    }

    @Inject(method = "processDurabilityChange(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)I", at = @At("RETURN"), cancellable = true)
    private void dragonrelics$keep(int amount, ServerLevel level, LivingEntity user, CallbackInfoReturnable<Integer> info) {
        if (info.getReturnValue() > 0 && Gear.of((ItemStack) (Object) this) instanceof Temper t && level.getRandom().nextFloat() < t.sum(Vein.Kind.KEEPING)) info.setReturnValue(0);
    }
}
