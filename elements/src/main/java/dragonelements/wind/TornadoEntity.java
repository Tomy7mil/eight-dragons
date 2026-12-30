package dragonelements.wind;

import dragonelements.GroundBurstEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A tornado that hunts somebody: it drags in and lifts whoever is near, turns arrows aside and throws everybody away at the end. */
public class TornadoEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.INT);
    /** ticks that it takes to grow and to vanish */
    public static final int GROW = 10;
    @Nullable
    private LivingEntity owner, prey;
    private float damage;

    public TornadoEntity(EntityType<? extends TornadoEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    void start(@Nullable LivingEntity owner, @Nullable LivingEntity prey, Vec3 at, float size, float damage, int life) {
        this.owner = owner;
        this.prey = prey;
        this.damage = damage;
        this.entityData.set(SIZE, size);
        this.entityData.set(LIFE, life);
        BlockPos ground = GroundBurstEntity.ground(this.level(), at.x, at.y, at.z);
        this.snapTo(at.x, ground == null ? at.y : ground.getY(), at.z, this.random.nextFloat() * 360, 0);
    }

    /** Its height in blocks. */
    public float size() {
        return this.entityData.get(SIZE);
    }

    public int life() {
        return this.entityData.get(LIFE);
    }

    /** Width of the funnel at some height, from 0 to 1. */
    public static float funnel(float size, float up) {
        return size * (0.07F + 0.30F * up * up + 0.06F * up);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 4F).define(LIFE, 60);
    }

    @Override
    public void tick() {
        super.tick();
        float size = this.size();
        if (this.level() instanceof ServerLevel level) {
            if (this.tickCount > this.life()) {
                this.discard();
                return;
            }
            this.move();
            if (this.tickCount % 12 == 1) level.playSound(null, this.blockPosition(), SoundEvents.BREEZE_WHIRL, SoundSource.HOSTILE, 0.5F + size * 0.2F, 1.15F - size * 0.05F);
            boolean last = this.tickCount == this.life() - 4;
            double reach = size * 0.55 + 0.8;
            AABB area = new AABB(this.position(), this.position()).inflate(reach, 0.5, reach).expandTowards(0, size, 0);
            DamageSource source = this.owner == null ? this.damageSources().thorns(this) : WindElement.damage(this.owner);
            for (Entity entity : level.getEntities(this, area)) {
                Vec3 out = entity.position().subtract(this.position()).multiply(1, 0, 1);
                double distance = out.length();
                if (distance > reach + entity.getBbWidth() / 2) continue;
                Vec3 away = distance < 0.05 ? new Vec3(1, 0, 0) : out.scale(1 / distance), round = new Vec3(-away.z, 0, away.x);
                if (entity instanceof Projectile projectile && projectile.getOwner() != this.owner && !projectile.onGround()) {
                    projectile.setDeltaMovement(round.add(away.scale(0.6)).scale(Math.max(0.5, projectile.getDeltaMovement().length() * 0.6)));
                    projectile.syncVelocity = true;
                } else if (entity instanceof ItemEntity) entity.setDeltaMovement(round.scale(0.25).add(away.scale(-0.08)).add(0, 0.12, 0));
                else if (entity instanceof LivingEntity target && GroundBurstEntity.canHurt(this.owner, target)) {
                    double high = (target.getY() - this.getY()) / size;
                    if (last) WindElement.blow(target, away.scale(0.5 + size * 0.05).add(0, 0.45, 0));
                    else {
                        double ideal = funnel(size, (float) Math.clamp(high, 0, 1)) + 0.4;
                        double left = 1 - target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                        Vec3 pull = round.scale(0.30).add(away.scale(Math.clamp((ideal - distance) * 0.18, -0.24, 0.24))).add(0, high < 0.55 ? 0.17 : -0.03, 0);
                        if (left > 0.01) {
                            target.setDeltaMovement(target.getDeltaMovement().lerp(pull, 0.45 * left));
                            target.resetFallDistance();
                            target.syncVelocity = true;
                        }
                    }
                    if (this.tickCount % 10 == 5) {
                        target.hurtServer(level, source, this.damage);
                        target.addEffect(new MobEffectInstance(WindElement.ADRIFT, 80), this.owner);
                    }
                }
            }
        } else {
            BlockState soil = this.level().getBlockState(this.blockPosition().below());
            for (int i = 0; i < 1 + size / 2; i++) {
                double a = this.random.nextDouble() * Math.PI * 2, up = this.random.nextDouble(), r = funnel(size, (float) up) * (0.9 + this.random.nextDouble() * 0.4);
                double x = this.getX() + Math.cos(a) * r, z = this.getZ() + Math.sin(a) * r;
                this.level().addParticle(new GustParticleType(0.5F + size * 0.08F), x, this.getY() + up * size, z, -Math.sin(a) * 0.35, 0.1, Math.cos(a) * 0.35);
                if (!soil.isAir()) this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, soil), this.getX() + Math.cos(a) * size * 0.25, this.getY() + 0.1, this.getZ() + Math.sin(a) * size * 0.25, -Math.sin(a) * 0.25, 0.25, Math.cos(a) * 0.25);
            }
        }
    }

    /** After its prey if it has one, never in a straight line, over the ground. */
    private void move() {
        double turn = this.tickCount * 0.16 + this.getId();
        Vec3 step = new Vec3(Math.cos(turn) * 0.07, 0, Math.sin(turn * 1.3) * 0.07);
        if (this.prey != null && this.prey.isAlive()) {
            Vec3 to = this.prey.position().subtract(this.position()).multiply(1, 0, 1);
            if (to.length() > 0.4) step = step.add(to.normalize().scale(Math.min(0.24, to.length() * 0.2)));
        } else step = step.scale(2);
        double x = this.getX() + step.x, z = this.getZ() + step.z;
        BlockPos ground = GroundBurstEntity.ground(this.level(), x, this.getY(), z);
        double y = ground == null ? this.getY() : Mth.lerp(0.35, this.getY(), ground.getY());
        this.setPos(x, y, z);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
