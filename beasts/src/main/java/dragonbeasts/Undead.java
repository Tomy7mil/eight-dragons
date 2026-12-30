package dragonbeasts;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;

/** Zombies of all kinds. */
final class Undead {
    private Undead() {
    }

    static void load() {
        Kits.add(EntityTypes.ZOMBIE, new Kit(Theme.VENOM, 3, grab("zombie.grab"), horde("zombie.horde")));
        BlockParticleOption sand = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
        Kits.add(EntityTypes.HUSK, new Kit(Theme.EARTH, 3, Moves.breath("husk.sand", 4.4, 30, 1.3, sand).pose(Pose.THROW).hurt((d, e) -> {
            d.effect(e, MobEffects.BLINDNESS, 30, 0);
            d.effect(e, MobEffects.SLOWNESS, 45, 0);
        }), Moves.charge("husk.devil", 9, 0.8, 0.62, 2).level(35).pose(Pose.SPIN).during(0, 16, (d, _) -> d.aura(sand, 14, 0.1)).hurt((d, e) -> d.shove(e, 0.5, 0.35))));
        Kits.add(EntityTypes.DROWNED, new Kit(Theme.WATER, 3, Moves.breath("drowned.wave", 5, 28, 1.4, ParticleTypes.SPLASH).pose(Pose.THROW).swims().act(d -> d.aura(ParticleTypes.FALLING_WATER, 20, 0.1)).hurt((d, e) -> d.shove(e, 0.9, 0.3)),
                hook("drowned.hook")));
        Kits.add(EntityTypes.ZOMBIE_VILLAGER, new Kit(Theme.VENOM, 3, Moves.flurry("zombie_villager.fury", 3, 7, 2.6, 0.85).at(4, d -> d.puff(ParticleTypes.ANGRY_VILLAGER, d.mob.getEyePosition().add(0, 0.6, 0), 3, 0.3, 0)), grab("zombie_villager.grab").level(35)));
        Kits.add(EntityTypes.ZOMBIFIED_PIGLIN, new Kit(Theme.GOLD, 5, Moves.slam("zombified_piglin.spin", 2.6, 1.7).pose(Pose.SPIN).act(d -> {
            d.swing();
            d.slash(3, 0);
            d.slash(3, 1);
        }), horde("zombified_piglin.grudge")));
        Kits.add(EntityTypes.FROSTBITE, new Kit(Theme.FROST, 3, Moves.breath("frostbite.breath", 5, 28, 1.4, ParticleTypes.SNOWFLAKE).hurt((d, e) -> cold(d, e, 100)), Moves.under("frostbite.hail", 14, 2.3, 1.9).level(35).range(3, 14).winding((d, t) -> {
            if (t > 6) d.puff(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), d.at.add(0, 5.5 - t * 0.2, 0), 5, 0.7, 0.02);
        }).act(d -> d.puff(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), d.at.add(0, 0.3, 0), 60, 0.9, 0.15)).hurt((d, e) -> cold(d, e, 80))));
        Kits.add(EntityTypes.GIANT, new Kit(Theme.VENOM, 20, Moves.slam("giant.stomp", 5, 0.45).time(34, 14).act(d -> d.fx(FxKind.SHOCKWAVE, d.mob.position(), 8, 16))));
    }

    static void cold(Doing d, LivingEntity e, int ticks) {
        d.effect(e, MobEffects.FREEZING, ticks, 0);
        d.effect(e, MobEffects.SLOWNESS, ticks / 2, 1);
    }

    static int kin(Mob mob) {
        LivingEntity prey = mob.getTarget();
        return mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(14, 4, 14), m -> m != mob && m.getClass() == mob.getClass() && m.isAlive() && m.getTarget() == prey).size();
    }

    private static Trick horde(String name) {
        return Moves.call(name, 24).level(35).range(3.5, 14).when((m, _) -> kin(m) > 0).act(d -> {
            for (Mob m : d.pack(16)) {
                m.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1));
                Mood.rouse(m);
                d.puff(ParticleTypes.ANGRY_VILLAGER, m.getEyePosition().add(0, 0.5, 0), 1, 0.1, 0);
            }
            d.effect(d.mob, MobEffects.SPEED, 120, 0);
        });
    }

    /** Arms open, a step forward, and it does not let go until somebody strikes it. */
    private static Trick grab(String name) {
        return new Trick(name).range(0, 1.9).time(18, 26).lock(5).pose(Pose.GRAB).breaks(42).weight(14).warn(d -> d.cone(2.7, 45)).act(d -> {
            d.go(d.dir, 0.35);
            for (LivingEntity e : d.before(2.7, 45)) if (!d.done && e.getBbHeight() < 3 && d.hit(e, 1)) {
                d.done = true;
                d.struck.add(e);
            }
            if (!d.done) d.end();
        }).during(1, 26, (d, t) -> {
            for (LivingEntity e : d.struck) {
                if (!e.isAlive() || e.distanceTo(d.mob) > 4) {
                    d.end();
                    return;
                }
                if (t % 4 == 1) d.effect(e, MobEffects.SLOWNESS, 7, 3);
                if (t == 12 || t == 24) {
                    d.swing();
                    d.hit(e, 0.9);
                }
            }
        });
    }

    /** Water like a rope: it pulls whoever it catches. */
    private static Trick hook(String name) {
        return Moves.spit(name, 10, 1.2, ParticleTypes.SPLASH).level(35).range(3, 9).swims().winding((d, t) -> {
            if (t % 2 == 0) d.puff(ParticleTypes.BUBBLE_POP, d.mob.getEyePosition().add(d.dir.scale(0.6)), 3, 0.15, 0.02);
        }).hurt(Undead::pull);
    }

    static void pull(Doing d, LivingEntity e) {
        Vec3 to = d.mob.position().subtract(e.position());
        d.shove(e, to, Math.min(1.1, 0.25 + Math.max(0, to.length() - 2) * 0.12), 0.24);
    }
}
