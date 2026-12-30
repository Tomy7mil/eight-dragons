package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Age;
import dragonrealms.people.Guise;
import dragonrealms.people.Seen;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import org.jspecify.annotations.Nullable;

/**
 * A son or a daughter of players. Neither a citizen nor anybody that the law, thieves, fights or courtship know about: nothing and nobody can hurt them,
 * no monster sees them, and whatever happens they are taken home.
 */
public class Child extends PathfinderMob implements Kindred, Seen, dragonrealms.people.Parley.Speaker {
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(Child.class, EntityDataSerializers.INT), ACT = SynchedEntityData.defineId(Child.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> SEED = SynchedEntityData.defineId(Child.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> NAME = SynchedEntityData.defineId(Child.class, EntityDataSerializers.STRING);

    @Nullable
    private Soul soul;
    @Nullable
    private Guise guise;
    final Games games = new Games(this);
    /** who speaks with it now */
    @Nullable
    ServerPlayer visitor;
    final dragonrealms.people.Parley parley = new dragonrealms.people.Parley();

    public Child(EntityType<? extends Child> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPermanentlyInvulnerable(true);
        this.setPathfindingMalus(PathType.WATER, 16);
        this.setPathfindingMalus(PathType.WATER_BORDER, 8);
        this.setPathfindingMalus(PathType.LAVA, -1);
        this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, -1);
        this.setPathfindingMalus(PathType.DAMAGING_IN_NEIGHBOR, -1);
        this.setPathfindingMalus(PathType.DOOR_WOOD_CLOSED, 0);
    }

    static AttributeSupplier.Builder traits() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1.05).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    /** A bundle is small, and it is meant to be picked up. */
    @Override
    public float getPickRadius() {
        return this.guise().age() == Age.BABY ? 0.22F : 0.05F;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(WHO, Guise.NOBODY.pack());
        data.define(SEED, 0L);
        data.define(ACT, 0);
        data.define(NAME, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (data == WHO || data == SEED) this.guise = null;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new Trail(this, level);
    }

    @Override
    public Guise guise() {
        if (this.guise == null) this.guise = Guise.unpack(this.entityData.get(WHO), this.entityData.get(SEED));
        return this.guise;
    }

    public Age age() {
        return this.guise().age();
    }

    @Override
    public Act act() {
        return Act.of(this.entityData.get(ACT));
    }

    void act(Act act) {
        if (act.ordinal() != this.entityData.get(ACT)) this.entityData.set(ACT, act.ordinal());
    }

    @Nullable
    @Override
    public Soul bond() {
        return this.soul;
    }

    @Override
    public Mob entity() {
        return this;
    }

    void embody(Soul soul) {
        this.soul = soul;
        soul.body = this;
        Guise g = soul.guise.aged(soul.birth.age);
        this.entityData.set(WHO, g.pack());
        this.entityData.set(SEED, g.seed());
        this.entityData.set(NAME, soul.name());
        this.guise = null;
        this.getAttribute(Attributes.SCALE).setBaseValue(g.height());
        this.setNoGravity(soul.birth.age == Age.BABY);
    }

    @Override
    protected Component getTypeName() {
        String name = this.entityData.get(NAME);
        return name.isEmpty() ? super.getTypeName() : Component.literal(name);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        dragonrealms.Safely.run("The mind of a child", () -> this.mind(level));
    }

    private void mind(ServerLevel level) {
        if (this.soul == null || this.soul.body != this) {
            this.discard();
            return;
        }
        if (this.visitor != null && (!this.visitor.isAlive() || this.visitor.hasDisconnected() || this.visitor.distanceToSqr(this) > 64)) this.visitor = null;
        this.games.tick(level);
        dragonrealms.people.Swim.tick(level, this, this.gills(), false);
    }

    private boolean gills() {
        return dragonrealms.people.Swim.gills(this.guise());
    }

    @Override
    protected int decreaseAirSupply(int now) {
        return this.gills() ? now : super.decreaseAirSupply(now);
    }

    // ---- in somebody's arms: the game tells everybody about it but the one who carries

    @Override
    public boolean startRiding(net.minecraft.world.entity.Entity to, boolean force, boolean known) {
        boolean rides = super.startRiding(to, force, known);
        if (rides) tell(to);
        if (rides && to instanceof ServerPlayer player && this.age() == Age.BABY) dragonrealms.date.Company.gesture(player, dragonrealms.people.Act.CARRY, 40);
        return rides;
    }

    @Override
    public void stopRiding() {
        var from = this.getVehicle();
        super.stopRiding();
        tell(from);
        if (from instanceof ServerPlayer player && !player.hasDisconnected()) dragonrealms.date.Company.still(player);
    }

    private static void tell(net.minecraft.world.entity.@org.jspecify.annotations.Nullable Entity who) {
        if (who instanceof ServerPlayer player && player.connection != null && !player.hasDisconnected()) player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetPassengersPacket(player));
    }

    // ---- out of all harm

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD) || source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) this.discard();
        else if (source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || source.is(net.minecraft.world.damagesource.DamageTypes.LAVA) || source.is(net.minecraft.world.damagesource.DamageTypes.DROWN)) this.home(level);
        return false;
    }

    /** Taken home at once. */
    void home(ServerLevel level) {
        if (this.soul == null) return;
        GlobalPos home = House.of(level.getServer(), this.soul);
        this.stopRiding();
        if (home != null) this.discard();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean canBeSeenByAnyone() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean skipAttackInteraction(Entity source) {
        return true;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    /** Neither tags nor leads: with a child one speaks. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
        // without waving about what one has in the hand
        return this.isAlive() && this.mobInteract(player, hand).consumesAction() ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p && this.soul != null) {
            // crouching: up into the arms, without many words
            if (p.isSecondaryUseActive() && Nursery.lifts(p, this)) Nursery.lift(p, this);
            else Nursery.open(p, this);
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    /** For the voices of people: small ones speak high. */
    @Override
    public float getVoicePitch() {
        return switch (this.age()) {
            case BABY -> 2;
            case SMALL -> 1.8F;
            case CHILD -> 1.6F;
            case TEEN -> 1.3F;
            case ADULT -> 1;
        };
    }

    @Override
    public void picks(ServerPlayer player, net.minecraft.resources.Identifier id) {
        Nursery.choose(player, this, id);
    }

    @Override
    public void leaves(ServerPlayer player) {
        Nursery.bye(player, this);
    }

    // ---- keeping: the soul does it

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    @Override
    public void die(DamageSource source) {
        // never
        this.setHealth(this.getMaxHealth());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.soul != null && this.soul.body == this) {
            this.soul.look();
            this.soul.body = null;
        }
        super.remove(reason);
    }

    /** One of the parents who plays, or null: the closest one. */
    @Nullable
    ServerPlayer parent(double range) {
        if (this.soul == null || this.soul.birth == null || !(this.level() instanceof ServerLevel level)) return null;
        ServerPlayer best = null;
        for (ServerPlayer p : level.players()) if (this.soul.birth.parents.contains(p.getUUID()) && !p.isSpectator() && p.distanceToSqr(this) < range * range && (best == null || p.distanceToSqr(this) < best.distanceToSqr(this))) best = p;
        return best;
    }

    void face(LivingEntity e) {
        this.getLookControl().setLookAt(e, 30, 30);
    }
}
