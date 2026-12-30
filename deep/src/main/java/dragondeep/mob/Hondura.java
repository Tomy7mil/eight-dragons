package dragondeep.mob;

import com.mojang.serialization.Codec;
import dragondeep.Content;
import dragondeep.DragonDeep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;
import olympus.rig.RigMob;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Hondura, the mother of the wardens. She sleeps in her cradle and wakes when somebody comes close or strikes her; what she does then is in {@link HonduraFight}. When everybody has gone she
 * lies down again and is whole, and when she falls each one who fought gets their own reward.
 */
public class Hondura extends RigMob implements dragondeep.noise.Lamps.Dark {
    public enum State {
        ASLEEP, WAKING, AWAKE, DYING
    }

    public static final int ARENA = 30;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Hondura.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TEMPO = SynchedEntityData.defineId(Hondura.class, EntityDataSerializers.FLOAT);

    final HonduraFight fight;
    private final ServerBossEvent bar;
    private final Set<UUID> fighters = new HashSet<>();
    private @Nullable BlockPos home;
    private int since, alone;

    public Hondura(EntityType<? extends Hondura> type, Level level) {
        super(type, level, DragonDeep.ID + ":hondura");
        this.bar = new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
        this.xpReward = 0;
        this.setPersistenceRequired();
        this.fight = level.isClientSide() ? null : new HonduraFight(this);
    }

