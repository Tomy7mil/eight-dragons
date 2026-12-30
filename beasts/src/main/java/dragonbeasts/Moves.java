package dragonbeasts;

import dragonbeasts.mixin.BowAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.function.ToDoubleFunction;


/** The shapes that most tricks have. Each creature adds its own to them. */
final class Moves {
    private Moves() {
    }

    /** It lowers itself and runs straight ahead over a strip that is shown before; whoever is in it is hit once. A wall or an abyss stops it. */
    static Trick charge(String name, double length, double half, double speed, double times) {
        int run = (int) Math.ceil(length / speed);
        return new Trick(name).range(2, length - 2).time(21, run + 4).lock(4).pose(Pose.LOW).warn(d -> d.lane(length, half)).winding((d, t) -> {
            if (t % 4 == 1) d.dust(d.mob.position().subtract(d.dir.scale(d.mob.getBbWidth() * 0.5)), 5, 0.25);
        }).during(0, run, (d, t) -> run(d, speed, times)).act(run, Doing::stop);
    }

    static void run(Doing d, double speed, double times) {
        if (d.done) return;
        Mob m = d.mob;
        if (m.horizontalCollision && d.count++ < 2 && m.onGround()) m.setDeltaMovement(m.getDeltaMovement().add(0, 0.42, 0));
        if (m.horizontalCollision && d.count > 3 || !d.trick.floats && !d.path(d.dir, 1.5)) {
            d.done = true;
            d.stop();
            return;
        }
        d.go(d.dir, speed);
        d.face(d.dir, 30);
        d.dust(m.position(), 4, m.getBbWidth() * 0.3);
        for (LivingEntity e : d.foes(m.getBoundingBox().inflate(0.3, 0.1, 0.3))) d.once(e, times);
    }

    /** It leaps to where its prey stood when the circle appeared. */
    static Trick pounce(String name, double from, double to, double r, double times) {
        return pounce(name, from, to, _ -> r, times);
    }

    static Trick pounce(String name, double from, double to, ToDoubleFunction<Mob> r, double times) {
        int fly = 10;
        return new Trick(name).range(from, to).up(4).time(16, fly + 5).lock(4).pose(Pose.CROUCH).warn(d -> d.circle(d.at, r.applyAsDouble(d.mob), d.left() + fly)).act(d -> {
            d.leap(d.at, fly);
            d.dust(d.mob.position(), 10, 0.3);
        }).during(3, fly + 5, (d, _) -> {
            if (d.lands()) land(d, r.applyAsDouble(d.mob), times);
        });
    }

    static void land(Doing d, double r, double times) {
        d.stop();
        d.dust(d.mob.position(), (int) (8 + r * 8), r * 0.4);
        // where it came down, but only within the circle that was shown
        for (LivingEntity e : d.around(d.mob.position(), r, 1.6)) if (e.position().subtract(d.at).horizontalDistance() - e.getBbWidth() / 2 < r + 0.4) d.once(e, times);
    }

    /** Everything around it. */
    static Trick slam(String name, double r, double times) {
        return new Trick(name).range(0, r - 0.6).time(19, 5).lock(3).pose(Pose.OVERHEAD).warn(d -> d.circle(d.mob.position(), r + d.mob.getBbWidth() / 2)).act(d -> {
            Vec3 at = d.mob.position();
            d.dust(at, 30, r * 0.45);
            for (LivingEntity e : d.around(at, r + d.mob.getBbWidth() / 2, 1.8)) d.hit(e, times);
        });
    }

    /** A blow across everything before it. */
    static Trick sweep(String name, double reach, double half, double times) {
        return new Trick(name).range(0, reach - 0.3).time(19, 5).lock(3).pose(Pose.SWEEP).warn(d -> d.cone(reach, half)).act(d -> {
            d.swing();
            d.slash(reach + d.mob.getBbWidth() / 2, 0);
            for (LivingEntity e : d.before(reach, half)) d.hit(e, times);
        });
    }

    /** Something comes up or down where its prey stood when the circle appeared. */
    static Trick under(String name, double to, double r, double times) {
        return new Trick(name).range(0, to).up(6).time(22, 4).lock(4).pose(Pose.CAST).warn(d -> d.circle(d.at, r)).act(d -> {
            for (LivingEntity e : d.around(d.at, r, 2.2)) d.hit(e, times);
        });
    }

