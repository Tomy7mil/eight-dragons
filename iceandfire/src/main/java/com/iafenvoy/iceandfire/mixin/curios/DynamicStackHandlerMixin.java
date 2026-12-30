package com.iafenvoy.iceandfire.mixin.curios;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/** The same leak in the old ways to put something in a slot and to take it out. */
@Mixin(value = IDynamicStackHandler.class, remap = false)
public interface DynamicStackHandlerMixin extends ResourceHandler<ItemResource> {
    /**
     * @author Tomy7mil
     * @reason the transaction was never closed
     */
    @Overwrite
    default ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        int inserted;
        try (Transaction transaction = Transaction.open(null)) {
            inserted = this.insert(slot, ItemResource.of(stack), stack.getCount(), transaction);
            if (!simulate) transaction.commit();
        }
        return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
    }

    /**
     * @author Tomy7mil
     * @reason the transaction was never closed
     */
    @Overwrite
    default ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemResource resource = this.getResource(slot);
        int wanted = Math.min(this.getAmountAsInt(slot), amount), extracted;
        if (wanted <= 0 || resource.isEmpty()) return ItemStack.EMPTY;
        try (Transaction transaction = Transaction.open(null)) {
            extracted = this.extract(slot, resource, wanted, transaction);
            if (!simulate) transaction.commit();
        }
        return extracted > 0 ? resource.toStack(extracted) : ItemStack.EMPTY;
    }
}
