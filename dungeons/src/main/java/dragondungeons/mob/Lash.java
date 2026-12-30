package dragondungeons.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Something long that shoots out to the front, catches the first one it meets and brings it back: bandages, a tongue. */
final class Lash {
    private static final int OUT = 6;

    private Lash() {
    }

    /** @param length in blocks for its normal size; @param from tick when it shoots out; @param back tick when it is in again */
    static void on(Creature who, Act act, double length, double half, int from, int back) {
        Entity[] caught = {null};
        act.aim(from - 3).at(1, () -> {
            caught[0] = null;
            who.warnLane(length * who.getScale(), half, from);
        }).at(from, () -> who.playSound(SoundEvents.FISHING_BOBBER_THROW, 1.4F, 0.5F)).during(from, back, t -> {
            if (caught[0] == null && t <= from + OUT) {
                double now = length * who.getScale() * (t - from + 1) / OUT;
                LivingEntity first = who.lane(now, half).stream().min((a, b) -> Double.compare(who.distanceToSqr(a), who.distanceToSqr(b))).orElse(null);
                if (first == null || !who.hit(first, 0.7, 0, 0)) return;
                caught[0] = first;
                first.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2), who);
                who.playSound(SoundEvents.LEAD_TIED, 1.4F, 0.6F);
            }
            if (caught[0] == null || t < from + OUT || !caught[0].isAlive()) return;
            Vec3 to = who.position().add(who.forward().scale(1.4 * who.getScale())).subtract(caught[0].position());
            caught[0].setDeltaMovement(to.horizontalDistance() < 0.6 ? Vec3.ZERO : to.scale(0.2).add(0, 0.06, 0));
            caught[0].syncVelocity = true;
        });
    }
}
