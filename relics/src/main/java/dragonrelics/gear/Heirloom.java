package dragonrelics.gear;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.Set;

/**
 * A blade that is dipped in the blood of a dragon is still the same blade. Where a recipe makes better gear out of gear, the new one takes over all that the old one had come to be:
 * its temper, its enchantments, its name, who has forged it and how worn it is. It counts for every recipe of a crafting grid, of whatever mod.
 */
public final class Heirloom {
    /** what makes a thing what it is: this is of the new one */
    private static final Set<DataComponentType<?>> NATURE = Set.of(DataComponents.ATTRIBUTE_MODIFIERS, DataComponents.MAX_DAMAGE, DataComponents.MAX_STACK_SIZE, DataComponents.ITEM_MODEL, DataComponents.ITEM_NAME, DataComponents.RARITY, DataComponents.EQUIPPABLE,
            DataComponents.TOOL, DataComponents.WEAPON, DataComponents.REPAIRABLE, DataComponents.ENCHANTABLE, DataComponents.BLOCKS_ATTACKS, DataComponents.DAMAGE, DataComponents.ENCHANTMENTS);

    private Heirloom() {
    }

    /** @return what comes out of the grid, with the past of the one piece of gear that lies in it */
    public static ItemStack of(CraftingInput input, ItemStack made) {
        if (made.getCount() != 1 || Gear.flags(made) == 0) return made;
        ItemStack old = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!alike(stack, made)) continue;
            // of several ones that become one, the best
            if (old.isEmpty() || worth(stack) > worth(old)) old = stack;
        }
        if (old.isEmpty()) return made;
        DataComponentPatch past = old.getComponentsPatch().forget(NATURE::contains);
        ItemEnchantments.Mutable all = new ItemEnchantments.Mutable(made.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        for (var e : old.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) all.upgrade(e.getKey(), e.getIntValue());
        made.applyComponents(past);
        ItemEnchantments enchantments = all.toImmutable();
        if (!enchantments.isEmpty()) made.set(DataComponents.ENCHANTMENTS, enchantments);
        // as worn as before
        if (made.isDamageableItem() && old.isDamaged()) made.setDamageValue(Math.min(made.getMaxDamage() - 1, Math.round(old.getDamageValue() * (made.getMaxDamage() / (float) old.getMaxDamage()))));
        return made;
    }

    private static int worth(ItemStack stack) {
        return (Gear.of(stack) instanceof Temper t ? 100 * (t.tier().ordinal() + 1) : 0) + stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet().stream().mapToInt(e -> e.getIntValue()).sum();
    }

    /** Of the same kind: a sword and a sword, a helmet and a helmet, but not a bow that goes into a crossbow. */
    private static boolean alike(ItemStack a, ItemStack b) {
        int one = Gear.flags(a), two = Gear.flags(b);
        if ((one & two) == 0 || a.getItem() instanceof CrossbowItem != b.getItem() instanceof CrossbowItem) return false;
        if ((one & Vein.ARMOR) != 0) return a.get(DataComponents.EQUIPPABLE).slot() == b.get(DataComponents.EQUIPPABLE).slot();
        // a wand is no book
        return (one & Vein.FOCUS) == 0 || a.getItem().toString().endsWith("_wand") == b.getItem().toString().endsWith("_wand");
    }
}
