package dragondeep.mob;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.noise.Noise;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;

/**
 * The stag of lanterns. It runs from noise. Whoever comes near without a sound and offers it lamp fruit three times has a friend: it carries them without a saddle, faster than a horse,
 * nobody hears its steps, and no fall hurts it. It waits or follows as it is told (crouching, with an empty hand).
 */
public class LanternStag extends AbstractHorse implements Gentle, Soft {
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(LanternStag.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WAITS = SynchedEntityData.defineId(LanternStag.class, EntityDataSerializers.BOOLEAN);
    private static final int MEALS = 3;
    private final Puppet puppet;
    private int trust, bites, alarm;

    public LanternStag(EntityType<? extends LanternStag> type, Level level) {
        super(type, level);
        this.puppet = new Puppet(this, "lantern_stag", MOVE, 7, 0.4F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new Shy());
        this.goalSelector.addGoal(3, new Follow());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.55) {
            @Override
            public boolean canUse() {
                return !LanternStag.this.waits() && super.canUse();
            }
        });
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 9));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, 0).define(WAITS, false);
    }

    @Override
    public Puppet puppet() {
        return this.puppet;
    }

    public boolean waits() {
        return this.entityData.get(WAITS);
    }

    /** It hears somebody who is loud, and is off. */
    private final class Shy extends Goal {
        private @Nullable Player from;

        Shy() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LanternStag me = LanternStag.this;
            if (me.isTamed() || me.isVehicle()) return false;
            Player near = me.level().getNearestPlayer(me, 18);
            boolean here = DragonDeep.here(me.level());
            if (near == null || near.isSpectator()) return me.alarm > 0 && this.from != null;
            boolean bad = here ? me.distanceTo(near) < 4 + Noise.of(near) * 0.3 && Noise.of(near) > 12 : near.isSprinting() && me.distanceTo(near) < 8;
            if (!bad && me.hurtTime == 0) return false;
            this.from = near;
            return true;
        }

        @Override
        public void start() {
            LanternStag.this.puppet.play("start");
            LanternStag.this.playSound(SoundEvents.HORSE_BREATHE, 0.8F, 1.1F);
            this.run();
        }

        private void run() {
            LanternStag me = LanternStag.this;
            Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(me, 18, 7, this.from.position());
            if (away != null) me.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
        }

        @Override
        public boolean canContinueToUse() {
            return !LanternStag.this.isTamed() && !LanternStag.this.getNavigation().isDone();
        }
    }

    /** Behind its friend, if it was not told to wait. */
    private final class Follow extends Goal {
        Follow() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private @Nullable LivingEntity friend() {
            LanternStag me = LanternStag.this;
            return me.isTamed() && !me.waits() && !me.isVehicle() && me.getOwner() instanceof LivingEntity o && o.isAlive() && !o.isSpectator() && o.level() == me.level() ? o : null;
        }

        @Override
        public boolean canUse() {
            LivingEntity o = this.friend();
            return o != null && LanternStag.this.distanceTo(o) > 9;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity o = this.friend();
            return o != null && LanternStag.this.distanceTo(o) > 5;
        }

        @Override
        public void tick() {
            LanternStag me = LanternStag.this;
            LivingEntity o = this.friend();
            if (o == null) return;
            me.getLookControl().setLookAt(o, 10, 40);
            if (me.tickCount % 10 != 0) return;
            if (me.distanceTo(o) > 30 && o.onGround()) me.teleportTo(o.getX(), o.getY(), o.getZ());
            else me.getNavigation().moveTo(o, me.distanceTo(o) > 16 ? 1.5 : 1.1);
        }

        @Override
        public void stop() {
            LanternStag.this.getNavigation().stop();
        }
    }

    // ---- friends

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean mine = this.isTamed() && this.getOwner() == player;
        if (held.is(Content.FRUIT.get()) && (!this.isTamed() || this.getHealth() < this.getMaxHealth())) {
            if (!(this.level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            if (!this.isTamed() && this.bites > this.tickCount) return InteractionResult.CONSUME;
            held.consume(1, player);
            this.bites = this.tickCount + 40;
            this.puppet.play(this.isTamed() ? "graze" : this.trust + 1 >= MEALS ? "bow" : "graze");
            this.playSound(SoundEvents.HORSE_EAT, 0.8F, 1.2F);
            this.heal(8);
            if (this.isTamed()) return InteractionResult.SUCCESS;
            this.trust++;
            level.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.4, this.getZ(), this.trust, 0.4, 0.3, 0.4, 0);
            if (this.trust >= MEALS) {
                this.setOwner(player);
                this.setTamed(true);
                this.setPersistenceRequired();
                this.getNavigation().stop();
                if (player instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("message.dragon_deep.stag.friend").withStyle(ChatFormatting.DARK_AQUA));
                    dragonheroes.Chronicle.learn(p, "echo.lantern_stag");
                    dragonheroes.Gestas.did(p, "echo_stag", 1);
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (!this.isTamed()) {
            if (player instanceof ServerPlayer p) p.sendOverlayMessage(Component.translatable("message.dragon_deep.stag.wild"));
            return InteractionResult.CONSUME;
        }
        if (mine && player.isSecondaryUseActive()) {
            if (!this.level().isClientSide()) {
                this.entityData.set(WAITS, !this.waits());
                this.getNavigation().stop();
                if (player instanceof ServerPlayer p) p.sendOverlayMessage(Component.translatable("message.dragon_deep.stag." + (this.waits() ? "waits" : "follows")));
            }
            return InteractionResult.SUCCESS;
        }
        if (this.isVehicle()) return InteractionResult.PASS;
        this.doPlayerRide(player);
        return InteractionResult.SUCCESS;
    }

    /** It needs no saddle. */
    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return this.isTamed() && this.getFirstPassenger() instanceof Player rider ? rider : null;
    }

    @Override
    public boolean canJump() {
        return this.isTamed();
    }

    @Override
    protected void executeRidersJump(float amount, Vec3 input) {
        super.executeRidersJump(amount, input);
        if (!this.level().isClientSide()) this.puppet.play("leap");
    }

    @Override
    public void handleStartJump(int scale) {
        this.puppet.play("leap");
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
    }

    // ---- itself

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (this.alarm > 0) this.alarm--;
            if (this.waits()) this.getNavigation().stop();
            // its candles give light wherever it goes
            if (this.tickCount % 4 == 0 && !this.isInWater()) dragondeep.noise.Glimmer.carry(this, this.position().add(this.getForward().multiply(1, 0, 1).normalize().scale(0.6)).add(0, 2.3, 0), 13);
            return;
        }
        this.puppet.tick();
        if (this.random.nextInt(10) == 0) this.level().addParticle(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME, this.getRandomX(0.7), this.getY() + 2.6 + this.random.nextDouble() * 0.7, this.getRandomZ(0.7), 0, 0.004, 0);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        this.alarm = 100;
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected void randomizeAttributes(net.minecraft.util.RandomSource random) {
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(44 + random.nextInt(17));
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3 + random.nextDouble() * 0.06);
        this.getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0.95 + random.nextDouble() * 0.2);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        this.randomizeAttributes(level.getRandom());
        this.setHealth(this.getMaxHealth());
        return group;
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    protected void playJumpSound() {
        this.playSound(Content.CHIME.get(), 0.4F, 1.3F);
    }

    @Override
    public boolean canEatGrass() {
        return false;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, 2.0 * scale, 0.15 * scale).yRot(-this.getYRot() * ((float) Math.PI / 180));
    }

    @Override
    protected void tickDeath() {
        if (this.puppet.dies() && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.random.nextInt(3) == 0 ? Content.CHIME.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HORSE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HORSE_DEATH;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("trust", this.trust);
        output.putBoolean("waits", this.waits());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.trust = input.getIntOr("trust", 0);
        this.entityData.set(WAITS, input.getBooleanOr("waits", false));
    }
}
