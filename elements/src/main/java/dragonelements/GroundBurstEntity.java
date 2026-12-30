package dragonelements;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Something that announces itself in the ground, bursts out of it, hurts whoever is there and goes back. */
public abstract class GroundBurstEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(GroundBurstEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(GroundBurstEntity.class, EntityDataSerializers.INT);
    @Nullable
    protected LivingEntity owner;
    @Nullable
    private LivingEntity spared;
    private float damage;
    protected int hold;

    protected GroundBurstEntity(EntityType<? extends GroundBurstEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /**
     * @param spared somebody who was already hurt by the blow that made this grow, or null
     * @param delay  ticks that it announces itself before it comes out
     * @param hold   duration of the effect that it leaves
     */
    public static void grow(EntityType<? extends GroundBurstEntity> type, ServerLevel level, @Nullable LivingEntity owner, @Nullable LivingEntity spared, double x, double y, double z, float size, int delay, float damage, int hold) {
        BlockPos pos = ground(level, x, y, z);
        GroundBurstEntity burst = pos == null ? null : type.create(level, EntitySpawnReason.TRIGGERED);
        if (burst == null) return;
        burst.owner = owner;
        burst.spared = spared;
        burst.damage = damage;
        burst.hold = hold;
        burst.entityData.set(SIZE, size);
        burst.entityData.set(DELAY, delay);
        burst.snapTo(x, pos.getY(), z, level.getRandom().nextFloat() * 360, 0);
        level.addFreshEntity(burst);
    }

    /** Highest free place near a height, to bring something out of the ground; null over a void or inside a wall. */
    @Nullable
    public static BlockPos ground(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y + 2, z);
        for (int i = 0; i < 6; i++, pos.move(0, -1, 0))
            if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return pos.immutable();
        return null;
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    public int delay() {
        return this.entityData.get(DELAY);
    }

    /** ticks that it stays outside */
    protected abstract int life();

    /** Particles and sound of the moment in which it comes out. */
    protected abstract void burst(ServerLevel level, float size);

    protected abstract DamageSource source(LivingEntity owner);

    protected abstract void onHurt(LivingEntity target);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 1F).define(DELAY, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) return;
        int age = this.tickCount - this.delay();
        float size = this.size();
        BlockState soil = level.getBlockState(this.blockPosition().below());
        if (soil.isAir()) soil = Blocks.DIRT.defaultBlockState();
        if (age < 0) {
            if (this.tickCount % 2 == 0) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil), this.getX(), this.getY() + 0.1, this.getZ(), 4, size * 0.3, 0.05, size * 0.3, 0.05);
        } else if (age == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil), this.getX(), this.getY() + 0.2, this.getZ(), 14, size * 0.3, 0.2, size * 0.3, 0.15);
            this.burst(level, size);
        } else if (age == 2) {
            AABB area = new AABB(this.position(), this.position()).inflate(size * 0.65, 0, size * 0.65).expandTowards(0, size * 2, 0);
            DamageSource source = this.owner == null ? this.damageSources().thorns(this) : this.source(this.owner);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, this::canHurt)) {
                target.hurtServer(level, source, this.damage);
                this.onHurt(target);
            }
        }
        if (age > this.life()) this.discard();
    }

    private boolean canHurt(LivingEntity target) {
        return target != this.spared && canHurt(this.owner, target);
    }

    /** Neither the owner nor its friends; the dragons of a kind do not hurt each other either. */
    public static boolean canHurt(@Nullable LivingEntity owner, LivingEntity target) {
        if (!target.isAlive() || target instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        if (owner == null) return true;
        if (target == owner || target == owner.getVehicle() || owner == target.getVehicle() || target.isAlliedTo(owner) || DragonUtils.onSameTeam(owner, target)) return false;
        return owner instanceof DragonBaseEntity ? target.getType() != owner.getType() : owner.canAttack(target);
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
