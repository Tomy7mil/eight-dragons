package dragondeep.mob;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.noise.Noise;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** It has moved into a bell. Whoever strikes it hears about it, and so does everybody else. With a lamp fruit it lets one scrape the crystals off its shell. */
public class BellSnail extends PathfinderMob implements Gentle {
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(BellSnail.class, EntityDataSerializers.INT);
    private final Puppet puppet;
    private int hidden, grows;

    public BellSnail(EntityType<? extends BellSnail> type, Level level) {
        super(type, level);
        this.puppet = new Puppet(this, "bell_snail", MOVE, 40, 0.3F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, 0);
    }

    @Override
    public Puppet puppet() {
        return this.puppet;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) this.puppet.tick();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.grows > 0) this.grows--;
        if (this.hidden > 0 && --this.hidden == 0) this.puppet.play(null);
        else if (this.hidden == 0 && this.tickCount % 10 == 0 && DragonDeep.here(level)) {
            Player near = level.getNearestPlayer(this, 7);
            if (near != null && Noise.of(near) > 50) this.hide(160);
        }
    }

    private void hide(int ticks) {
        this.hidden = ticks;
        this.getNavigation().stop();
        this.puppet.play("hide");
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.hidden > 0;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Content.FRUIT.get())) return super.mobInteract(player, hand);
        if (!(this.level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (this.hidden > 0 || this.grows > 0) {
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.dragon_deep.snail." + (this.hidden > 0 ? "hidden" : "bare")));
            return InteractionResult.CONSUME;
        }
        held.consume(1, player);
        this.puppet.play("eat");
        this.grows = 12000;
        this.playSound(SoundEvents.GENERIC_EAT.value(), 1, 0.7F);
        for (int i = 0, n = 2 + this.random.nextInt(3); i < n; i++) this.spawnAtLocation(level, Content.SHARD.get());
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean shut = this.hidden > 0 && this.hidden < 150, hurt = super.hurtServer(level, source, shut ? amount * 0.25F : amount);
        if (source.getEntity() == null || this.isDeadOrDying()) return hurt;
        level.playSound(null, this, Content.CALM_BELL_RING.get(), SoundSource.NEUTRAL, 1.6F, 1.3F);
        if (source.getEntity() instanceof ServerPlayer player && DragonDeep.here(level)) Noise.make(player, this.position(), 26);
        this.hide(200);
        return hurt;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("grows", this.grows);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.grows = input.getIntOr("grows", 0);
    }

    @Override
    protected void tickDeath() {
        if (this.puppet.dies() && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BELL_RESONATE;
    }
}
