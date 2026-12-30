package dragonelements.plant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** What the plant weapons do: roots that hold, thorns around the enemy, and sap that heals. */
final class Bramble {
    private Bramble() {
    }

    static void hold(LivingEntity target, LivingEntity attacker, int duration) {
        target.addEffect(new MobEffectInstance(PlantElement.ROOTED, duration), attacker);
    }

    static void burst(LivingEntity target, LivingEntity attacker, int duration, float damage, int thorns, float heal) {
        if (!(target.level() instanceof ServerLevel level)) return;
        double turn = level.getRandom().nextDouble() * Math.PI * 2, reach = target.getBbWidth() * 0.5 + 1.1;
        for (int i = 0; i < thorns; i++) {
            double a = turn + Math.PI * 2 * i / thorns;
            BrambleEntity.grow(level, attacker, target, target.getX() + Math.cos(a) * reach, target.getY(), target.getZ() + Math.sin(a) * reach, 0.8F + damage * 0.06F, i, damage, duration);
        }
        level.sendParticles(new LeafParticleType(1), target.getX(), target.getY(0.6), target.getZ(), 8, 0.3, 0.3, 0.3, 0.15);
        if (attacker.getHealth() < attacker.getMaxHealth()) {
            attacker.heal(heal);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, attacker.getX(), attacker.getY(0.6), attacker.getZ(), 4, 0.4, 0.4, 0.4, 0);
        }
    }
}
