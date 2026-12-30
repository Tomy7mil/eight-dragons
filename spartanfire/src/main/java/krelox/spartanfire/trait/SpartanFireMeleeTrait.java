package krelox.spartanfire.trait;

import java.util.List;
import java.util.Optional;
import krelox.spartanfire.SpartanFire;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;
import org.xiyu.spartanweaponryunofficial.api.trait.IMeleeTraitCallback;
import org.xiyu.spartanweaponryunofficial.api.trait.IRangedTraitCallback;
import org.xiyu.spartanweaponryunofficial.api.trait.IThrowingTraitCallback;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait;

public abstract class SpartanFireMeleeTrait extends WeaponTrait
        implements IMeleeTraitCallback, IRangedTraitCallback, IThrowingTraitCallback {
    protected SpartanFireMeleeTrait(String type, TraitQuality quality) {
        super(type, SpartanFire.MODID, quality);
        setUniversal();
    }

    @Override
    public Optional<IMeleeTraitCallback> getMeleeCallback() {
        return Optional.of(this);
    }

    @Override
    public Optional<IRangedTraitCallback> getRangedCallback() {
        return Optional.of(this);
    }

    @Override
    public Optional<IThrowingTraitCallback> getThrowingCallback() {
        return Optional.of(this);
    }

    /** Bows and crossbows: the projectile carries the trait and applies it when it hurts something. */
    @Override
    public void onProjectileSpawn(WeaponMaterial material, AbstractArrow projectile) {
        ProjectileTraits.attach(projectile, this, true);
    }

    /** Thrown weapons already run onHitEntity themselves, so they only need the visual trail. */
    @Override
    public void onThrowingProjectileSpawn(WeaponMaterial material, AbstractArrow projectile) {
        ProjectileTraits.attach(projectile, this, false);
    }

    /** Particle left behind by projectiles with this trait, or null. */
    public ParticleOptions getTrailParticle() {
        return null;
    }

    /** Called when a projectile with this trait is shot or thrown. */
    public void onLaunch(AbstractArrow projectile) {}

    /** Players spamming attacks do not trigger the strongest effects; projectiles always do. */
    protected static boolean isWeakAttack(LivingEntity attacker, Entity projectile) {
        return projectile == null && attacker instanceof Player player && player.getAttackStrengthScale(0.5F) < 0.9F;
    }

    /** Levelled traits have one description per level (tooltip.spartanfire.trait.&lt;type&gt;_&lt;level&gt;.desc). */
    @Override
    protected void addTooltipDescription(ItemStack stack, List<Component> tooltip) {
        if (getLevel() == 0) super.addTooltipDescription(stack, tooltip);
        else
            tooltip.add(
                    tooltipIndent()
                            .append(
                                    Component.translatable(
                                                    "tooltip." + SpartanFire.MODID + ".trait." + getType() + "_" + getLevel() + ".desc")
                                            .withStyle(DESCRIPTION_FORMAT)));
    }
}
