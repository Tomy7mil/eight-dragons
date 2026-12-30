package olympus.entity;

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
import olympus.Content;
import olympus.boss.BossKind;
import olympus.rig.Animator;
import olympus.rig.Rig;

/** The ghost of a boss that comes to make one move for whoever called it, and is gone. */
public class Apparition extends Entity {
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(Apparition.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> MOVE = SynchedEntityData.defineId(Apparition.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(Apparition.class, EntityDataSerializers.FLOAT);

    public final Animator animator = new Animator();
    private Rig rig;

    public Apparition(EntityType<? extends Apparition> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static Apparition call(Level level, BossKind who, String move, Vec3 at, float yaw, float scale) {
        Apparition ghost = new Apparition(Content.APPARITION.get(), level);
        ghost.snapTo(at.x, at.y, at.z, yaw, 0);
        ghost.entityData.set(WHO, who.ordinal());
        ghost.entityData.set(MOVE, move);
        ghost.entityData.set(SCALE, scale);
        level.addFreshEntity(ghost);
        return ghost;
    }

    public BossKind who() {
        return BossKind.values()[this.entityData.get(WHO)];
    }

    public Rig rig() {
        if (this.rig == null || !this.rig.name.equals(this.who().id())) this.rig = Rig.get(this.who().id());
        return this.rig;
    }

    public float scale() {
        return this.entityData.get(SCALE);
    }

    /** how much of it can be seen */
    public float alpha(float partial) {
        float t = this.tickCount + partial, length = this.rig().move(this.entityData.get(MOVE)).length;
        return Math.clamp(Math.min(t / 5, (length - t) / 7), 0, 1) * 0.72F;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WHO, 0).define(MOVE, "idle").define(SCALE, 1F);
    }

    @Override
    public void tick() {
        super.tick();
        Rig.Move move = this.rig().move(this.entityData.get(MOVE));
        if (this.level().isClientSide()) {
            if (this.animator.move == null && this.tickCount < 3) this.animator.play(move);
            this.animator.tick(1, 0, 1);
        } else if (this.tickCount >= move.length) this.discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
