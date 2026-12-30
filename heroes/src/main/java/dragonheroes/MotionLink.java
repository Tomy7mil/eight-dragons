package dragonheroes;

import dragonmotion.combat.Kinds;
import net.minecraft.world.entity.player.Player;

/** The only class that touches Dragon Motion; not loaded without it. */
final class MotionLink {
    private MotionLink() {
    }

    static boolean dual(Player player) {
        return Kinds.dual(player);
    }
}
