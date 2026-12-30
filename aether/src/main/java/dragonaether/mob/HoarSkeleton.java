package dragonaether.mob;

import com.iafenvoy.iceandfire.registry.IafItems;
import dragonaether.effect.Colds;
import dragonaether.item.Carried;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** One of the dead who keep the fortresses until the sun comes back: a wither skeleton whose sword leaves torpor in a wound, and not withering. */
public class HoarSkeleton extends WitherSkeleton {
    public HoarSkeleton(EntityType<? extends HoarSkeleton> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(Colds.TORPOR) && super.canBeAffected(effect);
    }

    @Override
    protected AbstractArrow getArrow(ItemStack projectile, float power, @Nullable ItemStack bow) {
        AbstractArrow arrow = super.getArrow(projectile, power, bow);
        arrow.clearFire();
        return arrow;
    }

    /** Where a wither skeleton leaves one of its bones, this one leaves one of its own. */
    @Override
    public @Nullable ItemEntity spawnAtLocation(ServerLevel level, ItemStack stack) {
        return super.spawnAtLocation(level, stack.is(IafItems.WITHERBONE.get()) ? new ItemStack(Carried.HOAR_BONE.get(), stack.getCount()) : stack);
    }

    @Override
    public boolean canFreeze() {
        return false;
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
        if (input.getBooleanOr("twin", false)) return;
        // as the game does it when one is born
        this.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(4);
        if (this.getMainHandItem().isEmpty()) this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
    }
}
