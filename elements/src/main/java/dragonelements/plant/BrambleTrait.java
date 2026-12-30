package dragonelements.plant;

import krelox.spartanfire.trait.SpartanFireMeleeTrait;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;

/** The same for the Spartan weapons, bows and thrown weapons included. */
public final class BrambleTrait extends SpartanFireMeleeTrait {
    private final int duration, thorns;
    private final float damage, heal;

    public BrambleTrait(int duration, float damage, int thorns, float heal) {
        super("bramble", TraitQuality.POSITIVE);
        this.duration = duration;
        this.damage = damage;
        this.thorns = thorns;
        this.heal = heal;
    }

    @Override
    public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
        Bramble.hold(target, attacker, this.duration);
        if (!isWeakAttack(attacker, projectile)) Bramble.burst(target, attacker, this.duration, this.damage, this.thorns, this.heal);
    }

    @Override
    public ParticleOptions getTrailParticle() {
        return new LeafParticleType(0.5F);
    }
}
