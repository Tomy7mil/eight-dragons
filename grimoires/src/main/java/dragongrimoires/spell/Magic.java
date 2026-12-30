package dragongrimoires.spell;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.School;
import dragongrimoires.item.MageBonus;
import dragongrimoires.network.FxKind;
import dragongrimoires.network.Payloads;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Things all the spells need: who can be hit, where the caster looks, delayed actions and visual effects. */
@EventBusSubscriber(modid = DragonGrimoires.ID)
public final class Magic {
    private record Delayed(ServerLevel level, long time, How how, Runnable action) {
    }

    /** the server casts on one thread, so the spell that is acting is the only one */
    private static How how = How.PLAIN;

    /** effect of the Dragon Elements mod, if it is installed */
    private static final Identifier SOAKED = Identifier.fromNamespaceAndPath("dragon_elements", "soaked");
    private static final Identifier ROOTED = Identifier.fromNamespaceAndPath("dragon_elements", "rooted");
    private static final Identifier FRACTURED = Identifier.fromNamespaceAndPath("dragon_elements", "fractured"), ADRIFT = Identifier.fromNamespaceAndPath("dragon_elements", "adrift");
    private static final List<Delayed> DELAYED = new ArrayList<>();

    private Magic() {
    }

    public static How how() {
        return how;
    }

    /** Runs a part of a spell the way it was cast. */
    public static void as(How way, Runnable action) {
        How before = how;
        how = way;
        try {
            action.run();
        } finally {
            how = before;
        }
    }

    /** Whether the spells of somebody who is no player may hit a player; those of other mods who fight with magic say so here. */
    public static java.util.function.BiPredicate<LivingEntity, Player> hostile = (_, _) -> false;

    public static boolean canHit(LivingEntity caster, Entity entity) {
        if (!(entity instanceof LivingEntity target) || target == caster || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand) return false;
        if (target == caster.getVehicle() || caster.isAlliedTo(target)) return false;
        if (target instanceof OwnableEntity pet && pet.getOwner() == caster) return false;
        return !(target instanceof Player other) || (caster instanceof Player player ? player.canHarmPlayer(other) : hostile.test(caster, other));
    }

