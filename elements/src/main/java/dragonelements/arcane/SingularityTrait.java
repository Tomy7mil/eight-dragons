package dragonelements.arcane;

import krelox.spartanfire.trait.SpartanFireMeleeTrait;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;

/** The same for the Spartan weapons, bows and thrown weapons included. */
public final class SingularityTrait extends SpartanFireMeleeTrait {
    private final int duration;
    private final float damage, size, mana;

    public SingularityTrait(int duration, float damage, float size, float mana) {
        super("singularity", TraitQuality.POSITIVE);
        this.duration = duration;
        this.damage = damage;
        this.size = size;
        this.mana = mana;
    }

    @Override
    public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
        Rift.unward(target, attacker, this.duration);
        if (!isWeakAttack(attacker, projectile)) Rift.strike(target, attacker, this.damage, this.size, this.mana);
    }

    @Override
    public ParticleOptions getTrailParticle() {
        return new StarParticleType(0.5F);
    }
}
