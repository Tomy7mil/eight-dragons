package dragonrelics.mixin;

import dragonrelics.gear.Heirloom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gear that becomes other gear in a crafting grid keeps what it has: see {@link Heirloom}. */
@Mixin({ShapedRecipe.class, ShapelessRecipe.class})
public abstract class CraftingRecipeMixin {
    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"), cancellable = true)
    private void dragonrelics$keep(CraftingInput input, CallbackInfoReturnable<ItemStack> result) {
        ItemStack made = result.getReturnValue();
        if (!made.isEmpty()) result.setReturnValue(Heirloom.of(input, made));
    }
}
