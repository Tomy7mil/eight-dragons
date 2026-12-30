package dragonrealms.people;

import com.mojang.serialization.Codec;
import dragonheroes.Race;
import dragonrealms.faith.Regalia;
import dragonrealms.faith.Worshipper;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Somebody who lives in a realm. Who belongs to a spot is brought to life by {@link Settling} and is not saved with the world;
 * those who come out of an egg or a command have no place and are.
 */
public class Citizen extends PathfinderMob implements Person, Worshipper, Seen, Parley.Speaker {
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT), ACT = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> ROLE = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.STRING), HONOUR = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> MEANS = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OUTLAW = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> SEED = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.LONG);
    /** what they have made of their life, to be read by those who look at them */
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);
    /** how far people see in the light of day */
    static final double SIGHT = 18, GUARD_SIGHT = 26;

    @Nullable
    private Guise guise;
    /** where this one belongs, on the server only */
    @Nullable
    BlockPos spot;
    BlockPos home = BlockPos.ZERO;
    @Nullable
    Town town;
    final Routine routine = new Routine(this);
    final Fight fight = new Fight(this);
    final Fear fear = new Fear(this);
    final Mind mind = new Mind(this);
    /** what they are stealing right now, and at which tick they think of it again */
    @Nullable
    Heist heist;
    int nextTheft;
    /** tied up or badly hurt: does not move from the spot until somebody helps */
    private boolean captive;
    /** the player that they want to speak with */
    @Nullable
    ServerPlayer errandTo;
    /** what they have come to say to a player on their own, or null */
    Callers.@Nullable Call call;
    /** what moves them for a while instead of their own head: see package date */
    public dragonrealms.date.@Nullable Drive drive;
    /** the beast that they lead */
    @Nullable
    Mob beast;
    /** on the way to a cell, until this game time */
    long taken;
    /** the place for which this one fights far from home, as a soldier; null for everybody else */
    dragonrealms.realm.@Nullable Realm banner;
    /** what a trader from elsewhere has brought, and from which place this one comes on a visit */
    dragonrealms.realm.@Nullable Livelihood cargo;
    dragonrealms.realm.@Nullable Realm from;
    /** came to help and goes away again, at this game time */
    boolean guest;
    long leaves;
    /** ticks that are left to get up a wall; 0 while both feet are on the ground */
    int climbing;
    /** until which tick somebody knocked out does not come round */
    private int stunned;
    /** who is talking with this one through the window */
    @Nullable
    ServerPlayer visitor;
    /** where the two are in it */
    public final Parley parley = new Parley();
    private List<ItemStack> loose;
    /** who killed this one, and whether it is known; or it was a beast, and there is nothing to find out */
    @Nullable
    private ServerPlayer slayer;
    private boolean solved = true;
    /** what somebody without a spot has sold */
    final List<Integer> sold = new ArrayList<>();
    final Till.Book till = new Till.Book();
    /** who stands at the counter with the shop open: several at once may */
    final java.util.Set<ServerPlayer> shoppers = new java.util.LinkedHashSet<>();

    // ---- only for the drawing
    /** when the act changed, the one before, and whatever the renderer keeps here */
    public int actSince = -100;
    public Act actBefore = Act.IDLE;
    @Nullable
    public Object drawn;

    public Citizen(EntityType<? extends Citizen> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.getNavigation().setCanFloat(true);
        this.setPathfindingMalus(PathType.WATER, 12);
        this.setPathfindingMalus(PathType.WATER_BORDER, 6);
        this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 16);
        this.setPathfindingMalus(PathType.FIRE, -1);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.ATTACK_DAMAGE, 2)
                .add(Attributes.ARMOR, 0).add(Attributes.KNOCKBACK_RESISTANCE, 0).add(Attributes.STEP_HEIGHT, 1.13);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(WHO, Guise.NOBODY.pack());
        data.define(SEED, 0L);
        data.define(ACT, 0);
        data.define(OUTLAW, false);
        data.define(ROLE, "");
        data.define(LEVEL, 0);
        data.define(HONOUR, "");
        data.define(MEANS, 2);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (data == WHO || data == SEED || data == MEANS) {
            this.guise = null;
            this.drawn = null;
        }
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new Walk(this, level);
    }

    // ---- what they have made of their life

    /** Never null on the server: level, crafts, knacks and gear. */
    public dragonrealms.saga.Saga saga() {
        return dragonrealms.saga.Sagas.of(this);
    }

    /** The level that others see, known on both sides; 0 before it is known. */
    public int rank() {
        return this.entityData.get(LEVEL);
    }

    protected void rank(int level) {
        this.entityData.set(LEVEL, level);
    }

    /** the level that the body knows about; 0 for a new body */
    private int learnt;

    protected void learnt(int level) {
        this.learnt = level;
    }

    /** Now and then: what the days have taught them, if nobody has said it yet. */
    protected void catchUp() {
        if (this.learnt == 0) this.strengthen();
        else if (this.saga().level() != this.learnt) this.grown();
    }

    /** They have just reached a new level: one sees it, and they are stronger from now on. */
    public void grown() {
        if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) return;
        boolean news = this.learnt > 0 && this.saga().level() > this.learnt;
        float share = this.getHealth() / Math.max(1, this.getMaxHealth());
        this.strengthen();
        this.setHealth(this.getMaxHealth() * Math.min(1, share + (news ? 0.25F : 0)));
        if (!news) return;
        level.playSound(null, this, SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.NEUTRAL, 0.35F, 1.4F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, this.getX(), this.getY(0.6), this.getZ(), 14, 0.4, 0.7, 0.4, 0.03);
    }

    /** Gives the body what the saga says. */
    protected void strengthen() {
        // a champion is as good as the round of the tournament asks for
        if (this.role().equals("champion") || this.role().equals("ward") || this.role().equals("captive")) return;
        this.learnt(this.saga().level());
        this.rank(this.learnt);
        if (this.outlaw()) Bandit.arm(this);
        else if (!this.fight.on()) this.fight.arm();
    }

    /** What is kept of somebody who goes with a player or walks the roads; null for all others. */
    public dragonrealms.bond.@Nullable Soul bond() {
        return null;
    }

    // ---- in the water

    /** At home in the sea. */
    public boolean gills() {
        return Swim.gills(this.guise());
    }

    @Override
    protected int decreaseAirSupply(int now) {
        return this.gills() ? now : super.decreaseAirSupply(now);
    }

    // ---- sides in a fight

    /** with whom they stand if it is not their place that says so, or null */
    @Nullable
    Object cause;

    /** On the same side: neither hurts the other, and they help each other. */
    public boolean sides(@Nullable Entity other) {
        if (other == this) return true;
        if (!(other instanceof Citizen c) || c.bonded()) return false;
        if (this.cause != null || c.cause != null) return this.cause != null && this.cause.equals(c.cause);
        if (this.outlaw() || c.outlaw()) return this.outlaw() && c.outlaw();
        // soldiers of two places at war are no friends, wherever they were born
        if (Fray.foes(this, c)) return false;
        return this.side() == null ? c.side() == null : this.side().equals(c.side());
    }

    /** Whether this one may hit that one now: an enemy, or somebody who attacks its people. */
    public boolean foe(LivingEntity other) {
        return other.isAlive() && other != this && this.fight.foe(other);
    }

    /** In a bout for practice, in which nobody gets hurt. */
    public boolean spars() {
        return this.fight.friendly();
    }

    /** Does one of the things that they can do: for those who want to say which one it is. */
    public void shows(String what) {
    }

    /** In the middle of one of the feats that everybody sees coming. */
    public boolean performs() {
        return this.fight.feats.busy();
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return this.sides(other) || super.considersEntityAsAlly(other);
    }

    /** What an arrow of this one is worth, before the bow. */
    public double might() {
        return this.fight.might();
    }

    /** What a spell of this one is worth: 1 for a beginner. */
    public float spellForce() {
        return (0.55F + this.saga().level() * 0.022F) * (1 + this.saga().boon(dragonrealms.saga.Boon.SPELL));
    }

    // ---- who they are

    @Override
    public Guise guise() {
        if (this.guise == null) this.guise = Guise.unpack(this.entityData.get(WHO), this.entityData.get(SEED));
        return this.guise;
    }

    public void become(Guise guise) {
        this.entityData.set(WHO, guise.pack());
        this.entityData.set(SEED, guise.seed());
        this.guise = null;
        this.getAttribute(Attributes.SCALE).setBaseValue(guise.height());
        if (Swim.gills(guise)) this.setPathfindingMalus(PathType.WATER, 1);
        this.strengthen();
        if (guise.job() == Job.PRIEST) Regalia.dress(this, guise.faith());
        this.setHealth(this.getMaxHealth());
    }

    /** Who this is, whatever body it has: the same number for ever, also away from home. 0 is nobody. */
    public long soul() {
        return this.guise().seed();
    }

    /** Whether this one can be robbed, struck from behind, threatened and all the rest: a grown one who goes with nobody. */
    public boolean fair() {
        return !this.bonded() && !this.guise().age().child();
    }

    /** Orcs are broad: whatever is wider than a person gets caught at the leaf of an open door. */
    @Override
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        var all = super.getDefaultDimensions(pose);
        return this.getScale() > 1 ? all.scale(1 / this.getScale(), 1) : all;
    }

    /** Those whom the guards go for: bandits, and other bandits do not. */
    boolean outlaw(Citizen guard) {
        return this.outlaw() && !guard.outlaw() || Fray.foes(this, guard);
    }

    /** Lives from what others have, with a weapon in the hand. Known on both sides. */
    public boolean outlaw() {
        return this.entityData.get(OUTLAW);
    }

    void bandit() {
        this.entityData.set(OUTLAW, true);
        Bandit.arm(this);
    }

    /** What brings somebody here who does not live here: caravan, peddler, bard, wounded, ward... or nothing. Known on both sides. */
    public String role() {
        return this.entityData.get(ROLE);
    }

    void role(String role) {
        this.entityData.set(ROLE, role);
    }

    /** How well off their place is, 0 ruined to 4 rich: it shows in what they wear. Known on both sides. */
    public int means() {
        return this.entityData.get(MEANS);
    }

    void means(int means) {
        if (means != this.entityData.get(MEANS)) this.entityData.set(MEANS, means);
    }

    /** What they have come to be by themselves: captain, musician... or nothing. Known on both sides. */
    public String honour() {
        return this.entityData.get(HONOUR);
    }

    void honour(String honour) {
        this.entityData.set(HONOUR, honour);
    }

    /** What they are, as it is said of them: what they do on the road, or else their trade. */
    public net.minecraft.network.chat.MutableComponent calling() {
        if (this.role().equals("fence") || this.role().equals("master") || this.role().equals("rogue")) return Component.translatable("guild.dragon_realms.role." + this.role() + (this.woman() ? ".f" : ""));
        String key = this.outlaw() ? "people.dragon_realms.bandit" : this.role().isEmpty() || this.role().equals("guard") || this.role().equals("priest") ? null : "people.dragon_realms.role." + this.role();
        if (key == null && !this.honour().isEmpty()) return Component.translatable("people.dragon_realms.honour." + this.honour() + (this.woman() ? ".f" : ""), this.guise().title());
        return key == null ? this.guise().title() : Component.translatable(key + (this.woman() ? ".f" : ""));
    }

    /** Sits on the ground until somebody helps. */
    public void captive(boolean on) {
        this.captive = on;
        this.act(on ? Act.DOWN : Act.IDLE);
    }

    public boolean isCaptive() {
        return this.captive;
    }

    /** Whether they stand and fight instead of running away. */
    public boolean fights() {
        return this.job().fights || this.outlaw() || this.fight.armed();
    }

    /** The place for which they fight: that of a soldier far from home, or else their own. */
    public dragonrealms.realm.@Nullable Realm side() {
        return this.banner != null ? this.banner : this.realm();
    }

    /** Whether this one goes with a player: the law, thieves and gossip leave them alone. */
    public boolean bonded() {
        return false;
    }

    /** What there is to talk about with this one: see {@link Talk#FOLK}. */
    protected String page() {
        return Talk.FOLK;
    }

    /** Whether that player may tell this one what to do. */
    public boolean obeys(ServerPlayer player) {
        return false;
    }

    /** Comes to live at a spot. */
    void settle(Town town, BlockPos spot, BlockPos home) {
        this.honour(Fates.honour(town.level, this.soul()));
        this.means(town.fortune().step());
        this.town = town;
        this.spot = spot.immutable();
        this.home = home.immutable();
        // what their place is good at shows in them too
        this.strengthen();
        this.setHealth(this.getMaxHealth());
    }

    @Override
    public Job job() {
        return this.guise().job();
    }

    @Override
    public Race race() {
        return this.guise().race();
    }

    public Faith faith() {
        return this.guise().faith();
    }

    public boolean woman() {
        return this.guise().woman();
    }

    @Nullable
    @Override
    public Realm realm() {
        return this.town == null ? null : this.town.realm;
    }

    /** Who is speaking with this one, or null. */
    @Nullable
    public ServerPlayer visitor() {
        return this.visitor;
    }

    /** The place with all who live there, or null. */
    @Nullable
    public Town town() {
        return this.town;
    }

    @Override
    protected Component getTypeName() {
        return Component.literal(this.guise().name());
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    // ---- what they do

    @Override
    public Act act() {
        return Act.of(this.entityData.get(ACT));
    }

    public void act(Act act) {
        if (act.ordinal() != this.entityData.get(ACT)) this.entityData.set(ACT, act.ordinal());
    }

    /** Puts something in a hand, unless it is there already. */
    public void hold(EquipmentSlot slot, ItemStack stack) {
        if (!ItemStack.isSameItem(this.getItemBySlot(slot), stack)) {
            this.setItemSlot(slot, stack);
            this.setDropChance(slot, 0);
        }
    }

    /** The same, but also if only what is on it has changed. */
    void wield(EquipmentSlot slot, ItemStack stack) {
        if (ItemStack.isSameItemSameComponents(this.getItemBySlot(slot), stack)) return;
        this.setItemSlot(slot, stack.copy());
        this.setDropChance(slot, 0);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        long from = System.nanoTime();
        dragonrealms.Safely.run("The mind of somebody", () -> this.mindful(level));
        Swim.tick(level, this, this.gills(), this.fight.on() || this.fear.on() || this.heist != null);
        Climb.tick(this);
        Town.spent += System.nanoTime() - from;
    }

    private void mindful(ServerLevel level) {
        if (this.tickCount < this.stunned) {
            this.getNavigation().stop();
            return;
        }
        if (this.visitor != null && (!this.visitor.isAlive() || this.visitor.hasDisconnected() || this.visitor.distanceToSqr(this) > 64)) Talk.shut(this);
        // the mule walks by itself, the rope is only to be seen
        if (this.beast != null && this.tickCount % 10 == 0 && this.beast.distanceToSqr(this) > 7) this.beast.getNavigation().moveTo(this, 1.3);
        if (this.captive) {
            this.getNavigation().stop();
            this.act(Act.DOWN);
            if (this.guest && level.getGameTime() > this.leaves && Routine.unseen(level, this.position())) this.discard();
            return;
        }
        if (this.drive != null) {
            if (!this.fight.on() && !this.fear.on() && this.drive.tick(level, this)) return;
            this.drive = null;
        }
        if (this.errandTo != null && this.visitor == null && this.tickCount % 20 == 0) {
            ServerPlayer to = this.errandTo;
            if (to.isRemoved() || !to.isAlive() || to.distanceToSqr(this) > 60 * 60) this.errandTo = null;
            else if (this.distanceToSqr(to) < 9 && this.hasLineOfSight(to) && to.containerMenu == to.inventoryMenu) {
                this.errandTo = null;
                Talk.open(to, this);
            } else this.routine.visit(to);
        }
        if (this.call != null && !Callers.goes(level, this, this.call)) this.call = null;
        if (this.taken > 0 && (level.getGameTime() > this.taken || this.routine.delivered())) {
            Thieves.jail(level, this);
            return;
        }
        if (this.heist != null && this.visitor == null) {
            if (!this.heist.tick(level)) this.heist = null;
            return;
        }
        if (this.tickCount % 100 == 0 && !this.fight.on() && this.getHealth() < this.getMaxHealth()) this.heal(this.getMaxHealth() * 0.02F * (1 + this.saga().boon(dragonrealms.saga.Boon.MEND)));
        if (this.learnt == 0 || (this.tickCount + this.getId()) % 200 == 0 && !this.fight.on()) this.catchUp();
        if (this.fear.on() && !this.fight.on() && (this.tickCount + this.getId()) % 20 == 0 && this.fear.of() instanceof Mob beast && beast.isAlive() && beast.distanceToSqr(this) < 100 && this.fight.dares(beast)) {
            this.fear.calm();
            this.fight.defend(beast, 300);
        }
        if (this.fight.armed() ? this.fight.tick(level) : this.fear.tick(level) || this.fight.tick(level)) return;
        this.routine.tick(level);
    }

    @Override
    public void tick() {
        long from = System.nanoTime();
        super.tick();
        if (!this.level().isClientSide()) Town.whole += System.nanoTime() - from;
    }

    /** Whoever stands, sits or lies still on firm ground needs no physics in every tick: a look now and then at what is under the feet is enough. */
    @Override
    public void travel(Vec3 input) {
        if (!this.level().isClientSide() && this.onGround() && input.lengthSqr() < 1.0E-5 && this.hurtTime == 0 && !this.isInWater() && !this.isInLava() && !this.isPassenger()) {
            Vec3 now = this.getDeltaMovement();
            if (now.y <= 0 && now.horizontalDistanceSqr() < 1.0E-5 && (this.tickCount + this.getId()) % 8 != 0) return;
        }
        super.travel(input);
    }

    @Override
    protected void pushEntities() {
        // crowds: enough now and then, and never those who sit or sleep
        if (this.level().isClientSide() || (this.tickCount + this.getId()) % 3 == 0 && !this.isSleeping() && !this.act().seated()) super.pushEntities();
    }

    @Override
    public boolean isPushable() {
        return super.isPushable() && !this.isSleeping() && !this.act().seated() && !this.routine.courtesy.slips();
    }

    /** Whoever lets others pass, or is spoken to, is not shoved about by them. */
    @Override
    protected void doPush(Entity other) {
        if (this.routine.courtesy.slips() || other instanceof Citizen c && (c.routine.courtesy.slips() || c.visitor != null)) return;
        super.doPush(other);
    }

    @Override
    public int getMaxHeadYRot() {
        return 65;
    }

    @Override
    public int getHeadRotSpeed() {
        return 8;
    }

    @Override
    public void picks(ServerPlayer player, net.minecraft.resources.Identifier id) {
        if (this.visitor == player) Talk.choose(player, this, id);
    }

    @Override
    public void leaves(ServerPlayer player) {
        if (this.visitor == player) this.visitor = null;
        Wares.leaves(player, this);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return super.mobInteract(player, hand);
        if (this.outlaw()) {
            // whoever raises a shield or draws a bow knows that already
            if (player instanceof ServerPlayer p && player.getMainHandItem().isEmpty()) this.busy(p, "foe");
            return InteractionResult.PASS;
        }
        if (this.drive != null && player instanceof ServerPlayer p) {
            this.drive.touched(p, this);
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer p && Thieves.grab(p, this)) {
            Talk.open(p, this);
            return InteractionResult.SUCCESS;
        }
        if (player.isCrouching() && player instanceof ServerPlayer p && this.fair() && dragonrealms.crime.Pockets.reach(p, this)) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer visitor)) return InteractionResult.SUCCESS;
        if (this.isSleeping()) Said.tell(this, Component.translatable("people.dragon_realms.asleep"));
        String why = this.isSleeping() ? "asleep" : !this.awake() ? "stunned" : this.fight.on() ? this.fight.friendly() ? "spar" : "fight" : this.fear.on() ? "fear" : null;
        if (why == null) Talk.open(visitor, this);
        else this.busy(visitor, why);
        return InteractionResult.SUCCESS;
    }

    /** Why nobody can speak with this one now, in one line above the belt. */
    protected void busy(ServerPlayer player, String why) {
        player.sendOverlayMessage(Component.translatable("talk.dragon_realms.busy." + why, Report.name(this)).withColor(0xE9E0CE));
    }

    /** Tags for names, leads and shears are for beasts: with people one speaks, whatever one has in the hand, and nothing of it is used up by that. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
        if (!this.isAlive()) return InteractionResult.PASS;
        InteractionResult result = this.mobInteract(player, hand);
        if (result.consumesAction()) this.gameEvent(net.minecraft.world.level.gameevent.GameEvent.ENTITY_INTERACT, player);
        // nobody waves a sword about to say hello: those around would take it for what it looks like
        return result.consumesAction() ? InteractionResult.CONSUME : result;
    }

    @Override
    public boolean canBeLeashed() {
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

    // ---- wounds

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        Entity by = source.getEntity();
        // friends do not hurt each other, however the arrows fly
        if (by instanceof LivingEntity rival && dragonrealms.saga.Bouts.touched(this, rival, source)) return false;
        if (by instanceof Citizen other && other != this && this.sides(other)) return false;
        boolean guarded = this.job().fights && this.awake() && !(by instanceof LivingEntity attacker && this.fight.target() != attacker && !this.sees(attacker));
        if (by instanceof ServerPlayer player && Tourney.astray(this, player)) return false;
        // whoever is led by a player goes where the player goes: only an enemy ends the journey, not a ditch
        if (by == null && this.guest && (this.role().equals("ward") || this.role().equals("captive")) && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (by instanceof ServerPlayer && (this.role().equals("master") || this.role().equals("fence") || this.role().equals("rogue"))) {
            Said.tell(this, Component.translatable("guild.dragon_realms.peace"));
            return false;
        }
        if (this.role().equals("champion")) {
            damage = Tourney.struck(this, by instanceof LivingEntity l ? l : null, damage);
            if (damage <= 0) return false;
        }
        if (by instanceof LivingEntity rival && this.awake() && (this.fight.on() || guarded) && this.sees(rival)) {
            damage = dragonrealms.saga.Blows.met(this, rival, source, damage);
            if (damage <= 0) return false;
        }
        // who sees it coming never falls at the first blow
        if (guarded && by != null && this.getHealth() > this.getMaxHealth() * 0.5F) damage = Math.min(damage, this.getMaxHealth() * 0.45F);
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && this.isAlive() && by instanceof LivingEntity attacker && attacker != this) {
            this.routine.leave();
            if (this.fights()) this.fight.provoked(attacker);
            else if (this.heist != null) this.heist.caught();
            else if (this.fair() && this.fight.dares(attacker)) this.fight.defend(attacker, 400);
            else this.fear.of(attacker, 200);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel world && !this.bonded() && this.isDeadOrDying()) {
            if (source.getEntity() instanceof Citizen killer && killer != this) dragonrealms.saga.Sagas.earn(killer, killer.saga().arms(), 14 + this.saga().level() * 0.6F);
            // what a player has given to them can be taken back
            for (ItemStack stack : dragonrealms.saga.Sagas.presents(this)) this.spawnAtLocation(world, stack);
            dragonrealms.saga.Sagas.of(world.getServer()).forget(this.soul());
        }
        if (!(this.level() instanceof ServerLevel level) || this.town == null) return;
        if (this.spot != null) Settling.died(level, this);
        this.town.stirred();
        // a beast did it, or everybody saw who: there is nothing to find out
        if (this.fair() && this.solved && !this.guest) this.town.lost(this.guise(), this.slayer);
    }

    /** Those who live somewhere are not gone in a puff: they lie where they fell. */
    @Override
    protected void tickDeath() {
        if (this.deathTime < 19 || !(this.level() instanceof ServerLevel level) || !this.fair() || this.realm() == null || this.isRemoved()) {
            super.tickDeath();
            return;
        }
        Body.leave(level, this, this.slayer, this.solved);
        this.remove(RemovalReason.KILLED);
    }

    /** The law says who killed this one, and whether anybody knows it. */
    public void slain(@Nullable ServerPlayer by, boolean known) {
        this.slayer = by;
        this.solved = known;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        if (source.getEntity() != null) {
            for (ItemStack stack : this.pockets()) if (!stack.isEmpty()) this.spawnAtLocation(level, stack.copy());
            for (ItemStack stack : Thieves.loot(this)) if (!stack.isEmpty()) this.spawnAtLocation(level, stack.copy());
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return Voices.pitch(this);
    }

    @Override
    public void remove(RemovalReason reason) {
        this.routine.leave();
        if (this.beast != null && !this.level().isClientSide()) {
            this.beast.removeLeash();
            this.beast.discard();
            this.beast = null;
        }
        super.remove(reason);
        if (this.town != null) this.town.forget(this.spot != null ? this.spot : this, this);
    }

    // ---- the law asks

    @Override
    public boolean awake() {
        return this.isAlive() && !this.isSleeping() && this.tickCount >= this.stunned;
    }

    /** Knocked out for a while. */
    public void stun(int ticks) {
        this.routine.leave();
        this.fear.calm();
        this.fight.calm();
        this.stunned = this.tickCount + ticks;
        this.getNavigation().stop();
        this.act(Act.COWER);
    }

    @Override
    public boolean sees(LivingEntity somebody) {
        if (!this.awake() || somebody == this || somebody.isInvisible() || somebody.isSpectator() || somebody.level() != this.level()) return false;
        double range = this.fights() ? GUARD_SIGHT : SIGHT;
        int light = lightAt(somebody);
        if (light < 4) range *= 0.45;
        else if (light < 8) range *= 0.7;
        if (this.fight.seeks()) range *= 1.25;
        if (somebody.isCrouching()) range *= 0.4;
        // already looking for that one
        if (this.fear.of() == somebody || this.fight.target() == somebody) range = Math.max(range * 1.5, 6);
        Vec3 way = somebody.getEyePosition().subtract(this.getEyePosition());
        double far = way.length();
        if (far > range) return false;
        if (far > 0.8) {
            Vec3 look = Vec3.directionFromRotation(0, this.getYHeadRot()), flat = way.horizontal();
            if (flat.lengthSqr() > 1.0E-4 && look.dot(flat.normalize()) < 0.3) return false;      // some 72 degrees to each side
        }
        return this.hasLineOfSight(somebody);
    }

    /** The same for things that do not hide. */
    boolean notices(Entity thing) {
        Vec3 way = thing.position().add(0, 0.3, 0).subtract(this.getEyePosition());
        double far = way.length(), range = this.job().fights ? 13 : 11;
        BlockPos at = thing.blockPosition().above();
        int light = Math.max(this.level().getBrightness(LightLayer.BLOCK, at), this.level().getBrightness(LightLayer.SKY, at) - this.level().getSkyDarken());
        if (light < 4) range *= 0.45;
        else if (light < 8) range *= 0.7;
        if (far > range) return false;
        Vec3 flat = way.horizontal();
        if (far > 1.5 && flat.lengthSqr() > 1.0E-4 && Vec3.directionFromRotation(0, this.getYHeadRot()).dot(flat.normalize()) < 0.2) return false;
        return this.level().clip(new net.minecraft.world.level.ClipContext(this.getEyePosition(), thing.position().add(0, 0.3, 0), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    /** 0 to 15, with the light of the sky as bright as the hour allows. */
    static int lightAt(LivingEntity who) {
        BlockPos at = BlockPos.containing(who.getEyePosition());
        Level level = who.level();
        return Math.max(level.getBrightness(LightLayer.BLOCK, at), level.getBrightness(LightLayer.SKY, at) - level.getSkyDarken());
    }

    @Override
    public List<ItemStack> pockets() {
        if (this.town == null || this.spot == null || !(this.level() instanceof ServerLevel level)) {
            if (this.loose == null) this.loose = Wares.pockets(this, 0);
            return this.loose;
        }
        Lives lives = Lives.of(level);
        Lives.Life life = lives.at(this.spot);
        long day = level.getGameTime() / 24000;
        if (life.pockets == null || life.filled < day - 1) {
            life.pockets = Wares.pockets(this, day);
            life.filled = day;
        }
        lives.setDirty();
        return life.pockets;
    }

    @Override
    public void alarm(ServerPlayer culprit, int ticks) {
        if (!this.isAlive()) return;
        if (this.isSleeping()) this.stopSleeping();
        this.routine.leave();
        // whoever has taken up what was at hand goes on with that
        if (this.fight.armed()) return;
        if (this.fights()) this.fight.chase(culprit);
        else this.fear.alarm(culprit, ticks);
    }

    @Override
    public void calm() {
        this.leaves = this.level().getGameTime() + 1200;
        this.fear.calm();
        this.fight.calm();
    }

    @Override
    public void chase(ServerPlayer culprit) {
        if (!this.isAlive()) return;
        if (this.isSleeping()) this.stopSleeping();
        this.routine.leave();
        if (this.fight.armed()) return;
        if (this.fights()) this.fight.chase(culprit);
        else this.fear.of(culprit, 400);
    }

    @Override
    public void say(String key) {
        Said.tell(this, Component.translatable(key));
    }

    @Override
    public void worship(BlockPos altar, BlockPos place, int ticks) {
        if (this.level() instanceof ServerLevel level && this.awake() && !this.fear.on() && !this.fight.on() && this.visitor == null) {
            this.routine.worship(level, altar, place, ticks);
            dragonrealms.saga.Sagas.practise(this, dragonrealms.saga.Craft.FAITH, 3);
        }
    }

    public boolean follows(LivingEntity one) {
        return this.routine.follows(one);
    }

    /** Goes wherever that player goes until then, and not a step further. */
    public void accompany(LivingEntity player, long until) {
        this.leaves = until;
        this.routine.follow(player, until);
    }

    // ---- shots of the bow of guards

    /**
     * An arrow or a bolt.
     *
     * @param force   how much more than usual it does
     * @param trail   what it leaves in the air, or null
     */
    public void loose(ServerLevel level, LivingEntity target, float force, float speed, float astray, net.minecraft.core.particles.@Nullable ParticleOptions trail) {
        ItemStack bow = this.getMainHandItem();
        var shot = net.minecraft.world.entity.projectile.ProjectileUtil.getMobArrow(this, this.arrow(target), 1, bow);
        shot.pickup = net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup.DISALLOWED;
        shot.setBaseDamage(this.might() * 0.4 * force * 2 / speed);
        if (trail != null) shot.setCritArrow(true);
        Vec3 to = this.lead(target, speed);
        double x = to.x - this.getX(), z = to.z - this.getZ(), y = target.getY(0.4) - shot.getY(), flat = Math.sqrt(x * x + z * z);
        shot.shoot(x, y + flat * 0.11 * 4 / (speed * speed), z, speed, astray);
        level.addFreshEntity(shot);
        this.playSound(dragonrealms.saga.Arm.of(bow) == dragonrealms.saga.Arm.CROSSBOW ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT, 0.8F, 1 / (this.getRandom().nextFloat() * 0.4F + 0.8F));
    }

    /** Where it will be when something of that speed gets there, more or less. */
    private Vec3 lead(LivingEntity target, float speed) {
        return target.position().add(target.getKnownMovement().multiply(1, 0, 1).scale(Math.min(12, target.distanceTo(this) / speed) * 0.7));
    }

    protected ItemStack arrow(LivingEntity target) {
        return new ItemStack(net.minecraft.world.item.Items.ARROW);
    }

    /** One arrow that comes down there. */
    public void rain(ServerLevel level, Vec3 from, float force) {
        var shot = net.minecraft.world.entity.projectile.ProjectileUtil.getMobArrow(this, this.arrow(this), 1, this.getMainHandItem());
        shot.pickup = net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup.DISALLOWED;
        shot.setBaseDamage(this.might() * 0.5 * force);
        shot.setPos(from.x, from.y, from.z);
        shot.shoot(0, -1, 0, 1.6F, 2);
        level.addFreshEntity(shot);
    }

    /** Throws a knife, an axe or a javelin; an arrow without a bow if there are none. */
    public void hurl(ServerLevel level, LivingEntity target, dragonrealms.saga.Arm arm, float force) {
        ItemStack stack = dragonrealms.saga.Arm.of(this.getMainHandItem()).thrown() ? this.getMainHandItem().copy() : dragonrealms.saga.Outfit.common(arm);
        double damage = (this.might() * 0.95 + 1.5) * arm.force * force;
        net.minecraft.world.entity.projectile.arrow.AbstractArrow shot;
        if (!stack.isEmpty() && net.neoforged.fml.ModList.get().isLoaded("spartan_weaponry_unofficial")) shot = dragonrealms.saga.Blows.Flying.of(level, this, arm, stack, damage);
        else {
            shot = net.minecraft.world.entity.projectile.ProjectileUtil.getMobArrow(this, new ItemStack(net.minecraft.world.item.Items.ARROW), 1, ItemStack.EMPTY);
            shot.pickup = net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup.DISALLOWED;
            shot.setBaseDamage(damage * 0.5);
        }
        shot.setPos(this.getX(), this.getEyeY() - 0.1, this.getZ());
        Vec3 to = this.lead(target, 1.7F);
        double x = to.x - this.getX(), z = to.z - this.getZ(), y = target.getY(0.5) - shot.getY(), flat = Math.sqrt(x * x + z * z);
        shot.shoot(x, y + flat * flat * 0.05 / (2 * 1.7 * 1.7), z, 1.7F, 2);
        level.addFreshEntity(shot);
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.6F);
    }

    // ---- keeping

    @Override
    public boolean shouldBeSaved() {
        return this.spot == null && !this.guest && super.shouldBeSaved();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("who", this.entityData.get(WHO));
        output.putLong("seed", this.entityData.get(SEED));
        output.store("home", BlockPos.CODEC, this.home);
        if (this.loose != null) output.store("pockets", ItemStack.CODEC.listOf(), this.loose.stream().filter(s -> !s.isEmpty()).toList());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (input.getLongOr("seed", 0) != 0) {
            this.entityData.set(WHO, input.getIntOr("who", 0));
            this.entityData.set(SEED, input.getLongOr("seed", 0));
        }
        this.home = input.read("home", BlockPos.CODEC).orElse(BlockPos.ZERO);
        this.loose = input.read("pockets", ItemStack.CODEC.listOf()).<List<ItemStack>>map(ArrayList::new).orElse(null);
        this.learnt = 0;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, group);
        this.setLeftHanded(false);
        if (this.entityData.get(SEED) == 0) {      // out of an egg: anybody
            var dice = this.getRandom();
            this.become(Guise.born(Job.values()[dice.nextInt(Job.values().length)], Race.values()[dice.nextInt(Race.values().length)], Faith.values()[dice.nextInt(3)], Kind.TOWN, dice.nextLong(), dice.nextLong() | 1));
        }
        if (this.home.equals(BlockPos.ZERO)) this.home = this.blockPosition();
        return data;
    }

    public float yawTo(Vec3 at) {
        return (float) (Mth.atan2(at.z - this.getZ(), at.x - this.getX()) * Mth.RAD_TO_DEG) - 90;
    }

    /** Turns whole towards something, at once. */
    public void face(float yaw) {
        this.setYRot(yaw);
        this.setYBodyRot(yaw);
        this.setYHeadRot(yaw);
        this.yRotO = this.yBodyRotO = this.yHeadRotO = yaw;
    }
}
