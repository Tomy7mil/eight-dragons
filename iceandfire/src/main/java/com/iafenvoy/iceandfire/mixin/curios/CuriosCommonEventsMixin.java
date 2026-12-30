package com.iafenvoy.iceandfire.mixin.curios;

import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;
import top.theillusivec4.curios.common.CuriosCommonEvents;

/**
 * Curios 18.0.0-beta.2 opens a transaction for every full slot that it looks at when something is used, and never closes it: the next one crashes the game.
 * It also asks for what is in the hand instead of what is in the slot. Here the slot is only asked whether it would let go of what it has.
 */
@Mixin(value = CuriosCommonEvents.class, remap = false)
abstract class CuriosCommonEventsMixin {
    @Redirect(method = "lambda$curioRightClick$1", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/transfer/transaction/Transaction;open(Lnet/neoforged/neoforge/transfer/transaction/TransactionContext;)Lnet/neoforged/neoforge/transfer/transaction/Transaction;"), require = 0)
    private static Transaction iceandfire$dontLeak(TransactionContext parent) {
        return null;
    }

    @Redirect(method = "lambda$curioRightClick$1", at = @At(value = "INVOKE", target = "Ltop/theillusivec4/curios/api/type/inventory/IDynamicStackHandler;extract(ILnet/neoforged/neoforge/transfer/resource/Resource;ILnet/neoforged/neoforge/transfer/transaction/TransactionContext;)I"), require = 0)
    private static int iceandfire$ask(IDynamicStackHandler slots, int slot, Resource held, int most, TransactionContext none) {
        int amount = slots.getAmountAsInt(slot);
        // closed without a commit: nothing moves
        try (Transaction transaction = Transaction.open(null)) {
            return amount > 0 && slots.extract(slot, (ItemResource) slots.getResource(slot), amount, transaction) == amount ? 1 : 0;
        }
    }
}