    /** It calls, and all of its kind around it that have the same prey do better for a while. */
    static Trick call(String name, int wind) {
        return new Trick(name).range(0, 14).up(8).time(wind, 8).lock(99).pose(Pose.HOWL).breaks().rest(500).winding((d, t) -> {
            if (t > 5 && t % 3 == 0) d.puff(ParticleTypes.WHITE_SMOKE, d.mob.getEyePosition().add(0, 0.2, 0), 2, 0.12, 0.02);
        });
    }

    /** It rushes through the air or the water along a line, whatever height that has. */
    static Trick dash(String name, double from, double to, double speed, double times) {
        int run = (int) Math.ceil((to + 3) / speed);
        return new Trick(name).range(from, to).up(30).floats().swims().time(20, run + 4).lock(5).pose(Pose.DIVE).warn(d -> d.lane(Math.min(to + 2, d.at.subtract(d.mob.position()).horizontalDistance() + 3), Math.max(0.5, d.mob.getBbWidth() * 0.6))).during(0, run, (d, t) -> {
            if (d.done) return;
            if (d.mob.horizontalCollision && t > 1 || d.way.y < -0.2 && d.mob.verticalCollision) {
                d.done = true;
                d.stop();
                return;
            }
            d.go(d.way, speed);
            for (LivingEntity e : d.foes(d.mob.getBoundingBox().inflate(0.35))) d.once(e, times);
        }).act(run, Doing::stop);
    }

    /** One blow after the other while it goes on in the same direction. */
    static Trick flurry(String name, int blows, int every, double reach, double times) {
        return new Trick(name).range(0, reach + 0.5).time(20, blows * every + 4).lock(4).pose(Pose.SWEEP).breaks().warn(d -> olympus.net.Payloads.fx(d.level, olympus.net.FxKind.TELL_CONE, d.theme(), d.mob.position(), d.dir, (float) (reach + 1.2), 40, d.left() + (blows - 1) * every, -1)).during(0, blows * every, (d, t) -> {
            if (d.target.distanceTo(d.mob) > d.mob.getBbWidth() / 2 + 1.2 && d.path(d.dir, 1)) d.go(d.dir, 0.13);
            if (t % every != every / 2) return;
            d.swing();
            d.slash(reach + 0.4, t / every % 2);
            for (LivingEntity e : d.before(reach, 40)) {
                d.hit(e, times);
            }
        });
    }

