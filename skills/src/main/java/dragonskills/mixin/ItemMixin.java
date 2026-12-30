package dragonskills.mixin;

import dragonskills.effect.SmithSkills;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a legendary smith makes carries their name; the crafting event comes too late for shift clicks. */
@Mixin(Item.class)
abstract class ItemMixin {
    @Inject(method = "onCraftedBy", at = @At("HEAD"))
    private void dragonskills$sign(ItemStack stack, Player player, CallbackInfo ci) {
        SmithSkills.onCrafted(stack, player);
    }
}
