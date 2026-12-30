package dragongrimoires.table;

import dragongrimoires.ModContent;
import dragongrimoires.School;
import dragongrimoires.item.GrimoireItem;
import dragongrimoires.item.ScrollItem;
import dragongrimoires.network.FxKind;
import dragongrimoires.spell.Inscription;
import dragongrimoires.spell.Magic;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Grimoire, two scrolls and ink. The client works out what can be done with the same methods, and asks for it with the number of a button. */
public class SorceryMenu extends AbstractContainerMenu {
    /** WRITE also dyes the cover or sets a gem in it, when that is what lies on the table; COPY writes the plain version of a page on a blank scroll */
    public enum Action {WRITE, FUSE, TEAR, COPY}

    /** @param result what comes out, only to show it */
    public record Offer(int ink, int levels, ItemStack result) {
    }

    /** buttons from here on choose a page */
    public static final int PAGE = 10;
    static final int BOOK = 0, SCROLL = 1, SECOND = 2, INK = 3;
    private final ContainerLevelAccess access;
    private final Container table = new SimpleContainer(4) {
        @Override
        public void setChanged() {
            super.setChanged();
            SorceryMenu.this.slotsChanged(this);
        }
    };
    private final DataSlot page = this.addDataSlot(DataSlot.standalone());

