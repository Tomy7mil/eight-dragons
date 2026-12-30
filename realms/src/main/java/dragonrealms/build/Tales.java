package dragonrealms.build;

import dragonrealms.DragonRealms;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.List;
import java.util.Map;

/** What can be read on the lecterns of old places. The words are in the language files. */
final class Tales {
    /** those that have more than two pages */
    private static final Map<String, Integer> PAGES = Map.of("chapel", 3);

    private Tales() {
    }

    static ItemStack book(String id) {
        String key = "tale." + DragonRealms.ID + "." + id;
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> pages = new java.util.ArrayList<>();
        for (int i = 1; i <= PAGES.getOrDefault(id, 2); i++) pages.add(Filterable.passThrough(Component.translatable(key + "." + i)));
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("…"), "…", 3, pages, true));
        book.set(DataComponents.ITEM_NAME, Component.translatable(key));
        book.set(DataComponents.CUSTOM_NAME, Component.translatable(key).withStyle(s -> s.withItalic(false)));
        return book;
    }
}
