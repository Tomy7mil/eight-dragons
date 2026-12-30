package dragonaether.boss;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.mob.Creatures;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import olympus.rig.Rig;

/** An hour that the Solstice has driven into the ground. Its light does not go through it, so whoever stands behind it is safe; but each time it gets weaker. */
public class Hour extends Entity {
    /** ticks that it takes to come down, how long it stands, and how often the light may fall on it */
    public static final int FALLS = 8;
    private static final int STANDS = 1500, BEARS = 3;
    private static final EntityDataAccessor<Integer> CRACKS = SynchedEntityData.defineId(Hour.class, EntityDataSerializers.INT);
    public final Rig rig = Rig.get(DragonAether.ID + ":hour");

    public Hour(EntityType<? extends Hour> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    static Hour drive(ServerLevel level, Vec3 at, float yaw) {
        Hour hour = new Hour(Creatures.HOUR.get(), level);
        hour.snapTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(hour);
        return hour;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CRACKS, 0);
    }

    public int cracks() {
        return this.entityData.get(CRACKS);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) return;
        if (this.tickCount == FALLS) {
            this.playSound(Content.SOLSTICE_TICK.get(), 4, 0.5F);
            this.dust(level, 30);
        }
        if (this.tickCount > STANDS) this.crumble();
    }

    private void dust(ServerLevel level, int n) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dragonaether.block.Ground.WHITESTONE.get().defaultBlockState()), this.getX(), this.getY() + 0.5, this.getZ(), n, 0.6, 0.6, 0.6, 0.1);
    }

    /** The light has fallen on it once more. */
    void bear() {
        int now = this.cracks() + 1;
        this.entityData.set(CRACKS, now);
        if (now >= BEARS) this.crumble();
        else if (this.level() instanceof ServerLevel level) this.dust(level, 12);
    }

    void crumble() {
        if (this.level() instanceof ServerLevel level) {
            this.dust(level, 70);
            this.playSound(net.minecraft.sounds.SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 2, 0.6F);
        }
        this.discard();
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return this.tickCount >= FALLS && this.isAlive();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
