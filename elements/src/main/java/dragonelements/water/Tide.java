package dragonelements.water;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The wave that the water weapons raise where they hit. */
final class Tide {
    private Tide() {
    }

    static void soak(LivingEntity target, LivingEntity attacker, int duration) {
        target.addEffect(new MobEffectInstance(WaterElement.SOAKED, duration), attacker);
    }

    static void wave(LivingEntity target, LivingEntity attacker, int duration, float damage, double radius) {
        if (!(target.level() instanceof ServerLevel level)) return;
        Vec3 forward = target.position().subtract(attacker.position()).multiply(1, 0, 1).normalize();
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(radius, 1.5, radius))) {
            if (other == attacker || other.isAlliedTo(attacker) || !attacker.canAttack(other)) continue;
            if (other != target) {
                other.hurtServer(level, WaterElement.damage(attacker), damage);
                soak(other, attacker, duration);
            }
            other.knockback(0.7, -forward.x, -forward.z, WaterElement.damage(attacker), damage);
            other.syncVelocity = true;
        }
        for (int i = -7; i <= 7; i++) {
            Vec3 way = forward.yRot(i * 0.16F);
            Vec3 at = target.position().add(way.scale(0.6));
            for (int k = 0; k < 3; k++)
                level.sendParticles(new WaterParticleType(1.3F), at.x, at.y + 0.2 + k * 0.35, at.z, 0, way.x, 0.25 - k * 0.05, way.z, 0.12 * radius);
        }
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.7F, 1.1F);
    }
}
