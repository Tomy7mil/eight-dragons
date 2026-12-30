package dragondeep.mob;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.noise.Noise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** It carries a lamp and likes the quiet. It flies around whoever makes no noise, rests on flowers and leaves silk behind; a noise, and it is gone. */
public class LampMoth extends PathfinderMob implements Gentle {
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(LampMoth.class, EntityDataSerializers.INT);
    private final Puppet puppet;
    private int rest, silk = 2400 + this.random.nextInt(4800);

    public LampMoth(EntityType<? extends LampMoth> type, Level level) {
        super(type, level);
        this.puppet = new Puppet(this, "lamp_moth", MOVE, 10, 0.5F);
        this.moveControl = new FlyingMoveControl<>(this, 20, true);
        this.navigation = new FlyingPathNavigation(this, level);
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
            if (this.random.nextInt(14) == 0) this.level().addParticle(Content.MOTE.get(), this.getX(), this.getY() + 0.1, this.getZ(), 0, -0.01, 0);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        Player near = level.getNearestPlayer(this, 16);
        boolean loud = near != null && DragonDeep.here(level) && Noise.of(near) > 30;
        if (--this.silk <= 0) {
            this.silk = 6000 + this.random.nextInt(6000);
            if (near != null && !loud && this.isAlive()) this.spawnAtLocation(level, Content.SILK.get());
        }
        if (this.rest > 0) {
            this.rest--;
            this.setDeltaMovement(Vec3.ZERO);
            if (loud || this.rest == 0 || this.hurtTime > 0) {
                this.rest = 0;
                this.puppet.play(null);
            }
            return;
        }
        if (this.tickCount % 12 != 0 || !loud && !this.getNavigation().isDone()) return;
        Vec3 to;
        if (loud) to = this.position().add(this.position().subtract(near.position()).normalize().scale(12)).add(0, 5, 0);
        else {
            BlockPos below = this.blockPosition().below();
            // sits down where there is something to sit on
            if (this.random.nextInt(4) == 0 && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                this.rest = 200 + this.random.nextInt(300);
                this.puppet.play("rest");
                return;
            }
            Vec3 round = near != null && Noise.still(near) > 200 && this.random.nextInt(3) != 0 ? near.getEyePosition() : this.position();
            double a = this.random.nextDouble() * Math.PI * 2, r = 2 + this.random.nextDouble() * 5;
            to = round.add(Math.cos(a) * r, this.random.nextInt(5) - 1.5, Math.sin(a) * r);
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) to.x, (int) to.z);
            if (!level.dimensionType().hasCeiling() && to.y > ground + 8) to = new Vec3(to.x, ground + 4, to.z);
        }
        this.getNavigation().moveTo(to.x, to.y, to.z, loud ? 1.6 : 0.8);
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    @Override
    protected void tickDeath() {
        if (this.puppet.dies() && !this.level().isClientSide() && !this.isRemoved()) this.remove(RemovalReason.KILLED);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }
}
