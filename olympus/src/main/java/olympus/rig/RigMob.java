package olympus.rig;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** A creature drawn with a {@link Rig}. Its moves are numbered, and the server tells the clients the number of the one that starts. */
public abstract class RigMob extends Monster {
    /** how many moves were started (upper bits) and which one is the last (lower 8 bits, 0 for none) */
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(RigMob.class, EntityDataSerializers.INT);
    /** bones that are hidden now, one bit for each name of {@link #hideable()} */
    private static final EntityDataAccessor<Integer> HIDDEN = SynchedEntityData.defineId(RigMob.class, EntityDataSerializers.INT);

    /** the name of the rig that it has now instead of its own, or nothing */
    private static final EntityDataAccessor<String> SHAPE = SynchedEntityData.defineId(RigMob.class, EntityDataSerializers.STRING);

    /** the one it was born with, and the one that is seen now */
    private final Rig own;
    public Rig rig;
    public final Animator animator = new Animator();
    private int seen;

    protected RigMob(EntityType<? extends RigMob> type, Level level, String rig) {
        super(type, level);
        this.rig = this.own = Rig.get(rig);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, 0).define(HIDDEN, 0).define(SHAPE, "");
    }

    /** Takes another shape, with moves of its own, or its own again with null. Whatever it was doing is over. */
    public void shape(@Nullable String rig) {
        String name = rig == null || rig.equals(this.own.name) ? "" : rig;
        if (name.equals(this.entityData.get(SHAPE))) return;
        this.play(null);
        this.entityData.set(SHAPE, name);
    }

    /** @return the name of the rig that is seen now */
    public String shape() {
        return this.rig.name;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (!SHAPE.equals(accessor) || this.own == null) return;
        String name = this.entityData.get(SHAPE);
        this.rig = name.isEmpty() ? this.own : Rig.get(name);
        this.animator.clear();
        this.refreshDimensions();
    }

    /** Starts a move, or stops the one of now with null. */
    public void play(String move) {
        int number = move == null ? 0 : this.rig.names.indexOf(move) + 1;
        if (move != null && number == 0) throw new IllegalArgumentException(move + " of " + this.rig.name);
        this.entityData.set(MOVE, ((this.entityData.get(MOVE) >> 8) + 1 & 0xFFFF) << 8 | number);
    }

    /** @return the name of the last move that was started, or null */
    public String playing() {
        int number = this.entityData.get(MOVE) & 255;
        return number == 0 ? null : this.rig.names.get(number - 1);
    }

    public List<String> hideable() {
        return List.of();
    }

    public void hide(String bone, boolean hidden) {
        int bit = 1 << this.hideable().indexOf(bone), now = this.entityData.get(HIDDEN);
        this.entityData.set(HIDDEN, hidden ? now | bit : now & ~bit);
    }

    public boolean isHidden(String bone) {
        int at = this.hideable().indexOf(bone);
        return at >= 0 && (this.entityData.get(HIDDEN) >> at & 1) != 0;
    }

    /** The fields of players are sacred, whoever falls on them. */
    @Override
    public boolean canTrample(ServerLevel level, BlockState state, BlockPos pos, double fallDistance) {
        return false;
    }

    /** How fast its moves go. */
    public float tempo() {
        return 1;
    }

    /** How much of the look of its head is left while it does a move, from 0 to 1. */
    public float gaze() {
        return 0.25F;
    }

    /** The least light in which it is seen, from 0 to 15: those of dark places show themselves while they announce a blow. */
    public int shimmer() {
        return 0;
    }

    /** How many of the ten ticks after a blow it does not turn red: who is struck all the time would never be seen in its own colours. */
    public int unmoved() {
        return 0;
    }

    /** Whom its blows pass by. */
    public boolean friendly(Entity other) {
        return other instanceof RigMob;
    }

    /** Whether also the server follows how it stands, since blows meet its limbs where they are. */
    protected boolean posed() {
        return false;
    }

    /** Ticks of the walk for every block that it walks. */
    protected float stride() {
        return 16 / Math.max(1, this.getBbHeight() * 0.7F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && !this.posed()) return;
        int move = this.entityData.get(MOVE);
        if (move != this.seen) {
            this.seen = move;
            String name = this.playing();
            this.animator.play(name == null ? null : this.rig.move(name));
            // who appears asleep or in disguise is not seen awake for a moment
            if (this.tickCount <= 1) this.animator.weight = 1;
        }
        float speed = (float) Mth.length(this.getX() - this.xo, 0, this.getZ() - this.zo);
        this.animator.tick(this.tempo(), Math.min(speed, 1), this.stride());
        if (this.rig.hanging.isEmpty()) return;
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD, x = (float) (this.getX() - this.xo), z = (float) (this.getZ() - this.zo), sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        this.animator.sway(z * cos - x * sin, x * cos + z * sin, (float) (this.yo - this.getY()), Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO));
    }
}
