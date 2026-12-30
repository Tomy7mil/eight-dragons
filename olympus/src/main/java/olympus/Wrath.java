package olympus;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import olympus.boss.Boss;
import olympus.rig.RigMob;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Who can hurt whom, and with what: the same for the bosses and for the players who carry their weapons. */
public final class Wrath {
    private Wrath() {
    }

    public static DamageSource source(Theme theme, Entity direct, @Nullable Entity owner) {
        return new DamageSource(direct.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(theme.damage), direct, owner);
    }

    public static boolean canHit(@Nullable Entity owner, Entity target) {
        if (owner instanceof Boss boss) return boss.canHit(target);
        if (!(target instanceof LivingEntity living) || target == owner || !living.isAlive() || target instanceof ArmorStand || target.isSpectator() || target.isInvulnerable()) return false;
        if (owner instanceof RigMob mob) return !mob.friendly(target) && !(target instanceof Player player && player.isCreative());
        if (owner == null) return true;
        if (target instanceof OwnableEntity pet && pet.getOwner() == owner || owner.isAlliedTo(target)) return false;
        return !(target instanceof Player other) || !(owner instanceof Player player) || !other.isCreative() && player.canHarmPlayer(other);
    }

    public static List<LivingEntity> near(@Nullable Entity owner, Level level, Vec3 at, double radius, double up) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at.x - radius, at.y - 1.5, at.z - radius, at.x + radius, at.y + up, at.z + radius),
                e -> e.position().subtract(at).horizontalDistance() - e.getBbWidth() / 2 <= radius && canHit(owner, e));
    }

    public static boolean hit(Theme theme, Entity direct, @Nullable Entity owner, LivingEntity target, float damage, double push, double up) {
        boolean hurt = target.hurtServer((ServerLevel) direct.level(), source(theme, direct, owner), damage);
        if (hurt) push(target, target.position().subtract(direct.position()), push, up);
        return hurt;
    }

    public static void push(LivingEntity target, Vec3 away, double push, double up) {
        double left = 1 - target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) * (target instanceof Player ? 0.6 : 1);
        Vec3 flat = away.multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize();
        target.setDeltaMovement(target.getDeltaMovement().scale(0.4).add(flat.scale(push * left)).add(0, up * left, 0));
        target.syncVelocity = true;
    }

    /** The floor under a point, or the point itself over the void. */
    public static Vec3 floor(Level level, Vec3 at) {
        HitResult hit = level.clip(new ClipContext(at.add(0, 2.5, 0), at.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }
}
