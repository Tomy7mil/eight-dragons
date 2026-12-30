package dragonelements.earth;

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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A wave that runs through the ground and lifts its blocks. It only hurts who is standing on it: jump in time and it passes below. */
public class QuakeEntity extends Entity {
    /** blocks per tick, and width of the wave */
    public static final float SPEED = 0.62F, WIDTH = 3.4F;
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(QuakeEntity.class, EntityDataSerializers.FLOAT);
    @Nullable
    private LivingEntity owner;
    private float damage;
    private int hold;
    private final Set<Integer> done = new HashSet<>();
    @Nullable
    private List<Cell> cells;

    /** a block of the ground, by its distance to the centre */
    public record Cell(BlockPos pos, BlockState state, float distance, float height) {
    }

    public QuakeEntity(EntityType<? extends QuakeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** @param spared somebody who was already hurt by the blow, or null */
    static void start(ServerLevel level, @Nullable LivingEntity owner, @Nullable LivingEntity spared, double x, double y, double z, float radius, float damage, int hold) {
        BlockPos pos = GroundBurstEntity.ground(level, x, y, z);
        QuakeEntity quake = pos == null ? null : EarthElement.QUAKE.get().create(level, EntitySpawnReason.TRIGGERED);
        if (quake == null) return;
        quake.owner = owner;
        quake.damage = damage;
        quake.hold = hold;
        if (spared != null) quake.done.add(spared.getId());
        quake.entityData.set(RADIUS, radius);
        quake.snapTo(x, pos.getY(), z, 0, 0);
        level.addFreshEntity(quake);
        level.playSound(null, pos, radius > 7 ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, SoundSource.HOSTILE, 0.8F + radius * 0.2F, radius > 7 ? 0.55F : 0.8F);
    }

    public float radius() {
        return this.entityData.get(RADIUS);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 4F);
    }

    /** The blocks that move, looked up once. Some stay in their place, so that the wave looks broken. */
    public List<Cell> cells() {
        if (this.cells != null) return this.cells;
        this.cells = new ArrayList<>();
        int r = Mth.ceil(this.radius()), cx = Mth.floor(this.getX()), cz = Mth.floor(this.getZ());
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                float distance = (float) Math.hypot(cx + x + 0.5 - this.getX(), cz + z + 0.5 - this.getZ());
                int dice = Math.floorMod((int) Mth.getSeed(cx + x, 3, cz + z), 100);
                if (distance > this.radius() || distance < 0.8F || dice < 22) continue;
                BlockPos free = GroundBurstEntity.ground(this.level(), cx + x + 0.5, this.getY(), cz + z + 0.5);
                if (free == null) continue;
                BlockState state = this.level().getBlockState(free.below());
                if (state.getRenderShape() == RenderShape.MODEL && !state.hasBlockEntity()) this.cells.add(new Cell(free.below(), state, distance, 0.65F + dice / 160F));
            }
        return this.cells;
    }

    @Override
    public void tick() {
        super.tick();
        float front = this.tickCount * SPEED, radius = this.radius();
        if (this.level() instanceof ServerLevel level) {
            AABB area = new AABB(this.position(), this.position()).inflate(Math.min(front, radius) + 1, 2.5, Math.min(front, radius) + 1);
            DamageSource source = this.owner == null ? this.damageSources().thorns(this) : EarthElement.damage(this.owner);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, e -> !this.done.contains(e.getId()) && GroundBurstEntity.canHurt(this.owner, e))) {
                double distance = Math.hypot(target.getX() - this.getX(), target.getZ() - this.getZ()) - target.getBbWidth() / 2;
                if (distance > Math.min(front, radius) || distance < front - WIDTH || !target.onGround()) continue;
                this.done.add(target.getId());
                target.hurtServer(level, source, this.damage);
                target.addEffect(new MobEffectInstance(EarthElement.FRACTURED, this.hold), this.owner);
                EarthElement.lift(target, 0.45 + radius * 0.02);
            }
            if (front > radius + WIDTH) this.discard();
        } else {
            List<Cell> cells = this.cells();
            for (Cell cell : cells)
                if (Math.abs(cell.distance - front) < SPEED && this.random.nextInt(3) == 0)
                    for (int i = 0; i < 3; i++)
                        this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, cell.state), cell.pos.getX() + this.random.nextDouble(), cell.pos.getY() + 1.1, cell.pos.getZ() + this.random.nextDouble(), 0, 0.2 + this.random.nextDouble() * 0.2, 0);
        }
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
