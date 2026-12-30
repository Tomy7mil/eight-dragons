package dragonrealms.faith;

import dragonheroes.Hero;
import dragonheroes.Race;
import dragonrealms.DragonRealms;
import dragonrealms.faith.mob.Actor;
import dragonrealms.people.Person;
import dragonrealms.realm.Faith;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Whom the powers of a faith reach, how much they hurt, and on whom they weigh more. */
public final class Grace {
    public static final TagKey<EntityType<?>> DEMONS = TagKey.create(Registries.ENTITY_TYPE, DragonRealms.id("demons"));

    private Grace() {
    }

    public static ResourceKey<DamageType> damage(Faith faith) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, DragonRealms.id(faith == Faith.CATHOLIC ? "holy" : faith == Faith.SATANIC ? "hellfire" : "wild"));
    }

    public static DamageSource source(Faith faith, Entity direct, @Nullable Entity owner) {
        return new DamageSource(direct.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(damage(faith)), direct, owner);
    }

    public static boolean unholy(LivingEntity e) {
        return e.is(EntityTypeTags.UNDEAD) || e.is(DEMONS);
    }

    /** How much more, or less, the power of this faith hurts them. */
    public static float weight(Faith faith, LivingEntity e) {
        // the soldiers of another faith are its equals
        if (e instanceof dragonrealms.faith.mob.Knight) return 1;
        Race race = e instanceof Player player ? Hero.of(player).look().race() : e instanceof Person person ? person.race() : null;
        return switch (faith) {
            case CATHOLIC -> unholy(e) ? 1.6F : race == Race.TIEFLING || race == Race.REVENANT ? 1.25F : e instanceof Player player && Devotion.of(player).in(Faith.SATANIC) ? 1.15F : 1;
            case SATANIC -> race == Race.TIEFLING ? 0.75F : e instanceof Player player && Devotion.of(player).in(Faith.CATHOLIC) ? 1.15F : 1;
            case OLD -> race == Race.STONEKIN ? 0.85F : 1;
        };
    }

    /** Bystanders are spared: those who fight for a faith hurt their enemies only, and players nobody of the villages who has not raised a hand against them. */
    public static boolean canHit(@Nullable Entity owner, Entity target) {
        if (!(target instanceof LivingEntity living) || target == owner || !living.isAlive() || target instanceof ArmorStand || target.isSpectator() || target.isInvulnerable() || target instanceof Player p && p.isCreative()) return false;
        if (owner instanceof Actor actor) return actor.foe(living);
        if (!(owner instanceof LivingEntity one)) return true;
        if (target instanceof OwnableEntity pet && pet.getOwner() == owner || owner.isAlliedTo(target)) return false;
        if (target instanceof Actor actor && actor.master() == owner) return false;
        if (target instanceof Person || target instanceof net.minecraft.world.entity.npc.Npc) return target instanceof Mob mob && mob.getTarget() == owner || one.getLastHurtMob() == target;
        return !(target instanceof Player other) || !(owner instanceof Player player) || player.canHarmPlayer(other);
    }

    public static List<LivingEntity> near(@Nullable Entity owner, Level level, Vec3 at, double radius, double up) {
        return around(level, at, radius, up).stream().filter(e -> canHit(owner, e)).toList();
    }

    public static List<LivingEntity> around(Level level, Vec3 at, double radius, double up) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at.x - radius, at.y - 1.5, at.z - radius, at.x + radius, at.y + up, at.z + radius), e -> e.isAlive() && e.position().subtract(at).horizontalDistance() - e.getBbWidth() / 2 <= radius);
    }

    public static boolean hit(Faith faith, Entity direct, @Nullable Entity owner, LivingEntity target, float damage, double push, double up) {
        boolean hurt = target.hurtServer((ServerLevel) direct.level(), source(faith, direct, owner), damage * weight(faith, target));
        if (hurt) push(target, target.position().subtract(direct.position()), push, up);
        return hurt;
    }

    public static void push(LivingEntity target, Vec3 away, double push, double up) {
        double left = 1 - Math.min(1, target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * (target instanceof Player ? 0.6 : 1);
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

    /** Whom somebody looks at, up to that many blocks away and with nothing between. */
    @Nullable
    public static LivingEntity looked(LivingEntity who, double far) {
        Vec3 eye = who.getEyePosition(), way = who.getLookAngle().scale(far), end = who.level().clip(new ClipContext(eye, eye.add(way), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(who.level(), who, eye, end, who.getBoundingBox().expandTowards(way).inflate(1), e -> e instanceof LivingEntity && e.isPickable(), 0.4F);
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    /** The floor there where somebody looks: under the one that is looked at, or where the view ends. */
    public static Vec3 ahead(LivingEntity who, double far) {
        LivingEntity seen = looked(who, far);
        if (seen != null) return floor(who.level(), seen.position());
        Vec3 eye = who.getEyePosition(), way = who.getLookAngle();
        return floor(who.level(), who.level().clip(new ClipContext(eye, eye.add(way.scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getLocation().subtract(way.scale(0.3)));
    }
}
