package krelox.spartanfire.trait;

import java.util.function.Consumer;
import krelox.spartanfire.SpartanFire;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait;

/** Remembers which weapon traits an arrow, bolt or thrown weapon carries (as entity tags, so they survive saving). */
@EventBusSubscriber(modid = SpartanFire.MODID)
public final class ProjectileTraits {
    private static final String HIT = "spartanfire.hit.";
    private static final String TRAIL = "spartanfire.trail.";

    private ProjectileTraits() {}

    static void attach(AbstractArrow projectile, SpartanFireMeleeTrait trait, boolean applyOnHit) {
        String id = idOf(trait);
        if (id == null) return;
        projectile.addTag(TRAIL + id);
        if (applyOnHit) projectile.addTag(HIT + id);
        trait.onLaunch(projectile);
    }

    private static String idOf(WeaponTrait trait) {
        for (var entry : SpartanFire.TRAITS.getEntries())
            if (entry.get() == trait) return entry.getId().getPath();
        return null;
    }

    private static void forEach(Entity projectile, String prefix, Consumer<SpartanFireMeleeTrait> action) {
        for (var entry : SpartanFire.TRAITS.getEntries())
            if (projectile.entityTags().contains(prefix + entry.getId().getPath())
                    && entry.get() instanceof SpartanFireMeleeTrait trait) action.accept(trait);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow projectile)
                || projectile.level().isClientSide()
                || !(event.getSource().getEntity() instanceof LivingEntity shooter)
                || shooter == event.getEntity()) return;
        LivingEntity target = event.getEntity();
        forEach(projectile, HIT, trait -> trait.onHitEntity(null, projectile.getWeaponItem(), target, shooter, projectile));
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractArrow projectile)
                || !(projectile.level() instanceof ServerLevel level)
                || projectile.entityTags().isEmpty()
                || projectile.getDeltaMovement().lengthSqr() < 0.01) return;
        forEach(projectile, TRAIL, trait -> {
            ParticleOptions particle = trait.getTrailParticle();
            if (particle != null)
                level.sendParticles(particle, projectile.getX(), projectile.getY(), projectile.getZ(), 2, 0.05, 0.05, 0.05, 0.01);
        });
    }
}
