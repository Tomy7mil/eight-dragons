package olympus.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import olympus.Content;
import olympus.Wrath;
import olympus.rig.Animator;
import olympus.rig.Rig;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** Something with a body that belongs to a boss and is no creature: ravens, stones that keep a spear away, a reflection, a hammer on the floor. It is gone when its boss is. */
public class Figure extends Entity {
    private static final int STRIKABLE = 1, WALL = 2, NO_SHADOW = 4, BRIGHT = 8;
    private static final EntityDataAccessor<String> RIG = SynchedEntityData.defineId(Figure.class, EntityDataSerializers.STRING);
    /** as in {@link olympus.rig.RigMob} */
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Figure.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLAGS = SynchedEntityData.defineId(Figure.class, EntityDataSerializers.INT);
    /** seen instead of a rig: only a picture of the thing, nobody can take it */
    private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(Figure.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(Figure.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(Figure.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(Figure.class, EntityDataSerializers.FLOAT);

    public final Animator animator = new Animator();
    @Nullable
    private Rig rig;
    private int seen, life = Integer.MAX_VALUE;
    @Nullable
    private Entity owner;
    @Nullable
    private Consumer<DamageSource> struck;
    @Nullable
    private Consumer<Figure> each;

    public Figure(EntityType<? extends Figure> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static Figure place(LivingEntity owner, String rig, Vec3 at, float yaw) {
        Figure figure = new Figure(Content.FIGURE.get(), owner.level());
        figure.owner = owner;
        figure.entityData.set(RIG, rig);
        figure.snapTo(at.x, at.y, at.z, yaw, 0);
        owner.level().addFreshEntity(figure);
        return figure;
    }

    // ---- what it is

    public Figure life(int ticks) {
        this.life = ticks;
        return this;
    }

    public Figure size(float width, float height) {
        this.entityData.set(WIDTH, width);
        this.entityData.set(HEIGHT, height);
        this.refreshDimensions();
        return this;
    }

    public Figure scale(float scale) {
        this.entityData.set(SCALE, scale);
        return this;
    }

    /** It can be struck, with whatever one has; what happens then is said here. */
    public Figure strikable(Consumer<DamageSource> struck) {
        this.struck = struck;
        return this.flag(STRIKABLE, true);
    }

    /** What flies does not get past it. */
    public Figure wall() {
        return this.flag(WALL, true);
    }

    public Figure shadowless() {
        return this.flag(NO_SHADOW, true);
    }

    public Figure item(ItemStack stack) {
        this.entityData.set(ITEM, stack.copyWithCount(1));
        return this;
    }

    public ItemStack item() {
        return this.entityData.get(ITEM);
    }

    /** Seen in the dark as by day. */
    public Figure bright() {
        return this.flag(BRIGHT, true);
    }

    public Figure each(Consumer<Figure> action) {
        this.each = action;
        return this;
    }

    private Figure flag(int bit, boolean on) {
        int now = this.entityData.get(FLAGS);
        this.entityData.set(FLAGS, on ? now | bit : now & ~bit);
        return this;
    }

    private boolean is(int bit) {
        return (this.entityData.get(FLAGS) & bit) != 0;
    }

    public boolean isWall() {
        return this.is(WALL);
    }

    public boolean castsShadow() {
        return !this.is(NO_SHADOW);
    }

    public boolean isBright() {
        return this.is(BRIGHT);
    }

    /** Nobody can strike it any more, and nothing is held up by it. */
    public void harmless() {
        this.flag(STRIKABLE, false).flag(WALL, false);
    }

    @Nullable
    public Rig rig() {
        String name = this.entityData.get(RIG);
        if (name.isEmpty()) return null;
        if (this.rig == null || !this.rig.name.equals(name)) {
            this.rig = Rig.get(name);
            this.animator.clear();
        }
        return this.rig;
    }

    public float scale() {
        return this.entityData.get(SCALE);
    }

    /** Starts a move, or stops the one of now with null. */
    public Figure play(@Nullable String move) {
        int number = move == null ? 0 : this.rig().names.indexOf(move) + 1;
        if (move != null && number == 0) throw new IllegalArgumentException(move + " of " + this.rig().name);
        this.entityData.set(MOVE, ((this.entityData.get(MOVE) >> 8) + 1 & 0xFFFF) << 8 | number);
        return this;
    }

    /** Makes its last move and is gone. */
    public void leave(String move) {
        this.harmless();
        this.play(move);
        this.each = null;
        this.life = this.tickCount + (int) this.rig().move(move).length;
    }

    /** To a place, and looks where it goes. */
    public void go(Vec3 to) {
        Vec3 way = to.subtract(this.position());
        this.setPos(to);
        if (way.horizontalDistanceSqr() < 1.0E-4) return;
        this.look(way);
    }

    public void look(Vec3 way) {
        this.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        this.setXRot((float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    // ---- an entity

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ITEM, ItemStack.EMPTY).define(RIG, "").define(MOVE, 0).define(FLAGS, 0).define(SCALE, 1F).define(WIDTH, 0.6F).define(HEIGHT, 0.6F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (WIDTH.equals(accessor) || HEIGHT.equals(accessor)) this.refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(this.entityData.get(WIDTH), this.entityData.get(HEIGHT));
    }

    @Override
    public void tick() {
        super.tick();
        Rig rig = this.rig();
        if (this.level().isClientSide()) {
            if (rig == null) return;
            int move = this.entityData.get(MOVE);
            if (move != this.seen) {
                this.seen = move;
                int number = move & 255;
                this.animator.play(number == 0 ? null : rig.move(rig.names.get(number - 1)));
                if (this.tickCount <= 1) this.animator.weight = 1;
            }
            this.animator.tick(1, 0, 1);
            return;
        }
        if (this.owner == null || !this.owner.isAlive() || this.owner.level() != this.level() || this.tickCount > this.life) {
            this.discard();
            return;
        }
        if (this.each != null) this.each.accept(this);
    }

    @Override
    public boolean isPickable() {
        return this.is(STRIKABLE);
    }

    @Override
    public float getPickRadius() {
        return 0.3F;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!this.is(STRIKABLE) || this.struck == null || !(source.getEntity() instanceof LivingEntity by) || by == this.owner || !Wrath.canHit(this.owner, by) && !(by instanceof net.minecraft.world.entity.player.Player)) return false;
        this.struck.accept(source);
        return true;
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