    /** Gone from here, and out again under the feet of somebody. */
    static Trick emerge(String name, double to, double r, double times, ParticleOptions what) {
        return new Trick(name).range(1, to).up(3).time(22, 3).lock(5).pose(Pose.SHAKE).at(5, d -> d.effect(d.mob, net.minecraft.world.effect.MobEffects.INVISIBILITY, 20, 0)).warn(d -> {
            d.circle(d.at, r);
            d.dust(d.mob.position(), 14, 0.3);
            d.puff(what, d.mob.position().add(0, 0.2, 0), 10, 0.2, 0.05);
        }).winding((d, t) -> {
            if (t > 6 && t % 3 == 0) d.puff(what, d.at.add(0, 0.1, 0), 3, r * 0.3, 0.01);
        }).act(d -> {
            d.mob.removeEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY);
            if (d.level.noCollision(d.mob, d.mob.getDimensions(d.mob.getPose()).makeBoundingBox(d.at).deflate(0.01))) d.mob.teleportTo(d.at.x, d.at.y, d.at.z);
            d.dust(d.mob.position(), 16, 0.4);
            d.puff(what, d.mob.position().add(0, 0.3, 0), 16, 0.3, 0.08);
            for (LivingEntity e : d.around(d.mob.position(), r, 1.6)) d.hit(e, times);
        }).after(d -> d.mob.removeEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY));
    }

    /** Something comes out of its mouth or hands and fills everything before it for a moment. */
    static Trick breath(String name, double reach, double half, double times, ParticleOptions what) {
        return new Trick(name).range(0, reach - 0.5).time(19, 9).lock(3).pose(Pose.HOWL).warn(d -> d.cone(reach, half)).winding((d, t) -> {
            if (t % 2 == 0) d.puff(what, d.mob.getEyePosition().add(d.dir.scale(d.mob.getBbWidth() * 0.6)), 2, 0.1, 0.02);
        }).during(0, 8, (d, t) -> {
            Vec3 from = d.mob.getEyePosition().add(d.dir.scale(d.mob.getBbWidth() * 0.5)).subtract(0, 0.2, 0);
            for (int i = 0; i < 9; i++) {
                double a = Math.toRadians((d.roll() * 2 - 1) * half), c = Math.cos(a), s = Math.sin(a), v = reach * (0.06 + d.roll() * 0.05);
                d.level.sendParticles(d.kit.other.air().apply(what), from.x, from.y, from.z, 0, (d.dir.x * c - d.dir.z * s) * v, -0.03 + d.roll() * 0.05, (d.dir.x * s + d.dir.z * c) * v, 1);
            }
            if (t % 3 == 0) olympus.net.Payloads.fx(d.level, olympus.net.FxKind.BREATH, d.theme(), from, d.dir, (float) reach, 0, 14, d.mob.getId());
            if (t < 6) for (LivingEntity e : d.before(reach, half)) d.once(e, times);
        });
    }

    /** Straight ahead, and only the first one in the way is hit. */
    static Trick spit(String name, double length, double times, ParticleOptions what) {
        return new Trick(name).range(2, length - 1).up(5).time(18, 4).lock(4).pose(Pose.THROW).warn(d -> d.lane(length, 0.65)).winding((d, t) -> {
            if (t % 3 == 0) d.puff(what, d.mob.getEyePosition().add(d.dir.scale(d.mob.getBbWidth() * 0.5 + 0.2)), 2, 0.08, 0.01);
        }).act(d -> {
            Vec3 from = d.mob.getEyePosition();
            LivingEntity e = first(d, length, 0.65);
            d.line(what, from, e == null ? from.add(d.way.scale(length)) : e.getBoundingBox().getCenter(), 0.35);
            if (e != null) d.hit(e, times);
        });
    }

    @Nullable
    static LivingEntity first(Doing d, double length, double half) {
        return d.along(d.mob.position(), d.dir, length, half).stream().filter(d.mob::hasLineOfSight).min(Comparator.comparingDouble(d.mob::distanceTo)).orElse(null);
    }

    /** What stays on the floor for some seconds. */
    static void cloud(Doing d, Vec3 at, double r, int ticks, ParticleOptions what, MobEffectInstance... effects) {
        AreaEffectCloud cloud = new AreaEffectCloud(d.level, at.x, at.y, at.z);
        cloud.setOwner(d.mob);
        cloud.setRadius((float) r);
        cloud.setRadiusPerTick((float) (-r * 0.5 / ticks));
        cloud.setWaitTime(6);
        cloud.setDuration(ticks);
        cloud.setCustomParticle(what);
        for (MobEffectInstance e : effects) cloud.addEffect(e);
        d.level.addFreshEntity(cloud);
    }

    // ---- bows

    /** Arrows of a trick: they fly past whoever is on the side of who shot them. */
    static final String OURS = DragonBeasts.ID + ".arrow";

    @Nullable
    static InteractionHand bow(Mob m) {
        for (InteractionHand hand : InteractionHand.values()) if (m.getItemInHand(hand).getItem() instanceof BowItem || m.getItemInHand(hand).getItem() instanceof CrossbowItem) return hand;
        return null;
    }

    /** Whether none of its own stands in the way. */
    static boolean clear(Mob m, LivingEntity prey) {
        Vec3 a = m.getEyePosition(), b = prey.getEyePosition();
        for (Mob other : m.level().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(a, b).inflate(0.5), o -> o != m && o != prey && o.isAlive())) if (other.getBoundingBox().inflate(0.35).clip(a, b).isPresent()) return false;
        return true;
    }

    static boolean armed(Mob m, LivingEntity prey) {
        return bow(m) != null;
    }

    /** An arrow of its own kind from its bow in this direction. */
    static AbstractArrow shoot(Doing d, Vec3 way, double speed, double off) {
        Mob m = d.mob;
        InteractionHand hand = bow(m);
        ItemStack weapon = hand == null ? new ItemStack(Items.BOW) : m.getItemInHand(hand), ammo = m.getProjectile(weapon);
        if (ammo.isEmpty()) ammo = new ItemStack(Items.ARROW);
        AbstractArrow arrow = m instanceof AbstractSkeleton bones ? ((BowAccess) bones).dragonBeasts$arrow(ammo, 1, weapon) : ProjectileUtil.getMobArrow(m, ammo, 1, weapon);
        arrow.shoot(way.x, way.y, way.z, (float) speed, (float) off);
        arrow.addTag(OURS);
        d.level.addFreshEntity(arrow);
        d.sound(weapon.getItem() instanceof CrossbowItem ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT, 1, 0.75);
        return arrow;
    }

    /** Straight to that place, with what the arrow falls on its way. */
    static Vec3 toward(Doing d, Vec3 to, double speed) {
        Vec3 way = to.subtract(d.mob.getEyePosition().subtract(0, 0.1, 0));
        double ticks = way.length() / speed;
        return way.add(0, 0.025 * ticks * ticks, 0).normalize();
    }

    /** On one knee, for one arrow that goes faster and hits harder than others. */
    static Trick heavy(String name, double speed) {
        return new Trick(name).range(4, 17).up(7).time(24, 3).lock(11).pose(Pose.AIM).mounted().when(Moves::armed).when(Moves::clear).at(1, Doing::draw).warn(d -> {
            d.count = (int) Math.min(22, d.at.subtract(d.mob.position()).horizontalDistance() + 5);
            d.lane(d.count, 0.55);
        }).winding((d, t) -> {
            if (t > 8 && t % 3 == 0) d.puff(ParticleTypes.CRIT, d.mob.getEyePosition().add(d.dir.scale(0.7)), 2, 0.08, 0.05);
        }).act(d -> {
            d.mob.stopUsingItem();
            // whoever has not left the line is hit, even if others have pushed them about in it
            Vec3 at = d.along(d.mob.position(), d.dir, d.count, 0.65).contains(d.target) ? d.target.position() : d.at;
            shoot(d, toward(d, at.add(0, d.target.getBbHeight() * 0.65, 0), speed), speed, 0);
        }).after(d -> d.mob.stopUsingItem());
    }

    /** Several arrows at once, side by side. */
    static Trick fan(String name, int arrows, double half) {
        return new Trick(name).range(2, 11).up(4).time(22, 3).lock(5).pose(Pose.AIM).when(Moves::armed).at(1, Doing::draw).warn(d -> d.cone(11, half + 2)).act(d -> {
            d.mob.stopUsingItem();
            Vec3 to = toward(d, d.at.add(0, d.target.getBbHeight() * 0.6, 0), 1.8);
            for (int i = 0; i < arrows; i++) shoot(d, to.yRot((float) Math.toRadians(half * (2.0 * i / (arrows - 1) - 1))), 1.8, 0);
        }).after(d -> d.mob.stopUsingItem());
    }

    /** An arrow to the sky, and what it carries comes down where somebody stood. */
    static Trick rain(String name, double r, double times, ParticleOptions what) {
        return under(name, 15, r, times).range(4, 15).pose(Pose.AIM).time(26, 3).when(Moves::armed).at(1, Doing::draw).at(12, d -> {
            d.mob.stopUsingItem();
            d.sound(SoundEvents.ARROW_SHOOT, 1, 0.8);
            d.line(what, d.mob.getEyePosition(), d.mob.getEyePosition().add(d.dir.scale(1.5)).add(0, 6, 0), 0.4);
        }).winding((d, t) -> {
            if (t > 13) d.puff(what, d.at.add(0, 6 - (t - 13) * 0.45, 0), 4, r * 0.3, 0.01);
        }).after(d -> d.mob.stopUsingItem());
    }

    /** A leap away from whoever is too near. */
    static Trick back(String name, double far) {
        return new Trick(name).range(0, 3).time(12, 16).lock(4).pose(Pose.BACK).when((m, p) -> {
            Vec3 way = m.position().subtract(p.position()).horizontal();
            return way.lengthSqr() > 0.01 && Doing.room((net.minecraft.server.level.ServerLevel) m.level(), m, way.normalize(), far + 1) > far;
        }).act(d -> {
            d.dust(d.mob.position(), 14, 0.3);
            d.leap(d.mob.position().subtract(d.dir.scale(far)), 9);
        });
    }
}
