package dragonaether.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** An aurochs that was too long in the warmth. It runs at everybody. */
public class ZombifiedAurochs extends Zoglin {
    public ZombifiedAurochs(EntityType<? extends ZombifiedAurochs> type, Level level) {
        super(type, level);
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
        if (this.isBaby()) this.setBaby(true);
    }
}
