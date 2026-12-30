package dragonrealms.people;

import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Somebody of a place who has been killed. Whoever finds them raises the alarm, unless they have been taken away first: a player can carry them on
 * the shoulder and leave them where nobody looks, or hide them for good in hay, in a barrel, among leaves or under water.
 */
public class Body extends Entity {
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(Body.class, EntityDataSerializers.INT), CARRIER = SynchedEntityData.defineId(Body.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> SEED = SynchedEntityData.defineId(Body.class, EntityDataSerializers.LONG);
    /** ticks that it lies there if nobody comes, and after somebody has */
    private static final int LASTS = 24000, MOURNED = 1500;

    /** who did it, if it was a player and nobody knows */
    @Nullable
    UUID killer;
    long died;
    int left = LASTS;
    boolean found;
    @Nullable
    private Player carrier;
    /** only for the drawing */
    @Nullable
    public Object drawn;

    public Body(EntityType<? extends Body> type, Level level) {
        super(type, level);
    }

    /** @param known whether everybody knows who did it already */
    static void leave(ServerLevel level, Citizen who, @Nullable ServerPlayer killer, boolean known) {
        Body body = People.BODY.get().create(level, EntitySpawnReason.TRIGGERED);
        if (body == null) return;
        body.snapTo(who.getX(), who.getY(), who.getZ(), who.yBodyRot, 0);
        body.entityData.set(WHO, who.guise().pack());
        body.entityData.set(SEED, who.soul());
        body.killer = killer == null || known ? null : killer.getUUID();
        body.died = level.getGameTime();
        body.found = known;
        if (known) body.left = MOURNED;
        level.addFreshEntity(body);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(WHO, Guise.NOBODY.pack()).define(SEED, 0L).define(CARRIER, 0);
    }

    public Guise guise() {
        return Guise.unpack(this.entityData.get(WHO), this.entityData.get(SEED));
    }

    /** Who has it on the shoulder. Known on both sides. */
    @Nullable
    public Player carrier() {
        int id = this.entityData.get(CARRIER);
        if (id == 0) return null;
        if (this.carrier == null || this.carrier.getId() != id) this.carrier = this.level().getEntity(id) instanceof Player player ? player : null;
        return this.carrier;
    }

    @Nullable
    public static Body carried(Player player) {
        for (Body body : player.level().getEntitiesOfClass(Body.class, player.getBoundingBox().inflate(3))) if (body.carrier() == player) return body;
        return null;
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("people.dragon_realms.body", this.guise().name());
    }

    @Override
    public boolean isPickable() {
        return this.carrier() == null && !this.isRemoved();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        Player by = this.carrier();
        if (by != null) {
            Vec3 back = Vec3.directionFromRotation(0, by.yBodyRot).scale(-0.12);
            this.setPos(by.getX() + back.x, by.getY(), by.getZ() + back.z);
            this.setYRot(by.yBodyRot + 90);
            this.setDeltaMovement(Vec3.ZERO);
        } else if (!this.level().isClientSide()) {
            this.applyGravity();
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 0.98, 0.6));
        }
        if (!(this.level() instanceof ServerLevel level)) return;
        if (by != null) {
            if (!by.isAlive() || by.isRemoved() || by.isSpectator() || by.isSprinting() && this.tickCount % 20 == 0 && this.random.nextInt(4) == 0) this.drop(null);
            else if (this.tickCount % 10 == 0) by.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 25, 1, true, false, false));
        } else if (this.entityData.get(CARRIER) != 0) this.entityData.set(CARRIER, 0);
        if (this.tickCount % 40 == 1) {
            Realm realm = Realms.of(level).at(this.position());
            if (realm != null) Town.of(level, realm).lies(this);
        }
        // the closest thing to a burial, when nobody looks
        if (--this.left <= 0 && by == null && Routine.unseen(level, this.position()) || this.left < -2400) this.discard();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
        if (hand != InteractionHand.MAIN_HAND || this.carrier() != null) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer by)) return InteractionResult.SUCCESS;
        if (carried(by) != null) return InteractionResult.FAIL;
        this.entityData.set(CARRIER, by.getId());
        by.sendOverlayMessage(Component.translatable("people.dragon_realms.body.carry"));
        this.level().playSound(null, this, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.4F, 0.7F);
        return InteractionResult.SUCCESS;
    }

    /** Off the shoulder. @param at where the hand points, or null to let it fall */
    void drop(@Nullable BlockPos at) {
        Player by = this.carrier();
        this.entityData.set(CARRIER, 0);
        this.carrier = null;
        if (by == null) return;
        Vec3 to = at == null ? by.position() : Vec3.atBottomCenterOf(at);
        this.setPos(to.x, to.y, to.z);
        this.level().playSound(null, this, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.4F, 0.6F);
    }

    /** The one who carries it has pointed at a block. @return whether there was something to do */
    boolean put(ServerPlayer by, BlockPos pos, BlockPos beside) {
        ServerLevel level = by.level();
        BlockState state = level.getBlockState(pos);
        boolean water = !level.getFluidState(beside).isEmpty() || !level.getFluidState(pos).isEmpty();
        if (water || hides(state)) {
            level.sendParticles(water ? ParticleTypes.SPLASH : ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 14, 0.4, 0.2, 0.4, 0.02);
            level.playSound(null, pos, water ? SoundEvents.PLAYER_SPLASH : SoundEvents.COMPOSTER_FILL, SoundSource.PLAYERS, 0.4F, 0.8F);
            by.sendOverlayMessage(Component.translatable("people.dragon_realms.body.hidden"));
            by.removeEffect(MobEffects.SLOWNESS);
            this.discard();
            return true;
        }
        this.drop(beside);
        return true;
    }

    private static boolean hides(BlockState state) {
        return state.is(Blocks.HAY_BLOCK) || state.getBlock() instanceof BarrelBlock || state.getBlock() instanceof ComposterBlock || state.getBlock() instanceof LeavesBlock || state.is(Blocks.BUSH) || state.is(Blocks.SWEET_BERRY_BUSH);
    }

    /** Somebody has seen it: from now on it is a matter of the others. */
    void found() {
        this.found = true;
        this.left = Math.min(this.left, MOURNED);
    }

    /** It is known who did it: it falls to the floor and there is nothing left to find out. */
    public void disclose() {
        this.drop(null);
        this.found();
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(WHO, input.getIntOr("who", 0));
        this.entityData.set(SEED, input.getLongOr("seed", 0));
        this.killer = input.read("killer", UUIDUtil.CODEC).orElse(null);
        this.died = input.getLongOr("died", 0);
        this.left = input.getIntOr("left", 0);
        this.found = input.getBooleanOr("found", true);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("who", this.entityData.get(WHO));
        output.putLong("seed", this.entityData.get(SEED));
        if (this.killer != null) output.store("killer", UUIDUtil.CODEC, this.killer);
        output.putLong("died", this.died);
        output.putInt("left", this.left);
        output.putBoolean("found", this.found);
    }
}
