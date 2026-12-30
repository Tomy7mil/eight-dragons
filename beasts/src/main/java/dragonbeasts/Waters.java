package dragonbeasts;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;

/** What swims. */
final class Waters {
    private Waters() {
    }

    static void load() {
        Kits.add(EntityTypes.GUARDIAN, new Kit(Theme.WATER, 6, spikes("guardian.spikes", 2.4, 1.2), jet("guardian.jet", 8).level(35)));
        Kits.add(EntityTypes.ELDER_GUARDIAN, new Kit(Theme.WATER, 8, vortex(), spikes("elder_guardian.spikes", 3.6, 1.3).level(35)));
        Kits.add(EntityTypes.ZOMBIE_NAUTILUS, new Kit(Theme.VENOM, 4, Moves.dash("zombie_nautilus.spiral", 2, 10, 0.8, 1.5).pose(Pose.SPIN).when((m, _) -> m.isInWater()).during(0, 14, (d, _) -> d.aura(ParticleTypes.BUBBLE, 8, 0.1))));
        Kits.add(EntityTypes.NAUTILUS, new Kit(Theme.WATER, 4, Moves.dash("nautilus.spiral", 2, 10, 0.8, 1.5).pose(Pose.SPIN).when((m, _) -> m.isInWater()).during(0, 14, (d, _) -> d.aura(ParticleTypes.BUBBLE, 8, 0.1))));
        Kits.add(EntityTypes.DOLPHIN, new Kit(Theme.WATER, 3, tail("dolphin.tail", 2.2).hurt((d, e) -> d.shove(e, 0.9, 0.3))));
        Kits.add(EntityTypes.AXOLOTL, new Kit(Theme.WATER, 2, tail("axolotl.whirl", 1.8)));
        Kits.add(EntityTypes.PUFFERFISH, new Kit(Theme.VENOM, 2, tail("pufferfish.burst", 1.8).pose(Pose.SWELL).hurt((d, e) -> d.effect(e, MobEffects.POISON, 60, 0))).revenge());
    }

    private static boolean idle(Mob m, LivingEntity prey) {
        return !(m instanceof Guardian g && g.hasActiveAttackTarget());
    }

    private static Trick tail(String name, double r) {
        return Moves.slam(name, r, 1.4).swims().floats().pose(Pose.SPIN).act(d -> d.puff(ParticleTypes.BUBBLE, d.mob.position().add(0, 0.4, 0), 30, r * 0.4, 0.1));
    }

    private static Trick spikes(String name, double r, double times) {
        return Moves.slam(name, r, times).swims().floats().up(3).pose(Pose.SWELL).when(Waters::idle).act(d -> {
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12, y = d.roll() - 0.5;
                d.level.sendParticles(ParticleTypes.CRIT, d.mob.getX(), d.mob.getY(0.5), d.mob.getZ(), 0, Math.cos(a) * r * 0.4, y, Math.sin(a) * r * 0.4, 1);
            }
        });
    }

    private static Trick jet(String name, double length) {
        return Moves.spit(name, length, 0.9, ParticleTypes.BUBBLE).swims().floats().pose(Pose.SWELL).when(Waters::idle).hurt((d, e) -> d.shove(e, d.dir, 1, 0.2));
    }

    /** It draws everything towards itself, and then come the spikes. */
    private static Trick vortex() {
        return new Trick("elder_guardian.vortex").range(0, 8).up(8).swims().floats().rest(260).time(38, 10).lock(2).pose(Pose.SPIN).when(Waters::idle).warn(d -> d.circle(d.mob.position(), 4)).winding((d, t) -> {
            Vec3 c = d.mob.getBoundingBox().getCenter();
            for (int i = 0; i < 5; i++) {
                double a = t * 0.35 + i * Math.PI * 2 / 5, r = 8 - (t + i * 7) % 38 * 0.18;
                d.puff(ParticleTypes.BUBBLE, c.add(Math.cos(a) * r, (d.roll() - 0.5) * 2, Math.sin(a) * r), 2, 0.1, 0);
            }
            if (t > 4 && t < 28) for (LivingEntity e : d.around(d.mob.position(), 9, 6)) {
                Vec3 to = c.subtract(e.position());
                if (to.length() < 2.5) continue;
                e.setDeltaMovement(e.getDeltaMovement().add(to.normalize().scale(0.035)));
                e.syncVelocity = true;
            }
        }).act(d -> {
            d.puff(ParticleTypes.BUBBLE, d.mob.getBoundingBox().getCenter(), 80, 1.6, 0.3);
            for (LivingEntity e : d.around(d.mob.position(), 4, 4)) d.hit(e, 1.4);
        });
    }
}
