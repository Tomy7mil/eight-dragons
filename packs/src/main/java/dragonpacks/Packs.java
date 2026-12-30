package dragonpacks;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.common.network.server.sync.SPacketSyncRender;

/** Questions about packs, also for other mods. */
public final class Packs {
    private Packs() {
    }

    /** The pack on the back of somebody, or an empty stack. Works on both sides. */
    public static ItemStack worn(Player player) {
        var inventory = CuriosApi.getCuriosInventoryOrNull(player);
        if (inventory == null) return ItemStack.EMPTY;
        var handler = inventory.getStacksHandler(DragonPacks.SLOT).orElse(null);
        if (handler == null) return ItemStack.EMPTY;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStacks().getStackInSlot(i);
            if (stack.getItem() instanceof PackItem) return stack;
        }
        return ItemStack.EMPTY;
    }

    /** Whether the eye of the slot is closed, so that nobody sees the pack. */
    public static boolean hidden(LivingEntity wearer) {
        var inventory = CuriosApi.getCuriosInventoryOrNull(wearer);
        var handler = inventory == null ? null : inventory.getStacksHandler(DragonPacks.SLOT).orElse(null);
        return handler != null && !handler.getRenders().isEmpty() && !handler.getRenders().getFirst();
    }

    /** Opens the eye of the slot. It is in the corner of the slot itself, so it is easy to close it without noticing when a pack is put there. */
    static void reveal(ServerPlayer player) {
        if (!hidden(player)) return;
        CuriosApi.getCuriosInventoryOrNull(player).getStacksHandler(DragonPacks.SLOT).ifPresent(handler -> {
            handler.getRenders().set(0, true);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SPacketSyncRender(player.getId(), DragonPacks.SLOT, 0, true));
        });
    }

    /** Whether somebody wears this kind. */
    public static boolean wears(Player player, Pack pack) {
        return worn(player).getItem() instanceof PackItem item && item.pack == pack;
    }

    public static ItemContainerContents contents(ItemStack pack) {
        return pack.getOrDefault(ModContent.CONTENTS, ItemContainerContents.EMPTY);
    }

    public static ItemContainerContents upgrades(ItemStack pack) {
        return pack.getOrDefault(ModContent.UPGRADES, ItemContainerContents.EMPTY);
    }

    /** Whether an upgrade is in the pack and turned on. */
    public static boolean has(ItemStack pack, Upgrade upgrade) {
        for (ItemStackTemplate stack : upgrades(pack).nonEmptyItems())
            if (stack.item().value() instanceof UpgradeItem item && item.upgrade == upgrade) return stack.get(ModContent.OFF.get()) == null;
        return false;
    }

    public static boolean fireproof(ItemStack pack) {
        return pack.has(DataComponents.DAMAGE_RESISTANT);
    }

    /** No packs, shulker boxes or anything else that holds things of its own. */
    public static boolean fits(ItemStack stack) {
        return !(stack.getItem() instanceof PackItem) && stack.canFitInsideContainerItems() && !stack.is(ModContent.NOT_IN_PACKS)
                && stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().findAny().isEmpty();
    }
}
