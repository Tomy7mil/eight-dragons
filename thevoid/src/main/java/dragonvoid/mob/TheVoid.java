package dragonvoid.mob;

import com.mojang.serialization.Codec;
import dragonvoid.Content;
import dragonvoid.DragonVoid;
import dragonvoid.Hall;
import dragonvoid.Place;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;
import com.iafenvoy.iceandfire.entity.MultipartPartEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.entity.PartEntity;
import olympus.rig.Poses;
import olympus.rig.Rig;
import olympus.rig.RigMob;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The Void. It has no legs and never leaves the floor out of which it comes; it looks slow, and that is what it wants to look like. What it does is in {@link VoidFight}, and when it comes and goes is
 * for {@link Hall} to say.
 */
public class TheVoid extends RigMob {
    public enum State {
        ASLEEP, WAKING, AWAKE, DYING
    }

    public static final int ARENA = 44;
    private static final Set<String> ABRUPT = Set.of("sleep", "wake", "rise", "emerge");
    /** the other rig: what was in it all the time */
    static final String SHADOW = DragonVoid.ID + ":the_shadow";
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(TheVoid.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(TheVoid.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TEMPO = SynchedEntityData.defineId(TheVoid.class, EntityDataSerializers.FLOAT);

    final VoidFight fight;
    private final ServerBossEvent bar;
    private final Set<UUID> fighters = new HashSet<>();
    private @Nullable BlockPos home;
    private int since, alone, deaf;
    private VoidPart[] limbs;
    private float[] stands;
    private @Nullable Rig known;
    private @Nullable ServerPlayer wanted;
    private int until;

    public TheVoid(EntityType<? extends TheVoid> type, Level level) {
        super(type, level, DragonVoid.ID + ":the_void");
        this.bar = new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        this.xpReward = 0;
        this.setPersistenceRequired();
        this.fight = level.isClientSide() ? null : new VoidFight(this);
        this.animator.blend = 6;
        this.limbs = new VoidPart[LIMBS.size()];
        for (int i = 0; i < this.limbs.length; i++) this.limbs[i] = new VoidPart(this, LIMBS.get(i));
        this.setId(MultipartPartEntity.reserveParentId(this.limbs.length));
    }

    // ---- its body: what one sees of it can be struck, wherever it is at that moment

    private static final List<VoidPart.Limb> LIMBS = limbs(), THIN = thin();

    private static List<VoidPart.Limb> limbs() {
        List<VoidPart.Limb> all = new ArrayList<>();
        all.add(new VoidPart.Limb("skirt", new float[]{0, -9, 0}, 6.8F, 3.6F));
        all.add(new VoidPart.Limb("body", new float[]{0, -10, 0}, 4.2F, 3.4F));
        all.add(new VoidPart.Limb("chest", new float[]{0, -10, -3}, 5.6F, 5));
        all.add(new VoidPart.Limb("chest", new float[]{0, -23, -1}, 6.4F, 3));
        all.add(new VoidPart.Limb("head", new float[]{0, -1, -5}, 4.4F, 4.6F));
        for (String side : List.of("r_", "l_")) {
            for (int i = 0; i < 2; i++) all.add(new VoidPart.Limb(side + "arm", new float[]{0, 6 + 12 * i, 0}, 2.3F, 2.6F));
            for (int i = 0; i < 3; i++) all.add(new VoidPart.Limb(side + "fore", new float[]{0, 5 + 9 * i, 0}, 2, 2.2F));
            all.add(new VoidPart.Limb(side + "hand", new float[]{0, 7, 0}, 3.2F, 2));
        }
        return all;
    }

    private static List<VoidPart.Limb> thin() {
        List<VoidPart.Limb> all = new ArrayList<>();
        all.add(new VoidPart.Limb("skirt", new float[]{0, -9, 0}, 5, 3.6F));
        all.add(new VoidPart.Limb("body", new float[]{0, -9, 0}, 2.8F, 4.4F));
        all.add(new VoidPart.Limb("chest", new float[]{0, -9, -1}, 4.4F, 4));
        all.add(new VoidPart.Limb("chest", new float[]{0, -25, 0}, 5, 4));
        all.add(new VoidPart.Limb("head", new float[]{0, -8, 0}, 3.8F, 5));
        for (String side : List.of("r_", "l_")) {
            for (int i = 0; i < 2; i++) all.add(new VoidPart.Limb(side + "arm", new float[]{0, 7 + 13 * i, 0}, 2, 2.9F));
            for (int i = 0; i < 3; i++) all.add(new VoidPart.Limb(side + "fore", new float[]{0, 5 + 11 * i, 0}, 1.8F, 2.5F));
            all.add(new VoidPart.Limb(side + "hand", new float[]{0, 9, 0}, 3, 2.4F));
        }
        return all;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        // another body has other limbs
        if (this.limbs == null || this.known == this.rig) return;
        this.known = this.rig;
        this.stands = null;
        for (int i = 0; i < this.limbs.length; i++) this.limbs[i].become((this.bare() ? THIN : LIMBS).get(i));
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return this.rig != null && this.bare() ? EntityDimensions.scalable(4.2F, 16.5F).withEyeHeight(15.5F) : super.getDefaultDimensions(pose);
    }

    /** Nobody walks through it. Each client says so for its own player, who would be thrown back otherwise wherever the server sees it a little further on. */
    boolean solid(@Nullable Entity other) {
        return this.level().isClientSide() && other instanceof Player player && player.isLocalPlayer() && !player.isSpectator() && this.isAlive() && (this.state() == State.AWAKE || this.state() == State.WAKING && this.animator.time > 100) && !this.under();
    }

    /** Below the floor, on its way to somebody. */
    private boolean under() {
        return this.animator.move != null && (this.animator.move.name.equals("sink") && this.animator.time > 10 || this.animator.move.name.equals("rise") && this.animator.time < 14 || this.animator.move.name.equals("blink") && this.animator.time > 6 && this.animator.time < 26);
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return this.solid(other);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.limbs != null) for (int i = 0; i < this.limbs.length; i++) this.limbs[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.limbs;
    }

    @Override
    protected boolean posed() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        // what begins below the floor or inside of its skin is not seen standing there for a moment before
        if (this.animator.move != null && this.animator.time < 5 && ABRUPT.contains(this.animator.move.name)) {
            this.animator.weight = this.animator.weightO = 1;
            this.animator.fade = this.animator.fadeO = 0;
        }
        // it gets up slowly from the floor, and is quick in everything else
        this.animator.blend = "stun".equals(this.playing()) || this.animator.before != null && this.animator.before.name.equals("stun") ? 12 : 6;
        this.stands = Poses.pose(this.rig, this.animator, this.tickCount, 1, Mth.wrapDegrees(this.yHeadRot - this.yBodyRot), this.getXRot(), this.gaze());
        for (VoidPart limb : this.limbs) limb.follow(this.where(limb.bone, limb.limb.at()));
    }

    /** Where a point of a bone is, from its feet. */
    Vector3f where(int bone, float... at) {
        if (this.stands == null) return new Vector3f(0, 5, 0);
        return Poses.place(this.rig, this.stands, bone, this.yBodyRot, this.getScale()).transformPosition(at[0], at[1], at[2], new Vector3f());
    }

    /** What a look or a flight that only knows the living meets of it. */
    public static @Nullable EntityHitResult limb(Level level, Entity source, Vec3 from, Vec3 to, Predicate<Entity> matching, double margin, double most, @Nullable EntityHitResult found) {
        EntityHitResult best = null;
        double nearest = found == null ? most : Math.min(most, from.distanceToSqr(found.getLocation()));
        for (PartEntity<?> part : level.dragonParts()) {
            if (!(part instanceof VoidPart limb) || limb.getParent() == source || !limb.isPickable() || matching.test(limb) || !matching.test(limb.getParent())) continue;
            Vec3 at = limb.getBoundingBox().inflate(margin).clip(from, to).orElse(null);
            if (at == null || from.distanceToSqr(at) >= nearest) continue;
            nearest = from.distanceToSqr(at);
            best = new EntityHitResult(limb.getParent(), at);
        }
        return best;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 600).add(Attributes.ATTACK_DAMAGE, 24).add(Attributes.ARMOR, 14).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.STEP_HEIGHT, 2.1);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, 0).define(PHASE, 1).define(TEMPO, 1F);
    }

    public State state() {
        return State.values()[this.entityData.get(STATE)];
    }

    /** from 1 to 5: its skin tears more and more, and from the fourth on it has none */
    public int phase() {
        return this.entityData.get(PHASE);
    }

    void phase(int phase) {
        this.entityData.set(PHASE, phase);
    }

    /** Whether it is the shadow. */
    public boolean bare() {
        return this.shape().equals(SHADOW);
    }

    private void state(State state) {
        this.entityData.set(STATE, state.ordinal());
        this.since = 0;
    }

    @Override
    public int unmoved() {
        return 10;
    }

    /** One has to see it, in a place without light. */
    @Override
    public int shimmer() {
        return this.animator.move == null ? 12 : 15;
    }

    @Override
    public float gaze() {
        return this.animator.move == null ? 0.7F : 0.2F;
    }

    @Override
    public float tempo() {
        return this.entityData.get(TEMPO);
    }

    void tempo(float tempo) {
        this.entityData.set(TEMPO, tempo);
    }

    public BlockPos home() {
        return this.home == null ? this.blockPosition() : this.home;
    }

    public void settle(BlockPos home) {
        this.home = home;
    }

    // ---- waking and lying down

    private @Nullable LivingEntity choose(ServerLevel level) {
        // every now and then it wants somebody else, also who stands far away and thinks that others are nearer
        if (this.tickCount >= this.until) {
            List<ServerPlayer> all = level.getPlayers(p -> p.isAlive() && this.fight.canHit(p) && p.blockPosition().closerThan(this.home(), ARENA + 12));
            this.wanted = all.size() < 2 ? null : all.get(this.random.nextInt(all.size()));
            this.until = this.tickCount + 100 + this.random.nextInt(100);
        }
        if (this.wanted != null && this.wanted.isAlive() && this.wanted.level() == level && this.fight.canHit(this.wanted) && this.wanted.blockPosition().closerThan(this.home(), ARENA + 12)) return this.wanted;
        LivingEntity best = null;
        double closest = Double.MAX_VALUE;
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || !this.fight.canHit(p) || !p.blockPosition().closerThan(this.home(), ARENA + 12)) continue;
            double d = p.distanceToSqr(this) * (p == this.getLastHurtByMob() ? 0.5 : 1);
            if (d < closest) {
                closest = d;
                best = p;
            }
        }
        if (best == null && this.getLastHurtByMob() != null && this.getLastHurtByMob().isAlive() && this.fight.canHit(this.getLastHurtByMob()) && this.distanceTo(this.getLastHurtByMob()) < ARENA) best = this.getLastHurtByMob();
        return best;
    }

    public void awaken() {
        if (this.state() != State.ASLEEP) return;
        if (this.home == null) this.home = this.blockPosition();
        this.state(State.WAKING);
        this.play("wake");
        this.fighters.clear();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.since++;
        if (this.tickCount % 10 == 0 || this.getTarget() == null) this.setTarget(this.choose(level));
        LivingEntity prey = this.getTarget();
        this.updateBar(level);
        switch (this.state()) {
            case ASLEEP -> {
                if (this.since == 1) this.play("sleep");
                this.getNavigation().stop();
            }
            case WAKING -> {
                if (this.since == 30) this.playSound(Content.RISE.get(), 10, 1);
                if (this.since % 16 == 0 && this.since < 100) this.playSound(Content.STRIKE.get(), 6, 0.6F + this.since * 0.002F);
                if (this.since == 62 || this.since == 70) Payloads.fx(level, FxKind.RUBBLE, Theme.BLOOD, this.position().add(this.since == 62 ? -6 : 6, 0, 5), 5, 24);
                if (this.since == 106) this.fight.cry();
                if (this.since >= this.rig.move("wake").length) this.state(State.AWAKE);
            }
            case AWAKE -> {
                this.fight.tick();
                if (prey != null && !this.fight.occupied()) this.walk(prey);
            }
            default -> {
            }
        }
    }

    private void walk(LivingEntity prey) {
        double far = prey.position().subtract(this.position()).horizontalDistance() - this.getBbWidth() / 2, out = this.position().subtract(Place.MIDDLE).horizontalDistance();
        // it does not leave the middle for long
        if (out > 18) {
            this.getNavigation().stop();
            this.getMoveControl().setWantedPosition(Place.MIDDLE.x, Place.MIDDLE.y, Place.MIDDLE.z, 1);
        } else if (far > 3.5) {
            // who runs away is followed all the faster
            double haste = far > 14 ? 1.4 : 1;
            if (this.tickCount % 6 == 0 || this.getNavigation().isDone()) this.getNavigation().moveTo(prey, haste);
            if (this.getNavigation().isDone()) this.getMoveControl().setWantedPosition(prey.getX(), prey.getY(), prey.getZ(), haste);
        } else {
            this.getNavigation().stop();
            this.face(prey.position(), 9);
        }
    }

    /** Throws itself forward, as far as there is a world. */
    void advance(double far) {
        Vec3 to = this.position().add(this.fight.forward().scale(far)), out = to.subtract(Place.MIDDLE).multiply(1, 0, 1);
        double most = this.fight.phase() > 4 ? 19 : 23;
        if (out.length() > most && out.length() > this.position().subtract(Place.MIDDLE).horizontalDistance()) return;
        this.setPos(to.x, this.getY(), to.z);
    }

    void face(Vec3 at, float most) {
        double x = at.x - this.getX(), z = at.z - this.getZ();
        if (x * x + z * z < 0.04) return;
        float wanted = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90, yaw = Mth.approachDegrees(this.getYRot(), wanted, most);
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw + Math.clamp(Mth.wrapDegrees(wanted - yaw), -40F, 40F));
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                TheVoid.this.yBodyRot = TheVoid.this.getYRot();
            }
        };
    }

    // ---- being hurt

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            State state = this.state();
            if (state == State.DYING || source.getEntity() instanceof RigMob || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)) return false;
            if (state == State.ASLEEP) return false;
            if (state == State.WAKING || this.fight.closed()) {
                this.closed(level, source);
                return false;
            }
            // no single blow ends a story
            amount = Math.min(amount, 30 + this.getMaxHealth() * 0.05F);
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() != null) {
            Entity by = source.getEntity() instanceof OwnableEntity pet && pet.getOwner() != null ? pet.getOwner() : source.getEntity();
            if (by instanceof Player) this.fighters.add(by.getUUID());
        }
        return hurt;
    }

    /** For a moment nothing can hurt it. Whoever strikes it then hears and sees that, and does not wonder. */
    private void closed(ServerLevel level, DamageSource source) {
        if (this.tickCount - this.deaf < 7 && this.tickCount >= this.deaf || source.getEntity() == null) return;
        this.deaf = this.tickCount;
        Vec3 from = source.getSourcePosition() == null ? source.getEntity().getEyePosition() : source.getSourcePosition(), at = this.getBoundingBox().clip(from, this.getBoundingBox().getCenter()).orElse(this.getBoundingBox().getCenter());
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BLOCK.value(), this.getSoundSource(), 0.5F, 0.5F);
        level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, 9, 0.3, 0.3, 0.3, 0.06);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().value().isBeneficial() || super.canBeAffected(effect) && !effect.is(MobEffects.SLOWNESS) && !effect.is(MobEffects.GLOWING) && !effect.is(MobEffects.LEVITATION);
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return false;
    }

    /** Its body has no room for a player; each client moves its own. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) return;
        // the shadow smokes, and ash falls from it
        if (this.bare() && !this.under() && this.limbs != null) for (int i = 0; i < 5; i++) {
            VoidPart from = this.limbs[this.random.nextInt(this.limbs.length)];
            this.level().addParticle(i < 3 ? ParticleTypes.SMOKE : i == 3 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CRIMSON_SPORE, from.getRandomX(0.6), from.getRandomY(), from.getRandomZ(0.6), 0, i < 3 ? 0.03 : 0.01, 0);
        }
        if (this.isDeadOrDying() || this.under()) return;
        // it may come over somebody as well as they may walk into it: either way they end up beside it
        double room = this.bare() ? 2.7 : 3.3;
        for (Player player : this.level().players()) {
            if (!player.isLocalPlayer() || player.isSpectator() || player.isPassenger() || player.getY() > this.getY() + this.getBbHeight() * 0.8 || player.getY() + 1.8 < this.getY()) continue;
            Vec3 away = player.position().subtract(this.position()).multiply(1, 0, 1);
            double d = away.length();
            if (d >= room) continue;
            Vec3 way = d < 0.05 ? this.getForward().multiply(1, 0, 1).normalize() : away.scale(1 / d), v = player.getDeltaMovement();
            double inward = v.x * way.x + v.z * way.z;
            if (inward < 0) player.setDeltaMovement(v.x - way.x * inward, v.y, v.z - way.z * inward);
            player.move(MoverType.SELF, way.scale(Math.min(0.55, room - d)));
        }
    }

    // ---- the end

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide() || !this.isDeadOrDying()) return;
        this.fight.end();
        this.state(State.DYING);
        this.tempo(1);
        this.play("death");
        this.playSound(Content.DEATH.get(), 12, 1);
        Hall.falls((ServerLevel) this.level(), this);
        this.bar.setProgress(0);
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) return;
        int end = (int) this.rig.move("death").length;
        if (this.deathTime % 9 == 0 && this.deathTime < 96) Payloads.fx(level, FxKind.TETHER, Theme.BLOOD, this.position().add(this.random.nextGaussian() * 14, 0, this.random.nextGaussian() * 14), this.position().add(0, 12, 0), 1, 0, 14, -1);
        if (this.deathTime == 142) Payloads.fx(level, FxKind.DEATH, Theme.FROST, this.position().add(0, 6, 0), new Vec3(0, 1, 0), 12, 0, 50, -1);
        if (this.deathTime < end) return;
        Hall.fallen(level, this.fighters);
        this.remove(RemovalReason.KILLED);
    }

    /** The names for {@link #force}. */
    public List<String> attacks() {
        List<String> all = new ArrayList<>(this.fight.names());
        all.addAll(List.of("2", "3", "4", "5"));
        return all;
    }

    /** Tries something out, whatever the distance. A number is the phase that comes next. */
    public boolean force(String what) {
        if (what.matches("[2-5]")) {
            this.setHealth(this.getMaxHealth() * (VoidFight.STEPS[Integer.parseInt(what) - 2] + 0.001F));
            return true;
        }
        return this.fight.force(what);
    }

    public Set<UUID> fighters() {
        return this.fighters;
    }

    // ---- bar, saving, voice

    /** The last one has left: its name does not follow them home. */
    public void unseen() {
        this.bar.removeAllPlayers();
    }

    private void updateBar(ServerLevel level) {
        this.bar.setProgress(Math.clamp(this.getHealth() / this.getMaxHealth(), 0F, 1F));
        boolean shown = this.state() != State.ASLEEP;
        for (ServerPlayer p : List.copyOf(this.bar.getPlayers())) if (!shown || p.level() != level || p.distanceToSqr(this) > 60 * 60) this.bar.removePlayer(p);
        if (shown) for (ServerPlayer p : level.players()) if (p.distanceToSqr(this) < 50 * 50) this.bar.addPlayer(p);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        this.bar.removeAllPlayers();
        if (this.fight != null) this.fight.end();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (this.home != null) output.store("home", BlockPos.CODEC, this.home);
        output.store("fighters", UUIDUtil.CODEC.listOf(), new ArrayList<>(this.fighters));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.home = input.read("home", BlockPos.CODEC).orElse(null);
        input.read("fighters", UUIDUtil.CODEC.listOf()).ifPresent(this.fighters::addAll);
    }

    @Override
    protected float stride() {
        return 7.2F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource source) {
        // whoever strikes it five times a second does not want to hear it five times a second
        return null;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public float getVoicePitch() {
        return 0.9F + this.random.nextFloat() * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 3;
    }
}
