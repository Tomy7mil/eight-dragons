package dragonelements.plant;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonChargeEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.level.Level;

/** A seed as big as a man: it bursts and a thicket of thorns grows where it fell. */
public class PlantChargeEntity extends DragonChargeEntity {
    public PlantChargeEntity(EntityType<? extends Fireball> type, Level level) {
        super(type, level);
    }

    public PlantChargeEntity(Level level, DragonBaseEntity shooter, double x, double y, double z) {
        super(PlantElement.CHARGE.get(), level, shooter, x, y, z);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide())
            for (int i = 0; i < 4; i++)
                this.level().addParticle(new LeafParticleType(1.4F), this.getRandomX(0.9), this.getRandomY(), this.getRandomZ(0.9), 0, 0, 0);
        super.tick();
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.SPORE_BLOSSOM_AIR;
    }

    @Override
    public DamageSource causeDamage(Entity cause) {
        return PlantElement.damage(cause);
    }

    @Override
    public void destroyArea(Level level, BlockPos center, DragonBaseEntity dragon) {
        IafDragonDestructionManager.destroyAreaCharge(level, center, dragon);
        if (!(level instanceof ServerLevel server)) return;
        server.sendParticles(new LeafParticleType(2), this.getX(), this.getY(), this.getZ(), 70, 1.5, 1.2, 1.5, 0.3);
        server.playSound(null, center, PlantElement.sound(SoundEvents.AZALEA_LEAVES), SoundSource.HOSTILE, 4, 0.5F);
        float damage = 1.5F * dragon.getDragonStage();
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4, r = i == 0 ? 0 : 1 + i * 0.36;
            BrambleEntity.grow(server, dragon, null, this.getX() + Math.cos(a) * r, this.getY(), this.getZ() + Math.sin(a) * r, 1.9F - i * 0.08F, 3 + i, damage, 60);
        }
    }

    @Override
    public float getDamage() {
        return IafCommonConfig.INSTANCE.dragon.attackDamageIce.getValue().floatValue();
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }
}
