package com.iafenvoy.iceandfire.mixin.curios;

import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability;

/** The same leak when a slot goes away and what was in it comes back to the player. */
@Mixin(value = CurioInventoryCapability.class, remap = false)
abstract class CurioInventoryCapabilityMixin {
    @Redirect(method = "lambda$handleInvalidStacks$0", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/transfer/transaction/Transaction;open(Lnet/neoforged/neoforge/transfer/transaction/TransactionContext;)Lnet/neoforged/neoforge/transfer/transaction/Transaction;"), require = 0)
    private static Transaction iceandfire$dontLeak(TransactionContext parent) {
        return null;
    }

    @Redirect(method = "lambda$handleInvalidStacks$0", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/transfer/item/PlayerInventoryWrapper;placeItemBackInInventory(Lnet/neoforged/neoforge/transfer/item/ItemResource;ILnet/neoforged/neoforge/transfer/transaction/TransactionContext;)V"), require = 0)
    private static void iceandfire$giveBack(PlayerInventoryWrapper inventory, ItemResource resource, int amount, TransactionContext none) {
        try (Transaction transaction = Transaction.open(null)) {
            inventory.placeItemBackInInventory(resource, amount, transaction);
            transaction.commit();
        }
    }
}
