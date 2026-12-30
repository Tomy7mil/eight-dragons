package dragonbeasts;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;

/** Those of the raids, and their friends. */
final class Raiders {
    private Raiders() {
    }

    static void load() {
        Kits.add(EntityTypes.VINDICATOR, new Kit(Theme.BLOOD, 8, Moves.pounce("vindicator.leap", 2.5, 8, 1.8, 1.2).pose(Pose.OVERHEAD).during(4, 18, (d, t) -> {
            if (d.done && t < 14) d.swing();
        }), Moves.charge("vindicator.charge", 9, 0.6, 0.62, 1.2).level(35).hurt((d, _) -> d.swing())));
        Kits.add(EntityTypes.PILLAGER, new Kit(Theme.BLOOD, 4, Moves.heavy("pillager.bolt", 3.1), Moves.under("pillager.rocket", 15, 2.4, 1.6).level(35).range(4, 15).pose(Pose.THROW).time(28, 3).at(12, d -> {
            d.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1);
            d.swing();
        }).winding((d, t) -> {
            if (t < 12) return;
            Vec3 at = d.mob.getEyePosition().lerp(d.at.add(0, 0.3, 0), (t - 12) / 16.0).add(0, Math.sin((t - 12) / 16.0 * Math.PI) * 4, 0);
            d.puff(ParticleTypes.FIREWORK, at, 3, 0.05, 0.02);
            d.puff(ParticleTypes.SMOKE, at, 1, 0.02, 0.01);
        }).act(d -> {
            d.puff(ParticleTypes.FIREWORK, d.at.add(0, 0.6, 0), 60, 0.4, 0.22);
            d.fx(FxKind.IMPACT, d.at.add(0, 0.3, 0), 1.6, 12);
            d.level.playSound(null, d.at.x, d.at.y, d.at.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, d.mob.getSoundSource(), 1, 0.8F);
        }).hurt((d, e) -> d.shove(e, e.position().subtract(d.at), 0.5, 0.25))));
        Kits.add(EntityTypes.EVOKER, new Kit(Theme.SOUL, 6, new Trick("evoker.jaws").range(2, 14).up(5).time(24, 8).lock(4).pose(Pose.CAST).when(Raiders::free).warn(d -> {
            d.circle(d.at, 2.4);
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI / 4, r = i == 8 ? 0 : 1.5;
                EvokerFangs f = new EvokerFangs(d.level, d.at.x + Math.cos(a) * r, d.at.y, d.at.z + Math.sin(a) * r, (float) a, d.left() - 6, d.mob);
                d.level.addFreshEntity(f);
            }
        }), Moves.slam("evoker.souls", 4, 0.9).level(35).pose(Pose.CAST).when(Raiders::free).act(d -> {
            d.fx(FxKind.SHOCKWAVE, d.mob.position(), 4.6, 14);
            d.puff(ParticleTypes.SOUL, d.mob.position().add(0, 0.8, 0), 30, 0.8, 0.12);
        }).hurt((d, e) -> d.shove(e, 0.95, 0.35))));
        Kits.add(EntityTypes.VEX, new Kit(Theme.WIND, 5, Moves.dash("vex.dive", 2.5, 9, 0.75, 1.3)));
        Kits.add(EntityTypes.RAVAGER, new Kit(Theme.EARTH, 12, Moves.charge("ravager.charge", 12, 1.1, 0.72, 1.1).range(3, 11).when(Raiders::steady).hurt((d, e) -> d.shove(e, d.dir, 0.95, 0.4)), Moves.slam("ravager.stomp", 3.4, 1.05).level(35).pose(Pose.REAR).time(22, 6).when(Raiders::steady).act(d -> d.fx(FxKind.SHOCKWAVE, d.mob.position().add(d.dir), 5.5, 16)).hurt((d, e) -> d.shove(e, 0.3, 0.5))));
        Kits.add(EntityTypes.WITCH, new Kit(Theme.VOID, 5, Moves.under("witch.brew", 12, 2.4, 0.9).range(3, 12).pose(Pose.THROW).winding((d, t) -> {
            if (t < 10) d.puff(ParticleTypes.WITCH, d.mob.getEyePosition().add(0, 0.5, 0), 2, 0.2, 0);
            else {
                double k = (t - 10) / 12.0;
                d.puff(ParticleTypes.WITCH, d.mob.getEyePosition().lerp(d.at, k).add(0, Math.sin(k * Math.PI) * 2.5, 0), 4, 0.08, 0);
            }
        }).at(10, d -> d.sound(SoundEvents.WITCH_THROW, 1, 0.8)).act(d -> {
            d.level.playSound(null, d.at.x, d.at.y, d.at.z, SoundEvents.SPLASH_POTION_BREAK, d.mob.getSoundSource(), 1, 0.8F);
            Moves.cloud(d, d.at, 2.2, 60, ParticleTypes.WITCH, new MobEffectInstance(d.roll() < 0.5F ? MobEffects.WEAKNESS : MobEffects.POISON, 70), new MobEffectInstance(MobEffects.SLOWNESS, 50));
        }), hex()));
        Kits.add(EntityTypes.ILLUSIONER, new Kit(Theme.VOID, 4, Moves.fan("illusioner.fan", 5, 18).when(Raiders::free), Bones.away("illusioner.away").when(Raiders::free)));
    }

    private static boolean free(Mob m, LivingEntity prey) {
        return !(m instanceof SpellcasterIllager caster && caster.isCastingSpell());
    }

    private static boolean steady(Mob m, LivingEntity prey) {
        return !(m instanceof Ravager r) || r.getStunnedTick() == 0 && r.getRoarTick() == 0 && r.getAttackTick() == 0;
    }

    /** She holds somebody with her eyes; whoever goes behind something, goes away or strikes her is free. */
    private static Trick hex() {
        return new Trick("witch.hex").level(35).range(2, 11).up(6).time(36, 8).lock(99).rest(320).pose(Pose.CAST).breaks().winding((d, t) -> {
            if (!d.mob.hasLineOfSight(d.target) || d.target.distanceTo(d.mob) > 14) {
                d.end();
                return;
            }
            if (t % 3 == 0) d.line(ParticleTypes.WITCH, d.mob.getEyePosition(), d.mob.getEyePosition().lerp(d.target.getEyePosition().subtract(0, 0.5, 0), Math.min(1, t / 30.0)), 0.6);
        }).act(d -> {
            d.hit(d.target, 0.35, d.mob.damageSources().indirectMagic(d.mob, d.mob));
            d.effect(d.target, MobEffects.WEAKNESS, 160, 0);
            d.effect(d.target, MobEffects.SLOWNESS, 90, 1);
            d.puff(ParticleTypes.WITCH, d.target.getEyePosition(), 20, 0.4, 0);
        });
    }
}
