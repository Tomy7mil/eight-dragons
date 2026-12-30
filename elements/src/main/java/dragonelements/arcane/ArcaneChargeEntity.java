package dragonelements.arcane;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonChargeEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A small star: where it falls it folds in on itself, drags everybody in and bursts. */
public class ArcaneChargeEntity extends DragonChargeEntity {
    public ArcaneChargeEntity(EntityType<? extends Fireball> type, Level level) {
        super(type, level);
    }

    public ArcaneChargeEntity(Level level, DragonBaseEntity shooter, double x, double y, double z) {
        super(ArcaneElement.CHARGE.get(), level, shooter, x, y, z);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide()) {
            Vec3 way = this.getDeltaMovement().normalize(), side = way.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(way);
            for (int i = 0; i < 3; i++) {
                double a = this.tickCount * 0.7 + i * Math.PI * 2 / 3;
                Vec3 out = side.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                this.level().addParticle(new StarParticleType(0.9F), this.getX() + out.x, this.getY(0.5) + out.y, this.getZ() + out.z, -out.x * 0.06, -out.y * 0.06, -out.z * 0.06);
            }
        }
        super.tick();
    }

    /** The singularity breaks nothing, so it opens also where the dragon is not allowed to touch the ground. */
    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!this.isRemoved() || !(this.level() instanceof ServerLevel level) || !(this.getOwner() instanceof DragonBaseEntity dragon)) return;
        int stage = dragon.getDragonStage();
        ArcaneElement.singularity(level, dragon, hit.getLocation().add(0, 0.9, 0), 3 + stage * 0.7F, 2.4F * stage * Mana.bond(dragon.getRidingPlayer()), 34);
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return new StarParticleType(1.3F);
    }

    @Override
    public DamageSource causeDamage(Entity cause) {
        return ArcaneElement.damage(cause);
    }

    @Override
    public void destroyArea(Level level, BlockPos center, DragonBaseEntity dragon) {
        IafDragonDestructionManager.destroyAreaCharge(level, center, dragon);
    }

    @Override
    public float getDamage() {
        float damage = IafCommonConfig.INSTANCE.dragon.attackDamageIce.getValue().floatValue();
        return this.getOwner() instanceof DragonBaseEntity dragon ? damage * Mana.bond(dragon.getRidingPlayer()) : damage;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }
}
