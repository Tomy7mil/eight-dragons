package dragongrimoires.spell;

import com.iafenvoy.iceandfire.registry.IafMobEffects;
import dragongrimoires.DragonGrimoires;
import dragongrimoires.School;
import dragongrimoires.entity.SpellEntity;
import dragongrimoires.entity.SpellEntity.Kind;
import dragongrimoires.item.MageBonus;
import dragongrimoires.network.FxKind;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static dragongrimoires.spell.Magic.*;

/** The spells that no elemental grimoire brings, only found on scrolls, and those of the arcane school. */
final class GreaterSpells {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private GreaterSpells() {
    }

    // ---- shared

    private static Vec3 feet(LivingEntity e) {
        return e.position().add(0, 0.06, 0);
    }

    private static void give(LivingEntity target, LivingEntity caster, Holder<MobEffect> effect, int ticks, int level) {
        target.addEffect(new MobEffectInstance(effect, ticks, level, false, false, true), caster);
    }

    private static void push(LivingEntity target, Vec3 from, double out, double up) {
        double heavy = target.getBbWidth() > 3.5F ? 0.3 : 1;
        Vec3 away = target.position().subtract(from).multiply(1, 0, 1).normalize();
        target.push(away.x * out * heavy, up * heavy, away.z * out * heavy);
        target.syncVelocity = true;
    }

    private static void mend(LivingEntity caster, LivingEntity friend, School school, float amount) {
        friend.heal(amount);
        fx((ServerLevel) friend.level(), FxKind.HEAL, school, friend.position(), Vec3.ZERO, friend.getBbHeight(), 34, friend.getId());
    }

    /** Puts a ward on the caster: something that stays around and answers to blows (see {@link Wards}). */
    private static int ward(ServerPlayer caster, School school, float power, int time) {
        int ticks = MageBonus.lasting(caster, school, time);
        Wards.put(caster, school, power, ticks);
        fx(caster.level(), FxKind.AURA, school, caster.position(), Vec3.ZERO, caster.getBbWidth() * 0.6F + 0.65F, ticks, caster.getId());
        fx(caster.level(), FxKind.SHOCKWAVE, school, ground(caster.level(), caster.position()), Vec3.ZERO, 2.6F, 14, 0);
        return ticks;
    }

    private static SpellEntity place(ServerPlayer caster, Kind kind, Vec3 at, float damage, float size) {
        SpellEntity entity = SpellEntity.create(caster, kind, at, damage, size);
        entity.setYRot(yaw(caster));
        caster.level().addFreshEntity(entity);
        return entity;
    }

    // ---- fire

    static boolean fireWheel(ServerPlayer caster, float power) {
        Vec3 forward = Vec3.directionFromRotation(0, yaw(caster));
        place(caster, Kind.WHEEL, ground(caster.level(), caster.position().add(forward.scale(1.2)).add(0, 1, 0)), 10F * power, 1.15F).setDeltaMovement(forward.scale(0.78));
        sound(caster.level(), caster.position(), SoundEvents.FIRECHARGE_USE, 1.2F, 0.8F);
        return true;
    }

    /** Columns of fire come out one after another under whoever is near the place. */
    static boolean flamePillars(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 centre = ground(level, aim(caster, 30));
        fx(level, FxKind.SIGIL, School.FIRE, centre.add(0, 0.06, 0), UP, 7, 78, 0);
        for (int i = 0; i < 9; i++) {
            int n = i;
            later(level, 8 + i * 7, () -> {
                List<LivingEntity> near = targets(caster, centre, 8);
                double a = n * 2.4, r = 1.5 + n % 4 * 1.6;
                Vec3 at = near.isEmpty() ? centre.add(Math.cos(a) * r, 2, Math.sin(a) * r) : near.get(n % near.size()).position().add(0, 0.5, 0);
                Vec3 floor = ground(level, at);
                fx(level, FxKind.PILLAR, School.FIRE, floor, Vec3.ZERO, 1.3F, 26, 0);
                sound(level, floor, SoundEvents.FIRECHARGE_USE, 1.4F, 0.5F + n * 0.04F);
                later(level, 4, () -> {
                    for (LivingEntity e : targets(caster, floor.add(0, 1.5, 0), 2.6)) {
                        hurt(caster, caster, e, School.FIRE, 7F * power);
                        ignite(caster, e, 100);
                        lift(e, 0.5);
                    }
                });
            });
        }
        return true;
    }

