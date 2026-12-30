package dragonbeasts;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;

import java.util.function.ToDoubleFunction;

/** What lives where it burns, and everything that is soft. */
final class Nether {
    private Nether() {
    }

    static void load() {
        Kits.add(EntityTypes.BLAZE, new Kit(Theme.FIRE, 6, Moves.breath("blaze.breath", 6, 26, 1.1, ParticleTypes.FLAME).pose(Pose.SPIN).floats().up(4).hurt((d, e) -> d.burn(e, 3)), Moves.under("blaze.pillar", 16, 2, 1.4).level(35).range(3, 16).up(12).floats().pose(Pose.SPIN).winding((d, t) -> {
            if (t > 5 && t % 2 == 0) d.puff(ParticleTypes.LAVA, d.at.add(0, 0.1, 0), 1, 0.5, 0);
        }).act(d -> d.fx(FxKind.PILLAR, d.at, 1.5, 16)).hurt((d, e) -> d.burn(e, 4))));
        Kits.add(EntityTypes.GHAST, new Kit(Theme.FIRE, 7, tears(), wail()));
        ToDoubleFunction<Mob> size = m -> m instanceof AbstractCubeMob cube ? 0.9 + cube.getSize() * 0.45 : 1.5;
        Kits.add(EntityTypes.SLIME, new Kit(Theme.VENOM, 2, Moves.pounce("slime.press", 1, 7, size, 1.3).pose(Pose.SQUASH).when((m, _) -> big(m)).hurt((d, e) -> d.shove(e, 0.6, 0.2)), glue("slime.glue")));
        Kits.add(EntityTypes.MAGMA_CUBE, new Kit(Theme.FIRE, 3, Moves.pounce("magma_cube.splash", 1, 7, size, 1.4).pose(Pose.SQUASH).during(4, 18, (d, _) -> d.puff(ParticleTypes.LAVA, d.mob.position().add(0, 0.3, 0), 1, 0.3, 0)).hurt((d, e) -> {
            d.burn(e, 3);
            d.shove(e, 0.6, 0.2);
        })));
        Kits.add(EntityTypes.SULFUR_CUBE, new Kit(Theme.GOLD, 2, Moves.slam("sulfur_cube.cloud", 2.6, 0.8).pose(Pose.SWELL).range(0, 3).when((m, _) -> m instanceof SulfurCube cube && !cube.hasBodyItem() && !cube.isBaby()).act(d -> {
            d.puff(ParticleTypes.NOXIOUS_GAS_CLOUD, d.mob.position().add(0, 0.6, 0), 14, 0.9, 0.02);
            d.puff(ParticleTypes.NOXIOUS_GAS, d.mob.position().add(0, 0.6, 0), 24, 1.1, 0.03);
        }).hurt((d, e) -> {
            d.effect(e, MobEffects.NAUSEA, 90, 0);
            d.effect(e, MobEffects.POISON, 40, 0);
        })).revenge());
        BlockParticleOption gold = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.GOLD_BLOCK.defaultBlockState());
        Kits.add(EntityTypes.PIGLIN, new Kit(Theme.GOLD, 5, Moves.breath("piglin.dust", 4.2, 28, 0.5, gold).pose(Pose.THROW).when((m, _) -> !m.isBaby()).hurt((d, e) -> d.effect(e, MobEffects.BLINDNESS, 30, 0)), Moves.flurry("piglin.combo", 3, 7, 2.8, 0.75).level(35).when((m, _) -> !m.isBaby() && Moves.bow(m) == null), Moves.heavy("piglin.bolt", 3)));
        Kits.add(EntityTypes.PIGLIN_BRUTE, new Kit(Theme.GOLD, 10, Moves.sweep("piglin_brute.crush", 3.4, 26, 1.3).pose(Pose.OVERHEAD).time(21, 5).act(d -> d.fx(FxKind.IMPACT, d.mob.position().add(d.dir.scale(2.2)), 1.4, 10)).hurt((d, e) -> d.effect(e, MobEffects.SLOWNESS, 40, 1)), Moves.charge("piglin_brute.charge", 9, 0.7, 0.64, 1.1).level(35).hurt((d, e) -> d.shove(e, d.dir, 0.8, 0.3))));
        Kits.add(EntityTypes.HOGLIN, new Kit(Theme.BLOOD, 6, gore("hoglin.gore"), stomp("hoglin.stomp")));
        Kits.add(EntityTypes.ZOGLIN, new Kit(Theme.VENOM, 6, rampage(), stomp("zoglin.stomp")));
    }

    private static boolean big(Mob m) {
        return m instanceof AbstractCubeMob cube && cube.getSize() > 1;
    }

    private static Trick glue(String name) {
        return Moves.spit(name, 6.5, 0.8, ParticleTypes.ITEM_SLIME).range(1, 5.5).pose(Pose.SWELL).hurt((d, e) -> d.effect(e, MobEffects.SLOWNESS, 60, 1));
    }

    private static Trick gore(String name) {
        return Moves.charge(name, 9, 0.8, 0.68, 1.4).when((m, _) -> !m.isBaby()).hurt((d, e) -> d.shove(e, d.dir, 0.5, 0.55));
    }

    private static Trick stomp(String name) {
        return Moves.slam(name, 2.8, 1.25).level(35).pose(Pose.REAR).time(20, 5).when((m, _) -> !m.isBaby()).act(d -> d.fx(FxKind.SHOCKWAVE, d.mob.position().add(d.dir), 4, 13)).hurt((d, e) -> d.shove(e, 0.4, 0.4));
    }

    /** Three times, and each time it looks for its prey again. */
    private static Trick rampage() {
        int warn = 16, run = 11, all = warn + run;
        return new Trick("zoglin.rampage").range(1.5, 9).rest(260).time(warn, run + all * 2 + 4).lock(0).pose(Pose.LOW).when((m, _) -> !m.isBaby()).winding((d, t) -> {
            if (t == 0) d.lane(8, 0.8);
        }).during(0, run + all * 2, (d, t) -> {
            int k = (t + warn) % all;
            if (k == 0) {
                d.aim();
                d.done = false;
                d.count = 0;
                d.struck.clear();
                d.stop();
                olympus.net.Payloads.fx(d.level, FxKind.TELL_LANE, d.theme(), d.mob.position(), d.dir, 8, 0.8F, warn, -1);
                d.sound(net.minecraft.sounds.SoundEvents.ZOGLIN_ANGRY, 0.9, 0.9);
            } else if (k < warn) d.face(d.dir, 30);
            else Moves.run(d, 0.68, 0.9);
        }).act(run + all * 2, Doing::stop).hurt((d, e) -> d.shove(e, d.dir, 0.4, 0.35));
    }

    /** Fire falls in three places, one of them where its prey stands. */
    private static Trick tears() {
        return new Trick("ghast.tears").range(6, 45).up(40).floats().time(32, 8).lock(4).rest(240).pose(Pose.SHAKE).warn(d -> {
            Vec3 side = new Vec3(-d.dir.z, 0, d.dir.x), move = d.target.getKnownMovement().horizontal();
            Vec3[] spots = {d.at, d.at.add(side.scale(d.roll() < 0.5F ? 4.6 : -4.6)), d.at.add(move.lengthSqr() > 0.003 ? move.normalize().scale(5) : d.dir.scale(4.6))};
            d.spots = new Vec3[3];
            for (int i = 0; i < 3; i++) {
                d.spots[i] = olympus.Wrath.floor(d.level, spots[i]);
                d.circle(d.spots[i], 2.2);
            }
        }).winding((d, t) -> {
            if (d.spots == null) return;
            for (Vec3 at : d.spots) {
                Vec3 p = at.add(0, Math.max(0, 14 - (t - 4) * 0.5), 0);
                d.puff(ParticleTypes.FLAME, p, 4, 0.2, 0.01);
                d.puff(ParticleTypes.LARGE_SMOKE, p.add(0, 0.5, 0), 1, 0.1, 0.01);
            }
        }).act(d -> {
            for (Vec3 at : d.spots) {
                d.fx(FxKind.IMPACT, at.add(0, 0.2, 0), 1.8, 12);
                d.level.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.FIRECHARGE_USE, d.mob.getSoundSource(), 1, 0.7F);
                for (LivingEntity e : d.around(at, 2.2, 2.2)) d.once(e, 1.2);
            }
        }).hurt((d, e) -> d.burn(e, 3));
    }

    /** Whoever hears it to the end is dizzy: hide, or hit it first. */
    private static Trick wail() {
        return new Trick("ghast.wail").level(35).range(0, 26).up(30).floats().time(34, 10).lock(99).rest(400).pose(Pose.HOWL).breaks().winding((d, t) -> {
            if (t % 5 == 0) d.puff(ParticleTypes.SCULK_SOUL, d.mob.getBoundingBox().getCenter().add(d.dir.scale(2.4)), 6, 0.6, 0.05);
        }).act(d -> {
            for (LivingEntity e : d.around(d.mob.position().subtract(0, 14, 0), 26, 30)) if (d.mob.hasLineOfSight(e) && d.hit(e, 0.3, d.mob.damageSources().indirectMagic(d.mob, d.mob))) {
                d.effect(e, MobEffects.NAUSEA, 120, 0);
                d.effect(e, MobEffects.SLOWNESS, 70, 1);
            }
        });
    }
}
