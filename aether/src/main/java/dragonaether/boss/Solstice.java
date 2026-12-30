package dragonaether.boss;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.Learnt;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;
import olympus.rig.RigMob;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The Solstice: a sundial that froze on the day on which the sun of the Aether stood still. Its life are the seven hours that stand over it in a fan, and it loses them one after the other from one side, as a day
 * passes. In front it has the face of the day; at half its life it turns its head, the arch folds away, a crescent of the moon is left, and the long night begins. What it does is in {@link SolsticeFight}.
 */
@EventBusSubscriber(modid = DragonAether.ID)
public class Solstice extends RigMob {
    public enum State {
        RISING, AWAKE, DYING
    }

    public static final int HOURS = 7;
    /** the short marks on the back of the moon */
    private static final int DUSKS = 3;
    private static final int ARENA = 48;
    /** what arrives of a blow after everything else, also after what the heroes of this world call giants: more life alone would not make the day longer, since giants harden by shares of it */
    private static final float FIRM = 0.7F;
    private static final List<String> SLABS = Stream.of(IntStream.range(0, HOURS).mapToObj(i -> "hour" + i), IntStream.range(0, DUSKS).mapToObj(i -> "dusk" + i), Stream.of("day", "moon")).flatMap(s -> s).toList();
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Solstice.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TEMPO = SynchedEntityData.defineId(Solstice.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> NIGHT = SynchedEntityData.defineId(Solstice.class, EntityDataSerializers.BOOLEAN);

    final @Nullable SolsticeFight fight;
    private final ServerBossEvent bar;
    private final Set<UUID> fighters = new HashSet<>();
    private int since, alone, hours = HOURS;
    /** client: how far the head has turned */
    public float nightO, night;

    public Solstice(EntityType<? extends Solstice> type, Level level) {
        super(type, level, DragonAether.ID + ":solstice");
        this.bar = new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        this.xpReward = 0;
        this.setPersistenceRequired();
        this.noPhysics = true;
        this.fight = level.isClientSide() ? null : new SolsticeFight(this);
        if (!level.isClientSide()) this.night(false);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 300).add(Attributes.ATTACK_DAMAGE, 14).add(Attributes.ARMOR, 6).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, State.AWAKE.ordinal()).define(TEMPO, 1F).define(NIGHT, false);
    }

    @Override
    public List<String> hideable() {
        return SLABS;
    }

    public State state() {
        return State.values()[this.entityData.get(STATE)];
    }

    private void state(State state) {
        this.entityData.set(STATE, state.ordinal());
        this.since = 0;
    }

    @Override
    public float tempo() {
        return this.entityData.get(TEMPO);
    }

    void tempo(float tempo) {
        this.entityData.set(TEMPO, tempo);
    }

    public boolean isNight() {
        return this.entityData.get(NIGHT);
    }

    void night(boolean night) {
        this.entityData.set(NIGHT, night);
        this.dial();
        this.bar.setColor(night ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.YELLOW);
    }

    /** It is called: for a while it only opens its eyes. */
    public void awaken() {
        this.state(State.RISING);
        this.play("rise");
    }

    // ---- every tick

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) return;
        this.nightO = this.night;
        this.night = Mth.approach(this.night, this.isNight() ? 1 : 0, 0.04F);
    }

    private @Nullable LivingEntity choose(ServerLevel level) {
        LivingEntity best = null;
        double closest = ARENA * ARENA;
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || !this.fight.canHit(p)) continue;
            double d = p.distanceToSqr(this) * (p == this.getLastHurtByMob() ? 0.5 : 1);
            if (d < closest) {
                closest = d;
                best = p;
            }
        }
        LivingEntity by = this.getLastHurtByMob();
        return best == null && by != null && by.isAlive() && this.fight.canHit(by) && this.distanceTo(by) < ARENA ? by : best;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.since++;
        if (this.tickCount % 10 == 0 || this.getTarget() == null) this.setTarget(this.choose(level));
        this.updateBar(level);
        LivingEntity prey = this.getTarget();
        switch (this.state()) {
            case RISING -> {
                this.setDeltaMovement(Vec3.ZERO);
                if (prey != null) this.face(prey.position(), 3);
                if (this.since == 60) {
                    this.playSound(Content.SOLSTICE_VOICE.get(), 6, 1);
                    Payloads.fx(level, FxKind.ROAR, Theme.TIME, this.position().add(0, 4, 0), this.getForward(), 10, 0, 24, this.getId());
                }
                if (this.since >= this.rig.move("rise").length) this.state(State.AWAKE);
            }
            case AWAKE -> {
                if (prey == null) {
                    // nobody is there: it waits, and time heals it
                    this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
                    if (++this.alone > 400 && this.tickCount % 20 == 0) this.heal(this.getMaxHealth() * 0.02F);
                } else this.alone = 0;
                this.fight.tick();
                if (prey != null) this.glide(prey);
                this.count(level);
            }
            default -> {
            }
        }
    }

    /** It floats around who it fights with, never far over the floor on which they stand. */
    private void glide(LivingEntity prey) {
        double keep = this.fight.keeps();
        Vec3 out = this.position().subtract(prey.position()).multiply(1, 0, 1);
        out = out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
        Vec3 want = prey.position().add(out.yRot(this.fight.occupied() ? 0 : 0.22F).scale(keep));
        double floor = this.fight.ground(new Vec3(want.x, prey.getY() + 1, want.z)).y;
        if (floor < prey.getY() - 6) floor = prey.getY();
        want = new Vec3(want.x, floor + this.fight.rises(), want.z);
        Vec3 way = want.subtract(this.position());
        double fast = this.fight.stays() ? 0 : 0.3;
        Vec3 flat = way.multiply(1, 0, 1);
        flat = flat.length() < 0.6 ? Vec3.ZERO : flat.normalize().scale(Math.min(fast, flat.length() * 0.08));
        this.setDeltaMovement(this.getDeltaMovement().scale(0.6).add(flat.scale(0.4)).multiply(1, 0, 1).add(0, Math.clamp(way.y * 0.12, -0.35, 0.35), 0));
        if (!this.fight.occupied()) this.face(prey.position(), 8);
    }

    /** Its hours: where one is lost, it falls to the ground. */
    private void count(ServerLevel level) {
        int left = Math.clamp((int) Math.ceil(this.getHealth() / this.getMaxHealth() * HOURS), 1, HOURS);
        if (left > this.hours) this.hours = left;
        while (this.hours > left) {
            this.hours--;
            this.fight.loses(this.hours);
        }
        this.dial();
    }

    /** what of the dial can be seen: by day the arch and the hours that are left, by night the moon and what is left of three */
    private void dial() {
        boolean night = this.isNight();
        this.fold("day", night);
        this.fold("moon", !night);
        for (int i = 0; i < HOURS; i++) this.fold("hour" + i, night || i < HOURS - this.hours);
        for (int i = 0; i < DUSKS; i++) this.fold("dusk" + i, !night || i < DUSKS - this.hours);
    }

    private void fold(String part, boolean away) {
        if (this.isHidden(part) != away) this.hide(part, away);
    }

    void face(Vec3 at, float most) {
        double x = at.x - this.getX(), z = at.z - this.getZ();
        if (x * x + z * z < 0.04) return;
        float yaw = Mth.approachDegrees(this.getYRot(), (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90, most);
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                Solstice.this.yBodyRot = Solstice.this.getYRot();
            }
        };
    }

    // ---- being hurt

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (this.state() != State.AWAKE || source.getEntity() instanceof RigMob || source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)) return false;
            // no single blow ends a day
            amount = Math.min(amount, 30 + this.getMaxHealth() * 0.05F);
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() != null) {
            Entity by = source.getEntity() instanceof OwnableEntity pet && pet.getOwner() != null ? pet.getOwner() : source.getEntity();
            if (by instanceof Player) this.fighters.add(by.getUUID());
        }
        return hurt;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof Solstice it && it.fight != null && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setNewDamage(it.fight.hurt(event.getNewDamage() * FIRM));
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().value().isBeneficial() || super.canBeAffected(effect) && !effect.is(MobEffects.SLOWNESS) && !effect.is(MobEffects.LEVITATION);
    }

    /** Whatever it was made from: it goes through walls, so it would go through the floor as well, and out of the world. */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean canFreeze() {
        return false;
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

    // ---- the end

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide() || !this.isDeadOrDying()) return;
        this.fight.end();
        this.state(State.DYING);
        this.setDeltaMovement(Vec3.ZERO);
        this.play(null);
        this.playSound(Content.SOLSTICE_DEATH.get(), 8, 1);
        this.bar.setProgress(0);
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    }

    /** As the wither: red, over on its side, and gone in a cloud. */
    @Override
    protected void tickDeath() {
        this.setDeltaMovement(Vec3.ZERO);
        if (this.deathTime == 18 && this.level() instanceof ServerLevel level && !this.isRemoved()) this.reward(level);
        super.tickDeath();
    }

    private void reward(ServerLevel level) {
        List<ServerPlayer> winners = level.getPlayers(p -> !p.isSpectator() && (this.fighters.contains(p.getUUID()) || p.distanceTo(this) < ARENA));
        DamageSource source = this.getLastDamageSource() == null ? this.damageSources().generic() : this.getLastDamageSource();
        ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE, DragonAether.id("bosses/solstice"));
        for (ServerPlayer player : winners) {
            this.setLastHurtByPlayer(player, 100);
            this.dropFromLootTable(level, source, true, table, stack -> {
                // the star waits in the air until somebody takes it
                ItemEntity item = this.spawnAtLocation(level, stack, 1);
                if (item == null) return;
                item.setGlowingTag(true);
                item.setUnlimitedLifetime();
                item.setTarget(player.getUUID());
            });
            Learnt.deed(player, "solstice");
            dragonheroes.Chronicle.learn(player, "aether.solstice_end");
            dragonheroes.Gestas.did(player, "aether_solstice", 1);
            player.sendSystemMessage(Component.translatable("message.dragon_aether.solstice.end").withStyle(net.minecraft.ChatFormatting.GOLD));
        }
        ExperienceOrb.award(level, this.position().add(0, 2, 0), 1200 * Math.max(1, winners.size()));
    }

    // ---- bar, saving, voice

    private void updateBar(ServerLevel level) {
        this.bar.setProgress(Math.clamp(this.getHealth() / this.getMaxHealth(), 0F, 1F));
        for (ServerPlayer p : List.copyOf(this.bar.getPlayers())) if (p.level() != level || p.distanceToSqr(this) > 70 * 70) this.bar.removePlayer(p);
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(this) < 60 * 60) this.bar.addPlayer(p);
    }

    /** Whoever goes to another world does not take the bar along: up here nobody is left to take it away. */
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bar.removePlayer(player);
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
        output.putBoolean("night", this.isNight());
        output.putInt("hours", this.hours);
        output.store("fighters", UUIDUtil.CODEC.listOf(), new ArrayList<>(this.fighters));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.hours = Math.clamp(input.getIntOr("hours", HOURS), 1, HOURS);
        this.night(input.getBooleanOr("night", false));
        input.read("fighters", UUIDUtil.CODEC.listOf()).ifPresent(this.fighters::addAll);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return dragonaether.Voices.named("entity.solstice.ambient");
    }

    @Override
    public int getAmbientSoundInterval() {
        return 80;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Content.SOLSTICE_HURT.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected float getSoundVolume() {
        return 3;
    }
}
