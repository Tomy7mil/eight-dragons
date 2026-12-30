package com.iafenvoy.iceandfire.data;

import com.iafenvoy.iceandfire.item.BestiaryItem;
import com.iafenvoy.iceandfire.item.component.BestiaryPageComponent;
import com.iafenvoy.iceandfire.registry.IafDataComponents;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @param pageCount how often it can be turned
 * @param open      whether every bestiary has it from the beginning; the others are found with manuscripts
 */
public record BestiaryPage(String name, int pageCount, boolean open) {
    public BestiaryPage(String name, int pageCount) {
        this(name, pageCount, false);
    }

    /** What can be read in a bestiary with these found pages, in the order of the index. */
    public static List<BestiaryPage> readable(List<BestiaryPage> found) {
        return IafRegistries.BESTIARY_PAGE.stream().filter(page -> page.open || found.contains(page)).toList();
    }

    public static List<BestiaryPage> possiblePages(ItemStack book) {
        if (book.getItem() instanceof BestiaryItem) {
            BestiaryPageComponent component = book.get(IafDataComponents.BESTIARY_PAGES.get());
            if (component == null) return List.of();
            List<BestiaryPage> pages = IafRegistries.BESTIARY_PAGE.stream().collect(Collectors.toList());
            pages.removeAll(readable(component.pages()));
            return pages;
        }
        return Collections.emptyList();
    }

    public static void addPage(BestiaryPage page, ItemStack book) {
        if (book.getItem() instanceof BestiaryItem) {
            BestiaryPageComponent component = book.get(IafDataComponents.BESTIARY_PAGES.get());
            if (component == null) return;
            List<BestiaryPage> pages = component.pages();
            if (!pages.contains(page)) {
                pages = new LinkedList<>(pages);// mutable copy
                pages.add(page);
                book.set(IafDataComponents.BESTIARY_PAGES.get(), new BestiaryPageComponent(pages));
            }
        }
    }
}
