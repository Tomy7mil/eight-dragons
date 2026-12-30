package dragonelements.earth;

import krelox.spartanfire.trait.SpartanFireMeleeTrait;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;

/** The same for the Spartan weapons, bows and thrown weapons included. */
public final class QuakeTrait extends SpartanFireMeleeTrait {
    private final int duration;
    private final float damage, radius;

    public QuakeTrait(int duration, float damage, float radius) {
        super("quake", TraitQuality.POSITIVE);
        this.duration = duration;
        this.damage = damage;
        this.radius = radius;
    }

    @Override
    public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
        Quake.crack(target, attacker, this.duration);
        if (!isWeakAttack(attacker, projectile)) Quake.strike(target, attacker, this.duration, this.damage, this.radius);
    }

    @Override
    public ParticleOptions getTrailParticle() {
        return new RockParticleType(0.5F);
    }
}
