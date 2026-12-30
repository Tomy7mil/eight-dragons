package dragonpacks;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.registries.BuiltInRegistries;

/**
 * What is inside a pack, seen as a container. The component of the stack is the only place where it is kept: whatever is changed is written there at once,
 * and what somebody else wrote there (the magnet while the screen is open) is read again, so two views of the same pack never disagree.
 */
public final class Store implements Container {
    private final ItemStack pack;
    private final DataComponentType<ItemContainerContents> part;
    private final NonNullList<ItemStack> items;
    private ItemContainerContents seen = ItemContainerContents.EMPTY;

    public Store(ItemStack pack, int slots) {
        this(pack, ModContent.CONTENTS.get(), slots);
    }

    public Store(ItemStack pack, DataComponentType<ItemContainerContents> part, int slots) {
        this.pack = pack;
        this.part = part;
        this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
    }

    private NonNullList<ItemStack> items() {
        ItemContainerContents now = this.pack.getOrDefault(this.part, ItemContainerContents.EMPTY);
        if (now != this.seen) {
            this.seen = now;
            now.copyInto(this.items);
        }
        return this.items;
    }

    @Override
    public void setChanged() {
        ItemContainerContents now = ItemContainerContents.fromItems(this.items);
        if (now.equals(this.seen)) return;
        this.seen = now;
        if (now.size() == 0) this.pack.remove(this.part);
        else this.pack.set(this.part, now);
        // without the component the next look compares with this one
        if (now.size() == 0) this.seen = ItemContainerContents.EMPTY;
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        return this.items().stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items().get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack taken = ContainerHelper.removeItem(this.items(), slot, count);
        this.setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack taken = this.items().get(slot);
        this.items.set(slot, ItemStack.EMPTY);
        this.setChanged();
        return taken;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items().set(slot, stack);
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        this.items().clear();
        this.setChanged();
    }

    /**
     * Puts in as much of a stack as there is room for and takes it from the stack.
     *
     * @param like only next to more of the same
     * @return how many went in
     */
    public int insert(ItemStack stack, boolean like) {
        if (stack.isEmpty() || !Packs.fits(stack)) return 0;
        List<ItemStack> all = this.items();
        int before = stack.getCount();
        boolean known = false;
        for (ItemStack here : all) {
            if (here.isEmpty() || !ItemStack.isSameItemSameComponents(here, stack)) continue;
            known = true;
            int more = Math.min(stack.getCount(), here.getMaxStackSize() - here.getCount());
            if (more <= 0) continue;
            here.grow(more);
            stack.shrink(more);
        }
        if (!like || known) for (int i = 0; i < all.size() && !stack.isEmpty(); i++) if (all.get(i).isEmpty()) all.set(i, stack.split(stack.getMaxStackSize()));
        int moved = before - stack.getCount();
        if (moved > 0) this.setChanged();
        return moved;
    }

    /** The first slot with something like this, or -1. */
    public int find(Predicate<ItemStack> wanted) {
        List<ItemStack> all = this.items();
        for (int i = 0; i < all.size(); i++) if (!all.get(i).isEmpty() && wanted.test(all.get(i))) return i;
        return -1;
    }

    /** All at once, in this order. */
    void fill(List<ItemStack> all) {
        this.items();
        for (int i = 0; i < this.items.size(); i++) this.items.set(i, i < all.size() ? all.get(i) : ItemStack.EMPTY);
        this.setChanged();
    }

    /** Joins what is alike and puts it in the order of the game, the biggest stacks first. */
    public void sort() {
        List<ItemStack> joined = new ArrayList<>();
        for (ItemStack stack : this.items()) {
            ItemStack left = stack.copy();
            for (ItemStack there : joined) {
                if (left.isEmpty()) break;
                if (!ItemStack.isSameItemSameComponents(there, left)) continue;
                int more = Math.min(left.getCount(), there.getMaxStackSize() - there.getCount());
                if (more <= 0) continue;
                there.grow(more);
                left.shrink(more);
            }
            if (!left.isEmpty()) joined.add(left);
        }
        joined.sort(Comparator.<ItemStack>comparingInt(s -> BuiltInRegistries.ITEM.getId(s.getItem())).thenComparing(s -> s.getHoverName().getString()).thenComparing(s -> -s.getCount()));
        for (int i = 0; i < this.items.size(); i++) this.items.set(i, i < joined.size() ? joined.get(i) : ItemStack.EMPTY);
        this.setChanged();
    }
}
