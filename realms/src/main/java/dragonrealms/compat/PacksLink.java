package dragonrealms.compat;

import dragonpacks.Chests;
import dragonpacks.PackItem;
import dragonpacks.Packs;
import dragonpacks.Store;
import dragonrealms.build.Property;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What the packs are asked: that the chests of the people of a place are not tidied, and what somebody carries on the back. Only loaded if the packs are there. */
public final class PacksLink {
    private PacksLink() {
    }

    /** What is in the pack that somebody wears, or null. */
    @Nullable
    public static Container worn(Player player) {
        ItemStack pack = Packs.worn(player);
        return pack.getItem() instanceof PackItem item ? new Store(pack, item.pack.slots()) : null;
    }

    public static void init() {
        Chests.FOREIGN.add(Property::owned);
    }
}
