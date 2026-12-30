package dragonvoid;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** What falls out of it when it ends: pieces of all that it had eaten. */
final class Spoils {
    private Spoils() {
    }

    static List<ItemStack> of(ServerPlayer p, boolean first) {
        List<ItemStack> all = new ArrayList<>();
        add(all, "iceandfire:dragonsteel_" + dragon(p) + "_ingot", 6 + p.getRandom().nextInt(5));
        add(all, "iceandfire:dragonsteel_" + dragon(p) + "_ingot", 6 + p.getRandom().nextInt(5));
        add(all, "dragon_relics:relic_dust", 32 + p.getRandom().nextInt(24));
        add(all, "minecraft:nether_star", 1);
        add(all, "minecraft:enchanted_golden_apple", first ? 3 : 1);
        return all;
    }

    private static String dragon(ServerPlayer p) {
        String[] all = {"fire", "ice", "lightning", "water", "plant", "earth", "wind", "arcane"};
        return all[p.getRandom().nextInt(all.length)];
    }

    private static void add(List<ItemStack> all, String id, int count) {
        Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(null);
        if (item != null) all.add(new ItemStack(item, count));
    }
}
