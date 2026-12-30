package dragonrealms.friends;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Room in the bag of a player: worked out before anything is moved, so that nothing is ever on its way when there is no place for it. */
public final class Purse {
    /** the places of the bag and of the belt */
    public static final int PLACES = 36;

    private Purse() {
    }

    /** What lies there, as copies. */
    public static List<ItemStack> copy(ServerPlayer player) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < PLACES; i++) all.add(player.getInventory().getItem(i).copy());
        return all;
    }

    /** Puts things into a copy of a bag. @return whether there was room for all of it */
    public static boolean fits(List<ItemStack> bag, List<ItemStack> more) {
        for (ItemStack one : more) {
            int left = one.getCount();
            for (int i = 0; i < bag.size() && left > 0; i++) {
                ItemStack at = bag.get(i);
                if (at.isEmpty() || !at.isStackable() || !ItemStack.isSameItemSameComponents(at, one)) continue;
                int n = Math.min(left, at.getMaxStackSize() - at.getCount());
                if (n <= 0) continue;
                at.grow(n);
                left -= n;
            }
            for (int i = 0; i < bag.size() && left > 0; i++) {
                if (!bag.get(i).isEmpty()) continue;
                int n = Math.min(left, one.getMaxStackSize());
                bag.set(i, one.copyWithCount(n));
                left -= n;
            }
            if (left > 0) return false;
        }
        return true;
    }

    /** Into the bag, by the same rules as {@link #fits}; should something be left all the same, it lies at the feet of its new owner and nobody else can take it. */
    public static void put(ServerPlayer player, ItemStack stack) {
        var bag = player.getInventory();
        for (int i = 0; i < PLACES && !stack.isEmpty(); i++) {
            ItemStack at = bag.getItem(i);
            if (at.isEmpty() || !at.isStackable() || !ItemStack.isSameItemSameComponents(at, stack)) continue;
            int n = Math.min(stack.getCount(), at.getMaxStackSize() - at.getCount());
            if (n <= 0) continue;
            at.grow(n);
            stack.shrink(n);
        }
        for (int i = 0; i < PLACES && !stack.isEmpty(); i++) if (bag.getItem(i).isEmpty()) bag.setItem(i, stack.split(Math.min(stack.getCount(), stack.getMaxStackSize())));
        bag.setChanged();
        if (stack.isEmpty()) return;
        ItemEntity lies = new ItemEntity(player.level(), player.getX(), player.getY() + 0.3, player.getZ(), stack);
        lies.setNoPickUpDelay();
        lies.setTarget(player.getUUID());
        player.level().addFreshEntity(lies);
    }
}
