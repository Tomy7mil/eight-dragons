package dragonrealms.people;

import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Two blocks up with the hands on the edge, where whoever built the street has forgotten a stair: nobody has to stay in a hole for that. */
final class Climb {
    private static final int MOST = 30;

    private Climb() {
    }

    /** Every tick for those who go on their own feet. */
    static void tick(Citizen w) {
        Path path = w.getNavigation().getPath();
        if (path == null || path.isDone() || w.isInWater() || w.isPassenger() || w.noPhysics || w.isSleeping()) {
            w.climbing = 0;
            return;
        }
        Vec3 next = path.getNextEntityPos(w), way = next.subtract(w.position());
        double up = way.y, far = way.horizontalDistance();
        if (w.climbing == 0) {
            if (up < w.maxUpStep() + 0.1 || up > 2.4 || far > 1.4 || !w.onGround()) return;
            w.climbing = MOST;
            w.playSound(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.35F, 0.8F);
        }
        w.climbing--;
        Vec3 to = far < 0.05 ? Vec3.ZERO : way.horizontal().scale(1 / far);
        w.resetFallDistance();
        if (up < 0.08 || far > 1.9 || w.climbing <= 0) {
            // over the edge
            if (up < 0.08) w.setDeltaMovement(to.x * 0.24, 0.13, to.z * 0.24);
            w.climbing = 0;
            return;
        }
        w.setDeltaMovement(to.x * 0.05, 0.25, to.z * 0.05);
    }
}
