package dragonpacks.menu;

import dragonpacks.ModContent;
import dragonpacks.Pack;
import dragonpacks.PackItem;
import dragonpacks.Packs;
import dragonpacks.Store;
import dragonpacks.Upgrade;
import dragonpacks.UpgradeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Prediction;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * What is inside a pack, its upgrades and the inventory. On the server it only lives as long as the very same stack is where it was opened,
 * so that a pack that is thrown, moved or swapped never has two owners.
 */
public class PackMenu extends AbstractContainerMenu {
    /** where the slots are; the pictures of the screens are drawn around them */
    public static final int LEFT = 44, TOP = 24, POCKET_X = 9, POCKET_Y = 30, POCKET = 26;
    /** the bench of the pack, at the left of it: where its panel, its nine places and what comes out of them are */
    public static final int BENCH_X = -76, BENCH_Y = 6, BENCH_W = 72, BENCH_H = 128, GRID_X = BENCH_X + 10, GRID_Y = BENCH_Y + 21, RESULT_X = GRID_X + 18, RESULT_Y = GRID_Y + 75;
    public static final int SORT = 0, STORE = 1, ALL = 2, SWITCH = 10;

    public final Pack pack;
    /** of its leather or its runes */
    public final int color;
    /** slot of the inventory that holds the pack itself, or -1 if it is worn */
    private final int locked;
    private final ItemStack stack;
    private final Supplier<ItemStack> place;
    private final Container contents, upgrades;
    private final TransientCraftingContainer grid = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer made = new ResultContainer();
    /** the first place after the inventory: what is made, and then the nine */
    public final int bench;

