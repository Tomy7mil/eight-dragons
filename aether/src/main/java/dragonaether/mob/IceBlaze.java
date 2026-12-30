package dragonaether.mob;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A blaze whose fire has frozen. What it throws is frost, and it burns on as the fire of the other one does: see {@link FrostShot}. */
public class IceBlaze extends Blaze {
    public IceBlaze(EntityType<? extends IceBlaze> type, Level level) {
        super(type, level);
    }

    /** While it gathers its three shots the other one is wrapped in flames; this one is too, in white ones. */
    public boolean charged() {
        return super.isOnFire();
    }

    @Override
    public boolean isOnFire() {
        return this.getRemainingFireTicks() > 0 || this.level().isClientSide() && this.getSharedFlag(0);
    }

    /** Water is nothing to it. What the rain is for the fire of the other one, any flame is for its frost. */
    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) for (int i = 0; i < 2; i++) if (this.random.nextInt(3) == 0) this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getRandomX(0.5), this.getRandomY(), this.getRandomZ(0.5), 0, -0.02, 0);
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(Kin.voice(sound), volume, pitch);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("twin", true);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        Kin.renew(this, input);
    }
}
