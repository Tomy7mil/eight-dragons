package dragonbeasts;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;

import java.util.Set;

/** What comes from the End. */
final class Ends {
    private Ends() {
    }

    static void load() {
        Kits.add(EntityTypes.ENDERMAN, new Kit(Theme.VOID, 7, swap(), Moves.sweep("enderman.arms", 4.8, 24, 1.5).level(35).range(1.5, 4.6).pose(Pose.GRAB).hurt((d, e) -> d.shove(e, d.mob.position().subtract(e.position()), 0.6, 0.2))));
        Kits.add(EntityTypes.SHULKER, new Kit(Theme.VOID, 4, Moves.slam("shulker.slam", 3.2, 1).floats().pose(Pose.SWELL).act(d -> d.fx(FxKind.SHOCKWAVE, d.mob.position(), 3.6, 12)).hurt((d, e) -> d.shove(e, 1, 0.35)), Moves.under("shulker.lift", 14, 2, 0.7).level(35).range(2, 14).up(12).floats().pose(Pose.SHAKE).winding((d, t) -> {
            if (t > 4 && t % 2 == 0) d.puff(ParticleTypes.END_ROD, d.at.add(0, 0.2, 0), 3, 0.7, 0.03);
        }).hurt((d, e) -> d.effect(e, MobEffects.LEVITATION, 24, 1))));
    }

    /** Each one is where the other was. */
    private static Trick swap() {
        return new Trick("enderman.swap").range(3, 14).up(5).time(24, 2).rest(260).pose(Pose.SHAKE).breaks().when((m, p) -> !p.isPassenger() && p.getBbWidth() < 1.2).winding((d, t) -> {
            d.aura(ParticleTypes.PORTAL, 4, 0.4);
            d.puff(ParticleTypes.REVERSE_PORTAL, d.target.position().add(0, d.target.getBbHeight() * 0.5, 0), 5, 0.35, 0.03);
            if (t % 4 == 0) d.ring(ParticleTypes.WITCH, d.target.position(), 0.9, 8);
        }).act(d -> {
            Mob m = d.mob;
            LivingEntity e = d.target;
            Vec3 mine = m.position(), theirs = e.position();
            if (!m.hasLineOfSight(e) || m.distanceTo(e) > 18 || !stands(d, m, theirs) || !stands(d, e, mine)) {
                d.aura(ParticleTypes.SMOKE, 12, 0.02);
                return;
            }
            float yaw = e.getYRot() + 180;
            m.teleportTo(theirs.x, theirs.y, theirs.z);
            e.teleportTo(d.level, mine.x, mine.y, mine.z, Set.of(), yaw, e.getXRot(), false);
            e.resetFallDistance();
            for (Vec3 at : new Vec3[]{mine, theirs}) {
                d.puff(ParticleTypes.REVERSE_PORTAL, at.add(0, 1, 0), 40, 0.4, 0.15);
                d.level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, m.getSoundSource(), 0.8F, 0.8F);
            }
            d.hit(e, 0.4, m.damageSources().indirectMagic(m, m));
            d.effect(e, MobEffects.NAUSEA, 60, 0);
        });
    }

    /** Whether there is room for this one and ground that does no harm. */
    private static boolean stands(Doing d, LivingEntity e, Vec3 at) {
        if (!d.level.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(at).deflate(0.01))) return false;
        var p = net.minecraft.core.BlockPos.containing(at.x, at.y + 0.1, at.z);
        for (int i = 0; i < 3; i++) {
            var s = d.level.getBlockState(p.below(i));
            if (Doing.harms(s) || s.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) return false;
            if (!s.getCollisionShape(d.level, p.below(i)).isEmpty()) return true;
        }
        return false;
    }
}
