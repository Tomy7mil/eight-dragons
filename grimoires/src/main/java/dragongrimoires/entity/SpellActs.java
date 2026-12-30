package dragongrimoires.entity;

import dragongrimoires.School;
import dragongrimoires.entity.SpellEntity.Kind;
import dragongrimoires.network.FxKind;
import dragongrimoires.spell.Magic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** What the entities of the greater spells do every tick. */
final class SpellActs {
    private SpellActs() {
    }

    /** Both sides: those that travel. The followers are where their owner is. */
    static void move(SpellEntity spell) {
        switch (spell.kind()) {
            case WHEEL, SPEAR, CRESCENT, MISSILE, TORNADO -> spell.setPos(spell.position().add(spell.getDeltaMovement()));
            case SPIRIT -> spell.setPos(spell.position().add(spell.getDeltaMovement()));
            case PETALS, SANDSTORM -> {
                if (spell.getOwner() != null) spell.setPos(spell.getOwner().position());
            }
            case RAIN -> {
                if (spell.getOwner() != null) spell.setPos(spell.position().lerp(spell.getOwner().position().add(0, 5.5, 0), 0.12));
            }
            default -> {
            }
        }
    }

    static void act(SpellEntity spell, ServerLevel level, LivingEntity caster) {
        Vec3 at = spell.position(), motion = spell.getDeltaMovement();
        int age = spell.tickCount;
        float damage = spell.damage, area = spell.area();
        Kind kind = spell.kind();
        School school = kind.school;
        switch (kind) {
            case WHEEL -> {
                double floor = Magic.ground(level, at.add(motion).add(0, 1.6, 0)).y;
                if (floor - at.y > 1.4 || wall(spell, level, at.add(0, 1.5, 0), motion)) {
                    burst(spell, level, caster, at.add(0, 1, 0), 3, damage * 0.8F);
                    return;
                }
                spell.setPos(at.x, at.y + Math.clamp(floor - at.y, -0.5, 0.6), at.z);
                for (LivingEntity e : Magic.targets(caster, at.add(0, 1, 0), 1.7)) {
                    if (!spell.already.add(e)) continue;
                    Magic.hurt(caster, spell, e, school, damage);
                    Magic.ignite(caster, e, 120);
                    Magic.lift(e, 0.35);
                    Magic.fx(level, FxKind.IMPACT, school, e.getBoundingBox().getCenter(), Vec3.ZERO, 0.8F, 10, 0);
                }
                if (age % 5 == 0) Magic.sound(level, at, SoundEvents.FIRE_AMBIENT, 1.2F, 0.6F);
            }
            case SPEAR -> {
                for (LivingEntity e : Magic.targets(caster, at.add(motion.scale(0.5)), 1.5)) {
                    if (!spell.already.add(e)) continue;
                    Magic.hurt(caster, spell, e, school, damage);
                    Magic.chill(caster, e, 160);
                    Magic.fx(level, FxKind.IMPACT, school, e.getBoundingBox().getCenter(), Vec3.ZERO, 1, 10, 0);
                }
                if (!wall(spell, level, at, motion)) return;
                for (int i = 0; i < 7; i++) {
                    double a = i * Math.PI * 2 / 7;
                    Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), foot = Magic.ground(level, at.add(out.scale(1.2)));
                    if (foot.distanceTo(at) < 4) Magic.fx(level, FxKind.SPIKE, school, foot, out.scale(0.7).add(0, 1, 0).normalize(), 1.5F, 34, 0);
                }
                burst(spell, level, caster, at, 3, damage * 0.6F);
            }
            case CRESCENT -> {
                for (LivingEntity e : Magic.targets(caster, at.add(motion.scale(0.5)), 2)) {
                    if (!spell.already.add(e)) continue;
                    Magic.hurt(caster, spell, e, school, damage);
                    Magic.adrift(caster, e, 80);
                    Magic.fx(level, FxKind.IMPACT, school, e.getBoundingBox().getCenter(), Vec3.ZERO, 0.8F, 9, 0);
                }
                if (wall(spell, level, at, motion)) spell.discard();
            }
            case MISSILE -> {
                LivingEntity prey = nearest(caster, at.add(motion.normalize().scale(5)), 9, e -> true);
                if (age > 4 && prey != null) spell.setDeltaMovement(motion.scale(0.72).add(prey.getBoundingBox().getCenter().subtract(at).normalize().scale(0.33)));
                for (LivingEntity e : Magic.targets(caster, at, 0.9)) {
                    Magic.hurt(caster, spell, e, school, damage);
                    Magic.fx(level, FxKind.IMPACT, school, at, Vec3.ZERO, 0.55F, 9, 0);
                    spell.discard();
                    return;
                }
                if (wall(spell, level, at, spell.getDeltaMovement())) {
                    Magic.fx(level, FxKind.IMPACT, school, at, Vec3.ZERO, 0.45F, 8, 0);
                    spell.discard();
                }
            }
            case SWORD -> sword(spell, level, caster, at, age);
            case RAIN -> {
                if (age % 20 != 10) return;
                Vec3 floor = at.subtract(0, 5.5, 0);
                for (LivingEntity e : Magic.friends(caster, floor, spell.size())) {
                    if (e.getHealth() < e.getMaxHealth()) Magic.fx(level, FxKind.HEAL, school, e.position(), Vec3.ZERO, e.getBbHeight(), 20, e.getId());
                    e.heal(damage);
                    e.clearFire();
                }
                for (LivingEntity e : Magic.targets(caster, floor, spell.size())) Magic.soak(caster, e, 100);
                Magic.sound(level, floor, SoundEvents.WEATHER_RAIN, 0.6F, 1.2F);
            }
            case STORM -> {
                LivingEntity prey = nearest(caster, at.subtract(0, 6, 0), 14, e -> true);
                if (prey != null) {
                    Vec3 to = prey.position().add(0, Math.max(5, prey.getBbHeight() + 3), 0).subtract(at);
                    spell.setPos(at.add(to.scale(Math.min(1, 0.3 / Math.max(0.3, to.length())))));
                }
                if (age % 14 != 13) return;
                List<LivingEntity> below = Magic.targets(caster, Magic.ground(level, at), 4.5);
                double a = age * 2.4;
                Vec3 to = below.isEmpty() ? Magic.ground(level, at.add(Math.cos(a) * 2, 0, Math.sin(a) * 2)) : below.get(level.getRandom().nextInt(below.size())).position();
                for (LivingEntity e : Magic.targets(caster, to.add(0, 0.8, 0), 2)) Magic.hurt(caster, spell, e, school, damage);
                Magic.fx(level, FxKind.BOLT, school, at.add(0, -0.3, 0), to, 0.13F, 9, 0);
                Magic.fx(level, FxKind.IMPACT, school, to.add(0, 0.3, 0), Vec3.ZERO, 1.2F, 10, 0);
                Magic.sound(level, to, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.9F, 1.4F);
            }
            case SPORES -> {
                if (age < 10 || age % 10 != 0) return;
                for (LivingEntity e : Magic.targets(caster, at.add(0, 1, 0), spell.size())) {
                    Magic.hurt(caster, spell, e, school, damage);
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), caster);
                    if (age % 40 == 0) e.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0), caster);
                }
            }
            case PETALS -> {
                if (age % 6 != 0) return;
                for (LivingEntity e : Magic.targets(caster, at.add(0, 1, 0), spell.size())) {
                    if (Magic.hurt(caster, spell, e, school, damage)) caster.heal(0.25F);
                    Magic.fx(level, FxKind.IMPACT, school, e.getBoundingBox().getCenter(), Vec3.ZERO, 0.35F, 7, 0);
                }
                if (age % 12 == 0) Magic.sound(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 0.35F, 1.7F);
            }
            case CRYSTALS -> {
                if (age < 14 || age % 5 != 0 || age > spell.life() - 8) return;
                List<LivingEntity> near = Magic.targets(caster, at, spell.size());
                double a = age * 2.399, r = spell.size() * area * Math.sqrt(age * 0.618 % 1);
                // one in two looks for somebody
                Vec3 to = near.isEmpty() || age % 10 == 0 ? Magic.ground(level, at.add(Math.cos(a) * r, 3, Math.sin(a) * r)) : near.get(level.getRandom().nextInt(near.size())).position();
                Magic.fx(level, FxKind.SHARDFALL, school, to, Vec3.ZERO, 1, 22, age);
                Magic.later(level, 8, () -> {
                    for (LivingEntity e : Magic.targets(caster, to.add(0, 0.6, 0), 2)) {
                        Magic.hurt(caster, spell, e, school, damage);
                        Magic.fracture(caster, e, 120);
                    }
                    Magic.sound(level, to, SoundEvents.AMETHYST_CLUSTER.breakSound().orElseThrow().value(), 1.2F, 0.7F);
                });
            }
            case SANDSTORM -> {
                for (LivingEntity e : Magic.targets(caster, at.add(0, 1.5, 0), spell.size())) {
                    if (age % 10 == 0) {
                        Magic.hurt(caster, spell, e, school, damage);
                        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false), caster);
                        e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1, false, false), caster);
                    }
                    Vec3 out = e.position().subtract(at).multiply(1, 0, 1).normalize();
                    e.push(-out.z * 0.035, 0, out.x * 0.035);
                    e.syncVelocity = true;
                }
                if (age % 12 == 0) Magic.sound(level, at, SoundEvents.BREEZE_WHIRL, 1.4F, 0.5F);
            }
            case TORNADO -> {
                double floor = Magic.ground(level, at.add(0, 1.6, 0)).y;
                spell.setPos(at.x, at.y + Math.clamp(floor - at.y, -0.4, 0.5), at.z);
                if (wall(spell, level, at.add(0, 1.8, 0), motion)) spell.setDeltaMovement(-motion.z, 0, motion.x);
                boolean end = age == spell.life();
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(5 * area, 1, 5 * area).expandTowards(0, 9 * area, 0), e -> Magic.canHit(caster, e))) {
                    Vec3 out = e.position().subtract(at).multiply(1, 0, 1), away = out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
                    double heavy = e.getBbWidth() > 3.5F ? 0.25 : 1;
                    if (end) e.setDeltaMovement(away.x * 1.2 * heavy, 0.8 * heavy, away.z * 1.2 * heavy);
                    else e.setDeltaMovement(e.getDeltaMovement().lerp(new Vec3(-away.z, 0, away.x).scale(0.5).add(away.scale(Math.clamp((2 - out.length()) * 0.2, -0.35, 0.3))).add(motion).add(0, e.getY() - at.y < 4.5 ? 0.24 : -0.05, 0), 0.5 * heavy));
                    e.resetFallDistance();
                    e.syncVelocity = true;
                    if (age % 8 == 0) {
                        Magic.hurt(caster, spell, e, school, damage);
                        Magic.adrift(caster, e, 100);
                    }
                }
                if (age % 10 == 0) Magic.sound(level, at, SoundEvents.BREEZE_WHIRL, 2F, 0.6F);
            }
            case HOLE -> hole(spell, level, caster, at, age);
            case TENTACLES -> tentacles(spell, level, caster, at, age);
            case SPIRIT -> {
                if (spell.target != null) {      // comes down to the line where its caster looked
                    Vec3 to = spell.target.subtract(at);
                    if (to.length() > 6) spell.setDeltaMovement(motion.lerp(to.normalize().scale(motion.length()), 0.09).normalize().scale(0.95));
                }
                for (LivingEntity e : Magic.targets(caster, at, 3.8)) {
                    if (!spell.already.add(e)) continue;
                    Magic.hurt(caster, spell, e, school, damage);
                    Vec3 away = motion.normalize();
                    e.push(away.x * 0.9, 0.55, away.z * 0.9);
                    e.syncVelocity = true;
                    Magic.fx(level, FxKind.IMPACT, school, e.getBoundingBox().getCenter(), Vec3.ZERO, 1.8F, 14, 0);
                }
                if (age % 16 == 4) Magic.sound(level, at, SoundEvents.ENDER_DRAGON_FLAP, 3F, 1.1F);
                if (age == spell.life()) burst(spell, level, caster, at, 5, damage * 0.8F);
            }
            default -> {
            }
        }
    }

    private static boolean wall(SpellEntity spell, ServerLevel level, Vec3 at, Vec3 motion) {
        return level.clip(new ClipContext(at, at.add(motion), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, spell)).getType() != HitResult.Type.MISS;
    }

    private static LivingEntity nearest(LivingEntity caster, Vec3 at, double range, java.util.function.Predicate<LivingEntity> fits) {
        return Magic.targets(caster, at, range).stream().filter(fits).min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
    }

    private static void burst(SpellEntity spell, ServerLevel level, LivingEntity caster, Vec3 at, float radius, float damage) {
        School school = spell.kind().school;
        for (LivingEntity e : Magic.targets(caster, at, radius)) Magic.hurt(caster, spell, e, school, damage);
        Magic.fx(level, FxKind.IMPACT, school, at, Vec3.ZERO, radius * 0.8F, 16, 0);
        Magic.fx(level, FxKind.SHOCKWAVE, school, at, Vec3.ZERO, radius + 1, 14, 0);
        Magic.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 1.2F);
        spell.discard();
    }

    /** Turns around its owner until it is its turn and there is somebody to go for. */
    private static void sword(SpellEntity spell, ServerLevel level, LivingEntity caster, Vec3 at, int age) {
        if (spell.prey() == null) {
            spell.setPos(caster.position().add(0, 1.4, 0));
            if (age > 16 + spell.turn() * 7 && age % 4 == spell.turn() % 4) {
                LivingEntity prey = nearest(caster, caster.position(), 16, caster::hasLineOfSight);
                if (prey == null) return;
                spell.setPrey(prey);
                spell.setPos(spell.orbit(caster.position(), age));
                spell.already.clear();
                Magic.sound(level, at, SoundEvents.TRIDENT_THROW.value(), 0.8F, 1.5F);
            }
            return;
        }
        if (!(spell.prey() instanceof LivingEntity prey) || !prey.isAlive()) {
            spell.setPrey(null);
            return;
        }
        Vec3 to = prey.getBoundingBox().getCenter().subtract(at);
        spell.setDeltaMovement(to.normalize().scale(Math.min(1.5, to.length())));
        spell.setPos(at.add(spell.getDeltaMovement()));
        if (to.length() > 1.6) return;
        Magic.hurt(caster, spell, prey, spell.kind().school, spell.damage);
        Magic.fx(level, FxKind.SLASH, spell.kind().school, prey.getBoundingBox().getCenter(), to.normalize(), 1.3F, 9, spell.turn());
        Magic.sound(level, at, SoundEvents.PLAYER_ATTACK_CRIT, 1F, 1.3F);
        spell.discard();
    }

    private static void hole(SpellEntity spell, ServerLevel level, LivingEntity caster, Vec3 at, int age) {
        int end = spell.life() - 6;
        if (age < end) for (LivingEntity e : Magic.targets(caster, at, spell.size())) {
            Vec3 in = at.subtract(e.getBoundingBox().getCenter());
            double r = Math.max(1, in.length()), weight = e.getBbWidth() > 3.5F ? 0.25 : 1;
            Vec3 way = in.scale(1 / r), round = new Vec3(-way.z, 0, way.x);
            e.setDeltaMovement(e.getDeltaMovement().scale(0.8).add(way.scale((0.09 + 0.25 / r) * weight)).add(round.scale(0.06 * weight)));
            e.resetFallDistance();
            e.syncVelocity = true;
            if (age % 10 == 0) Magic.hurt(caster, spell, e, School.ARCANE, spell.damage);
        }
        if (age % 20 == 1) Magic.sound(level, at, SoundEvents.PORTAL_AMBIENT, 2F, 0.5F);
        if (age != end) return;
        for (LivingEntity e : Magic.targets(caster, at, 7)) {
            Magic.hurt(caster, spell, e, School.ARCANE, spell.damage * 6);
            Vec3 away = e.position().subtract(at).normalize();
            e.push(away.x * 1.2, 0.6, away.z * 1.2);
            e.syncVelocity = true;
        }
        Magic.fx(level, FxKind.IMPACT, School.ARCANE, at, Vec3.ZERO, 5, 22, 0);
        Magic.fx(level, FxKind.SHOCKWAVE, School.ARCANE, Magic.ground(level, at), Vec3.ZERO, 9, 20, 0);
        Magic.sound(level, at, SoundEvents.WARDEN_SONIC_BOOM, 3F, 0.6F);
    }

    /** when each blow of the tentacles starts to rise, and how long it takes to fall */
    static final int SLAM = 22, SLAM_TIME = 10;

    private static void tentacles(SpellEntity spell, ServerLevel level, LivingEntity caster, Vec3 at, int age) {
        if (age < 18 || age > spell.life() - 16) return;
        List<LivingEntity> near = Magic.targets(caster, at.add(0, 1, 0), spell.size());
        for (LivingEntity e : near) {
            Vec3 in = at.subtract(e.position()).multiply(1, 0, 1);
            if (in.length() > 2.5) e.push(in.normalize().x * 0.05, 0, in.normalize().z * 0.05);
            e.syncVelocity = true;
        }
        if (age % SLAM == 0) spell.setPrey(near.isEmpty() ? null : near.get(level.getRandom().nextInt(near.size())));
        if (age % SLAM != SLAM_TIME) return;
        Vec3 to = spell.prey() == null ? at.add(Math.cos(age) * 3, 0, Math.sin(age) * 3) : spell.prey().position();
        for (LivingEntity e : Magic.targets(caster, to.add(0, 0.8, 0), 2.6)) {
            Magic.hurt(caster, spell, e, School.WATER, spell.damage);
            Magic.soak(caster, e, 160);
            Magic.lift(e, 0.4);
        }
        Magic.fx(level, FxKind.IMPACT, School.WATER, to.add(0, 0.3, 0), Vec3.ZERO, 1.3F, 14, 0);
        Magic.fx(level, FxKind.SHOCKWAVE, School.WATER, to, Vec3.ZERO, 3, 12, 0);
        Magic.sound(level, to, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4F, 0.6F);
    }
}
