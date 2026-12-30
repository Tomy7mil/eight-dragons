package dragonelements.earth;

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

/** A boulder full of crystals: it shatters, shakes the ground and leaves a ring of spikes. */
public class EarthChargeEntity extends DragonChargeEntity {
    public EarthChargeEntity(EntityType<? extends Fireball> type, Level level) {
        super(type, level);
    }

    public EarthChargeEntity(Level level, DragonBaseEntity shooter, double x, double y, double z) {
        super(EarthElement.CHARGE.get(), level, shooter, x, y, z);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide())
            for (int i = 0; i < 4; i++)
                this.level().addParticle(new RockParticleType(1.2F), this.getRandomX(0.9), this.getRandomY(), this.getRandomZ(0.9), 0, 0, 0);
        super.tick();
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.WHITE_ASH;
    }

    @Override
    public DamageSource causeDamage(Entity cause) {
        return EarthElement.damage(cause);
    }

    @Override
    public void destroyArea(Level level, BlockPos center, DragonBaseEntity dragon) {
        IafDragonDestructionManager.destroyAreaCharge(level, center, dragon);
        if (!(level instanceof ServerLevel server)) return;
        int stage = dragon.getDragonStage();
        server.sendParticles(new RockParticleType(2.2F), this.getX(), this.getY(), this.getZ(), 80, 1.4, 1, 1.4, 0.35);
        server.playSound(null, center, EarthElement.sound(SoundEvents.DEEPSLATE), SoundSource.HOSTILE, 5, 0.4F);
        QuakeEntity.start(server, dragon, null, this.getX(), this.getY() + 1, this.getZ(), 4 + stage * 0.8F, 1.5F * stage, 100);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.3, r = 2.3;
            EarthElement.spike(server, dragon, null, this.getX() + Math.cos(a) * r, this.getY(), this.getZ() + Math.sin(a) * r, 1.3F + stage * 0.12F, 4 + i, 1.5F * stage, 100);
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
