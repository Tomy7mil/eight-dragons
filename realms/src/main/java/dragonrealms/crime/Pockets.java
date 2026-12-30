package dragonrealms.crime;

import dragonheroes.Hero;
import dragonheroes.Shadows;
import dragonheroes.Stat;
import dragonheroes.Traits;
import dragonheroes.Vocation;
import dragonrealms.DragonRealms;
import dragonrealms.people.Person;
import dragonrealms.realm.Realm;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** A hand in the pocket of somebody who does not look. Every thing that is taken may be felt. */
public final class Pockets {
    public static final int SLOTS = 5;
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, DragonRealms.ID);
    public static final DeferredHolder<MenuType<?>, MenuType<Menu>> MENU = MENUS.register("pockets", () -> new MenuType<>(Menu::new, FeatureFlags.DEFAULT_FLAGS));

    private Pockets() {
    }

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    /** @return whether the player gets to the pockets of that one, who does not know; otherwise they just talk */
    public static boolean reach(ServerPlayer player, LivingEntity who) {
        if (!(who instanceof Person person) || !player.isCrouching() || player.isSpectator() || person.sees(player) || player.distanceToSqr(who) > 9 || Law.wanted(player)) return false;
        List<ItemStack> all = person.pockets();
        if (all.stream().allMatch(ItemStack::isEmpty)) {
            Law.tell(player, Law.text("pockets.empty"), 0xC8C0B0);
            return true;
        }
        if (who instanceof dragonrealms.people.Citizen c) dragonrealms.people.Thieves.searched(player, c);
        player.openMenu(new SimpleMenuProvider((id, inventory, _) -> new Menu(id, inventory, new Held(all), who), Component.translatable("law." + DragonRealms.ID + ".pockets", who.getName())));
        player.level().playSound(null, who, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.15F, 1.4F);
        return true;
    }

    private static int dexterity(Player player) {
        Hero hero = Hero.of(player);
        return Stat.base(hero.vocation(), Stat.DEXTERITY) + hero.bought(Stat.DEXTERITY.ordinal());
    }

    /** from 0.03 to 0.75: that this thing is felt */
    static float risk(ServerPlayer player, Person person, float worth) {
        float risk = 0.3F + Math.min(0.3F, worth * 0.025F) - (dexterity(player) - Stat.START) * 0.008F;
        if (Traits.vocation(player) == Vocation.ROGUE) risk -= 0.15F;
        if (Shadows.hidden(player)) risk -= 0.08F;
        if (dragonrealms.people.Guild.rank(player) >= 2) risk -= 0.05F;
        if (person.job().fights) risk += 0.1F;
        if (!person.awake()) risk *= 0.5F;
        return Math.clamp(dragonheroes.Dealings.risk(player, risk), 0.03F, 0.75F);
    }

    /** What somebody carries, as a container; there is nothing between the two. */
    private record Held(List<ItemStack> all) implements Container {
        @Override
        public int getContainerSize() {
            return SLOTS;
        }

        @Override
        public boolean isEmpty() {
            return this.all.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot < this.all.size() ? this.all.get(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            return this.getItem(slot).split(count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack stack = this.getItem(slot);
            if (!stack.isEmpty()) this.all.set(slot, ItemStack.EMPTY);
            return stack;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot < this.all.size()) this.all.set(slot, stack);
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < this.all.size(); i++) this.all.set(i, ItemStack.EMPTY);
        }
    }

    public static final class Menu extends AbstractContainerMenu {
        @Nullable
        private final LivingEntity who;
        private final Container pockets;
        private boolean felt;

        Menu(int id, Inventory inventory) {
            this(id, inventory, new SimpleContainer(SLOTS), null);
        }

        Menu(int id, Inventory inventory, Container pockets, @Nullable LivingEntity who) {
            super(MENU.get(), id);
            this.who = who;
            this.pockets = pockets;
            for (int i = 0; i < SLOTS; i++) this.addSlot(new Slot(pockets, i, 44 + i * 18, 24, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public void onTake(Player player, ItemStack stack) {
                    super.onTake(player, stack);
                    Menu.this.taken(player, stack);
                }
            });
            for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) this.addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 62 + row * 18, Slot.Section.INVENTORY));
            for (int column = 0; column < 9; column++) this.addSlot(new Slot(inventory, column, 8 + column * 18, 120, Slot.Section.HOTBAR));
        }

        private void taken(Player player, ItemStack stack) {
            if (!(player instanceof ServerPlayer thief) || this.who == null || !(this.who instanceof Person person) || stack.isEmpty()) return;
            float worth = Worth.of(stack);
            Realm realm = person.realm();
            boolean felt = thief.getRandom().nextFloat() < risk(thief, person, worth);
            this.felt |= felt;
            if (!felt) {
                dragonheroes.Dealings.stole(thief, worth);
                dragonrealms.people.Guild.stole(thief, worth);
            }
            if (felt) {
                if (this.who instanceof dragonrealms.people.Citizen c) dragonrealms.people.Minds.remember(thief, c, dragonrealms.people.Deed.ROBBED);
                Law.tell(thief, Law.text("pockets.felt"), 0xFF8A70);
                if (!person.awake() && this.who.isSleeping()) this.who.stopSleeping();
            }
            // others may be looking, whether it was felt or not
            if (realm != null) Law.commit(thief, realm, Crime.PICKPOCKET, worth, felt ? person : null);
        }

        @Override
        public boolean stillValid(Player player) {
            if (this.who == null) return true;
            if (this.felt || !this.who.isAlive() || this.who.distanceToSqr(player) > 12) return false;
            // turned round with the hand still in the pocket
            if (!(this.who instanceof Person person) || !(player instanceof ServerPlayer thief) || !person.sees(player)) return true;
            this.felt = true;
            Law.tell(thief, Law.text("pockets.felt"), 0xFF8A70);
            if (person.realm() != null) Law.commit(thief, person.realm(), Crime.PICKPOCKET, 0, person);
            return false;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            Slot slot = this.slots.get(index);
            if (index >= SLOTS || !slot.hasItem() || this.felt) return ItemStack.EMPTY;
            ItemStack stack = slot.getItem(), before = stack.copy();
            if (!this.moveItemStackTo(stack, SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
            ItemStack gone = before.copyWithCount(before.getCount() - stack.getCount());
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            slot.onTake(player, gone);
            return ItemStack.EMPTY;
        }
    }
}
