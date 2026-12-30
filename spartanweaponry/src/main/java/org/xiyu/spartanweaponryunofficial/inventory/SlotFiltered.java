package org.xiyu.spartanweaponryunofficial.inventory;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.world.inventory.StackCopySlot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.xiyu.spartanweaponryunofficial.capability.IQuiverItemHandler;

import java.util.function.Predicate;

/**
 * Filtered slot backed by a quiver item handler (replaces NeoForge's removed {@code SlotItemHandler}).
 */
public class SlotFiltered extends StackCopySlot {
    protected final IQuiverItemHandler handler;
    protected final Predicate<ItemStack> filter;
    protected final Identifier noItemIcon;

    public SlotFiltered(IQuiverItemHandler handlerIn, int indexIn, int xPositionIn, int yPositionIn, Predicate<ItemStack> filterIn) {
        this(handlerIn, indexIn, xPositionIn, yPositionIn, filterIn, null);
    }

    public SlotFiltered(IQuiverItemHandler handlerIn, int indexIn, int xPositionIn, int yPositionIn, Predicate<ItemStack> filterIn, @Nullable Identifier noItemIconIn) {
        super(indexIn, xPositionIn, yPositionIn, Slot.Section.CONTAINER);
        this.handler = handlerIn;
        this.filter = filterIn;
        this.noItemIcon = noItemIconIn;
    }

    public IQuiverItemHandler getItemHandler() {
        return this.handler;
    }

    @Override
    protected ItemStack getStackCopy() {
        // Must be a copy: StackCopySlot detects in-place edits by comparing against a fresh copy
        return this.handler.getStackInSlot(this.getSlotIndex()).copy();
    }

    @Override
    protected void setStackCopy(ItemStack stack) {
        this.handler.setStackInSlot(this.getSlotIndex(), stack);
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        return this.filter.test(stack);
    }

    @Override
    public boolean mayPickup(@NotNull Player player) {
        return !this.handler.extractItem(this.getSlotIndex(), 1, true).isEmpty();
    }

    @Override
    public int getMaxStackSize() {
        return this.handler.getSlotLimit(this.getSlotIndex());
    }

    @Override
    public int getMaxStackSize(@NotNull ItemStack stack) {
        return Math.min(this.getMaxStackSize(), stack.getMaxStackSize());
    }

    @Override
    public void onQuickCraft(@NotNull ItemStack oldStackIn, @NotNull ItemStack newStackIn) {
    }

    @Override
    public @Nullable Identifier getNoItemIcon() {
        return this.noItemIcon;
    }
}
