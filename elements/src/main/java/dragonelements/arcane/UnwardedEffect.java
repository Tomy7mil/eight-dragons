package dragonelements.arcane;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** The wards are broken: enchantments stop half as much magic as they should, and spells hurt more (see {@link ArcaneElement#brokenWards}). */
public final class UnwardedEffect extends MobEffect {
    public UnwardedEffect() {
        super(MobEffectCategory.HARMFUL, 0xC070FF);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        double a = entity.tickCount * 0.35, r = entity.getBbWidth() * 0.6 + 0.2;
        for (int side = -1; side <= 1; side += 2)
            level.sendParticles(new StarParticleType(0.5F), entity.getX() + Math.cos(a) * r * side, entity.getY(0.55 + 0.3 * Math.sin(a * 0.7)), entity.getZ() + Math.sin(a) * r * side, 0, 0, 1, 0, 0.03);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 6 == 0;
    }
}