    public static List<LivingEntity> targets(LivingEntity caster, Vec3 centre, double plain) {
        double radius = plain * how.area();
        return caster.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, radius * 2, radius * 2, radius * 2),
                e -> canHit(caster, e) && e.getBoundingBox().distanceToSqr(centre) <= radius * radius);
    }

    /** @return whether the target was actually hurt */
    public static boolean hurt(LivingEntity caster, Entity direct, LivingEntity target, School school, float damage) {
        ServerLevel level = (ServerLevel) target.level();
        boolean hurt = target.hurtServer(level, level.damageSources().source(school.damage, direct, caster), damage);
        if (hurt && how.leech() > 0) caster.heal(damage * how.leech());
        return hurt;
    }

    public static void ignite(LivingEntity caster, LivingEntity target, int ticks) {
        target.igniteForTicks(MageBonus.lasting(caster, School.FIRE, ticks));
    }

    public static void chill(LivingEntity caster, LivingEntity target, int time) {
        int ticks = MageBonus.lasting(caster, School.ICE, time);
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 1, false, false));
        if (target.canFreeze()) target.setTicksFrozen(Math.max(target.getTicksFrozen(), Math.min(ticks * 2, target.getTicksRequiredToFreeze() - 1)));
    }

    /** Puts out fire and leaves the target wet, which the ice and lightning elements take advantage of. */
    public static void soak(LivingEntity caster, LivingEntity target, int time) {
        int ticks = MageBonus.lasting(caster, School.WATER, time);
        target.clearFire();
        BuiltInRegistries.MOB_EFFECT.get(SOAKED).ifPresentOrElse(e -> target.addEffect(new MobEffectInstance(e, ticks), caster),
                () -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 0, false, false)));
    }

    /** Holds the target to the ground, where it burns and freezes better. */
    public static void root(LivingEntity caster, LivingEntity target, int time) {
        int ticks = MageBonus.lasting(caster, School.PLANT, time);
        BuiltInRegistries.MOB_EFFECT.get(ROOTED).ifPresentOrElse(e -> target.addEffect(new MobEffectInstance(e, ticks), caster),
                () -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 3, false, false)));
    }

    /** Cracks the armour of the target, which water and plants take advantage of. */
    public static void fracture(LivingEntity caster, LivingEntity target, int time) {
        int ticks = MageBonus.lasting(caster, School.EARTH, time);
        BuiltInRegistries.MOB_EFFECT.get(FRACTURED).ifPresentOrElse(e -> target.addEffect(new MobEffectInstance(e, ticks), caster),
                () -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 0, false, false)));
    }

    /** Takes the footing of the target away, which rocks and lightning take advantage of. */
    public static void adrift(LivingEntity caster, LivingEntity target, int time) {
        int ticks = MageBonus.lasting(caster, School.WIND, time);
        BuiltInRegistries.MOB_EFFECT.get(ADRIFT).ifPresentOrElse(e -> target.addEffect(new MobEffectInstance(e, ticks), caster),
                () -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0, false, false)));
    }

    /** Throws the target into the air, less if it is huge. */
    public static void lift(LivingEntity target, double speed) {
        Vec3 now = target.getDeltaMovement();
        target.setDeltaMovement(now.x, Math.max(now.y, speed * (target.getBbWidth() > 3.5F ? 0.3 : 1)), now.z);
        target.syncVelocity = true;
    }

    /** The caster, their pets and whoever they cannot harm. */
    public static List<LivingEntity> friends(LivingEntity caster, Vec3 centre, double plain) {
        double radius = plain * how.area();
        return caster.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, radius * 2, radius * 2, radius * 2),
                e -> e.isAlive() && e.getBoundingBox().distanceToSqr(centre) <= radius * radius
                        && (e == caster || caster.isAlliedTo(e) || e instanceof OwnableEntity pet && pet.getOwner() == caster || e instanceof Player && !canHit(caster, e)));
    }

    public static Vec3 hand(LivingEntity caster) {
        Vec3 look = caster.getLookAngle(), side = Vec3.directionFromRotation(0, caster.getYRot() + 90);
        return caster.getEyePosition().add(look.scale(0.9)).add(side.scale(0.3)).add(0, -0.25, 0);
    }

    /** Where the caster faces; the copies of a spell open like a fan. */
    public static float yaw(LivingEntity caster) {
        return caster.getYRot() + (float) how.place() * 30;
    }

    /** Point of the world the caster looks at, at most {@code range} blocks away; stops at creatures. The copies of a spell fall side by side. */
    public static Vec3 aim(LivingEntity caster, double range) {
        Vec3 at = aimed(caster, range);
        return how.copies() == 1 || how.place() == 0 ? at : at.add(Vec3.directionFromRotation(0, caster.getYRot() + 90).scale(how.place() * 7.5 * how.area())).add(0, 2.5, 0);
    }

    private static Vec3 aimed(LivingEntity caster, double range) {
        LivingEntity target = pointed(caster, range);
        if (target != null) return target.getBoundingBox().getCenter();
        Vec3 eye = caster.getEyePosition();
        return caster.level().clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation();
    }

    /** The creature the caster points at; for the other copies of a spell, those next to it. */
    public static LivingEntity lookedAt(LivingEntity caster, double range) {
        LivingEntity first = pointed(caster, range);
        if (first == null || how.index() == 0) return first;
        List<LivingEntity> near = new ArrayList<>(targets(caster, first.position(), 9));
        near.remove(first);
        near.sort(java.util.Comparator.comparingDouble(first::distanceToSqr));
        return near.size() < how.index() ? first : near.get(how.index() - 1);
    }

    private static LivingEntity pointed(LivingEntity caster, double range) {
        Vec3 eye = caster.getEyePosition(), end = eye.add(caster.getLookAngle().scale(range));
        HitResult wall = caster.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(caster, eye, end, caster.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.5),
                e -> canHit(caster, e), range * range);
        if (hit != null) return (LivingEntity) hit.getEntity();
        // be generous: accept whoever is closest to the crosshair
        LivingEntity best = null;
        double bestDot = 0.985;
        for (LivingEntity e : targets(caster, eye.add(end).scale(0.5), eye.distanceTo(end) / 2 + 1)) {
            double dot = e.getBoundingBox().getCenter().subtract(eye).normalize().dot(caster.getLookAngle());
            if (dot > bestDot && caster.hasLineOfSight(e)) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }

    /** Floor below a point. */
    public static Vec3 ground(ServerLevel level, Vec3 from) {
        HitResult hit = level.clip(new ClipContext(from.add(0, 0.2, 0), from.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? from : hit.getLocation();
    }

    public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch * (0.95F + level.getRandom().nextFloat() * 0.1F));
    }

    public static void fx(ServerLevel level, FxKind kind, School school, Vec3 a, Vec3 b, float scale, int life, int entity) {
        PacketDistributor.sendToPlayersNear(level, null, a.x, a.y, a.z, 96, new Payloads.Effect(kind, school.ordinal(), a, b, kind.grows ? scale * how.area() : scale, life, entity));
    }

    public static void later(ServerLevel level, int ticks, Runnable action) {
        DELAYED.add(new Delayed(level, level.getGameTime() + ticks, how, action));
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || DELAYED.isEmpty()) return;
        List<Delayed> due = DELAYED.stream().filter(d -> d.level == level && d.time <= level.getGameTime()).toList();
        DELAYED.removeAll(due);
        due.forEach(d -> as(d.how, d.action));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DELAYED.clear();
    }
}