    public SorceryMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public SorceryMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModContent.SORCERY_MENU.get(), id);
        this.access = access;
        this.place(BOOK, 16, 22, s -> s.getItem() instanceof GrimoireItem);
        this.place(SCROLL, 16, 49, s -> ScrollItem.read(s) != null || s.is(ModContent.BLANK_SCROLL) || s.has(DataComponents.DYE) || gem(s) != null);
        this.place(SECOND, 16, 72, s -> ScrollItem.read(s) != null);
        this.place(INK, 16, 99, s -> s.is(ModContent.ARCANE_INK));
        this.addStandardInventorySlots(inventory, 35, 154);
        this.page.set(-1);
    }

    private void place(int index, int x, int y, Predicate<ItemStack> what) {
        this.addSlot(new Slot(this.table, index, x, y, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return what.test(stack);
            }

            @Override
            public int getMaxStackSize() {
                return index == BOOK ? 1 : super.getMaxStackSize();
            }
        });
    }

    /** the element of a gem that can be set in a cover */
    @Nullable
    public static School gem(ItemStack stack) {
        for (School school : School.values()) if (stack.is(ModContent.focus(school))) return school;
        return null;
    }

    public ItemStack book() {
        return this.table.getItem(BOOK);
    }

    /** What is in the grimoire: the pages of its owner (null if empty) and then those that came with it. */
    public List<@Nullable Inscription> pages() {
        List<Inscription> pages = new ArrayList<>();
        if (!(this.book().getItem() instanceof GrimoireItem grimoire)) return pages;
        pages.addAll(GrimoireItem.written(this.book()));
        while (pages.size() < grimoire.stats.pages()) pages.add(null);
        pages.addAll(grimoire.printed());
        return pages;
    }

    public int written() {
        return GrimoireItem.written(this.book()).size();
    }

    public int page() {
        return this.page.get();
    }

    @Nullable
    private Inscription chosen() {
        List<Inscription> pages = this.pages();
        return this.page() >= 0 && this.page() < pages.size() ? pages.get(this.page()) : null;
    }

    /** What an action would cost and give, or null if it cannot be done with what is on the table. */
    @Nullable
    public Offer offer(Action action) {
        ItemStack book = this.book(), first = this.table.getItem(SCROLL);
        Inscription a = ScrollItem.read(first), b = ScrollItem.read(this.table.getItem(SECOND));
        return switch (action) {
            case WRITE -> {
                if (!(book.getItem() instanceof GrimoireItem grimoire) || first.isEmpty()) yield null;
                ItemStack result = book.copy();
                if (a != null) {
                    List<Inscription> pages = new ArrayList<>(GrimoireItem.written(book));
                    int same = -1;
                    for (int i = 0; i < pages.size(); i++) if (pages.get(i).id().equals(a.id())) same = i;
                    if (same < 0 && pages.size() >= grimoire.stats.pages() || same >= 0 && pages.get(same).equals(a)) yield null;
                    // a spell has only one page: the new version goes over the old one
                    if (same < 0) pages.add(a);
                    else pages.set(same, a);
                    result.set(ModContent.PAGES.get(), List.copyOf(pages));
                    yield new Offer(1 + a.tier(), 2 + a.level() + 2 * a.runes().size(), result);
                }
                School gem = gem(first);
                if (gem != null) {
                    List<School> gems = new ArrayList<>(GrimoireItem.gems(book));
                    if (grimoire.stats.gems() == 0) yield null;
                    // with every place taken, the oldest one goes
                    if (gems.size() >= grimoire.stats.gems()) gems.removeFirst();
                    gems.add(gem);
                    result.set(ModContent.GEMS.get(), List.copyOf(gems));
                    yield new Offer(2, 5, result);
                }
                DyeColor dye = first.get(DataComponents.DYE);
                if (dye == null || !ModContent.CODICES.stream().anyMatch(c -> book.is(c))) yield null;
                result.set(DataComponents.DYED_COLOR, DyedItemColor.applyDyes((DyedItemColor) null, List.of(dye)));
                yield ItemStack.isSameItemSameComponents(book, result) ? null : new Offer(0, 0, result);
            }
            case FUSE -> {
                Inscription joined = a == null || b == null ? null : a.fuse(b);
                yield joined == null ? null : new Offer(joined.level(), 2 * joined.level() + joined.runes().size(), ScrollItem.of(joined));
            }
            case TEAR -> this.page() < 0 || this.page() >= this.written() ? null : new Offer(1, 1, ScrollItem.of(this.chosen()));
            case COPY -> this.chosen() == null || !first.is(ModContent.BLANK_SCROLL) ? null : new Offer(2, 1 + 2 * this.chosen().spell().rank(), ScrollItem.of(Inscription.plain(this.chosen().id())));
        };
    }

    public boolean affords(Player player, Offer offer) {
        return player.hasInfiniteMaterials() || this.table.getItem(INK).getCount() >= offer.ink && player.experienceLevel >= offer.levels;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button >= PAGE) {
            if (button - PAGE >= this.pages().size()) return false;
            this.page.set(button - PAGE);
            return true;
        }
        if (button < 0 || button >= Action.values().length) return false;
        Action action = Action.values()[button];
        Offer offer = this.offer(action);
        if (offer == null || !this.affords(player, offer)) return false;
        if (player.level().isClientSide()) return true;
        if (!player.hasInfiniteMaterials()) {
            this.table.removeItem(INK, offer.ink);
            if (offer.levels > 0) player.giveExperienceLevels(-offer.levels);
        }
        int page = this.page();
        switch (action) {
            case WRITE -> {
                this.table.removeItem(SCROLL, 1);
                this.table.setItem(BOOK, offer.result);
            }
            case FUSE -> {
                this.table.removeItem(SCROLL, 1);
                this.table.removeItem(SECOND, 1);
                if (this.table.getItem(SCROLL).isEmpty()) this.table.setItem(SCROLL, offer.result);
                else player.getInventory().placeItemBackInInventory(offer.result, Prediction.SERVER_ONLY);
            }
            case TEAR -> {
                List<Inscription> pages = new ArrayList<>(GrimoireItem.written(this.book()));
                pages.remove(page);
                ItemStack book = this.book().copy();
                book.set(ModContent.PAGES.get(), List.copyOf(pages));
                this.table.setItem(BOOK, book);
                player.getInventory().placeItemBackInInventory(offer.result, Prediction.SERVER_ONLY);
            }
            case COPY -> {
                this.table.removeItem(SCROLL, 1);
                player.getInventory().placeItemBackInInventory(offer.result, Prediction.SERVER_ONLY);
            }
        }
        this.access.execute((level, pos) -> {
            level.playSound(null, pos, action == Action.TEAR ? SoundEvents.BOOK_PAGE_TURN.value() : SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1F, 1F);
            Vec3 at = Vec3.atBottomCenterOf(pos);
            if (level instanceof ServerLevel server) {
                Magic.fx(server, FxKind.SIGIL, School.ARCANE, at.add(0, 0.9, 0), new Vec3(0, 1, 0), 1.3F, 26, 0);
                Magic.fx(server, FxKind.IMPACT, School.ARCANE, at.add(0, 1.4, 0), Vec3.ZERO, 0.6F, 14, 0);
            }
        });
        return true;
    }

    @Override
    public void slotsChanged(Container container) {
        if (this.page() >= this.pages().size()) this.page.set(-1);
        super.slotsChanged(container);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index < 4 ? !this.moveItemStackTo(stack, 4, this.slots.size(), true) : !this.moveItemStackTo(stack, 0, 4, false)) return ItemStack.EMPTY;
        slot.setByPlayer(stack);
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModContent.SORCERY_TABLE.get());
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> this.clearContainer(player, this.table));
    }
}
