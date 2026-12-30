package org.xiyu.spartanweaponryunofficial.capability;

import net.minecraft.world.item.ItemStack;

/**
 * Slot-based item handler for quivers. NeoForge 26.4 removed {@code IItemHandler}; this interface keeps the
 * same contract (same method names and semantics) so the quiver logic is unchanged.
 */
public interface IQuiverItemHandler {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    /**
     * Inserts an ItemStack into the given slot and returns the remainder. The input stack is not modified.
     */
    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    /**
     * Extracts up to {@code amount} items from the given slot.
     */
    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, ItemStack stack);

    void setStackInSlot(int slot, ItemStack stack);

    /**
     * Resizes the stack list to the specified size. NOTE: If reducing the size of the stack list, any items over the specified size will be LOST
     *
     */
    void resize(int size);

    boolean isEmpty();
}
