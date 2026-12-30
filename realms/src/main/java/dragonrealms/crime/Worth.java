package dragonrealms.crime;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What things are worth, in emeralds. */
public final class Worth {
    private Worth() {
    }

    public static float of(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        float one = stack.is(Items.EMERALD) ? 1 : stack.is(Items.DIAMOND) || stack.is(Items.NETHERITE_SCRAP) ? 4 : stack.is(Items.GOLD_INGOT) ? 1 : stack.is(Items.IRON_INGOT) ? 0.4F : stack.is(Items.CLOCK) || stack.is(Items.SPYGLASS) ? 3 : switch (stack.getRarity()) {
            case COMMON -> stack.isDamageableItem() ? made(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()) : stack.is(Items.DIAMOND_BLOCK) ? 36 : stack.is(Items.EMERALD_BLOCK) || stack.is(Items.GOLD_BLOCK) ? 9 : stack.is(Items.IRON_BLOCK) ? 3.6F : stack.has(DataComponents.FOOD) ? 0.15F : 0.1F;
            case UNCOMMON -> 3;
            case RARE -> 8;
            case EPIC -> 16;
        };
        return one * stack.getCount() * (stack.isEnchanted() ? 1.5F : 1);
    }

    /** What a tool or a piece of armour is made of. */
    private static float made(String path) {
        return path.contains("netherite") ? 12 : path.contains("diamond") ? 7 : 2;
    }

    public static float of(Container all) {
        float sum = 0;
        for (int i = 0; i < all.getContainerSize(); i++) sum += of(all.getItem(i));
        return sum;
    }
}
