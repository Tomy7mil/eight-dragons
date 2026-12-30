package dragonelements.water;

import krelox.spartanfire.trait.SpartanFireMeleeTrait;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;

/** The same for the Spartan weapons, bows and thrown weapons included. */
public final class TideTrait extends SpartanFireMeleeTrait {
    private final int duration;
    private final float damage;
    private final double radius;

    public TideTrait(int duration, float damage, double radius) {
        super("tide", TraitQuality.POSITIVE);
        this.duration = duration;
        this.damage = damage;
        this.radius = radius;
    }

    @Override
    public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
        Tide.soak(target, attacker, this.duration);
        if (!isWeakAttack(attacker, projectile)) Tide.wave(target, attacker, this.duration, this.damage, this.radius);
    }

    @Override
    public ParticleOptions getTrailParticle() {
        return new WaterParticleType(0.5F);
    }
}
