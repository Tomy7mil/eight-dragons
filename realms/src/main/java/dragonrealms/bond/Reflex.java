package dragonrealms.bond;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** What a good fighter sees coming: arrows in the air, the breath of a dragon, too many blades at once. */
public final class Reflex {
    /** Something on its way to somebody. @param side to which side it is shorter out of the way; ticks: until it is here */
    public record Shot(Projectile what, Vec3 side, double ticks) {
    }

    private Reflex() {
    }

    /** A real boss: one with a bar and a name of its own, or a wild dragon that is fully grown. A tough mob is only a mob, however much it takes. */
    public static boolean boss(LivingEntity e) {
        if (e.is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES) || e instanceof com.iafenvoy.iceandfire.entity.DreadQueenEntity) return true;
        if (e instanceof dragonrealms.faith.mob.Knight knight) return knight.order.commands;
        return e instanceof DragonBaseEntity dragon && dragon.getMaxHealth() >= 200 && dragon.getOwnerReference() == null;
    }

    /** The first thing that would hit this one in the next moments, or null. @param friend whose shots go past anyway */
    @Nullable
    public static Shot coming(ServerLevel level, LivingEntity who, Predicate<Entity> friend) {
        Shot first = null;
        Vec3 body = who.getBoundingBox().getCenter();
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, who.getBoundingBox().inflate(14, 7, 14), p -> p.isAlive() && p.getOwner() != who && !friend.test(p.getOwner()))) {
            Vec3 v = p.getDeltaMovement(), to = body.subtract(p.position());
            double fast = v.length();
            if (fast < 0.3) continue;
            double t = to.dot(v) / (fast * fast);
            if (t < 0 || t > 16 || first != null && t > first.ticks) continue;
            Vec3 miss = p.position().add(v.scale(t)).subtract(body);
            if (miss.horizontalDistance() > 0.95 || Math.abs(miss.y) > 1.6) continue;
            // away from the side on which it goes past
            Vec3 side = new Vec3(-v.z, 0, v.x).normalize();
            if (side.dot(miss) > 0) side = side.reverse();
            first = new Shot(p, side, t);
        }
        return first;
    }

    /** What a dragon breathes at: nobody clever stands there. */
    static void breath(ServerLevel level, LivingEntity who, List<ToDoubleFunction<Vec3>> all, Predicate<Entity> friend) {
        for (DragonBaseEntity d : level.getEntitiesOfClass(DragonBaseEntity.class, who.getBoundingBox().inflate(24, 12, 24), d -> d.isAlive() && d.isBreathingFire() && !friend.test(d))) {
            Vec3 from = d.position(), way = Vec3.directionFromRotation(0, d.getYHeadRot());
            double wide = d.getBbWidth() / 2 + 2.2;
            all.add(p -> {
                Vec3 to = p.subtract(from).horizontal();
                double on = to.dot(way), off = Math.abs(to.x * way.z - to.z * way.x);
                return on < 0 || on > 26 ? 0 : wide + on * 0.12 - off;
            });
        }
    }

    /** From where they press: the middle of those with a blade who are close, or null if there is only one of them. */
    @Nullable
    static Vec3 crowd(ServerLevel level, LivingEntity who, Predicate<LivingEntity> foe, double range) {
        Vec3 sum = Vec3.ZERO;
        int n = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(range, 2, range), e -> e != who && e.isAlive())) if (foe.test(e)) {
            sum = sum.add(e.position());
            n++;
        }
        return n < 2 ? null : sum.scale(1.0 / n);
    }
}