    static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 500).add(Attributes.ATTACK_DAMAGE, 20).add(Attributes.ARMOR, 12).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.STEP_HEIGHT, 2.1);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, 0).define(TEMPO, 1F);
    }

    public State state() {
        return State.values()[this.entityData.get(STATE)];
    }

    private void state(State state) {
        this.entityData.set(STATE, state.ordinal());
        this.since = 0;
    }

    @Override
    public boolean dark() {
        return this.state() == State.AWAKE || this.state() == State.WAKING;
    }

    @Override
    public int unmoved() {
        return 7;
    }

    /** One has to see from where she strikes. */
    @Override
    public int shimmer() {
        return this.state() == State.ASLEEP ? 4 : this.animator.move == null ? 6 : 9;
    }

    @Override
    public float tempo() {
        return this.entityData.get(TEMPO);
    }

    void tempo(float tempo) {
        this.entityData.set(TEMPO, tempo);
    }

    public BlockPos home() {
        return this.home == null ? this.blockPosition() : this.home;
    }

    public void settle(BlockPos home) {
        this.home = home;
    }

    // ---- waking and lying down

    private @Nullable LivingEntity choose(ServerLevel level) {
        LivingEntity best = null;
        double closest = Double.MAX_VALUE;
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || !this.fight.canHit(p) || !p.blockPosition().closerThan(this.home(), ARENA + 12)) continue;
            double d = p.distanceToSqr(this) * (p == this.getLastHurtByMob() ? 0.5 : 1);
            if (d < closest) {
                closest = d;
                best = p;
            }
        }
        if (best == null && this.getLastHurtByMob() != null && this.getLastHurtByMob().isAlive() && this.fight.canHit(this.getLastHurtByMob()) && this.distanceTo(this.getLastHurtByMob()) < ARENA) best = this.getLastHurtByMob();
        return best;
    }

    public void awaken() {
        if (this.state() != State.ASLEEP) return;
        if (this.home == null) this.home = this.blockPosition();
        this.state(State.WAKING);
        this.play("wake");
        this.fighters.clear();
        for (ServerPlayer p : ((ServerLevel) this.level()).getPlayers(p -> p.distanceToSqr(this) < 48 * 48)) dragondeep.Learnt.title(p, Component.translatable("entity.dragon_deep.hondura").withColor(0x7FE8E0), Component.translatable("message.dragon_deep.hondura.wakes"));
    }

    /** As if nothing had happened. */
    private void lie() {
        this.fight.end();
        this.alone = 0;
        this.setTarget(null);
        Vec3 at = Vec3.atBottomCenterOf(this.home());
        this.teleportTo(at.x, at.y, at.z);
        this.fight.reset();
        this.setHealth(this.getMaxHealth());
        this.state(State.ASLEEP);
        this.play("sleep");
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.since++;
        if (this.tickCount % 10 == 0 || this.getTarget() == null) this.setTarget(this.choose(level));
        LivingEntity prey = this.getTarget();
        this.updateBar(level);
        // the light in her goes where she goes, and beats while she sleeps
        if (this.tickCount % 4 == 0) dragondeep.noise.Glimmer.carry(this, this.position().add(this.getForward().multiply(1, 0, 1).normalize().scale(3.4)).add(0, this.state() == State.ASLEEP ? 2 : 5, 0), this.state() == State.ASLEEP ? 7 + (this.tickCount / 24 % 2) * 2 : 12);
        switch (this.state()) {
            case ASLEEP -> {
                if (this.since == 1) this.play("sleep");
                this.getNavigation().stop();
                if (this.since % 50 == 0) level.playSound(null, this, SoundEvents.WARDEN_HEARTBEAT, net.minecraft.sounds.SoundSource.HOSTILE, 3, 0.5F);
                // she hears those who are loud from the edge of her cradle, and the others when they stand before her
                if (prey instanceof Player p && level.getDifficulty() != Difficulty.PEACEFUL && this.distanceTo(p) < (DragonDeep.here(level) ? 9 + dragondeep.noise.Noise.of(p) * 0.14 : 20)) this.awaken();
            }
            case WAKING -> {
                if (prey != null && this.since > 26) this.face(prey.position(), 4);
                if (this.since == 44) this.fight.cry();
                if (this.since >= this.rig.move("wake").length) this.state(State.AWAKE);
            }
            case AWAKE -> {
                if (prey == null) {
                    if (++this.alone > 240) {
                        this.lie();
                        return;
                    }
                } else this.alone = 0;
                this.fight.tick();
                if (prey != null && !this.fight.occupied()) this.walk(prey);
            }
            default -> {
            }
        }
    }

    private void walk(LivingEntity prey) {
        double far = prey.position().subtract(this.position()).horizontalDistance() - this.getBbWidth() / 2;
        if (far > 2.4) {
            if (this.tickCount % 6 == 0 || this.getNavigation().isDone()) this.getNavigation().moveTo(prey, 1);
            if (this.getNavigation().isDone()) this.getMoveControl().setWantedPosition(prey.getX(), prey.getY(), prey.getZ(), 1);
        } else {
            this.getNavigation().stop();
            this.face(prey.position(), 6);
        }
    }

    void face(Vec3 at, float most) {
        double x = at.x - this.getX(), z = at.z - this.getZ();
        if (x * x + z * z < 0.04) return;
        float wanted = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90, yaw = Mth.approachDegrees(this.getYRot(), wanted, most);
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw + Math.clamp(Mth.wrapDegrees(wanted - yaw), -40F, 40F));
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                Hondura.this.yBodyRot = Hondura.this.getYRot();
            }
        };
    }

    // ---- being hurt

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            State state = this.state();
            if (state == State.WAKING || state == State.DYING || source.getEntity() instanceof RigMob || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)) return false;
            if (state == State.ASLEEP) {
                if (source.getEntity() instanceof LivingEntity && level.getDifficulty() != Difficulty.PEACEFUL) this.awaken();
                return false;
            }
            // no single blow ends a story
            amount = Math.min(amount, 30 + this.getMaxHealth() * 0.05F);
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() != null) {
            Entity by = source.getEntity() instanceof OwnableEntity pet && pet.getOwner() != null ? pet.getOwner() : source.getEntity();
            if (by instanceof Player) this.fighters.add(by.getUUID());
        }
        return hurt;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().value().isBeneficial() || super.canBeAffected(effect) && !effect.is(MobEffects.SLOWNESS) && !effect.is(MobEffects.LEVITATION);
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    /** Her body has no room for a player; each client moves its own. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide() || this.isDeadOrDying()) return;
        double room = this.getBbWidth() * 0.5 + 0.3;
        for (Player player : this.level().players()) {
            if (!player.isLocalPlayer() || player.isSpectator() || player.isPassenger() || player.getY() > this.getY() + this.getBbHeight() * 0.8 || player.getY() + 1.8 < this.getY()) continue;
            Vec3 away = player.position().subtract(this.position()).multiply(1, 0, 1);
            double d = away.length();
            if (d >= room) continue;
            Vec3 way = d < 0.05 ? this.getForward().multiply(1, 0, 1).normalize() : away.scale(1 / d);
            player.push(way.x * (0.06 + 0.3 * (1 - d / room)), 0, way.z * (0.06 + 0.3 * (1 - d / room)));
        }
    }

    // ---- the end

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide() || !this.isDeadOrDying()) return;
        this.fight.end();
        this.state(State.DYING);
        this.tempo(1);
        this.play("death");
        this.playSound(SoundEvents.WARDEN_DEATH, 8, 0.5F);
        this.bar.setProgress(0);
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) return;
        int end = (int) this.rig.move("death").length;
        if (this.deathTime % 12 == 0 && this.deathTime < end - 20) this.playSound(SoundEvents.WARDEN_HEARTBEAT, 5, Math.max(0.35F, 0.9F - this.deathTime * 0.006F));
        if (this.deathTime == end - 14) Payloads.fx(level, FxKind.DEATH, Theme.SOUL, this.position(), this.fight.forward(), this.getBbHeight(), 0, 40, this.getId());
        if (this.deathTime < end) return;
        this.reward(level);
        this.playSound(Content.CALM_BELL_RING.get(), 8, 0.5F);
        this.remove(RemovalReason.KILLED);
    }

    private void reward(ServerLevel level) {
        List<ServerPlayer> winners = level.getPlayers(p -> !p.isSpectator() && (this.fighters.contains(p.getUUID()) || p.distanceTo(this) < ARENA));
        DamageSource source = this.getLastDamageSource() == null ? this.damageSources().generic() : this.getLastDamageSource();
        ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE, DragonDeep.id("bosses/hondura"));
        for (ServerPlayer player : winners) {
            this.setLastHurtByPlayer(player, 100);
            this.dropFromLootTable(level, source, true, table, stack -> {
                ItemEntity item = this.spawnAtLocation(level, stack, 1);
                if (item == null) return;
                item.setGlowingTag(true);
                item.setUnlimitedLifetime();
                if (winners.size() > 1) item.setTarget(player.getUUID());
            });
        }
        ExperienceOrb.award(level, this.position(), 1600 * Math.max(1, winners.size()));
        dragondeep.world.Cradle.silence(level, this.home(), winners);
    }

    // ---- bar, saving, voice

    private void updateBar(ServerLevel level) {
        this.bar.setProgress(Math.clamp(this.getHealth() / this.getMaxHealth(), 0F, 1F));
        boolean shown = this.state() != State.ASLEEP;
        for (ServerPlayer p : List.copyOf(this.bar.getPlayers())) if (!shown || p.level() != level || p.distanceToSqr(this) > 60 * 60) this.bar.removePlayer(p);
        if (shown) for (ServerPlayer p : level.players()) if (p.distanceToSqr(this) < 50 * 50) this.bar.addPlayer(p);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        this.bar.removeAllPlayers();
        if (this.fight != null) this.fight.end();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("awake", this.state() == State.AWAKE || this.state() == State.WAKING);
        if (this.home != null) output.store("home", BlockPos.CODEC, this.home);
        output.store("fighters", UUIDUtil.CODEC.listOf(), new ArrayList<>(this.fighters));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.home = input.read("home", BlockPos.CODEC).orElse(null);
        input.read("fighters", UUIDUtil.CODEC.listOf()).ifPresent(this.fighters::addAll);
        if (input.getBooleanOr("awake", false)) this.state(State.AWAKE);
    }

    @Override
    protected float stride() {
        return 5.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.WARDEN_STEP, 6, 0.5F);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WARDEN_HURT;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    @Override
    protected float getSoundVolume() {
        return 4;
    }
}
