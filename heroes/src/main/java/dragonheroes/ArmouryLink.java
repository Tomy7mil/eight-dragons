package dragonheroes;

import net.minecraft.world.entity.Entity;
import org.xiyu.spartanweaponryunofficial.entity.projectile.ThrowingWeaponEntity;

/** The only class that touches Spartan Weaponry; not loaded without it. */
final class ArmouryLink {
    private ArmouryLink() {
    }

    static boolean thrown(Entity shot) {
        return shot instanceof ThrowingWeaponEntity;
    }
}
