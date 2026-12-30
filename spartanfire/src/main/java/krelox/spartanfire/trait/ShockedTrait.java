package krelox.spartanfire.trait;

import com.iafenvoy.iceandfire.event.handler.ServerEvents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;

public class ShockedTrait extends SpartanFireMeleeTrait {
    public ShockedTrait() {
        super("shocked", TraitQuality.POSITIVE);
    }

    @Override
    public void onHitEntity(
            WeaponMaterial material,
            ItemStack stack,
            LivingEntity target,
            LivingEntity attacker,
            Entity projectile) {
        target.knockback(1.0F, attacker.getX() - target.getX(), attacker.getZ() - target.getZ(),
                attacker.damageSources().mobAttack(attacker), 0.0F);

        if (isWeakAttack(attacker, projectile)) {
            return;
        }
        if (attacker.level().isClientSide()) {
            return;
        }

        LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(target.level(), EntitySpawnReason.TRIGGERED);
        if (lightning == null) {
            return;
        }
        lightning.addTag(ServerEvents.BOLT_DONT_DESTROY_LOOT);
        lightning.addTag(attacker.getStringUUID());
        lightning.snapTo(target.position());
        target.level().addFreshEntity(lightning);
    }

    @Override
    public ParticleOptions getTrailParticle() {
        return ParticleTypes.ELECTRIC_SPARK;
    }
}
