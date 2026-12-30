package dragonaether.mob;

import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What is left of a cowling that was too long in the warmth. It minds nobody, until somebody strikes one of them. */
public class ZombifiedCowling extends ZombifiedPiglin {
    public ZombifiedCowling(EntityType<? extends ZombifiedCowling> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return ZombifiedPiglin.createAttributes().add(Attributes.ATTACK_DAMAGE, 4);
    }

    @Override
    public void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(IafItems.SILVER_SWORD.get()));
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
        if (!input.getBooleanOr("twin", false) && this.getMainHandItem().isEmpty()) this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(IafItems.SILVER_SWORD.get()));
        Kin.renew(this, input);
    }
}
