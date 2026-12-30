package dragonelements.arcane;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A point that everything falls into. It drags the enemies of its owner for a while and then bursts; it never touches a block, nor what lies on the ground. */
public class SingularityEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SingularityEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SingularityEntity.class, EntityDataSerializers.INT);
    /** ticks that it takes to open, and to fold before it bursts */
    public static final int GROW = 7, FOLD = 5;
    @Nullable
    private LivingEntity owner;
    private float damage;

    public SingularityEntity(EntityType<? extends SingularityEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    void start(@Nullable LivingEntity owner, Vec3 at, float size, float damage, int life) {
        this.owner = owner;
        this.damage = damage;
        this.entityData.set(SIZE, size);
        this.entityData.set(LIFE, life);
        this.snapTo(at.x, at.y, at.z, this.random.nextFloat() * 360, 0);
        this.level().playSound(null, this.blockPosition(), ArcaneElement.OPEN, SoundSource.HOSTILE, 0.5F + size * 0.25F, 1.5F - size * 0.08F);
    }

    boolean belongsTo(LivingEntity who) {
        return this.owner == who;
    }

    /** How far it pulls, in blocks. */
    public float size() {
        return this.entityData.get(SIZE);
    }

    public int life() {
        return this.entityData.get(LIFE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 3F).define(LIFE, 30);
    }

    @Override
    public void tick() {
        super.tick();
        float size = this.size();
        if (!(this.level() instanceof ServerLevel level)) {
            for (int i = 0; i < 1 + size / 2; i++) {  // sparks that go round and fall in
                double a = this.random.nextDouble() * Math.PI * 2, r = size * (0.45 + this.random.nextDouble() * 0.5), y = this.random.nextGaussian() * size * 0.16;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                this.level().addParticle(new StarParticleType(0.8F), this.getX() + out.x * r, this.getY() + y, this.getZ() + out.z * r, (-out.x * 0.10 - out.z * 0.13) * r / 2, -y * 0.09, (-out.z * 0.10 + out.x * 0.13) * r / 2);
            }
            return;
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.position(), this.position()).inflate(size + 1), e -> Rift.catches(this.owner, e))) {
            Vec3 in = this.position().subtract(target.getBoundingBox().getCenter());
            double distance = in.length();
            if (distance > size + target.getBbWidth() / 2) continue;
            if (this.tickCount >= this.life()) {
                target.hurtServer(level, this.owner == null ? this.damageSources().indirectMagic(this, null) : ArcaneElement.damage(this.owner), this.damage * (float) Math.clamp(1.25 - 0.5 * distance / size, 0.6, 1.1));
                target.addEffect(new MobEffectInstance(ArcaneElement.UNWARDED, 80), this.owner);
                push(target, in.scale(-0.45 / Math.max(distance, 0.4)).multiply(1, 0, 1).add(0, 0.28, 0), 0.4);
            } else if (distance > 0.5) push(target, in.scale((0.10 + 0.05 * distance) / distance), 0.72);
        }
        if (this.tickCount < this.life()) return;
        level.sendParticles(new StarParticleType(1.6F), this.getX(), this.getY(), this.getZ(), 26 + (int) (size * 8), 0.2, 0.2, 0.2, 0.10 + size * 0.045);
        level.playSound(null, this.blockPosition(), ArcaneElement.BURST, SoundSource.HOSTILE, 0.6F + size * 0.3F, 1.45F - size * 0.09F);
        this.discard();
    }

    /** Heavy creatures hardly notice it. */
    private static void push(LivingEntity target, Vec3 speed, double keep) {
        double left = 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (target.getBbWidth() > 2.5F) left *= 0.25;
        if (left <= 0.01) return;
        target.setDeltaMovement(target.getDeltaMovement().scale(1 - (1 - keep) * left).add(speed.scale(left)));
        target.resetFallDistance();
        target.syncVelocity = true;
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
