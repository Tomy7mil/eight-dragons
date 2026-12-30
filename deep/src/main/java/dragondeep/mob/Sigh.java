package dragondeep.mob;

import dragondeep.Content;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.List;

/** A bell of clear water that drifts over the sea. It breathes in, and whoever stands below and is not loud goes up with it, softly, and comes down softly. */
public class Sigh extends PathfinderMob implements Gentle {
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Sigh.class, EntityDataSerializers.INT);
    private static final int LIFT = 60;
    private final Puppet puppet;
    private int lifts, rests;
    private float way = this.random.nextFloat() * 6.28F;

    public Sigh(EntityType<? extends Sigh> type, Level level) {
        super(type, level);
        this.puppet = new Puppet(this, "sigh", MOVE, 20, 0);
        this.setNoGravity(true);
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
        if (this.level().isClientSide()) {
            this.puppet.tick();
            if (this.random.nextInt(8) == 0) this.level().addParticle(Content.MOTE.get(), this.getRandomX(0.9), this.getY() + this.random.nextDouble() * 1.4, this.getRandomZ(0.9), 0, 0.03, 0);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.tickCount % 80 == 0) this.way += (this.random.nextFloat() - 0.5F) * 1.6F;
        // four to nine blocks over whatever is below
        double below = this.position().y - olympus.Wrath.floor(level, this.position()).y;
        double up = this.level().getFluidState(this.blockPosition().below(3)).isEmpty() ? below < 4 ? 0.02 : below > 9 ? -0.012 : Math.sin(this.tickCount * 0.05) * 0.006 : 0.015;
        double pace = this.lifts > 0 ? 0.01 : 0.045;
        if (this.horizontalCollision) this.way += 2.4F;
        this.setDeltaMovement(this.getDeltaMovement().scale(0.9).add(Math.cos(this.way) * pace * 0.1, up, Math.sin(this.way) * pace * 0.1));
        this.setYRot(this.getYRot() + 0.4F);
        this.yBodyRot = this.getYRot();
        if (this.rests > 0) this.rests--;
        List<Player> under = level.getEntitiesOfClass(Player.class, new AABB(this.getX() - 1.6, this.getY() - 9, this.getZ() - 1.6, this.getX() + 1.6, this.getY() + 0.5, this.getZ() + 1.6), p -> !p.isSpectator() && !p.getAbilities().flying);
        if (this.lifts == 0) {
            if (this.rests > 0 || this.tickCount % 5 != 0 || under.stream().noneMatch(p -> p.isShiftKeyDown() || p.fallDistance > 3)) return;
            this.lifts = LIFT;
            this.rests = 140;
            this.puppet.play("lift");
            this.playSound(SoundEvents.PLAYER_BREATH, 1.2F, 0.5F);
            return;
        }
        this.lifts--;
        if (this.lifts % 8 == 0) Payloads.fx(level, FxKind.HEAL, Theme.WATER, this.position().subtract(0, 1.5, 0), 1.2F, 14);
        for (Player p : under) {
            Vec3 to = this.position().subtract(p.position());
            p.setDeltaMovement(p.getDeltaMovement().x * 0.8 + to.x * 0.03, Math.min(0.55, p.getDeltaMovement().y + 0.14), p.getDeltaMovement().z * 0.8 + to.z * 0.03);
            p.syncVelocity = true;
            p.resetFallDistance();
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, true, false));
        }
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void tickDeath() {
        if (this.puppet.dies() && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_BREATH;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }
}
