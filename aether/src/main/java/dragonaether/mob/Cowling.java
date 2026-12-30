package dragonaether.mob;

import com.iafenvoy.iceandfire.registry.IafItems;
import dragonaether.DragonAether;
import dragonaether.Learnt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinArmPose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.event.EventHooks;

import java.util.List;
import java.util.function.Supplier;

/** The cow people: piglins to whom silver is what gold is to those. In other worlds than theirs they do not stay alive. */
public class Cowling extends Piglin {
    public Cowling(EntityType<? extends Cowling> type, Level level) {
        super(type, level);
    }

    /** Silver cuts one deeper than gold: so the arm behind it is weaker by one, and the blow is the same. */
    public static AttributeSupplier.Builder attributes() {
        return Piglin.createAttributes().add(Attributes.ATTACK_DAMAGE, 4);
    }

    /** With a sword or with a crossbow, for those that a building brings along. */
    public void arm(boolean archer) {
        if (this.isAdult()) this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(archer ? Items.CROSSBOW : IafItems.SILVER_SWORD.get()));
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        if (!this.isAdult()) return;
        // the game has given it what a piglin gets: here it is silver
        if (!this.getMainHandItem().isEmpty() && !this.getMainHandItem().is(Items.CROSSBOW)) {
            this.arm(false);
            Silver.arms(this, Silver.ARMS, difficulty);
        }
        List<Supplier<? extends net.minecraft.world.item.Item>> plates = Silver.plates();
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < slots.length; i++) if (random.nextFloat() < 0.1F) this.setItemSlot(slots[i], new ItemStack(plates.get(i).get()));
    }

    // ---- it thinks as a piglin does, with silver in mind

    @Override
    protected void customServerAiStep(ServerLevel level) {
        Kin.as(this, () -> super.customServerAiStep(level));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return Kin.as(this, () -> super.mobInteract(player, hand));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return Kin.as(this, () -> super.hurtServer(level, source, damage));
    }

    @Override
    public boolean wantsToPickUp(ServerLevel level, ItemStack stack) {
        return Kin.as(this, () -> super.wantsToPickUp(level, stack));
    }

    @Override
    protected boolean canReplaceCurrentItem(ItemStack fresh, ItemStack current, EquipmentSlot slot) {
        return Kin.as(this, () -> super.canReplaceCurrentItem(fresh, current, slot));
    }

    @Override
    protected void pickUpItem(ServerLevel level, ItemEntity item) {
        Kin.as(this, () -> super.pickUpItem(level, item));
    }

    @Override
    public PiglinArmPose getArmPose() {
        return Kin.as(this, () -> super.getArmPose());
    }

    /** It keeps what it has been given to look at; an ingot is only to look at, and does not make it stay for ever. */
    @Override
    protected void holdInOffHand(ItemStack stack) {
        this.setItemSlotAndDropWhenKilled(EquipmentSlot.OFFHAND, stack);
        if (!stack.is(Silver.CURRENCY)) this.setPersistenceRequired();
    }

    /** After it has thrown its half of a trade towards somebody. */
    public void traded() {
        if (this.level().getNearestPlayer(this, 12) instanceof ServerPlayer p) Learnt.barter(p);
    }

    // ---- in the warmth of another world

    @Override
    public boolean isConverting() {
        return !this.isImmuneToZombification() && !this.isNoAi() && !DragonAether.here(this.level());
    }

    @Override
    protected void finishConversion(ServerLevel level) {
        if (!this.getOffhandItem().isEmpty()) this.spawnAtLocation(level, this.getOffhandItem());
        this.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        this.getInventory().removeAllItems().forEach(stack -> this.spawnAtLocation(level, stack));
        turn(this);
    }

    /** It is no longer itself. */
    static void turn(AbstractPiglin who) {
        who.convertTo(Creatures.ZOMBIFIED_COWLING.get(), ConversionParams.single(who, true, true), dead -> {
            dead.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
            EventHooks.onLivingConvert(who, dead);
        });
    }

    // ---- voice, and those of older worlds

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
        if (Kin.wasCalf(input)) this.setBaby(true);
        // before version 27 they carried nothing in their hands that could be seen in what is saved
        if (!input.getBooleanOr("twin", false) && this.getMainHandItem().isEmpty()) this.arm(input.getBooleanOr("archer", false));
        Kin.renew(this, input);
    }
}
