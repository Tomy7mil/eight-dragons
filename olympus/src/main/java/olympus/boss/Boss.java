package olympus.boss;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import olympus.Olympus;
import olympus.Theme;
import olympus.entity.Figure;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.mob.Guardian;
import olympus.net.FxKind;
import olympus.net.Payloads;
import olympus.rig.RigMob;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * What all bosses share: they wait like statues until somebody comes near, fight around their home in several phases, announce every
 * blow on the floor, go back and heal when everybody has left, and reward each player who fought.
 */
public abstract class Boss extends RigMob {
    public enum State {
        DORMANT, WAKING, FIGHTING, CHANGING, STUNNED, DYING
    }

    private record Later(long time, Runnable action) {
    }

    /** a ring that runs over the floor; whoever is in the air when it comes is safe */
    private static final class Ripple {
        final Vec3 at;
        final double max, speed;
        final float power;
        final Set<Integer> hit = new HashSet<>();
        double r;

        Ripple(Vec3 at, double max, double speed, float power) {
            this.at = at;
            this.max = max;
            this.speed = speed;
            this.power = power;
        }
    }

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.INT);
    /** from 0 to 1: how much a god has to do its best against who stands before it. Both sides know, because it moves faster */
    private static final EntityDataAccessor<Float> EARNEST = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.FLOAT);
    /** how mighty a hero is, from 0 to 1: whoever knows says it here */
    public static java.util.function.ToDoubleFunction<ServerPlayer> might = p -> 0;

    public final BossKind kind;
    protected final List<Attack> attacks = new ArrayList<>();
    private final ServerBossEvent bar;
    private final Set<UUID> fighters = new HashSet<>();
    private final List<Later> later = new ArrayList<>();
    private final List<Ripple> ripples = new ArrayList<>();
    private final List<Guardian> minions = new ArrayList<>();
    /** what stands or flies about because of it, and goes with it */
    private final List<Figure> figures = new ArrayList<>();
    @Nullable
    private Attack attack, last;
    private float time;
    private int calm, stateTime, stunTime, alone, stuck;
    @Nullable
    private BlockPos home;
    /** fights with players in creative mode too: only for trying things out */
    public boolean testing;
    @Nullable
    private LivingEntity prey;
    private boolean killing, hurting;
    @Nullable
    private Vec3 leapFrom, leapTo;
    private int leapTime, leapLength;
    private double leapHeight;
    @Nullable
    private Runnable landing;

    protected Boss(EntityType<? extends Boss> type, Level level, BossKind kind) {
        super(type, level, kind.id());
        this.kind = kind;
        this.bar = new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(), kind.bar, BossEvent.BossBarOverlay.PROGRESS);
        this.xpReward = 0;
        this.setPersistenceRequired();
        if (!level.isClientSide()) this.addAttacks();
        this.setHealth(this.getMaxHealth());
    }

    public static AttributeSupplier.Builder attributes(BossKind kind) {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.ATTACK_DAMAGE, kind.damage).add(Attributes.ARMOR, kind.armor).add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.STEP_HEIGHT, kind.width > 1.5 ? 2.1 : 1.1);
    }

    /** Every boss fills its list here. */
    protected abstract void addAttacks();

    /** Shares of its health where the next phase starts. */
    protected float[] thresholds() {
        return new float[]{0.5F};
    }

    /** What happens at the top of its change of phase. */
    protected void onPhase(int phase) {
        this.ripple(this.position(), 14, 0.9, 0.7F);
        this.fx(FxKind.ERUPT, this.position(), 5, 26);
    }

    public SoundEvent voice() {
        return SoundEvents.RAVAGER_ROAR;
    }

    public float pitch() {
        return 0.7F;
    }

    // ---- state

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, 1).define(STATE, 0).define(EARNEST, 0F);
    }

    public int phase() {
        return this.entityData.get(PHASE);
    }

    /** A god is never quite in the dark, in whatever hall: a trace of light while he waits, and more while he fights. */
    @Override
    public int shimmer() {
        // black on the black floor of the dead: they need more of it
        int more = this.kind == BossKind.HADES || this.kind == BossKind.CERBERUS || this.kind == BossKind.GARM ? 4 : 0;
        return more + (this.state() == State.DORMANT || this.state() == State.WAKING ? 6 : SEEN);
    }

    /** the least light of those who fight, and of what they pretend to be */
    public static final int SEEN = 9;

    public State state() {
        return State.values()[this.entityData.get(STATE)];
    }

    protected void state(State state) {
        this.entityData.set(STATE, state.ordinal());
        this.stateTime = 0;
    }

    /** Faster with every phase, and once more when it feels the end. */
    @Override
    public float tempo() {
        return 1.06F + 0.14F * (this.phase() - 1) + (this.getHealth() < this.getMaxHealth() * 0.15F ? 0.12F : 0) + 0.2F * this.entityData.get(EARNEST);
    }

    public BlockPos home() {
        return this.home == null ? this.blockPosition() : this.home;
    }

    public Vec3 centre() {
        return Vec3.atBottomCenterOf(this.home());
    }

    public void settle(BlockPos home) {
        this.home = home;
    }

    /** Wakes up now, for example when it was called with its book. */
    public void awaken() {
        if (this.state() != State.DORMANT) return;
        if (this.home == null) this.home = this.blockPosition();
        this.state(State.WAKING);
        this.play("wake");
        this.fighters.clear();
        if (this.level() instanceof ServerLevel level) {
            int company = Math.max(1, level.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(this) < 48 * 48).size());
            AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
            health.removeModifier(Olympus.id("company"));
            // whoever brings friends and beasts along brings them against this one too
            long friends = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(48), e -> e.isAlive() && e instanceof OwnableEntity pet && pet.getOwner() instanceof Player).size();
            double more = 0.4 * (Math.min(company, 8) - 1) + 0.12 * Math.min(friends, 8);
            if (more > 0) health.addPermanentModifier(new AttributeModifier(Olympus.id("company"), more, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            this.setHealth(this.getMaxHealth());
        }
    }

    /** Goes back to its sleep as if nothing had happened. */
    public void calmDown() {
        this.stopAttack();
        this.shape(null);
        this.dismiss();
        this.later.clear();
        this.ripples.clear();
        this.setTarget(null);
        this.alone = 0;
        this.entityData.set(PHASE, 1);
        this.setHealth(this.getMaxHealth());
        Vec3 home = this.centre();
        this.teleportTo(home.x, home.y, home.z);
        this.state(State.DORMANT);
        this.play("sleep");
        this.onReset();
    }

    protected void onReset() {
    }

    /** Before its move of the change begins: the moment to take another shape. */
    protected void beforePhase(int phase) {
    }

    /** Room for a shape that is not its own, or null for the usual. */
    @Nullable
    protected EntityDimensions room(String shape) {
        return null;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions other = this.rig == null || this.kind == null || this.rig.name.equals(this.kind.id()) ? null : this.room(this.rig.name);
        return other == null ? super.getDefaultDimensions(pose) : other;
    }

    /** A word to everybody who is near, over their hands. */
    protected void say(String key) {
        Component line = Component.translatable("say.olympus_wrath." + this.kind.id() + "." + key).withStyle(ChatFormatting.ITALIC);
        for (ServerPlayer player : this.server().players()) if (player.distanceToSqr(this) < 48 * 48) player.sendOverlayMessage(line);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("phase", this.phase());
        output.putBoolean("awake", this.state() != State.DORMANT);
        if (this.home != null) output.putLong("home", this.home.asLong());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(PHASE, input.getIntOr("phase", 1));
        input.getLong("home").ifPresent(p -> this.home = BlockPos.of(p));
        if (input.getBooleanOr("awake", false)) this.state(State.FIGHTING);
        // a world that was closed in the middle of a jump: only what flies by itself stays in the air
        this.setNoGravity(this.floats());
    }

    // ---- the fight

    /** @return whether the boss may hurt it: everybody but its own kind */
    public boolean canHit(Entity entity) {
        if (!(entity instanceof LivingEntity target) || target == this || !target.isAlive() || target instanceof ArmorStand || target instanceof RigMob || target instanceof net.minecraft.world.entity.decoration.Mannequin) return false;
        return !(target instanceof Player player) || !player.isSpectator() && (this.testing || !player.isCreative());
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        this.prey = target;
    }

    /** The game would forget a player in creative mode, also when it is only a test. */
    @Override
    public LivingEntity getTarget() {
        return this.testing ? this.prey != null && this.canHit(this.prey) ? this.prey : null : super.getTarget();
    }

    @Nullable
    private LivingEntity choose(ServerLevel level) {
        LivingEntity best = null;
        double closest = Double.MAX_VALUE;
        double reach = this.kind.arena + 12;
        for (ServerPlayer player : level.players()) {
            if (!this.canHit(player) || player.position().distanceTo(this.centre()) > reach) continue;
            double d = player.distanceToSqr(this) * (player == this.getLastHurtByMob() ? 0.5 : 1);
            if (d < closest) {
                closest = d;
                best = player;
            }
        }
        if (best == null && this.getLastHurtByMob() != null && this.canHit(this.getLastHurtByMob()) && this.distanceTo(this.getLastHurtByMob()) < reach) best = this.getLastHurtByMob();
        return best;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.stateTime++;
        long now = level.getGameTime();
        for (Later l : List.copyOf(this.later))
            if (l.time <= now) {
                this.later.remove(l);
                l.action.run();
            }
        this.runRipples();
        this.updateBar(level);
        if (this.tickCount % 10 == 0 || this.getTarget() == null) this.setTarget(this.choose(level));
        LivingEntity target = this.getTarget();
        State state = this.state();
        if (state == State.DORMANT) {
            if (this.stateTime == 1 && !"sleep".equals(this.playing())) this.play("sleep");
            this.getNavigation().stop();
            if (target != null && level.getDifficulty() != Difficulty.PEACEFUL && this.distanceTo(target) < this.kind.arena * 0.62 + 2 && (this.hasLineOfSight(target) || this.distanceTo(target) < 9)) this.awaken();
            return;
        }
        if (target == null) {
            if (++this.alone > 200) {
                this.calmDown();
                return;
            }
        } else this.alone = 0;
        if (this.leapTo != null) this.fly();
        if (this.tickCount % 3 == 0) for (BlockPos pos : BlockPos.betweenClosed(this.getBoundingBox().inflate(0.7, 0, 0.7).setMaxY(this.getY() + 2)))   // no jar stands in the way of a god
            if (level.getBlockState(pos).getBlock() instanceof olympus.block.AmphoraBlock) level.destroyBlock(pos, true, this);
        if (this.kind.tier == 3 && this.tickCount % 40 == 0) {
            double most = 0;
            for (ServerPlayer p : level.players()) if (!p.isSpectator() && p.isAlive() && p.distanceToSqr(this) < 64 * 64) most = Math.max(most, might.applyAsDouble(p));
            this.entityData.set(EARNEST, (float) most);
        }
        switch (state) {
            case WAKING -> {
                if (target != null) this.face(target.position(), 6);
                if (this.stateTime == 24) this.roar();
                if (this.stateTime >= this.rig.move("wake").length) this.state(State.FIGHTING);
            }
            case CHANGING -> {
                this.getNavigation().stop();
                if (this.stateTime == 6) this.fx(FxKind.CHARGE, this.position().add(0, this.getBbHeight() * 0.5, 0), this.getBbHeight() * 0.8F, 28);
                if (this.stateTime == 34) {
                    this.roar();
                    this.onPhase(this.phase());
                }
                if (this.stateTime >= this.rig.move("phase").length) {
                    this.state(State.FIGHTING);
                    this.calm = 6;
                }
            }
            case STUNNED -> {
                this.getNavigation().stop();
                if (this.stateTime >= this.stunTime) {
                    this.play(null);
                    this.state(State.FIGHTING);
                    this.calm = 10;
                }
            }
            case FIGHTING -> this.fight(level, target);
            default -> {
            }
        }
    }

    private void fight(ServerLevel level, @Nullable LivingEntity target) {
        if (this.nextPhase()) return;
        if (this.attack != null) {
            this.getNavigation().stop();
            float before = this.time;
            this.time += this.tempo();
            if (target != null && before < this.attack.lock) this.face(target.position(), 14);
            Attack now = this.attack;
            now.run(before, this.time);
            if (this.attack == now && this.time >= now.length) this.stopAttack();
            return;
        }
        if (target == null) return;
        double distance = this.gap(target);
        this.whileMoving(target, distance);
        if (this.attack != null) return;
        if (this.calm > 0) this.calm--;
        else {
            Attack next = this.pick(level, target, distance);
            if (next != null) {
                this.start(next);
                return;
            }
        }
        if (this.immobile()) {
            this.face(target.position(), 8);
            return;
        }
        // home is where the fight is
        if (this.position().distanceTo(this.centre()) > this.kind.arena + 6 && this.onGround()) {
            this.leap(this.centre(), 26, 6, () -> this.fx(FxKind.IMPACT, this.position(), 3, 20));
            return;
        }
        if (distance > 1.2) {
            if (this.tickCount % 5 == 0 || this.getNavigation().isDone()) this.getNavigation().moveTo(target, 1);
            if (this.getNavigation().isDone()) this.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1);
            Vec3 moved = this.position().subtract(this.xOld, this.yOld, this.zOld);
            this.stuck = moved.horizontalDistance() < 0.03 && distance > 3 || target.getY() > this.getY() + this.getBbHeight() * 0.9 && target.onGround() ? this.stuck + 1 : Math.max(0, this.stuck - 2);
            if (this.stuck > 90) {
                this.stuck = 0;
                this.leap(target.position(), 24, 5, () -> {
                    this.circle(this.position(), 3.5, 0.8F, 0.8, 0.4);
                    this.fx(FxKind.IMPACT, this.position(), 3.5F, 20);
                });
            }
        } else this.getNavigation().stop();
        this.face(target.position(), 10);
    }

    /** For what a boss does between its attacks. */
    protected void whileMoving(LivingEntity target, double distance) {
    }

    protected boolean immobile() {
        return false;
    }

    private boolean nextPhase() {
        float[] steps = this.thresholds();
        int phase = this.phase();
        if (phase > steps.length || this.getHealth() > this.getMaxHealth() * steps[phase - 1] + 0.01F) return false;
        this.stopAttack();
        this.entityData.set(PHASE, phase + 1);
        this.beforePhase(phase + 1);
        this.state(State.CHANGING);
        this.play("phase");
        return true;
    }

    @Nullable
    private Attack pick(ServerLevel level, LivingEntity target, double distance) {
        int total = 0;
        List<Attack> able = new ArrayList<>();
        for (Attack a : this.attacks) {
            if (a.phase > this.phase() || a.until < this.phase() || a.ready > level.getGameTime() || !this.rig.has(a.move.name) || distance < a.from || distance > a.to || !a.when.getAsBoolean()) continue;
            able.add(a);
            total += this.weight(a);
        }
        if (total == 0) return null;
        int dice = this.random.nextInt(total);
        for (Attack a : able) if ((dice -= this.weight(a)) < 0) return a;
        return null;
    }

    private int weight(Attack a) {
        return a == this.last ? Math.max(1, a.weight / 4) : a.weight;
    }

    public void start(Attack next) {
        this.stopAttack();
        this.attack = this.last = next;
        this.time = 0;
        this.play(next.move.name);
        next.ready = this.level().getGameTime() + (long) (next.length / this.tempo()) + next.rest;
    }

    protected void stopAttack() {
        if (this.attack == null) return;
        this.calm = Math.round(this.attack.pause * 0.85F / this.tempo());
        if (this.attack.move.loop || this.attack.length < this.attack.move.length) this.play(null);
        this.attack = null;
    }

    /** Tries an attack out, whatever the distance. */
    public boolean force(String name) {
        for (Attack a : this.attacks)
            if (a.name.equals(name) && this.rig.has(a.move.name)) {
                if (this.state() != State.FIGHTING) this.state(State.FIGHTING);
                this.start(a);
                return true;
            }
        return false;
    }

    protected final boolean busy() {
        return this.attack != null;
    }

    public List<String> attackNames() {
        return this.attacks.stream().map(a -> a.name).toList();
    }

    public void forcePhase() {
        float[] steps = this.thresholds();
        if (this.phase() <= steps.length) this.setHealth(this.getMaxHealth() * steps[this.phase() - 1]);
    }

    /** With a move of another shape, for the time when it has that one. */
    protected final Attack add(String name, String shape, String move) {
        Attack attack = new Attack(name, olympus.rig.Rig.get(shape).move(move));
        this.attacks.add(attack);
        return attack;
    }

    protected final Attack add(String name, String move) {
        Attack attack = new Attack(name, this.rig.move(move));
        this.attacks.add(attack);
        return attack;
    }

    protected final Attack add(String name) {
        return this.add(name, name);
    }

    /** Defenceless for a while: hits hurt it much more. */
    public void stun(int ticks) {
        if (this.state() != State.FIGHTING) return;
        this.stopAttack();
        this.leapTo = null;
        this.setNoGravity(false);
        this.state(State.STUNNED);
        this.stunTime = ticks;
        this.play("stun");
        this.sound(SoundEvents.SHIELD_BREAK.value(), 2, 0.6F);
    }

    public boolean stunned() {
        return this.state() == State.STUNNED;
    }

    public void later(int ticks, Runnable action) {
        this.later.add(new Later(this.level().getGameTime() + ticks, action));
    }

    protected void roar() {
        this.sound(this.voice(), 4, this.pitch());
        Payloads.fx(this.server(), FxKind.ROAR, this.kind.theme, this.mouth(), this.forward(), 9, 0, 22, this.getId());
        for (LivingEntity e : this.foes(this.position(), 8)) this.blow(e, e.position().subtract(this.position()), 0.9, 0.25);
    }

    // ---- moving

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                Boss.this.yBodyRot = Boss.this.getYRot();
            }
        };
    }

    /** Distance to its skin, on the floor. */
    protected final double gap(Entity target) {
        return Math.max(0, target.position().subtract(this.position()).horizontalDistance() - this.getBbWidth() / 2);
    }

    protected void face(Vec3 at, float most) {
        double x = at.x - this.getX(), z = at.z - this.getZ();
        if (x * x + z * z < 0.04) return;
        float wanted = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90;
        float yaw = Mth.approachDegrees(this.getYRot(), wanted, most * this.tempo());
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw + Math.clamp(Mth.wrapDegrees(wanted - yaw), -50F, 50F));
        this.setXRot((float) Math.clamp(-Mth.atan2(at.y + 1 - this.getEyeY(), Math.sqrt(x * x + z * z)) * Mth.RAD_TO_DEG, -40, 40));
    }

    public final Vec3 forward() {
        return Vec3.directionFromRotation(0, this.yBodyRot);
    }

    /** A point in front of it: {@code side} to its left. */
    public final Vec3 ahead(double front, double up, double side) {
        Vec3 f = this.forward();
        return this.position().add(f.scale(front)).add(0, up, 0).add(new Vec3(f.z, 0, -f.x).scale(side));
    }

    public Vec3 mouth() {
        return this.ahead(this.getBbWidth() * 0.4, this.getBbHeight() * 0.86, 0);
    }

    /** Slides over the floor. @return whether a wall stopped it */
    protected boolean slide(Vec3 direction, double speed) {
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        this.move(MoverType.SELF, direction.scale(speed));
        return this.horizontalCollision;
    }

    /** Jumps in an arc to a place. */
    public void leap(Vec3 to, int ticks, double height, @Nullable Runnable landing) {
        this.leapFrom = this.position();
        Vec3 way = to.subtract(this.leapFrom).multiply(1, 0, 1);
        double back = this.kind.width * 0.6;   // it lands in front of who it jumps at, not around it
        this.leapTo = way.length() > back * 2 ? to.subtract(way.normalize().scale(back)) : to;
        this.leapTime = 0;
        this.leapLength = Math.max(4, Math.round(ticks / this.tempo()));
        this.leapHeight = height;
        this.landing = landing;
        this.setNoGravity(true);
        this.getNavigation().stop();
    }

    protected boolean leaping() {
        return this.leapTo != null;
    }

    private void fly() {
        double t = ++this.leapTime / (double) this.leapLength;
        Vec3 next = this.leapFrom.lerp(this.leapTo, Math.min(t, 1)).add(0, Math.sin(Math.min(t, 1) * Math.PI) * this.leapHeight, 0);
        this.setDeltaMovement(Vec3.ZERO);
        this.move(MoverType.SELF, next.subtract(this.position()));
        this.resetFallDistance();
        if (t < 1) return;
        this.leapTo = null;
        this.setNoGravity(this.floats());
        Runnable land = this.landing;
        this.landing = null;
        if (land != null) land.run();
    }

    /** Whether it stays in the air between its jumps. */
    protected boolean floats() {
        return false;
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    /** Its body has no room for a player; each client moves its own. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide() || this.isDeadOrDying()) return;
        double room = this.kind.width * 0.5 + 0.4;
        for (Player player : this.level().players()) {
            if (!player.isLocalPlayer() || player.isSpectator() || player.isPassenger() || player.getY() > this.getY() + this.getBbHeight() * 0.8 || player.getY() + 1.8 < this.getY()) continue;
            Vec3 away = player.position().subtract(this.position()).multiply(1, 0, 1);
            double d = away.length();
            if (d >= room) continue;
            Vec3 way = d < 0.05 ? this.getForward().multiply(1, 0, 1).normalize() : away.scale(1 / d);
            player.push(way.x * (0.06 + 0.3 * (1 - d / room)), 0, way.z * (0.06 + 0.3 * (1 - d / room)));
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    // ---- blows

    protected final ServerLevel server() {
        return (ServerLevel) this.level();
    }

    public DamageSource source(Theme theme) {
        return new DamageSource(this.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(theme.damage), this);
    }

    public List<LivingEntity> foes(Vec3 at, double radius) {
        return this.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2 + 4, radius * 2),
                e -> this.canHit(e) && e.position().subtract(at).horizontalDistance() - e.getBbWidth() / 2 <= radius);
    }

    /** @param power share of the damage of the boss; @param from where the push comes from */
    public boolean hit(LivingEntity target, Theme theme, float power, Vec3 from, double push, double up) {
        boolean hurt = target.hurtServer(this.server(), this.source(theme), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * power);
        if (hurt || push < 0) this.blow(target, target.position().subtract(from), push, up);
        return hurt;
    }

    public void blow(LivingEntity target, Vec3 away, double push, double up) {
        double left = 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) * 0.6;
        Vec3 flat = away.multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1.0E-4 ? this.forward() : flat.normalize();
        target.setDeltaMovement(target.getDeltaMovement().scale(0.4).add(flat.scale(push * left)).add(0, up * left, 0));
        target.syncVelocity = true;
    }

    /** Everybody in front of it. {@code half}: degrees to each side. */
    protected int cone(double range, double half, float power, double push, double up) {
        int n = 0;
        Vec3 f = this.forward();
        double reach = range + this.getBbWidth() / 2;
        for (LivingEntity e : this.foes(this.position(), reach)) {
            Vec3 to = e.position().subtract(this.position()).multiply(1, 0, 1);
            if (e.getY() > this.getY() + this.getBbHeight() * 1.2 || e.getY() + e.getBbHeight() < this.getY() - 2) continue;
            if (to.length() > this.getBbWidth() * 0.6 && Math.acos(Math.clamp(to.normalize().dot(f), -1, 1)) * Mth.RAD_TO_DEG > half) continue;
            if (this.hit(e, this.kind.theme, power, this.position(), push, up)) n++;
        }
        return n;
    }

    public int circle(Vec3 at, double radius, float power, double push, double up) {
        return this.circle(this.kind.theme, at, radius, power, push, up);
    }

    public int circle(Theme theme, Vec3 at, double radius, float power, double push, double up) {
        int n = 0;
        for (LivingEntity e : this.foes(at, radius)) if (Math.abs(e.getY() - at.y) < 4 && this.hit(e, theme, power, at, push, up)) n++;
        return n;
    }

    protected int lane(Vec3 from, Vec3 direction, double length, double half, float power, double push, double up) {
        int n = 0;
        for (LivingEntity e : this.foes(from.add(direction.scale(length / 2)), length / 2 + half)) {
            Vec3 to = e.position().subtract(from);
            double along = to.x * direction.x + to.z * direction.z, side = Math.abs(to.x * direction.z - to.z * direction.x);
            if (along < -0.5 || along > length || side > half + e.getBbWidth() / 2 || Math.abs(to.y) > 5) continue;
            if (this.hit(e, this.kind.theme, power, this.position(), push, up)) n++;
        }
        return n;
    }

    /** Whoever touches its body while it runs or falls. */
    protected int touch(double more, float power, double push, double up) {
        int n = 0;
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(more, 0.2, more), this::canHit))
            if (this.hit(e, this.kind.theme, power, this.position(), push, up)) n++;
        return n;
    }

    /** A shockwave that can be jumped over. */
    public void ripple(Vec3 at, double max, double speed, float power) {
        this.ripples.add(new Ripple(at, max, speed, power));
        Payloads.fx(this.server(), FxKind.SHOCKWAVE, this.kind.theme, at, (float) max, (int) Math.ceil(max / speed));
    }

    private void runRipples() {
        for (Ripple w : List.copyOf(this.ripples)) {
            double before = w.r;
            w.r += w.speed;
            for (LivingEntity e : this.foes(w.at, w.r)) {
                double d = e.position().subtract(w.at).horizontalDistance();
                if (d < before - 0.6 || Math.abs(e.getY() - w.at.y) > 0.55 && !e.onGround() || Math.abs(e.getY() - w.at.y) > 3 || !w.hit.add(e.getId())) continue;
                this.hit(e, this.kind.theme, w.power, w.at, 0.6, 0.42);
                // the blow can have ended the fight, by what it was paid back with or because nobody is left: then all rings are gone
                if (!this.ripples.contains(w)) return;
            }
            if (w.r >= w.max) this.ripples.remove(w);
        }
    }

    // ---- warnings; ticks is how long until the blow, in the time of the move

    private int soon(float ticks) {
        return Math.max(2, Math.round(ticks / this.tempo()));
    }

    protected void tellCone(double range, double half, float ticks) {
        Payloads.fx(this.server(), FxKind.TELL_CONE, this.kind.theme, this.position(), this.forward(), (float) (range + this.getBbWidth() / 2), (float) half, this.soon(ticks), this.getId());
    }

    public void tellCircle(Vec3 at, double radius, float ticks) {
        Payloads.fx(this.server(), FxKind.TELL_CIRCLE, this.kind.theme, at, (float) radius, this.soon(ticks));
    }

    protected void tellRing(Vec3 at, double inner, double outer, float ticks) {
        Payloads.fx(this.server(), FxKind.TELL_RING, this.kind.theme, at, Vec3.ZERO, (float) outer, (float) inner, this.soon(ticks), -1);
    }

    protected void tellLane(Vec3 from, Vec3 direction, double length, double half, float ticks) {
        Payloads.fx(this.server(), FxKind.TELL_LANE, this.kind.theme, from, direction, (float) length, (float) half, this.soon(ticks), -1);
    }

    /** An announced blow with a weapon or a claw: warns at a tick and lands at another one. */
    protected final Attack swing(Attack attack, float warn, float blow, double range, double half, float power, double push, double up, int way) {
        return attack.at(warn, () -> this.tellCone(range, half, blow - warn)).at(blow - 1, () -> this.slash(range, way)).at(blow, () -> {
            this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.6F);
            this.cone(range, half, power, push, up);
        });
    }

    /** The trail of its weapon. {@code way}: 0 left to right, 1 right to left, 2 from above, 3 from below. */
    protected void slash(double length, int way) {
        Payloads.fx(this.server(), FxKind.SLASH, this.kind.theme, this.position().add(0, this.getBbHeight() * 0.55, 0), this.forward(), (float) (length + this.getBbWidth() / 2), way, 9, this.getId());
    }

    public void fx(FxKind kind, Vec3 at, float scale, int life) {
        Payloads.fx(this.server(), kind, this.kind.theme, at, scale, life);
    }

    protected void fx(FxKind kind, Vec3 at, Vec3 b, float scale, float extra, int life) {
        Payloads.fx(this.server(), kind, this.kind.theme, at, b, scale, extra, life, this.getId());
    }

    public void sound(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, volume, pitch * (0.95F + this.random.nextFloat() * 0.1F));
    }

    protected void soundAt(Vec3 at, SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch * (0.95F + this.random.nextFloat() * 0.1F));
    }

    /** The floor under a point. */
    public Vec3 floor(Vec3 at) {
        HitResult hit = this.level().clip(new ClipContext(at.add(0, 2.5, 0), at.add(0, -16, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }

    /** Some place of its arena. */
    protected Vec3 somewhere(double from, double to) {
        double a = this.random.nextDouble() * Math.PI * 2, r = from + (to - from) * Math.sqrt(this.random.nextDouble());
        return this.floor(this.centre().add(Math.cos(a) * r, 1, Math.sin(a) * r));
    }

    /** Throws something that flies straight to a place. */
    protected Missile shoot(Missile.Kind what, Vec3 from, Vec3 at, double speed, float power) {
        return this.shoot(this.kind.theme, what, from, at, speed, power);
    }

    protected Missile shoot(Theme theme, Missile.Kind what, Vec3 from, Vec3 at, double speed, float power) {
        return Missile.shoot(this, what, theme, from, at.subtract(from).normalize().scale(speed), power * (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    protected Zone zone(Zone.Kind what, Vec3 at, float radius, int life, float power) {
        return this.zone(this.kind.theme, what, at, radius, life, power);
    }

    protected Zone zone(Theme theme, Zone.Kind what, Vec3 at, float radius, int life, float power) {
        return Zone.place(this, what, theme, at, radius, life, power * (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    public void weaken(LivingEntity target, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int level) {
        target.addEffect(new MobEffectInstance(effect, ticks, level), this);
    }

    /** To be called every tick: what comes out of its mouth, and who stands in it. */
    protected void breathe(Theme theme, Vec3 mouth, int t, double range, double half, float power, Consumer<LivingEntity> more) {
        LivingEntity target = this.getTarget();
        Vec3 d = this.forward();
        if (target != null) d = d.add(0, Math.clamp((target.getY() + 0.8 - mouth.y) / Math.max(3, target.position().subtract(mouth).horizontalDistance()), -0.9, 0.5), 0).normalize();
        Payloads.fx(this.server(), FxKind.BREATH, theme, mouth, d, (float) range, 0, 2, this.getId());
        if (t % 4 == 0) this.sound(theme == Theme.FIRE ? SoundEvents.BLAZE_SHOOT.value() : SoundEvents.GHAST_SHOOT, 0.8F, 0.6F);
        if (t % 5 != 0) return;
        for (LivingEntity e : this.foes(this.position(), range + this.getBbWidth() / 2)) {
            Vec3 to = e.position().subtract(this.position()).multiply(1, 0, 1);
            if (to.length() > this.getBbWidth() * 0.5 && Math.acos(Math.clamp(to.normalize().dot(this.forward()), -1, 1)) * Mth.RAD_TO_DEG > half || !this.hasLineOfSight(e)) continue;
            if (this.hit(e, theme, power, this.position(), 0.1, 0)) more.accept(e);
        }
    }

    /** Something that falls on a place that was announced before. {@code ticks}: real time until it comes. */
    protected void fall(Theme theme, FxKind look, Vec3 at, double radius, int ticks, float power, Consumer<LivingEntity> more) {
        Payloads.fx(this.server(), FxKind.TELL_CIRCLE, theme, at, (float) radius, ticks);
        this.later(ticks, () -> {
            Payloads.fx(this.server(), look, theme, at, (float) radius, look == FxKind.HANDS ? 34 : 18);
            this.soundAt(at, theme == Theme.THUNDER || theme == Theme.STORM ? SoundEvents.TRIDENT_THUNDER.value() : look == FxKind.HANDS ? SoundEvents.EVOKER_FANGS_ATTACK : SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.8F);
            for (LivingEntity e : this.foes(at, radius)) if (Math.abs(e.getY() - at.y) < 4 && this.hit(e, theme, power, at, 0.4, 0.3)) more.accept(e);
        });
    }

    /** A wave that runs over the floor in a straight line; there is always room beside it. */
    protected void wall(Theme theme, Vec3 from, Vec3 direction, double half, double speed, int life, float power) {
        Payloads.fx(this.server(), FxKind.WAVE, theme, from, direction, (float) half, (float) speed, life, -1);
        Set<Integer> hit = new HashSet<>();
        for (int t = 1; t <= life; t++) {
            Vec3 at = from.add(direction.scale(speed * t));
            this.later(t, () -> {
                for (LivingEntity e : this.foes(at, half + 1)) {
                    Vec3 to = e.position().subtract(at);
                    if (Math.abs(to.x * direction.x + to.z * direction.z) > 1.1 || Math.abs(to.x * direction.z - to.z * direction.x) > half || to.y > 2.4 || to.y < -2 || !hit.add(e.getId())) continue;
                    if (this.hit(e, theme, power, at, 0, 0)) this.blow(e, direction, 1.1, 0.45);
                }
            });
        }
    }

    /** Calls lesser creatures to its side, never more than {@code most} at once. */
    protected void summon(Guardian.Kind who, int n, int most) {
        this.minions.removeIf(m -> !m.isAlive());
        for (int i = 0; i < n && this.minions.size() < most; i++) {
            Guardian minion = who.type.get().create(this.level(), EntitySpawnReason.MOB_SUMMONED);
            if (minion == null) return;
            Vec3 at = this.floor(this.position().add(this.random.nextGaussian() * 4, 1, this.random.nextGaussian() * 4));
            minion.snapTo(at.x, at.y + 0.1, at.z, this.getYRot(), 0);
            minion.setTarget(this.getTarget());
            minion.serve();
            this.level().addFreshEntity(minion);
            this.minions.add(minion);
            Payloads.fx(this.server(), FxKind.SUMMON, who.theme, at, 1.4F, 30);
        }
    }

    /** Something that belongs to it. */
    protected Figure figure(String rig, Vec3 at, float yaw) {
        this.figures.removeIf(Entity::isRemoved);
        Figure figure = Figure.place(this, rig, at, yaw);
        this.figures.add(figure);
        return figure;
    }

    protected List<Guardian> minions() {
        this.minions.removeIf(m -> !m.isAlive());
        return this.minions;
    }

    private void dismiss() {
        this.figures.forEach(Entity::discard);
        this.figures.clear();
        for (Guardian minion : this.minions)
            if (minion.isAlive()) {
                Payloads.fx(this.server(), FxKind.IMPACT, minion.kind.theme, minion.position().add(0, 1, 0), 1, 14);
                minion.discard();
            }
        this.minions.clear();
    }

    // ---- being hurt

    /** Its way to defend itself; 0 to ignore a blow. */
    protected float defend(DamageSource source, float amount) {
        return amount;
    }

    /** What a blow really takes from it in the end, when armour and all the rest have had their say. */
    protected float endure(float loss) {
        return loss;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            State state = this.state();
            if (state == State.WAKING || state == State.CHANGING || source.getEntity() instanceof RigMob) return false;
            if (source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FALL) || source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || source.is(net.minecraft.world.damagesource.DamageTypes.CRAMMING)) return false;
            if (state == State.DORMANT) {
                if (source.getEntity() instanceof LivingEntity && level.getDifficulty() != Difficulty.PEACEFUL) this.awaken();
                return false;
            }
            amount = this.defend(source, amount);
            if (amount <= 0) return false;
            if (this.stunned()) amount *= 1.6F;
            // no single blow ends a story
            amount = Math.min(amount, 30 + this.getMaxHealth() * 0.05F);
        }
        this.hurting = true;
        boolean hurt = super.hurtServer(level, source, amount);
        this.hurting = false;
        if (hurt && source.getEntity() != null) {
            Entity by = source.getEntity() instanceof OwnableEntity pet && pet.getOwner() != null ? pet.getOwner() : source.getEntity();
            if (by instanceof Player) this.fighters.add(by.getUUID());
        }
        return hurt;
    }

    /** Every phase has its turn, even against somebody very strong. */
    @Override
    public void setHealth(float health) {
        if (this.kind != null && !this.killing && !this.level().isClientSide() && this.state() != State.DORMANT) {
            if (this.hurting && health < this.getHealth()) health = this.getHealth() - this.endure(this.getHealth() - health);
            float[] steps = this.thresholds();
            if (this.phase() <= steps.length) health = Math.max(health, this.getMaxHealth() * steps[this.phase() - 1]);
        }
        super.setHealth(health);
    }

    @Override
    public void kill(ServerLevel level) {
        this.killing = true;
        super.kill(level);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().value().isBeneficial() || super.canBeAffected(effect) && !effect.is(net.minecraft.world.effect.MobEffects.SLOWNESS) && !effect.is(net.minecraft.world.effect.MobEffects.LEVITATION);
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    // ---- the end

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide() || !this.isDeadOrDying()) return;
        this.stopAttack();
        this.dismiss();
        this.later.clear();
        this.ripples.clear();
        this.leapTo = null;
        this.setNoGravity(false);
        this.state(State.DYING);
        this.shape(null);
        this.play("death");
        this.sound(this.voice(), 4, this.pitch() * 0.7F);
        this.bar.setProgress(0);
    }

    /** The reward comes when it falls to pieces, not before. */
    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) return;
        int end = (int) this.rig.move("death").length;
        if (this.deathTime == end - 14) this.fx(FxKind.DEATH, this.position(), this.forward(), this.getBbHeight(), 0, 40);
        if (this.deathTime < end) return;
        this.reward(level);
        this.sound(SoundEvents.TOTEM_USE, 2, 0.6F);
        this.remove(Entity.RemovalReason.KILLED);
    }

    private void reward(ServerLevel level) {
        List<ServerPlayer> winners = level.getPlayers(p -> !p.isSpectator() && (this.fighters.contains(p.getUUID()) || p.distanceTo(this) < this.kind.arena));
        DamageSource source = this.getLastDamageSource() == null ? this.damageSources().generic() : this.getLastDamageSource();
        ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE, Olympus.id("bosses/" + this.kind.id()));
        for (ServerPlayer player : winners) {
            this.setLastHurtByPlayer(player, 100);
            this.dropFromLootTable(level, source, true, table, stack -> {
                ItemEntity item = this.spawnAtLocation(level, stack, 1);
                if (item == null) return;
                item.setGlowingTag(true);
                item.setUnlimitedLifetime();
                if (winners.size() > 1) item.setTarget(player.getUUID());
            });
            Defeated.add(player, this.kind);
        }
        if (winners.isEmpty()) this.dropFromLootTable(level, source, false, table);
        ExperienceOrb.award(level, this.position(), this.kind.experience() * Math.max(1, winners.size()));
        this.onDefeated(level);
    }

    protected void onDefeated(ServerLevel level) {
    }

    // ---- bar

    private void updateBar(ServerLevel level) {
        this.bar.setProgress(this.getHealth() / this.getMaxHealth());
        boolean shown = this.state() != State.DORMANT;
        double far = this.kind.arena + 20;
        for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) if (!shown || player.level() != level || player.distanceToSqr(this) > far * far * 1.2) this.bar.removePlayer(player);
        if (shown) for (ServerPlayer player : level.players()) if (player.distanceToSqr(this) < far * far) this.bar.addPlayer(player);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        super.remove(reason);
        this.bar.removeAllPlayers();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.RAVAGER_STEP, 0.4F + this.getBbHeight() * 0.12F, 1.1F - this.getBbHeight() * 0.05F);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }
}
