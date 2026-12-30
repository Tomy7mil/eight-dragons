package dragonpacks;

import dragonpacks.network.Payloads;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The bin beside every inventory. The last thing in it can be taken out again, so that a wrong click is no tragedy; it is gone for good as soon as something else follows, or when the player leaves. */
@EventBusSubscriber(modid = DragonPacks.ID)
public final class Trash {
    /** all that hangs at the mouse, one of it, and out of the bin again; anything from 0 on is the slot of a window */
    public static final int ALL = -1, ONE = -2, BACK = -3;
    private static final Map<UUID, ItemStack> BINS = new HashMap<>();

    private Trash() {
    }

    public static ItemStack of(ServerPlayer player) {
        return BINS.getOrDefault(player.getUUID(), ItemStack.EMPTY);
    }

    /** @param window the one that the player means: another one may be open by now */
    public static void take(ServerPlayer player, int window, int what) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != window || player.isSpectator() || !player.isAlive() || !menu.stillValid(player)) return;
        ItemStack held = menu.getCarried();
        if (what == BACK) {
            if (!held.isEmpty() || of(player).isEmpty()) return;
            menu.setCarried(BINS.remove(player.getUUID()));
        } else if (what == ALL || what == ONE) {
            if (held.isEmpty()) return;
            ItemStack gone = held.split(what == ONE ? 1 : held.getCount());
            menu.setCarried(held.isEmpty() ? ItemStack.EMPTY : held);
            throwAway(player, gone);
        } else {
            if (what < 0 || what >= menu.slots.size() || !held.isEmpty()) return;
            Slot slot = menu.getSlot(what);
            if (!own(player, menu, slot) || !slot.hasItem() || !slot.mayPickup(player)) return;
            ItemStack gone = slot.getItem().copy();
            slot.setByPlayer(ItemStack.EMPTY, gone);
            throwAway(player, gone);
        }
        menu.broadcastChanges();
        PacketDistributor.sendToPlayer(player, new Payloads.Bin(of(player).copy()));
    }

    /** What can be thrown away without taking it into the hand first: only what one carries, and not what is worn. */
    public static boolean own(net.minecraft.world.entity.player.Player player, AbstractContainerMenu menu, Slot slot) {
        return slot.container == player.getInventory() && slot.getContainerSlot() < 36 || menu instanceof dragonpacks.menu.PackMenu pack && slot.index < pack.pack.slots();
    }

    private static void throwAway(ServerPlayer player, ItemStack gone) {
        ItemStack before = of(player);
        // one after the other of the same: they are all still there
        if (ItemStack.isSameItemSameComponents(before, gone)) gone.setCount(Math.min(gone.getMaxStackSize(), gone.getCount() + before.getCount()));
        BINS.put(player.getUUID(), gone);
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        BINS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        BINS.clear();
    }
}
