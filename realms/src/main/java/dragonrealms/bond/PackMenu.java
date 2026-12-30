package dragonrealms.bond;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What a companion wears and carries: the figure on the left with arms, armour and amulets around it, the pack and the things of the player on the right. */
public final class PackMenu extends AbstractContainerMenu {
    public static final int WIDE = 316, HIGH = 206;
    /** where the figure stands: x, y, width, height */
    public static final int[] FIGURE = {47, 29, 54, 74};
    /** where every place of the gear is, and of what is worn besides: armour on the outside, amulets next to the part of the body that they belong to, arms on the other side */
    public static final int[][] PLACES = {{9, 29}, {9, 48}, {9, 67}, {9, 86}, {123, 29}, {123, 48}, {123, 67}},
            CHARMS = {{28, 29}, {28, 48}, {104, 29}, {104, 48}, {28, 67}, {104, 67}, {28, 86}, {104, 86}, {47, 106}, {66, 106}, {85, 106}};
    /** the first slot of what is worn besides, of the pack, and of the player */
    public static final int WORN = Soul.GEAR, PACK = WORN + Charms.SIZE, OWN = PACK + Soul.PACK;

    /** number of the body, on the client too */
    public final int who;
    /** whether the page with the things is open: only on the client, where the others have none */
    public boolean things = true;
    @Nullable
    private final Companion body;
    private final Container charms;
    private final boolean client;

    PackMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, new SimpleContainer(Soul.GEAR), new SimpleContainer(Charms.SIZE), new SimpleContainer(Soul.PACK), buf.readVarInt(), null);
    }

    private PackMenu(int id, Inventory inventory, Container gear, Container charms, Container pack, int who, @Nullable Companion body) {
        super(BondContent.PACK.get(), id);
        this.who = who;
        this.body = body;
        this.charms = charms;
        this.client = inventory.player.level().isClientSide();
        for (int i = 0; i < Soul.GEAR; i++) {
            int place = i;
            this.addSlot(new Worn(gear, i, PLACES[i][0], PLACES[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return Arms.fits(place, stack);
                }
            });
        }
        for (int i = 0; i < Charms.SIZE; i++) {
            int place = i;
            this.addSlot(new Worn(charms, i, CHARMS[i][0], CHARMS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return Charms.fits(place, stack, PackMenu.this.charms, PackMenu.this.client);
                }
            });
        }
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) this.addSlot(new Plain(pack, column + row * 9, 147 + column * 18, 37 + row * 18, Slot.Section.CONTAINER));
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) this.addSlot(new Plain(inventory, column + row * 9 + 9, 147 + column * 18, 124 + row * 18, Slot.Section.INVENTORY));
        for (int column = 0; column < 9; column++) this.addSlot(new Plain(inventory, column, 147 + column * 18, 182, Slot.Section.HOTBAR));
    }

    /** Only there on its page. */
    private class Plain extends Slot {
        Plain(Container container, int index, int x, int y, Slot.Section section) {
            super(container, index, x, y, section);
        }

        @Override
        public boolean isActive() {
            return PackMenu.this.things;
        }
    }

    /** One single thing, and the body has to know about it. */
    private class Worn extends Plain {
        Worn(Container container, int index, int x, int y) {
            super(container, index, x, y, Slot.Section.CONTAINER);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            PackMenu.this.changed();
        }
    }

    private void changed() {
        if (this.body == null || this.body.bond() == null) return;
        this.body.battle.study();
        this.body.dress();
        this.body.strengthen();
    }

    static void open(ServerPlayer player, Companion body) {
        Soul soul = body.bond();
        if (soul == null || soul.away()) return;
        Expeditions.shift(soul);
        Expeditions.check(soul);
        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.literal(soul.name());
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                return new PackMenu(id, inventory, soul.gear, soul.charms, soul.pack, body.getId(), body);
            }

            @Override
            public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buf) {
                buf.writeVarInt(body.getId());
            }
        });
        TripNet.haul(player, body);
        dragonrealms.saga.SagaNet.skills(player, body);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.body == null || !this.body.isRemoved() && this.body.distanceToSqr(player) < 100 && !this.body.down() && this.body.bond() != null && !this.body.bond().away();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        int all = this.slots.size();
        if (index < OWN) {
            if (!this.moveItemStackTo(stack, OWN, all, true)) return ItemStack.EMPTY;
        } else {
            // a better piece of armour changes places with the one that they wear
            for (int i = Soul.HEAD; i <= Soul.FEET; i++) {
                Slot worn = this.slots.get(i);
                if (!worn.hasItem() || stack.getCount() != 1 || !worn.mayPlace(stack) || dragonrealms.saga.Outfit.worth(stack) <= dragonrealms.saga.Outfit.worth(worn.getItem()) + 0.2F || !worn.mayPickup(player)) continue;
                ItemStack old = worn.getItem().copy();
                worn.setByPlayer(stack.copy());
                slot.setByPlayer(old);
                return ItemStack.EMPTY;
            }
            // what can be worn goes to its place if it is free: a second blade to the other hand, a second ring to the other finger. The rest into the pack
            boolean moved = false;
            for (int i = 0; i < PACK && !moved; i++) if (!this.slots.get(i).hasItem() && this.slots.get(i).mayPlace(stack)) moved = this.moveItemStackTo(stack, i, i + 1, false);
            if (!stack.isEmpty() && !this.moveItemStackTo(stack, PACK, OWN, false) && !moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }
}