    static boolean magmaArmor(ServerPlayer caster, float power) {
        int ticks = ward(caster, School.FIRE, power, 400);
        give(caster, caster, MobEffects.FIRE_RESISTANCE, ticks, 0);
        give(caster, caster, MobEffects.RESISTANCE, ticks, 0);
        give(caster, caster, MobEffects.ABSORPTION, ticks, 1);
        sound(caster.level(), caster.position(), SoundEvents.LAVA_EXTINGUISH, 1F, 0.6F);
        return true;
    }

    static boolean solarBeam(ServerPlayer caster, float power) {
        ray(caster, School.FIRE, 26, 0.9, 3F * power, 0.32F, 6);
        if (caster.tickCount % 3 == 0) sound(caster.level(), caster.position(), SoundEvents.BLAZE_BURN, 1.2F, 1.4F);
        return true;
    }

    /** A straight ray that goes through everybody and stops at the first wall. @return where it ends */
    private static Vec3 ray(ServerPlayer caster, School school, double range, double width, float damage, float thickness, int life) {
        Vec3 eye = caster.getEyePosition(), end = eye.add(caster.getLookAngle().scale(range));
        var hit = caster.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, caster));
        Vec3 stop = hit.getLocation();
        for (LivingEntity e : targets(caster, eye.add(stop).scale(0.5), eye.distanceTo(stop) / 2 + 2)) {
            AABB box = e.getBoundingBox().inflate(width * how().area());
            if (!box.contains(eye) && box.clip(eye, stop).isEmpty()) continue;
            hurt(caster, caster, e, school, damage);
            if (school == School.FIRE) ignite(caster, e, 80);
        }
        fx(caster.level(), FxKind.RAY, school, hand(caster), stop, thickness, life, 0);
        return stop;
    }

    // ---- ice

    static boolean glacialSpear(ServerPlayer caster, float power) {
        SpellEntity.shoot(caster, Kind.SPEAR, caster.getLookAngle(), 1.9F, 15F * power, 1.5F);
        sound(caster.level(), caster.position(), SoundEvents.TRIDENT_THROW.value(), 1.2F, 0.6F);
        return true;
    }

    static boolean frostNova(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 c = caster.position();
        for (int ring = 1; ring <= 3; ring++) {
            int k = ring;
            later(level, ring * 3 - 2, () -> {
                for (int i = 0; i < 5 + k * 3; i++) {
                    double a = i * Mth.TWO_PI / (5 + k * 3) + k * 0.4;
                    Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), at = ground(level, c.add(out.scale(k * 1.9 * how().area())).add(0, 1.5, 0));
                    if (Math.abs(at.y - c.y) < 4) fx(level, FxKind.SPIKE, School.ICE, at, out.scale(0.6).add(0, 1, 0).normalize(), 0.9F + k * 0.35F, 36, 0);
                }
            });
        }
        for (LivingEntity e : targets(caster, c, 6.5)) {
            hurt(caster, caster, e, School.ICE, 7F * power);
            chill(caster, e, 160);
            give(e, caster, IafMobEffects.FROZEN, MageBonus.lasting(caster, School.ICE, 30), 0);
        }
        fx(level, FxKind.SHOCKWAVE, School.ICE, c, Vec3.ZERO, 6.5F, 16, 0);
        fx(level, FxKind.IMPACT, School.ICE, c.add(0, 1, 0), Vec3.ZERO, 2, 14, 0);
        sound(level, c, SoundEvents.PLAYER_HURT_FREEZE, 1.6F, 0.5F);
        return true;
    }

    static boolean winterMantle(ServerPlayer caster, float power) {
        int ticks = ward(caster, School.ICE, power, 400);
        give(caster, caster, MobEffects.RESISTANCE, ticks, 0);
        give(caster, caster, MobEffects.ABSORPTION, ticks, 1);
        sound(caster.level(), caster.position(), SoundEvents.PLAYER_HURT_FREEZE, 1F, 0.7F);
        return true;
    }

    /** Everything around stops, frozen, and then breaks. */
    static boolean absoluteZero(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 c = caster.position();
        int time = MageBonus.lasting(caster, School.ICE, 70);
        fx(level, FxKind.DOME, School.ICE, c, Vec3.ZERO, 12, time, 0);
        fx(level, FxKind.SIGIL, School.ICE, feet(caster), UP, 12, time, 0);
        sound(level, c, SoundEvents.PLAYER_HURT_FREEZE, 4F, 0.3F);
        List<LivingEntity> caught = targets(caster, c, 12);
        for (LivingEntity e : caught) {
            hurt(caster, caster, e, School.ICE, 5F * power);
            chill(caster, e, time + 60);
            give(e, caster, IafMobEffects.FROZEN, time, 0);
            for (int i = 0; i < 5; i++) {
                double a = i * Mth.TWO_PI / 5;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                fx(level, FxKind.SPIKE, School.ICE, e.position().add(out.scale(e.getBbWidth() * 0.7 + 0.2)), out.scale(0.5).add(0, 1, 0).normalize(), 0.6F + e.getBbHeight() * 0.4F, time, 0);
            }
        }
        later(level, time, () -> {
            for (LivingEntity e : caught) {
                if (!e.isAlive() || e.level() != level) continue;
                e.removeEffect(IafMobEffects.FROZEN);
                hurt(caster, caster, e, School.ICE, 22F * power);
                fx(level, FxKind.IMPACT, School.ICE, e.getBoundingBox().getCenter(), Vec3.ZERO, 1.6F, 16, 0);
            }
            fx(level, FxKind.SHOCKWAVE, School.ICE, c, Vec3.ZERO, 12, 20, 0);
            sound(level, c, SoundEvents.GLASS.breakSound().orElseThrow().value(), 4F, 0.4F);
        });
        return true;
    }

    // ---- lightning

    /** Claps the air in front of the caster: hurts, stuns and throws back. */
    static boolean thunderClap(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle(), at = eye.add(look.scale(1.6));
        for (LivingEntity e : targets(caster, eye.add(look.scale(4)), 6)) {
            if (e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) < 0.45) continue;
            hurt(caster, caster, e, School.LIGHTNING, 8F * power);
            give(e, caster, MobEffects.SLOWNESS, MageBonus.lasting(caster, School.LIGHTNING, 40), 5);
            give(e, caster, MobEffects.WEAKNESS, MageBonus.lasting(caster, School.LIGHTNING, 60), 1);
            push(e, caster.position(), 1.1, 0.35);
            fx(level, FxKind.BOLT, School.LIGHTNING, at, e.getBoundingBox().getCenter(), 0.07F, 9, 0);
        }
        for (int i = 1; i <= 3; i++) {
            int n = i;
            later(level, i * 2, () -> fx(level, FxKind.RING, School.LIGHTNING, eye.add(look.scale(1 + n * 1.7)), look, 1.1F + n * 0.75F, 10, 0));
        }
        fx(level, FxKind.IMPACT, School.LIGHTNING, at, Vec3.ZERO, 1.5F, 12, 0);
        sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.6F, 1.1F);
        return true;
    }

    static boolean stormCloud(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 32));
        place(caster, Kind.STORM, target.add(0, 6, 0), 5F * power, 3F);
        sound(caster.level(), target, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2F, 0.6F);
        return true;
    }

    static boolean staticField(ServerPlayer caster, float power) {
        int ticks = ward(caster, School.LIGHTNING, power, 400);
        give(caster, caster, MobEffects.SPEED, ticks, 0);
        give(caster, caster, MobEffects.HASTE, ticks, 0);
        sound(caster.level(), caster.position(), SoundEvents.BEACON_ACTIVATE, 1F, 1.7F);
        return true;
    }

    static boolean ionBeam(ServerPlayer caster, float power) {
        Vec3 end = ray(caster, School.LIGHTNING, 44, 1.4, 24F * power, 0.85F, 22);
        fx(caster.level(), FxKind.IMPACT, School.LIGHTNING, end, Vec3.ZERO, 3.2F, 16, 0);
        for (LivingEntity e : targets(caster, end, 3.5)) hurt(caster, caster, e, School.LIGHTNING, 8F * power);
        Vec3 back = caster.getLookAngle().scale(-0.55);
        caster.push(back.x, 0.12, back.z);
        caster.syncVelocity = true;
        sound(caster.level(), caster.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 3F, 0.5F);
        sound(caster.level(), end, SoundEvents.LIGHTNING_BOLT_THUNDER, 2F, 1.2F);
        return true;
    }

    // ---- water

    static boolean healingRain(ServerPlayer caster, float power) {
        place(caster, Kind.RAIN, caster.position().add(0, 5.5, 0), 1.6F * power, 6F);
        sound(caster.level(), caster.position(), SoundEvents.WEATHER_RAIN_ABOVE, 1.5F, 1F);
        return true;
    }

    /** A jet of boiling water, and five more that look for other enemies. */
    static boolean geyser(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 first = ground(level, aim(caster, 28));
        Set<LivingEntity> wet = new HashSet<>();
        for (int i = 0; i < 6; i++) {
            int n = i;
            later(level, 1 + i * 6, () -> {
                double a = n * 2.4 + 0.7;
                Vec3 at = first;
                if (n > 0) at = targets(caster, first, 8).stream().filter(e -> !wet.contains(e)).findFirst().map(LivingEntity::position).orElse(first.add(Math.cos(a) * 3.2, 0, Math.sin(a) * 3.2));
                Vec3 floor = ground(level, at.add(0, 1.2, 0));
                fx(level, FxKind.PILLAR, School.WATER, floor, Vec3.ZERO, n == 0 ? 1.4F : 1, 28, 0);
                sound(level, floor, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.5F, 0.6F + n * 0.05F);
                for (LivingEntity e : targets(caster, floor.add(0, 1, 0), n == 0 ? 2.6 : 2)) {
                    wet.add(e);
                    hurt(caster, caster, e, School.WATER, (n == 0 ? 9F : 6F) * power);
                    soak(caster, e, 160);
                    lift(e, 1.05);
                }
            });
        }
        return true;
    }

    /** For a moment the caster is only mist: hard to see, to hurt and to stop. */
    static boolean mistForm(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        int ticks = MageBonus.lasting(caster, School.WATER, 140);
        give(caster, caster, MobEffects.INVISIBILITY, ticks, 0);
        give(caster, caster, MobEffects.SPEED, ticks, 2);
        give(caster, caster, MobEffects.RESISTANCE, ticks, 2);
        give(caster, caster, MobEffects.REGENERATION, ticks, 1);
        caster.clearFire();
        for (LivingEntity e : targets(caster, caster.position(), 16)) if (e instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == caster && mob.getBbWidth() < 3.5F) mob.setTarget(null);
        fx(level, FxKind.MIST, School.WATER, caster.position(), Vec3.ZERO, 1, ticks, caster.getId());
        sound(level, caster.position(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 1F, 1.3F);
        return true;
    }

    static boolean abyssalTentacles(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 30));
        place(caster, Kind.TENTACLES, target, 6F * power, 6.5F);
        sound(caster.level(), target, SoundEvents.ELDER_GUARDIAN_AMBIENT, 2F, 0.5F);
        return true;
    }

    // ---- plant

    /** Heals the friend the caster looks at, or the caster. */
    static boolean healingSap(ServerPlayer caster, float power) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        LivingEntity friend = friends(caster, eye.add(look.scale(8)), 9).stream().filter(e -> e != caster && e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.95)
                .min(Comparator.comparingDouble(caster::distanceToSqr)).orElse(caster);
        friend.removeEffect(MobEffects.POISON);
        friend.removeEffect(MobEffects.WITHER);
        mend(caster, friend, School.PLANT, 8F * power);
        if (friend != caster) fx(caster.level(), FxKind.DRAIN, School.PLANT, hand(caster), Vec3.ZERO, 1, 16, friend.getId());
        sound(caster.level(), friend.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 1F);
        return true;
    }

    static boolean sporeCloud(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 28));
        place(caster, Kind.SPORES, target, 1.7F * power, 5F);
        sound(caster.level(), target, SoundEvents.FUNGUS.breakSound().orElseThrow().value(), 2F, 0.6F);
        return true;
    }

    static boolean thornArmor(ServerPlayer caster, float power) {
        int ticks = ward(caster, School.PLANT, power, 500);
        give(caster, caster, MobEffects.RESISTANCE, ticks, 0);
        give(caster, caster, MobEffects.REGENERATION, ticks / 2, 0);
        sound(caster.level(), caster.position(), SoundEvents.CAVE_VINES_PICK_BERRIES, 1.4F, 0.5F);
        return true;
    }

    static boolean petalDance(ServerPlayer caster, float power) {
        place(caster, Kind.PETALS, caster.position(), 2.3F * power, 3.4F);
        sound(caster.level(), caster.position(), SoundEvents.CHERRY_LEAVES.breakSound().orElseThrow().value(), 1.6F, 0.8F);
        return true;
    }

    // ---- earth

    /** The ground opens in a line in front of the caster and throws up everybody on it. */
    static boolean seismicRift(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 forward = Vec3.directionFromRotation(0, yaw(caster)), start = caster.position();
        Set<LivingEntity> already = new HashSet<>();
        fx(level, FxKind.RIFT, School.EARTH, ground(level, start.add(forward.scale(1.5)).add(0, 1, 0)), ground(level, start.add(forward.scale(18)).add(0, 3, 0)), 1, 50, 0);
        for (int i = 0; i < 9; i++) {
            int n = i;
            later(level, 2 + i * 2, () -> {
                Vec3 at = ground(level, start.add(forward.scale(2 + n * 1.9)).add(0, 2.5, 0));
                for (LivingEntity e : targets(caster, at.add(0, 0.8, 0), 2.2)) {
                    if (!already.add(e)) continue;
                    hurt(caster, caster, e, School.EARTH, 12F * power);
                    fracture(caster, e, 200);
                    lift(e, 0.8);
                }
                fx(level, FxKind.IMPACT, School.EARTH, at.add(0, 0.3, 0), Vec3.ZERO, 0.9F, 14, 0);
                sound(level, at, SoundEvents.MACE_SMASH_GROUND, 1.3F, 0.5F + n * 0.03F);
            });
        }
        return true;
    }

    static boolean crystalRain(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 34));
        place(caster, Kind.CRYSTALS, target, 6F * power, 6F);
        sound(caster.level(), target, SoundEvents.AMETHYST_BLOCK_RESONATE, 3F, 0.6F);
        return true;
    }

    static boolean sandstorm(ServerPlayer caster, float power) {
        place(caster, Kind.SANDSTORM, caster.position(), 1.8F * power, 6F);
        sound(caster.level(), caster.position(), SoundEvents.SAND.breakSound().orElseThrow().value(), 2F, 0.5F);
        return true;
    }

    static boolean diamondSkin(ServerPlayer caster, float power) {
        int ticks = ward(caster, School.EARTH, power, 300);
        give(caster, caster, MobEffects.RESISTANCE, ticks, 2);
        give(caster, caster, MobEffects.SLOWNESS, ticks, 0);
        give(caster, caster, MobEffects.STRENGTH, ticks, 0);
        sound(caster.level(), caster.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2F, 0.5F);
        return true;
    }

    // ---- wind

    static boolean airSlash(ServerPlayer caster, float power) {
        SpellEntity.shoot(caster, Kind.CRESCENT, caster.getLookAngle(), 1.5F, 7F * power, 1.5F);
        sound(caster.level(), caster.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.6F);
        return true;
    }

    /** A gust that throws everybody in front far away; also arrows. */
    static boolean gale(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        for (LivingEntity e : targets(caster, eye.add(look.scale(6)), 8)) {
            if (e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) < 0.6) continue;
            hurt(caster, caster, e, School.WIND, 5F * power);
            adrift(caster, e, 160);
            push(e, caster.position(), 2.1, 0.55);
        }
        for (var shot : level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, new AABB(eye, eye.add(look.scale(12))).inflate(3), p -> p.getOwner() != caster && !(p instanceof SpellEntity))) {
            shot.setDeltaMovement(look.scale(1.4));
            shot.syncVelocity = true;
        }
        for (int i = 0; i < 5; i++) {
            int n = i;
            later(level, i, () -> fx(level, FxKind.RING, School.WIND, eye.add(look.scale(1.2 + n * 2)), look, 0.8F + n * 0.6F, 11, 0));
        }
        fx(level, FxKind.IMPACT, School.WIND, eye.add(look.scale(2.5)), Vec3.ZERO, 2, 14, 0);
        sound(level, eye, SoundEvents.WIND_CHARGE_BURST.value(), 1.6F, 0.6F);
        return true;
    }

    static boolean tornado(ServerPlayer caster, float power) {
        Vec3 forward = Vec3.directionFromRotation(0, yaw(caster));
        place(caster, Kind.TORNADO, ground(caster.level(), caster.position().add(forward.scale(3)).add(0, 1, 0)), 2.4F * power, 1F).setDeltaMovement(forward.scale(0.26));
        sound(caster.level(), caster.position(), SoundEvents.BREEZE_CHARGE, 1.6F, 0.5F);
        return true;
    }

    /** Real flight, for a while. */
    static boolean stormWings(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        int ticks = MageBonus.lasting(caster, School.WIND, 400);
        var flight = caster.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null) return false;
        var id = DragonGrimoires.id("storm_wings");
        flight.addOrUpdateTransientModifier(new AttributeModifier(id, 1, AttributeModifier.Operation.ADD_VALUE));
        long end = level.getGameTime() + ticks;
        caster.getPersistentData().putLong(id.toString(), end);
        later(level, ticks, () -> {
            // cast again meanwhile: the other one will take the wings away
            if (caster.getPersistentData().getLongOr(id.toString(), 0) != end) return;
            flight.removeModifier(id);
            if (caster.isAlive()) give(caster, caster, MobEffects.SLOW_FALLING, 200, 0);
        });
        Vec3 look = caster.getLookAngle();
        caster.setDeltaMovement(look.x * 0.4, 0.9, look.z * 0.4);
        caster.syncVelocity = true;
        fx(level, FxKind.WINGS, School.WIND, caster.position(), Vec3.ZERO, 1, ticks, caster.getId());
        fx(level, FxKind.SHOCKWAVE, School.WIND, caster.position(), Vec3.ZERO, 4, 16, 0);
        for (LivingEntity e : targets(caster, caster.position(), 4.5)) push(e, caster.position(), 1.1, 0.4);
        sound(level, caster.position(), SoundEvents.PHANTOM_FLAP, 2F, 0.6F);
        return true;
    }

    // ---- arcane

    static boolean arcaneBolts(ServerPlayer caster, float power) {
        for (int i = 0; i < 5; i++) {
            int n = i;
            later(caster.level(), i * 2, () -> {
                if (!caster.isAlive()) return;
                double a = n * 2.51;
                Vec3 way = Vec3.directionFromRotation(caster.getXRot() - 8 + (float) Math.sin(a) * 14, caster.getYRot() + (float) Math.cos(a) * 26);
                SpellEntity.shoot(caster, Kind.MISSILE, way, 0.85F, 2.6F * power, 0.8F);
                sound(caster.level(), caster.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.4F + n * 0.1F);
            });
        }
        return true;
    }

    static boolean blink(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 start = caster.position(), look = caster.getLookAngle(), best = null;
        for (double d = 1; d <= 24 * how().area(); d += 0.5) {
            Vec3 at = caster.getEyePosition().add(look.scale(d)).subtract(0, caster.getEyeHeight() * 0.5, 0);
            var box = caster.getBoundingBox().move(at.subtract(start));
            if (level.noCollision(caster, box)) best = at;
            else if (!level.getBlockState(net.minecraft.core.BlockPos.containing(caster.getEyePosition().add(look.scale(d)))).getCollisionShape(level, net.minecraft.core.BlockPos.containing(caster.getEyePosition().add(look.scale(d)))).isEmpty()) break;
        }
        if (best == null || best.distanceTo(start) < 1.5) return false;
        caster.stopRiding();
        caster.teleportTo(best.x, best.y, best.z);
        caster.resetFallDistance();
        for (Vec3 at : List.of(start, best)) {
            fx(level, FxKind.PORTAL, School.ARCANE, at.add(0, 1, 0), look.multiply(1, 0, 1).add(0, 0.001, 0).normalize(), 1.25F, 18, 0);
            fx(level, FxKind.IMPACT, School.ARCANE, at.add(0, 1, 0), Vec3.ZERO, 0.9F, 12, 0);
            sound(level, at, SoundEvents.PLAYER_TELEPORT, 0.9F, 1.3F);
        }
        return true;
    }

    static boolean healingLight(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        for (LivingEntity friend : friends(caster, caster.position(), 8)) {
            mend(caster, friend, School.ARCANE, 9F * power);
            give(friend, caster, MobEffects.REGENERATION, MageBonus.lasting(caster, School.ARCANE, 100), 1);
            for (MobEffectInstance effect : new ArrayList<>(friend.getActiveEffects())) if (effect.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) friend.removeEffect(effect.getEffect());
        }
        fx(level, FxKind.SIGIL, School.ARCANE, feet(caster), UP, 5, 40, 0);
        sound(level, caster.position(), SoundEvents.BEACON_POWER_SELECT, 1.2F, 1.4F);
        return true;
    }

    /** Seven blades of light turn around the caster and go for the enemies one by one. */
    static boolean spectralSwords(ServerPlayer caster, float power) {
        for (int i = 0; i < 7; i++) place(caster, Kind.SWORD, caster.position().add(0, 1.4, 0), 6F * power, 1).setTurn(i);
        sound(caster.level(), caster.position(), SoundEvents.TRIDENT_RETURN, 1.4F, 0.7F);
        return true;
    }

    /** Takes blows and turns arrows aside. */
    static boolean arcaneShield(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        int ticks = MageBonus.lasting(caster, School.ARCANE, 300);
        give(caster, caster, MobEffects.ABSORPTION, ticks, Math.clamp(Math.round(2 + power * 1.5F), 2, 9));
        fx(level, FxKind.DOME, School.ARCANE, caster.position(), Vec3.ZERO, 1.45F, ticks, caster.getId());
        Spells.deflect(level, caster, ticks);
        sound(level, caster.position(), SoundEvents.BEACON_ACTIVATE, 1.2F, 1.3F);
        return true;
    }

    /** Time runs slowly for the enemies around, and fast for the caster and friends. */
    static boolean timeSlip(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        int ticks = MageBonus.lasting(caster, School.ARCANE, 160);
        Vec3 c = caster.position();
        fx(level, FxKind.DOME, School.ARCANE, c, Vec3.ZERO, 11, ticks, 0);
        fx(level, FxKind.SIGIL, School.ARCANE, feet(caster), UP, 11, ticks, 0);
        for (LivingEntity friend : friends(caster, c, 11)) {
            give(friend, caster, MobEffects.SPEED, ticks, 1);
            give(friend, caster, MobEffects.HASTE, ticks, 2);
        }
        for (int t = 0; t < ticks; t += 5)
            later(level, t + 1, () -> {
                for (LivingEntity e : targets(caster, c, 11)) {
                    give(e, caster, MobEffects.SLOWNESS, 14, 4);
                    give(e, caster, MobEffects.MINING_FATIGUE, 14, 2);
                    give(e, caster, MobEffects.WEAKNESS, 14, 1);
                    e.setDeltaMovement(e.getDeltaMovement().multiply(0.5, e.onGround() ? 1 : 0.35, 0.5));
                    e.syncVelocity = true;
                }
                for (var shot : level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, AABB.ofSize(c, 22, 22, 22), p -> p.getOwner() != caster && !(p instanceof SpellEntity))) {
                    if (shot.getDeltaMovement().length() < 0.15) continue;
                    shot.setDeltaMovement(shot.getDeltaMovement().scale(0.45));
                    shot.syncVelocity = true;
                }
            });
        sound(level, c, SoundEvents.BELL_RESONATE, 3F, 0.6F);
        sound(level, c, SoundEvents.END_PORTAL_FRAME_FILL, 2F, 0.5F);
        return true;
    }

    static boolean blackHole(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 34));
        place(caster, Kind.HOLE, target.add(0, 3, 0), 3F * power, 9F);
        sound(caster.level(), target, SoundEvents.WARDEN_SONIC_CHARGE, 3F, 0.5F);
        return true;
    }

    static boolean dragonSpirit(ServerPlayer caster, float power) {
        Vec3 way = Vec3.directionFromRotation(Math.clamp(caster.getXRot(), -30F, 25F), yaw(caster)), at = caster.getEyePosition().subtract(way.scale(7)).add(0, 2.5, 0);
        SpellEntity dragon = place(caster, Kind.SPIRIT, at, 24F * power, 1);
        // goes over the head of the caster and comes down to the line of sight
        dragon.setTarget(caster.getEyePosition().add(way.scale(46)));
        dragon.setDeltaMovement(way.scale(0.95));
        fx(caster.level(), FxKind.PORTAL, School.ARCANE, at, way, 4, 40, 0);
        sound(caster.level(), caster.position(), SoundEvents.ENDER_DRAGON_GROWL, 3F, 1.2F);
        return true;
    }
}
