package dragonpacks;

import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Puts order in all the packs of somebody at once: what is alike ends up together in one of them, and each one gets its own kind of things. */
public final class Tidy {
    /** One thing and how many there are of it in all. */
    private static final class Kind {
        final ItemStack like;
        int count;

        Kind(ItemStack like) {
            this.like = like;
        }

        int slots() {
            return Math.ceilDiv(this.count, this.like.getMaxStackSize());
        }
    }

    private record Bag(ItemStack stack, PackItem item, Store store, List<ItemStack> now) {
        int free() {
            return this.item.pack.slots() - this.now.size();
        }
    }

    private static final Comparator<ItemStack> ORDER = Comparator.<ItemStack>comparingInt(Tidy::shelf).thenComparingInt(s -> BuiltInRegistries.ITEM.getId(s.getItem())).thenComparing(s -> s.getHoverName().getString());

    private Tidy() {
    }

    /** What goes next to what: blocks, food, potions, gear and everything else. */
    private static int shelf(ItemStack stack) {
        if (stack.has(DataComponents.POTION_CONTENTS)) return 2;
        if (stack.has(DataComponents.FOOD)) return 1;
        if (stack.isDamageableItem()) return 3;
        return stack.getItem() instanceof BlockItem ? 0 : 4;
    }

    private static boolean loves(Pack pack, ItemStack stack) {
        if (pack == Pack.QUIVER) return stack.is(ItemTags.ARROWS);
        if (pack == Pack.ALCHEMIST) return shelf(stack) == 2;
        return pack == Pack.HERBALIST && (shelf(stack) == 1 || stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS) || stack.is(ItemTags.SAPLINGS));
    }

    private static Kind find(List<Kind> all, ItemStack stack) {
        for (Kind kind : all) if (ItemStack.isSameItemSameComponents(kind.like, stack)) return kind;
        return null;
    }

    /** Only what is in the bag: alike together and in order. The hotbar stays as it is. */
    public static void own(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        Inventory inventory = player.getInventory();
        List<ItemStack> all = new ArrayList<>();
        for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++) all.add(inventory.getItem(i));
        lay(inventory, Chests.join(all));
        player.containerMenu.broadcastChanges();
        player.level().playSound(null, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.5F, 1.5F);
    }

    /**
     * The worn pack first, then those carried. What is in the hotbar stays, and what the inventory has goes to the packs only if they have it already.
     * All of it is worked out first, and counted; only then anything is touched. A pack that lies in the inventory is moved, never copied: a copy would keep what was in it before.
     */
    public static void all(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        Inventory inventory = player.getInventory();
        List<ItemStack> packs = new ArrayList<>();
        packs.add(Packs.worn(player));
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) packs.add(inventory.getItem(i));
        packs.add(player.getOffhandItem());
        List<Bag> bags = new ArrayList<>();
        for (ItemStack stack : packs)
            if (stack.getCount() == 1 && stack.getItem() instanceof PackItem item && bags.stream().noneMatch(b -> b.stack == stack)) bags.add(new Bag(stack, item, new Store(stack, item.pack.slots()), new ArrayList<>()));

        List<Kind> kinds = new ArrayList<>();
        int room = 0;
        long before = 0;
        for (Bag bag : bags) {
            room += bag.item.pack.slots();
            for (int i = 0; i < bag.store.getContainerSize(); i++) {
                ItemStack stack = bag.store.getItem(i);
                if (stack.isEmpty()) continue;
                Kind kind = find(kinds, stack);
                if (kind == null) kinds.add(kind = new Kind(stack.copyWithCount(1)));
                kind.count += stack.getCount();
                before += stack.getCount();
            }
        }
        List<ItemStack> own = new ArrayList<>();
        int used = kinds.stream().mapToInt(Kind::slots).sum();
        for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            before += stack.getCount();
            Kind kind = Packs.fits(stack) ? find(kinds, stack) : null;
            if (kind != null) {
                int slots = kind.slots();
                kind.count += stack.getCount();
                if (used - slots + kind.slots() <= room) {
                    used += kind.slots() - slots;
                    continue;
                }
                kind.count -= stack.getCount();
            }
            own.add(stack);
        }

        kinds.sort(Comparator.comparing(k -> k.like, ORDER));
        // first those that have a pack made for them, then the rest, each one whole if there is any pack with room for it
        for (boolean chosen : new boolean[]{true, false}) for (Kind kind : kinds) {
            if (kind.count <= 0) continue;
            List<Bag> choice = chosen ? bags.stream().filter(b -> loves(b.item.pack, kind.like)).toList() : bags;
            choice.stream().filter(b -> b.free() >= kind.slots()).findFirst().ifPresent(b -> put(b, kind));
            if (!chosen) for (Bag bag : bags) put(bag, kind);
        }
        // the inventory: alike together, in the same order
        List<ItemStack> mine = Chests.join(own, ORDER);
        long after = mine.stream().mapToLong(ItemStack::getCount).sum() + bags.stream().flatMap(b -> b.now.stream()).mapToLong(ItemStack::getCount).sum();
        if (after != before || mine.size() > Inventory.INVENTORY_SIZE - Inventory.getSelectionSize()) {
            LogUtils.getLogger().error("The packs of {} stay as they are: {} things before, {} after", player.getGameProfile().name(), before, after);
            return;
        }

        for (Bag bag : bags) {
            bag.now.sort(ORDER);
            bag.store.fill(bag.now);
        }
        lay(inventory, mine);
        player.containerMenu.broadcastChanges();
        player.sendOverlayMessage(Component.translatable("message.dragon_packs.tidy", bags.size()).withStyle(ChatFormatting.GOLD));
        player.level().playSound(null, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    /** The three rows, but not the hotbar. */
    private static void lay(Inventory inventory, List<ItemStack> all) {
        for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++) {
            int at = i - Inventory.getSelectionSize();
            inventory.setItem(i, at < all.size() ? all.get(at) : ItemStack.EMPTY);
        }
    }

    private static void put(Bag bag, Kind kind) {
        while (kind.count > 0 && bag.free() > 0) {
            int n = Math.min(kind.count, kind.like.getMaxStackSize());
            bag.now.add(kind.like.copyWithCount(n));
            kind.count -= n;
        }
    }
}
