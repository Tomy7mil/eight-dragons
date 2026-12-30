package dragonpacks;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;

/** Order in chests and barrels: in the open one, or in all that are close, with each kind of things in its own. */
public final class Chests {
    /** Chests that nobody may tidy, such as those of the people of a town. */
    public static final List<BiPredicate<ServerLevel, BlockPos>> FOREIGN = new ArrayList<>();

    /** One chest, or two that are one, while it is being filled again. */
    static final class Box {
        final Container container;
        final List<BlockPos> places;
        final @Nullable Shelf named;
        final Map<Shelf, Integer> had = new EnumMap<>(Shelf.class);
        final List<ItemStack> now = new ArrayList<>();
        boolean taken;

        Box(Container container, List<BlockPos> places, @Nullable Shelf named) {
            this.container = container;
            this.places = places;
            this.named = named;
        }

        int free() {
            return this.container.getContainerSize() - this.now.size();
        }
    }

    private Chests() {
    }

    public static boolean sortable(AbstractContainerMenu menu) {
        return menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu;
    }

    /** Only the one that is open. */
    public static void one(ServerPlayer player) {
        AbstractContainerMenu menu = player.containerMenu;
        if (player.isSpectator() || !sortable(menu) || !menu.stillValid(player)) return;
        Container container = menu.getSlot(0).container;
        // some use the window of a chest for something else, with slots that do not let everything in or out
        for (var slot : menu.slots) if (slot.container == container && slot.hasItem() && (!slot.mayPickup(player) || !slot.mayPlace(slot.getItem()))) return;
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) all.add(container.getItem(i));
        write(container, join(all));
        menu.broadcastChanges();
        player.level().playSound(null, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.5F, 1.5F);
    }

    /** Whether everything can be put into or taken out of that window at once: whatever holds things and does nothing else with them. */
    public static boolean movable(AbstractContainerMenu menu) {
        return sortable(menu) || menu instanceof net.minecraft.world.inventory.HopperMenu || menu instanceof net.minecraft.world.inventory.DispenserMenu;
    }

    /**
     * Everything at once, one slot after the other as if the player had clicked them all with shift, so that whatever watches over a chest sees it.
     *
     * @param in  from the bag into what is open; otherwise out of it
     * @param bar the hotbar as well
     */
    public static void move(ServerPlayer player, boolean in, boolean bar) {
        AbstractContainerMenu menu = player.containerMenu;
        if (player.isSpectator() || !movable(menu) && !(menu instanceof dragonpacks.menu.PackMenu) || !menu.stillValid(player) || !menu.getCarried().isEmpty()) return;
        Container inside = menu.getSlot(0).container;
        // one careless click is no way to become a thief: what belongs to others is taken by hand or not at all
        if (!in && foreign(player, inside)) {
            player.sendOverlayMessage(Component.translatable("message.dragon_packs.not_yours").withStyle(ChatFormatting.RED));
            player.level().playSound(null, player, SoundEvents.CHEST_LOCKED, SoundSource.PLAYERS, 0.6F, 1);
            return;
        }
        List<net.minecraft.world.inventory.Slot> from = new ArrayList<>();
        for (var slot : menu.slots) {
            if (!slot.hasItem()) continue;
            boolean own = slot.container == player.getInventory();
            if (in ? own && (bar || slot.getContainerSlot() >= 9) && slot.getContainerSlot() < 36 : slot.container == inside) from.add(slot);
        }
        int before = from.stream().mapToInt(s -> s.getItem().getCount()).sum();
        for (var slot : from) if (slot.mayPickup(player)) menu.clicked(slot.index, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
        menu.broadcastChanges();
        int left = from.stream().mapToInt(s -> s.getItem().getCount()).sum();
        if (left < before) player.level().playSound(null, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.5F, in ? 1.2F : 1.4F);
    }

    /** Whether what is open belongs to somebody else, such as the people of a town. */
    private static boolean foreign(ServerPlayer player, Container open) {
        if (FOREIGN.isEmpty()) return false;
        ServerLevel level = player.level();
        BlockPos at = player.blockPosition();
        for (int x = at.getX() - 9 >> 4; x <= at.getX() + 9 >> 4; x++) for (int z = at.getZ() - 9 >> 4; z <= at.getZ() + 9 >> 4; z++) {
            var chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk != null) for (var e : chunk.getBlockEntities().entrySet())
                if ((e.getValue() == open || open instanceof CompoundContainer both && e.getValue() instanceof Container part && both.contains(part)) && FOREIGN.stream().anyMatch(f -> f.test(level, e.getKey()))) return true;
        }
        return false;
    }

    /** All that are close to the player. */
    public static void near(ServerPlayer player) {
        if (player.isSpectator() || !(player.containerMenu instanceof ChestMenu open) || !open.stillValid(player)) return;
        List<Box> boxes = find(player, open.getContainer());
        if (boxes.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.dragon_packs.chests.none").withStyle(ChatFormatting.RED));
            return;
        }
        if (!share(boxes)) return;
        ServerLevel level = player.level();
        for (Box box : boxes) {
            write(box.container, box.now);
            for (BlockPos pos : box.places) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 4, 0.3, 0.15, 0.3, 0);
        }
        player.containerMenu.broadcastChanges();
        player.sendOverlayMessage(Component.translatable("message.dragon_packs.chests", boxes.size()).withStyle(ChatFormatting.GOLD));
        level.playSound(null, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    /** The open one first, the others by distance. A chest that has been given a name of its own is left alone. */
    private static List<Box> find(ServerPlayer player, Container open) {
        ServerLevel level = player.level();
        int range = Config.CHEST_RANGE.get();
        BlockPos from = player.blockPosition();
        List<BlockPos> places = new ArrayList<>();
        for (int x = from.getX() - range >> 4; x <= from.getX() + range >> 4; x++) for (int z = from.getZ() - range >> 4; z <= from.getZ() + range >> 4; z++) {
            var chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) continue;
            for (BlockPos pos : chunk.getBlockEntities().keySet())
                if (Math.abs(pos.getX() - from.getX()) <= range && Math.abs(pos.getZ() - from.getZ()) <= range && Math.abs(pos.getY() - from.getY()) <= Math.min(range, 5)) places.add(pos.immutable());
        }
        places.sort(Comparator.<BlockPos>comparingDouble(p -> p.distSqr(from)).thenComparing(Comparator.naturalOrder()));
        List<Box> boxes = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos pos : places) {
            if (seen.contains(pos) || !(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity one) || !kind(one)) continue;
            BlockState state = level.getBlockState(pos);
            Container container = one;
            List<RandomizableContainerBlockEntity> parts = new ArrayList<>(List.of(one));
            if (one instanceof ChestBlockEntity && state.getBlock() instanceof ChestBlock block && ChestBlock.getContainer(block, state, level, pos, true) instanceof CompoundContainer both) {
                container = both;
                for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) if (level.getBlockEntity(pos.relative(side)) instanceof RandomizableContainerBlockEntity other && both.contains(other)) parts.add(other);
                if (parts.size() != 2) continue;
            }
            parts.forEach(p -> seen.add(p.getBlockPos()));
            Shelf named = null;
            boolean mine = true, own = false;
            for (var part : parts) {
                // what nobody has opened yet stays a surprise
                mine &= part.getLootTable() == null && part.canOpen(player) && level.mayInteract(player, part.getBlockPos()) && FOREIGN.stream().noneMatch(f -> f.test(level, part.getBlockPos()));
                own |= part == open || open instanceof CompoundContainer c && c.contains(part);
                Component name = part.getCustomName();
                if (name != null && named == null) {
                    named = Shelf.named(name.getString());
                    if (named == null && !own) mine = false;
                }
            }
            if (!mine) continue;
            Box box = new Box(container, parts.stream().map(BlockEntity::getBlockPos).toList(), named);
            if (own) boxes.addFirst(box);
            else boxes.add(box);
        }
        return boxes;
    }

    private static boolean kind(BlockEntity box) {
        return box.getType() == BlockEntityTypes.CHEST || box.getType() == BlockEntityTypes.TRAPPED_CHEST || box.getType() == BlockEntityTypes.BARREL;
    }

    /** Decides what goes where. Nothing is touched until it is sure that everything has a place. */
    static boolean share(List<Box> boxes) {
        List<ItemStack> all = new ArrayList<>();
        for (Box box : boxes) for (int i = 0; i < box.container.getContainerSize(); i++) {
            ItemStack stack = box.container.getItem(i);
            if (stack.isEmpty()) continue;
            all.add(stack);
            box.had.merge(Shelf.of(stack), 1, Integer::sum);
        }
        Map<Shelf, List<ItemStack>> shelves = new EnumMap<>(Shelf.class);
        for (ItemStack stack : join(all)) shelves.computeIfAbsent(Shelf.of(stack), _ -> new ArrayList<>()).add(stack);
        // chests with the name of a shelf hold that
        for (Box box : boxes) if (box.named != null) {
            box.taken = true;
            pour(box, shelves.getOrDefault(box.named, new ArrayList<>()));
        }
        // the biggest shelves choose first: the chest that already has most of it, so that things stay where one is used to find them
        List<Shelf> order = new ArrayList<>(shelves.keySet());
        order.sort(Comparator.<Shelf>comparingInt(s -> -shelves.get(s).size()).thenComparing(Comparator.naturalOrder()));
        for (Shelf shelf : order) {
            List<ItemStack> left = shelves.get(shelf);
            while (!left.isEmpty()) {
                int need = left.size();
                Box best = boxes.stream().filter(b -> !b.taken && b.free() >= need).max(Comparator.comparingInt(b -> b.had.getOrDefault(shelf, 0))).orElse(null);
                if (best == null) best = boxes.stream().filter(b -> b.taken && b.named == null && b.free() >= need).max(Comparator.comparingInt(Box::free)).orElse(null);
                if (best == null) best = boxes.stream().filter(b -> !b.taken).max(Comparator.comparingInt(Box::free)).orElse(null);
                if (best == null) best = boxes.stream().filter(b -> b.free() > 0).max(Comparator.<Box>comparingInt(b -> b.named == null ? 1 : 0).thenComparingInt(Box::free)).orElse(null);
                if (best == null) return false;
                best.taken = true;
                pour(best, left);
            }
        }
        for (Box box : boxes) box.now.sort(Shelf.ORDER);
        return true;
    }

    private static void pour(Box box, List<ItemStack> stacks) {
        int n = Math.min(box.free(), stacks.size());
        box.now.addAll(stacks.subList(0, n));
        stacks.subList(0, n).clear();
    }

    static List<ItemStack> join(List<ItemStack> all) {
        return join(all, Shelf.ORDER);
    }

    /** With what is alike together in full stacks and in order. What stacks is copied; a thing that stands alone, such as a pack, stays the very same one, for others may be looking into it. */
    static List<ItemStack> join(List<ItemStack> all, Comparator<ItemStack> order) {
        List<ItemStack> joined = new ArrayList<>();
        for (ItemStack stack : all) {
            if (stack.isEmpty()) continue;
            ItemStack left = stack.getMaxStackSize() == 1 ? stack : stack.copy();
            for (ItemStack there : joined) {
                if (left.isEmpty()) break;
                if (there.getCount() >= there.getMaxStackSize() || !ItemStack.isSameItemSameComponents(there, left)) continue;
                int more = Math.min(left.getCount(), there.getMaxStackSize() - there.getCount());
                there.grow(more);
                left.shrink(more);
            }
            if (!left.isEmpty()) joined.add(left);
        }
        joined.sort(order.thenComparing(s -> -s.getCount()));
        return joined;
    }

    private static void write(Container container, List<ItemStack> all) {
        for (int i = 0; i < container.getContainerSize(); i++) container.setItem(i, i < all.size() ? all.get(i) : ItemStack.EMPTY);
        container.setChanged();
    }
}
