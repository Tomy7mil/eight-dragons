package dragonheroes;

import dragonrelics.gear.Gear;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The only class that touches the tempered gear of Dragon Relics; not loaded without it. */
final class GearLink {
    private GearLink() {
    }

    static void levels() {
        dragonrelics.loot.GearLoot.harder = e -> 1 + Levels.of(e) / 50.0;
    }

    /** Gives a new piece its temper, a better one the better the hand is. @param hand from 0 to 7 */
    static boolean temper(ServerPlayer player, ItemStack stack, int hand) {
        if (Gear.flags(stack) == 0 || Gear.of(stack) != null) return false;
        float[] odds = {1, 0.25F + 0.03F * hand, 0.02F + 0.04F * hand, 0.004F * hand};
        ItemStack done = Gear.temper(stack.copy(), Gear.roll(odds, player.getRandom()), player.getRandom());
        if (Gear.of(done) == null) return false;
        Gear.put(stack, Gear.of(done));
        Chimes.tell(player, Chimes.PERK, 0.7F, 1.2F);
        return true;
    }
}