    /** On the client, which only shows what the server says. */
    public PackMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, Pack.ALL.get(data.readVarInt()), data.readVarInt(), data.readInt(), ItemStack.EMPTY, () -> ItemStack.EMPTY);
    }

    private PackMenu(int id, Inventory inventory, Pack pack, int locked, int color, ItemStack stack, Supplier<ItemStack> place) {
        super(ModContent.MENU.get(), id);
        this.pack = pack;
        this.locked = locked;
        this.color = color;
        this.stack = stack;
        this.place = place;
        boolean server = !stack.isEmpty();
        this.contents = server ? new Store(stack, pack.slots()) : new SimpleContainer(pack.slots());
        this.upgrades = server ? new Store(stack, ModContent.UPGRADES.get(), pack.upgrades()) : new SimpleContainer(pack.upgrades());
        for (int i = 0; i < pack.slots(); i++) this.addSlot(new Slot(this.contents, i, LEFT + i % 9 * 18, TOP + i / 9 * 18, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Packs.fits(stack);
            }
        });
        for (int i = 0; i < pack.upgrades(); i++) this.addSlot(new UpgradeSlot(i));
        int y = inventoryY(pack);
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) this.addSlot(this.own(inventory, column + row * 9 + 9, LEFT + column * 18, y + row * 18, Slot.Section.INVENTORY));
        for (int column = 0; column < 9; column++) this.addSlot(this.own(inventory, column, LEFT + column * 18, y + 58, Slot.Section.HOTBAR));
        this.bench = this.slots.size();
        this.addSlot(new ResultSlot(inventory.player, this.grid, this.made, 0, RESULT_X, RESULT_Y) {
            @Override
            public boolean isActive() {
                return PackMenu.this.crafts();
            }
        });
        for (int i = 0; i < 9; i++) this.addSlot(new Slot(this.grid, i, GRID_X + i % 3 * 18, GRID_Y + i / 3 * 18, Slot.Section.INPUT) {
            @Override
            public boolean isActive() {
                return PackMenu.this.crafts();
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return PackMenu.this.crafts();
            }
        });
    }

    /** Whether there is a crafting table among the upgrades: then it stands beside the pack. */
    public boolean crafts() {
        for (int i = 0; i < this.upgrades.getContainerSize(); i++) if (this.upgrades.getItem(i).getItem() instanceof UpgradeItem item && item.upgrade == Upgrade.WORKBENCH) return true;
        return false;
    }

    /** What the nine places make. */
    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container != this.grid || !(this.player instanceof ServerPlayer crafter)) return;
        CraftingInput input = this.grid.asCraftInput();
        ItemStack result = ItemStack.EMPTY;
        var recipe = crafter.level().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, crafter.level());
        if (this.crafts() && recipe.isPresent() && this.made.setRecipeUsed(crafter, recipe.get())) {
            ItemStack stack = recipe.get().value().assemble(input);
            if (stack.isItemEnabled(crafter.level().enabledFeatures())) result = stack;
        }
        this.made.setItem(0, result);
        this.setRemoteSlot(this.bench, result);
        crafter.connection.send(new ClientboundContainerSetSlotPacket(this.containerId, this.incrementStateId(), this.bench, result));
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != this.made && super.canTakeItemForPickAll(carried, target);
    }

    public static int inventoryY(Pack pack) {
        return TOP + pack.rows() * 18 + 14;
    }

    /** The pack that is open cannot be taken from the hand. */
    private Slot own(Inventory inventory, int index, int x, int y, Slot.Section section) {
        return new Slot(inventory, index, x, y, section) {
            @Override
            public boolean mayPickup(Player player) {
                return index != PackMenu.this.locked;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return index != PackMenu.this.locked;
            }
        };
    }

    private final class UpgradeSlot extends Slot {
        UpgradeSlot(int slot) {
            super(PackMenu.this.upgrades, slot, POCKET_X, POCKET_Y + slot * POCKET, Section.INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (!(stack.getItem() instanceof UpgradeItem item)) return false;
            for (int i = 0; i < PackMenu.this.upgrades.getContainerSize(); i++)
                if (i != this.getContainerSlot() && PackMenu.this.upgrades.getItem(i).getItem() instanceof UpgradeItem other && other.upgrade == item.upgrade) return false;
            return true;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            PackMenu.this.lining();
            // without the table nothing stays on it
            if (PackMenu.this.player instanceof ServerPlayer && !PackMenu.this.crafts() && !PackMenu.this.grid.isEmpty()) PackMenu.this.clearContainer(PackMenu.this.player, PackMenu.this.grid);
        }
    }

    /** The lining is the only upgrade that changes the pack itself. */
    private void lining() {
        if (this.stack.isEmpty() || this.pack.fireproof()) return;
        boolean lined = Packs.has(this.stack, Upgrade.FIRE_LINING);
        if (lined == Packs.fireproof(this.stack)) return;
        if (!lined) this.stack.remove(DataComponents.DAMAGE_RESISTANT);
        else if (this.player != null) this.stack.set(DataComponents.DAMAGE_RESISTANT, new DamageResistant(this.player.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.IS_FIRE)));
    }

    // ---- opening it

    private @Nullable Player player;

    /** Opens the pack on the back; says so if there is none. */
    public static void openWorn(ServerPlayer player) {
        ItemStack worn = Packs.worn(player);
        if (worn.isEmpty()) player.sendOverlayMessage(Component.translatable("message.dragon_packs.none").withStyle(ChatFormatting.GRAY));
        else open(player, worn, -1, () -> Packs.worn(player));
    }

    public static void open(ServerPlayer player, InteractionHand hand) {
        int slot = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : player.getInventory().getSelectedSlot();
        open(player, player.getItemInHand(hand), slot, () -> player.getInventory().getItem(slot));
    }

    private static void open(ServerPlayer player, ItemStack stack, int locked, Supplier<ItemStack> place) {
        if (!(stack.getItem() instanceof PackItem item) || player.isSpectator() || !player.isAlive()) return;
        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return stack.getHoverName();
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player who) {
                PackMenu menu = new PackMenu(id, inventory, item.pack, locked, DyedItemColor.getOrDefault(stack, item.pack.dye()), stack, place);
                menu.player = who;
                return menu;
            }

            @Override
            public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
                buffer.writeVarInt(Pack.ALL.indexOf(item.pack));
                buffer.writeVarInt(locked);
                buffer.writeInt(((PackMenu) menu).color);
            }

            /** The mouse stays where it is when this comes from another screen. */
            @Override
            public boolean shouldTriggerClientSideContainerClosingOnOpen() {
                return false;
            }
        });
        player.level().playSound(null, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.6F, item.pack == Pack.MIMIC ? 0.5F : 1.2F);
    }

    // ---- what the player does

    @Override
    public boolean stillValid(Player player) {
        return this.stack.isEmpty() ? player.level().isClientSide() : player.isAlive() && this.place.get() == this.stack;
    }

    @Override
    public void removed(Player player) {
        dropIfDead(player, this);
        super.removed(player);
        if (player instanceof ServerPlayer) this.clearContainer(player, this.grid);
    }

    /** What the mouse held would go to the inventory of somebody who is dead, which nobody gets back. */
    static void dropIfDead(Player player, AbstractContainerMenu menu) {
        if (!(player instanceof ServerPlayer) || player.isAlive() || menu.getCarried().isEmpty()) return;
        player.drop(menu.getCarried(), true, Prediction.SERVER_ONLY);
        menu.setCarried(ItemStack.EMPTY);
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        // the number keys and F reach slots that the mouse does not
        if (input == ContainerInput.SWAP && button == this.locked) return;
        super.clicked(slot, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        int inside = this.pack.slots(), own = inside + this.pack.upgrades();
        boolean moved;
        if (index == this.bench) {
            stack.getItem().onCraftedBy(stack, player);
            // to the inventory, and what has no room there into the pack
            if (!this.moveItemStackTo(stack, own, this.bench, true) && !(Packs.fits(stack) && this.moveItemStackTo(stack, 0, inside, false))) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, before);
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, stack);
            player.drop(stack, false, Prediction.PREDICTED);
            return before;
        }
        if (index > this.bench) moved = this.moveItemStackTo(stack, own, this.bench, false) || Packs.fits(stack) && this.moveItemStackTo(stack, 0, inside, false);
        else if (index < own) moved = this.moveItemStackTo(stack, own, this.bench, true);
        else if (stack.getItem() instanceof UpgradeItem && this.moveItemStackTo(stack, inside, own, false)) moved = true;
        else moved = Packs.fits(stack) && this.moveItemStackTo(stack, 0, inside, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY, before);
        else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }

    public ItemStack upgrade(int i) {
        return i < this.upgrades.getContainerSize() ? this.upgrades.getItem(i) : ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer server)) return true;
        if (!this.stillValid(player) || !(this.contents instanceof Store store)) return false;
        if (button == SORT) store.sort();
        else if (button == STORE) this.storeAlike(store);
        else if (button == ALL) dragonpacks.Tidy.all(server);
        else if (button >= SWITCH && this.upgrade(button - SWITCH).getItem() instanceof UpgradeItem item) {
            if (item.upgrade.switchable) {
                ItemStack upgrade = this.upgrade(button - SWITCH);
                if (upgrade.has(ModContent.OFF)) upgrade.remove(ModContent.OFF);
                else upgrade.set(ModContent.OFF, Unit.INSTANCE);
                this.upgrades.setChanged();
            }
        } else return false;
        return true;
    }

    /** Everything of the inventory that the pack has already, but not what is at hand. */
    private void storeAlike(Store store) {
        for (int i = this.pack.slots() + this.pack.upgrades(); i < this.bench - 9; i++) {
            Slot slot = this.slots.get(i);
            if (slot.hasItem() && store.insert(slot.getItem(), true) > 0) slot.setChanged();
        }
    }
}
