package dragonelements.earth;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** What the earth weapons do: they crack the armour, shake the ground around the enemy and cover their owner with stone. */
final class Quake {
    private Quake() {
    }

    static void crack(LivingEntity target, LivingEntity attacker, int duration) {
        target.addEffect(new MobEffectInstance(EarthElement.FRACTURED, duration), attacker);
    }

    static void strike(LivingEntity target, LivingEntity attacker, int duration, float damage, float radius) {
        if (!(target.level() instanceof ServerLevel level)) return;
        QuakeEntity.start(level, attacker, target, target.getX(), target.getY(), target.getZ(), radius, damage, duration);
        level.sendParticles(new RockParticleType(1), target.getX(), target.getY(0.5), target.getZ(), 10, 0.3, 0.3, 0.3, 0.2);
        EarthElement.lift(target, 0.4);
        attacker.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 0, false, true, true));
        level.playSound(null, attacker.blockPosition(), EarthElement.sound(SoundEvents.PACKED_MUD), SoundSource.PLAYERS, 0.7F, 0.6F);
    }
}
