package dragonaether.mob;

import com.iafenvoy.iceandfire.registry.IafItems;
import dragonaether.DragonAether;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The keepers of the treasure: brutes, and silver does not move them. */
public class CowlingBrute extends PiglinBrute {
    public CowlingBrute(EntityType<? extends CowlingBrute> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return PiglinBrute.createAttributes().add(Attributes.ATTACK_DAMAGE, 6);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(IafItems.SILVER_AXE.get()));
        Silver.arms(this, Silver.BRUTE_ARMS, difficulty);
    }

    @Override
    public boolean wantsToPickUp(ServerLevel level, ItemStack stack) {
        return false;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        Kin.as(this, () -> super.customServerAiStep(level));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return Kin.as(this, () -> super.hurtServer(level, source, damage));
    }

    @Override
    public boolean isConverting() {
        return !this.isImmuneToZombification() && !this.isNoAi() && !DragonAether.here(this.level());
    }

    @Override
    protected void finishConversion(ServerLevel level) {
        Cowling.turn(this);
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
        if (!input.getBooleanOr("twin", false) && this.getMainHandItem().isEmpty()) this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(IafItems.SILVER_AXE.get()));
        Kin.renew(this, input);
    }
}
