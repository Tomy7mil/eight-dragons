package dragondeep.mob;

import dragondeep.DragonDeep;
import dragondeep.noise.Noise;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

/** Blind and all ears. It goes to where the last noise was, stands still, and listens; when nothing more is heard it sinks into the ground again. */
public class Listener extends DeepCreature {
    private @Nullable Vec3 heard;
    /** seconds that it has been without anything to hear; only those who were called go away */
    private int idle;
    private boolean called;

    public Listener(EntityType<? extends Listener> type, Level level) {
        super(type, level, "listener", Theme.SOUL, new Voice(SoundEvents.WARDEN_AMBIENT, SoundEvents.WARDEN_HURT, SoundEvents.WARDEN_DEATH, 1.5F), false);
        this.act("bite").reach(2).aim(7).at(10, () -> this.cut(2.7, 0.5, 1.1, 0.4, -1));
        this.act("rake").reach(2.3).aim(8).at(11, () -> this.cut(2.9, 0.1, 0.85, 0.7, 1));
        this.act("pounce").range(4, 10).rest(110).weight(16).aim(13).at(2, () -> this.warnLane(9, 1.1, 13)).at(14, () -> {
            this.pounce(1.5, 0.42);
            this.playSound(SoundEvents.WARDEN_ANGRY, 1.2F, 1.6F);
        }).during(16, 28, t -> {
            if (t % 2 == 0) this.bump(1.3, 0.7);
        });
        this.act("shriek").range(3, 12).rest(260).aim(13).at(2, () -> Payloads.fx(this.world(), FxKind.TELL_CONE, this.theme, this.position(), this.forward(), 11, 30, 14, -1)).at(15, () -> {
            this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.6F, 1.5F);
            Payloads.fx(this.world(), FxKind.ROAR, this.theme, this.spot(1.2, 0, 1.6), this.forward(), 10, 0, 16, this.getId());
            for (LivingEntity e : olympus.Wrath.near(this, this.level(), this.position(), 11, 3)) {
                Vec3 to = e.position().subtract(this.position()).multiply(1, 0, 1);
                if (to.normalize().dot(this.forward()) < 0.86 || !this.hit(e, 0.7, 1, 0.2)) continue;
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1), this);
            }
        });
    }

    /** Somebody has woken it with a noise at a place. */
    public void called(Vec3 at) {
        this.heard = at;
        this.called = true;
    }

    // ---- hanging

    /** how high the picture of the one that hangs is: from its fingers above to the floor of its box */
    private static final double LONG = 3.95;
    /** 0 on the ground, 1 it hangs, 2 it unfolds, 3 it falls, 4 it goes up */
    private int hangs, since;

    public boolean hangs() {
        return this.hangs != 0;
    }

    /** Goes to where there is something above it. */
    private void seek(ServerLevel level) {
        for (int i = 0; i < 14; i++) {
            BlockPos p = this.blockPosition().offset(this.random.nextInt(25) - 12, 1, this.random.nextInt(25) - 12);
            if (!level.isLoaded(p) || !level.getBlockState(p).isAir() || this.ledge(p) == null) continue;
            if (this.getNavigation().moveTo(p.getX() + 0.5, p.getY() - 1, p.getZ() + 0.5, 1.1)) return;
        }
    }

    private @org.jspecify.annotations.Nullable Vec3 ledge() {
        return this.ledge(this.blockPosition());
    }

    /** The place below something firm where it can hang, or null. */
    private @org.jspecify.annotations.Nullable Vec3 ledge(BlockPos from) {
        BlockPos.MutableBlockPos p = from.mutable();
        for (int i = 0; i < 44; i++, p.move(0, 1, 0)) {
            var s = this.level().getBlockState(p);
            if (s.isAir() || s.getCollisionShape(this.level(), p).isEmpty()) continue;
            return i > 8 && s.isFaceSturdy(this.level(), p, net.minecraft.core.Direction.DOWN) ? new Vec3(p.getX() + 0.5, p.getY() - LONG, p.getZ() + 0.5) : null;
        }
        return null;
    }

    private void hangs(int how) {
        this.hangs = how;
        this.since = 0;
        this.setNoGravity(how == 1 || how == 2 || how == 4);
        if (how == 1) {
            this.setDeltaMovement(Vec3.ZERO);
            this.play("hang");
        }
    }

    @Override
    public net.minecraft.world.entity.@org.jspecify.annotations.Nullable SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.EntitySpawnReason reason, net.minecraft.world.entity.@org.jspecify.annotations.Nullable SpawnGroupData group) {
        Vec3 up = reason == net.minecraft.world.entity.EntitySpawnReason.NATURAL || reason == net.minecraft.world.entity.EntitySpawnReason.CHUNK_GENERATION || reason == net.minecraft.world.entity.EntitySpawnReason.COMMAND ? this.ledge() : null;
        if (up != null) {
            this.snapTo(up.x, up.y, up.z, this.random.nextFloat() * 360, 0);
            this.hangs(1);
        }
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** What it does while it is not on the ground. */
    private void aloft(ServerLevel level) {
        this.since++;
        this.getNavigation().stop();
        switch (this.hangs) {
            case 1 -> {
                this.setDeltaMovement(Vec3.ZERO);
                if (this.since % 40 != 0) {
                    if (this.getLastHurtByMob() != null && this.tickCount - this.getLastHurtByMobTimestamp() < 3) this.unfold();
                    return;
                }
                // what it hung from is gone
                BlockPos above = BlockPos.containing(this.getX(), this.getY() + LONG + 0.3, this.getZ());
                if (level.getBlockState(above).isAir()) this.unfold();
                else if (this.random.nextInt(5) == 0) this.playSound(SoundEvents.WARDEN_SNIFF, 0.7F, 0.7F);
                for (Player p : level.players()) if (!p.isSpectator() && !p.isCreative() && Noise.of(p) > 40 && p.position().subtract(this.position()).horizontalDistance() < 22 && p.getY() > this.getY() - 44) {
                    this.heard = Noise.where(p);
                    this.unfold();
                    return;
                }
            }
            case 2 -> {
                this.setDeltaMovement(Vec3.ZERO);
                // never on top of somebody: it waits, open, until there is room
                if (this.since >= 42 && level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.6, 0, 2.6).expandTowards(0, -44, 0), e -> e != this && !(e instanceof DeepCreature)).isEmpty()) {
                    this.hangs(3);
                    this.play("fall");
                }
            }
            case 3 -> {
                if (!this.onGround() && !this.isInWater() && this.since < 160) return;
                this.hangs = 0;
                this.play("land");
                this.still(22);
                this.playSound(SoundEvents.WARDEN_STEP, 2.5F, 0.6F);
                this.fx(FxKind.IMPACT, this.position(), 1.4, 14);
            }
            default -> {
                Vec3 up = this.ledge();
                this.setDeltaMovement(0, 0.62, 0);
                if (this.top != null && this.getY() >= this.top.y - 0.4) {
                    this.snapTo(this.top.x, this.top.y, this.top.z, this.getYRot(), 0);
                    this.hangs(1);
                } else if (this.since > 90 || up == null && this.verticalCollision) {
                    this.hangs(3);
                    this.play("fall");
                }
            }
        }
    }

    private @org.jspecify.annotations.Nullable Vec3 top;

    private void unfold() {
        if (this.hangs != 1) return;
        this.hangs(2);
        this.play("unfold");
        this.playSound(SoundEvents.WARDEN_LISTENING, 2.2F, 0.5F);
        dragondeep.noise.Lamps.frighten((ServerLevel) this.level(), this.position(), 14, 0.5);
        this.warnCircle(olympus.Wrath.floor(this.level(), this.position()), 1.7, 50);
    }

    @Override
    public boolean dark() {
        return this.hangs > 1 || this.heard != null || super.dark();
    }

    @Override
    public boolean isPushable() {
        return this.hangs == 0 && super.isPushable();
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("hangs", this.hangs);
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        int how = input.getIntOr("hangs", 0);
        if (how == 1) this.hangs(1);
        else if (how != 0) this.hangs(3);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (this.hangs != 0) {
            this.setTarget(null);
            this.aloft(level);
            return;
        }
        super.customServerAiStep(level);
        if (this.isStill() || this.getTarget() != null) {
            this.idle = 0;
            return;
        }
        if (this.tickCount % 20 == 0 && DragonDeep.here(level)) {
            // the loudest of those around, wherever that is
            Player loud = null;
            for (Player p : level.players()) if (!p.isSpectator() && !p.isCreative() && Noise.of(p) > 26 && p.distanceTo(this) < 44 && (loud == null || Noise.of(p) > Noise.of(loud))) loud = p;
            if (loud != null) {
                this.heard = Noise.where(loud);
                this.idle = 0;
            } else this.idle++;
            // back to where it came from
            if (this.idle > 4 && !this.called && this.act == null) {
                this.top = this.ledge();
                if (this.top == null && this.idle % 3 == 2) this.seek(level);
                if (this.top != null && level.getNearestPlayer(this, 7) == null) {
                    this.hangs(4);
                    this.play("fall");
                    this.playSound(SoundEvents.WARDEN_ANGRY, 0.8F, 0.6F);
                    return;
                }
            }
            if (this.called && this.idle > 14 || this.idle > 14 && !this.called && this.tickCount > 6000 && level.getNearestPlayer(this, 40) == null) this.sink();
        }
        if (this.heard == null) return;
        if (this.position().closerThan(this.heard, 3)) {
            this.heard = null;
            this.getNavigation().stop();
            this.listen();
        } else if (this.tickCount % 10 == 0 && !this.getNavigation().moveTo(this.heard.x, this.heard.y, this.heard.z, 1)) this.heard = null;
    }

    private void listen() {
        this.play("listen");
        this.still(40);
        this.playSound(SoundEvents.WARDEN_SNIFF, 1.4F, 1.4F);
    }

    @Override
    protected void lose() {
        this.heard = null;
        this.listen();
    }

    private void sink() {
        this.play("sink");
        this.still(60);
        this.playSound(SoundEvents.WARDEN_DIG, 1, 1.5F);
        olympus.Tasks.later((ServerLevel) this.level(), 28, () -> {
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY() + 0.3, this.getZ(), 12, 0.6, 0.2, 0.6, 0.03);
            this.discard();
        });
    }

    @Override
    public float gaze() {
        return 0.5F;
    }

    @Override
    protected float stride() {
        return 9;
    }
}
