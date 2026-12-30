package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.element.DragonElement;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Puts what is in a creative tab on shelves, one after another. On a shelf of the elements everything of fire comes first, then ice, lightning,
 * water, plant, earth, wind and the arcane one; apart from that things stay in the order in which they were registered. So it does not matter
 * which mod a thing comes from, or when it was thought of. Something that fits on no shelf comes last, so nothing can get lost.
 */
public final class TabOrder {
    private static final Map<DragonElement, String> WORDS = Map.of(
            DragonElement.FIRE, "fire flamed chared ash",
            DragonElement.ICE, "ice iced frost frozen dread",
            DragonElement.LIGHTNING, "lightning crackled",
            DragonElement.WATER, "water tide soaked",
            DragonElement.PLANT, "plant bramble overgrown",
            DragonElement.EARTH, "earth stone petrified",
            DragonElement.WIND, "wind breeze windswept",
            DragonElement.ARCANE, "arcane star starlit");
    private static Map<String, DragonElement> words;

    private record Shelf(Pattern names, boolean elements) {
    }

    private final List<Shelf> shelves = new ArrayList<>();

    /** The paths of the items that belong together, as a regular expression. The first shelf that something fits on is its own. */
    public TabOrder shelf(String names) {
        this.shelves.add(new Shelf(Pattern.compile(names), false));
        return this;
    }

    /** The same, sorted by element; what has no element goes first. */
    public TabOrder elements(String names) {
        this.shelves.add(new Shelf(Pattern.compile(names), true));
        return this;
    }

    public CreativeModeTab.DisplayItemsGenerator of(Collection<? extends Holder<Item>> items) {
        return (_, output) -> this.sort(items.stream().map(Holder::value).toList(), i -> BuiltInRegistries.ITEM.getKey(i).getPath()).forEach(output::accept);
    }

    /** Everything that a mod has. */
    public CreativeModeTab.DisplayItemsGenerator of(String namespace) {
        return (_, output) -> this.sort(BuiltInRegistries.ITEM.stream().filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(namespace)).toList(),
                i -> BuiltInRegistries.ITEM.getKey(i).getPath()).forEach(output::accept);
    }

    public <T> List<T> sort(Collection<T> things, Function<T, String> name) {
        record Placed<T>(T thing, int shelf, int element) {
        }
        return things.stream().map(t -> {
            String path = name.apply(t);
            for (int i = 0; i < this.shelves.size(); i++) {
                Shelf shelf = this.shelves.get(i);
                if (shelf.names.matcher(path).matches()) {
                    DragonElement element = shelf.elements ? elementOf(path) : null;
                    return new Placed<>(t, i, element == null ? -1 : element.ordinal());
                }
            }
            return new Placed<>(t, this.shelves.size(), -1);
        }).sorted(Comparator.<Placed<T>>comparingInt(Placed::shelf).thenComparingInt(Placed::element)).map(Placed::thing).toList();
    }

    /** What the name of an item says about its element: the first word of it that belongs to one, or the colour of a dragon. */
    public static DragonElement elementOf(String path) {
        if (words == null) {
            Map<String, DragonElement> all = new HashMap<>();
            IafRegistries.DRAGON_COLOR.forEach(c -> all.put(c.getName(), DragonElement.of(c.getType())));
            WORDS.forEach((element, names) -> List.of(names.split(" ")).forEach(w -> all.put(w, element)));
            words = all;
        }
        for (String word : path.split("_")) {
            DragonElement element = words.get(word);
            if (element != null) return element;
        }
        return null;
    }
}
