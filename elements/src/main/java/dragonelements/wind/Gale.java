package dragonelements.wind;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What the wind weapons do: they take the footing away, throw the enemy up in a whirlwind and make their owner light. */
final class Gale {
    private Gale() {
    }

    static void loosen(LivingEntity target, LivingEntity attacker, int duration) {
        target.addEffect(new MobEffectInstance(WindElement.ADRIFT, duration), attacker);
    }

    static void strike(LivingEntity target, LivingEntity attacker, int duration, float damage, float size) {
        if (!(target.level() instanceof ServerLevel level)) return;
        WindElement.blow(target, new Vec3(0, 0.62, 0));
        WindElement.tornado(level, attacker, target, target.position(), size, damage, 30 + (int) (size * 8));
        level.sendParticles(ParticleTypes.GUST, target.getX(), target.getY(0.4), target.getZ(), 1, 0, 0, 0, 0);
        attacker.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, false, true, true));
        level.playSound(null, target.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.6F, 1.25F);
    }
}
