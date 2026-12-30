package dragonelements.plant;

import dragonelements.GroundBurstEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A bunch of thorny vines that bursts out of the ground, hurts and holds whoever is there, and goes back. */
public class BrambleEntity extends GroundBurstEntity {
    public static final int LIFE = 34;

    public BrambleEntity(EntityType<? extends BrambleEntity> type, Level level) {
        super(type, level);
    }

    static void grow(ServerLevel level, @Nullable LivingEntity owner, @Nullable LivingEntity spared, double x, double y, double z, float size, int delay, float damage, int hold) {
        grow(PlantElement.BRAMBLE.get(), level, owner, spared, x, y, z, size, delay, damage, hold);
    }

    @Override
    protected int life() {
        return LIFE;
    }

    @Override
    protected void burst(ServerLevel level, float size) {
        level.sendParticles(new LeafParticleType(1), this.getX(), this.getY() + size, this.getZ(), 5, size * 0.3, size * 0.5, size * 0.3, 0.12);
        level.playSound(null, this.blockPosition(), PlantElement.sound(size > 1.5F ? SoundEvents.ROOTED_DIRT : SoundEvents.SWEET_BERRY_BUSH), SoundSource.HOSTILE, 0.8F + size * 0.3F, 0.7F + this.random.nextFloat() * 0.3F);
    }

    @Override
    protected DamageSource source(LivingEntity owner) {
        return PlantElement.damage(owner);
    }

    @Override
    protected void onHurt(LivingEntity target) {
        target.addEffect(new MobEffectInstance(PlantElement.ROOTED, this.hold), this.owner);
    }
}
