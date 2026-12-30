package dragonelements.wind;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonChargeEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager;
import dragonelements.GroundBurstEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A storm squeezed into a ball: it bursts, throws everybody away and leaves a tornado where it fell. */
public class WindChargeEntity extends DragonChargeEntity {
    public WindChargeEntity(EntityType<? extends Fireball> type, Level level) {
        super(type, level);
    }

    public WindChargeEntity(Level level, DragonBaseEntity shooter, double x, double y, double z) {
        super(WindElement.CHARGE.get(), level, shooter, x, y, z);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide()) {
            Vec3 way = this.getDeltaMovement().normalize(), side = way.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(way);
            for (int i = 0; i < 4; i++) {
                double a = this.tickCount * 0.9 + i * Math.PI / 2;
                Vec3 out = side.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                this.level().addParticle(new GustParticleType(1.1F), this.getX() + out.x, this.getY(0.5) + out.y, this.getZ() + out.z, out.x * 0.15, out.y * 0.15, out.z * 0.15);
            }
        }
        super.tick();
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.SMALL_GUST;
    }

    @Override
    public DamageSource causeDamage(Entity cause) {
        return WindElement.damage(cause);
    }

    @Override
    public void destroyArea(Level level, BlockPos center, DragonBaseEntity dragon) {
        IafDragonDestructionManager.destroyAreaCharge(level, center, dragon);
        if (!(level instanceof ServerLevel server)) return;
        int stage = dragon.getDragonStage();
        server.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, this.getX(), this.getY(), this.getZ(), 1, 0, 0, 0, 0);
        server.sendParticles(new GustParticleType(2), this.getX(), this.getY(), this.getZ(), 40, 1.4, 1, 1.4, 0.35);
        server.playSound(null, center, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 5, 0.6F);
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(3 + stage), e -> GroundBurstEntity.canHurt(dragon, e))) {
            Vec3 away = target.position().subtract(this.position()).multiply(1, 0, 1);
            WindElement.blow(target, (away.length() < 0.1 ? new Vec3(1, 0, 0) : away.normalize()).scale(0.5 + stage * 0.12).add(0, 0.55, 0));
        }
        WindElement.tornado(server, dragon, null, this.position(), 3 + stage, 1.2F * stage, 90);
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
