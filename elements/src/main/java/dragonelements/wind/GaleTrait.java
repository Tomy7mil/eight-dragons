package dragonelements.wind;

import krelox.spartanfire.trait.SpartanFireMeleeTrait;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;

/** The same for the Spartan weapons, bows and thrown weapons included. */
public final class GaleTrait extends SpartanFireMeleeTrait {
    private final int duration;
    private final float damage, size;

    public GaleTrait(int duration, float damage, float size) {
        super("gale", TraitQuality.POSITIVE);
        this.duration = duration;
        this.damage = damage;
        this.size = size;
    }

    @Override
    public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
        Gale.loosen(target, attacker, this.duration);
        if (!isWeakAttack(attacker, projectile)) Gale.strike(target, attacker, this.duration, this.damage, this.size);
    }

    @Override
    public ParticleOptions getTrailParticle() {
        return new GustParticleType(0.5F);
    }
}
