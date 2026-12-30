package dragonrealms.faith.mob;

import dragonheroes.Race;
import dragonrealms.faith.FaithContent;
import dragonrealms.faith.Grace;
import dragonrealms.realm.Faith;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** A power of a faith at a place: painted on the floor or in the air by the clients, and what it does to those who are there. It is forgotten when the world closes. */
public class Sign extends Entity {
    public enum Kind {
        /** a circle that warns, and then a pillar of light */
        JUDGEMENT,
        /** a wall of light around somebody, that goes with them: protects friends and stops what is shot at them */
        VOW,
        /** light that rises from the floor, and heals nobody by itself */
        PRAYER,
        /** a star on the floor that burns after a moment */
        PENTAGRAM,
        /** from the hand of its owner to its target */
        CHAIN,
        /** a small mark under somebody cursed */
        CURSE,
        /** the circle of an old god, that bursts after a moment */
        RUNE;

        /** drawn on the floor, and therefore put on it */
        boolean lies() {
            return this != CHAIN;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Sign.class, EntityDataSerializers.INT), COLOR = SynchedEntityData.defineId(Sign.class, EntityDataSerializers.INT),
            LIFE = SynchedEntityData.defineId(Sign.class, EntityDataSerializers.INT), DELAY = SynchedEntityData.defineId(Sign.class, EntityDataSerializers.INT), HOLDS = SynchedEntityData.defineId(Sign.class, EntityDataSerializers.INT),
            FROM = SynchedEntityData.defineId(Sign.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(Sign.class, EntityDataSerializers.FLOAT);

    @Nullable
    private LivingEntity owner;
    private Faith faith = Faith.CATHOLIC;
    private float power;
    private Race god = Race.HUMAN;

    public Sign(EntityType<? extends Sign> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /**
     * @param owner whose power it is; may be null
     * @param power damage of its blow, 0 for one that is only seen
     * @param delay ticks until it does its work
     * @param life  ticks that it lasts in all
     */
    public static Sign put(ServerLevel level, Kind kind, Faith faith, @Nullable LivingEntity owner, Vec3 at, double radius, float power, int delay, int life) {
        Sign sign = new Sign(FaithContent.SIGN.get(), level);
        sign.setPos(kind.lies() ? Grace.floor(level, at) : at);
        sign.owner = owner;
        sign.faith = faith;
        sign.power = power;
        sign.entityData.set(KIND, kind.ordinal());
        sign.entityData.set(COLOR, faith.color);
        sign.entityData.set(RADIUS, (float) radius);
        sign.entityData.set(DELAY, delay);
        sign.entityData.set(LIFE, life);
        sign.entityData.set(FROM, owner == null ? -1 : owner.getId());
        level.addFreshEntity(sign);
        return sign;
    }

    /** It goes with somebody, or ties them. */
    public Sign on(Entity target) {
        this.entityData.set(HOLDS, target.getId());
        return this;
    }

    /** the old god that sends it */
    public Sign of(Race god) {
        this.god = god;
        this.entityData.set(COLOR, god.color);
        return this;
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(this.entityData.get(KIND), Kind.values().length)];
    }

    public int color() {
        return this.entityData.get(COLOR);
    }

    public float radius() {
        return this.entityData.get(RADIUS);
    }

    public int life() {
        return this.entityData.get(LIFE);
    }

    public int delay() {
        return this.entityData.get(DELAY);
    }

    @Nullable
    public Entity held() {
        return this.level().getEntity(this.entityData.get(HOLDS));
    }

    @Nullable
    public Entity from() {
        return this.level().getEntity(this.entityData.get(FROM));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(COLOR, -1).define(LIFE, 40).define(DELAY, 0).define(HOLDS, -1).define(FROM, -1).define(RADIUS, 1F);
    }

    @Override
    public void tick() {
        super.tick();
        Entity held = this.held();
        Kind kind = this.kind();
        if (held != null) this.setPos(held.position());
        if (!(this.level() instanceof ServerLevel level)) {
            this.shine();
            return;
        }
        if (this.tickCount > this.life() || this.entityData.get(HOLDS) >= 0 && (held == null || !held.isAlive())) {
            this.discard();
            return;
        }
        if (this.tickCount == this.delay()) this.strike(level);
        if (kind == Kind.VOW && this.tickCount % 5 == 0) this.shelter(level);
        if (kind == Kind.PENTAGRAM && this.power > 0 && this.tickCount > this.delay() && this.tickCount % 10 == 0)
            for (LivingEntity e : Grace.near(this.owner, level, this.position(), this.radius(), 1.5)) if (this.hurt(e, 0.22F, 0, 0)) e.igniteForSeconds(2);
    }

    private boolean hurt(LivingEntity e, float factor, double push, double up) {
        return Grace.hit(this.faith, this, this.owner, e, this.power * factor, push, up);
    }

    private void strike(ServerLevel level) {
        Vec3 at = this.position();
        double r = this.radius();
        switch (this.kind()) {
            case JUDGEMENT -> {
                level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.9F, 1.5F);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.8F, 1.8F);
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.6, at.z, 28, r * 0.3, 0.4, r * 0.3, 0.12);
                if (this.power > 0) for (LivingEntity e : Grace.near(this.owner, level, at, r, 5)) if (this.hurt(e, 1, 0.3, 0.25)) e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60), this.owner);
            }
            case PENTAGRAM -> {
                level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.2F, 0.5F);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6F, 0.7F);
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.2, at.z, (int) (r * r * 5), r * 0.45, 0.1, r * 0.45, 0.08);
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, (int) (r * 5), r * 0.4, 0.1, r * 0.4, 0);
                if (this.power > 0) for (LivingEntity e : Grace.near(this.owner, level, at, r, 3)) if (this.hurt(e, 1, 0.2, 0.55)) e.igniteForSeconds(3);
            }
            case RUNE -> this.burst(level, at, r);
            default -> {
            }
        }
    }

    /** Every old god has its own way. */
    private void burst(ServerLevel level, Vec3 at, double r) {
        ParticleOptions dust = switch (this.god) {
            case DWARF, DRAGONBORN, ORC, STONEKIN -> ParticleTypes.FLAME;
            case TRITON -> ParticleTypes.SPLASH;
            case REVENANT -> ParticleTypes.SOUL;
            case FELINE, LYCAN, TIEFLING -> ParticleTypes.WITCH;
            default -> ParticleTypes.HAPPY_VILLAGER;
        };
        level.sendParticles(dust, at.x, at.y + 0.3, at.z, (int) (r * 14), r * 0.4, 0.4, r * 0.4, 0.05);
        level.playSound(null, at.x, at.y, at.z, this.god == Race.TRITON ? SoundEvents.PLAYER_SPLASH_HIGH_SPEED : this.god == Race.REVENANT ? SoundEvents.SOUL_ESCAPE.value() : SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.2F, 0.7F);
        if (this.power <= 0) return;
        for (LivingEntity e : Grace.near(this.owner, level, at, r, 3)) {
            if (!this.hurt(e, 1, this.god == Race.TRITON ? 0.9 : 0.1, this.god == Race.TRITON ? 0.4 : 0.3)) continue;
            MobEffectInstance effect = switch (this.god) {
                case DWARF, DRAGONBORN, ORC, STONEKIN -> {
                    e.igniteForSeconds(4);
                    yield null;
                }
                case TRITON -> null;
                case REVENANT -> new MobEffectInstance(MobEffects.WITHER, 80);
                case FELINE, LYCAN, TIEFLING -> new MobEffectInstance(MobEffects.DARKNESS, 80);
                default -> new MobEffectInstance(MobEffects.SLOWNESS, 60, 4);
            };
            if (effect != null) e.addEffect(effect, this.owner);
        }
    }

    private void shelter(ServerLevel level) {
        double r = this.radius();
        for (LivingEntity e : Grace.around(level, this.position(), r, 3)) if (this.friend(e)) e.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20, this.owner instanceof Actor ? 0 : 1, false, false), this.owner);
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, this.getBoundingBox().inflate(r + 0.6, 3, r + 0.6))) {
            if (shot.getOwner() == null || shot.getOwner() instanceof LivingEntity by && this.friend(by) || shot.position().distanceTo(this.position().add(0, 1.2, 0)) > r + 1) continue;
            level.sendParticles(ParticleTypes.END_ROD, shot.getX(), shot.getY(), shot.getZ(), 6, 0.1, 0.1, 0.1, 0.05);
            level.playSound(null, shot, SoundEvents.SHIELD_BLOCK.value(), SoundSource.NEUTRAL, 0.7F, 1.5F);
            shot.discard();
        }
    }

    private boolean friend(LivingEntity e) {
        if (e == this.owner) return true;
        if (this.owner instanceof Actor one) return e instanceof Actor other && other.faith == one.faith || e instanceof dragonrealms.people.Person person && person.realm() != null && person.realm().faith() == one.faith && e != one.getTarget();
        return this.owner != null && !Grace.canHit(this.owner, e) && !(e instanceof net.minecraft.world.entity.monster.Enemy);
    }

    /** the small lights around it */
    private void shine() {
        double r = this.radius(), a = this.random.nextDouble() * Math.PI * 2, q = Math.sqrt(this.random.nextDouble()) * r;
        boolean on = this.tickCount >= this.delay();
        switch (this.kind()) {
            case JUDGEMENT, PRAYER, VOW -> {
                if (this.tickCount % 2 == 0) this.level().addParticle(ParticleTypes.END_ROD, this.getX() + Math.cos(a) * q, this.getY() + 0.1, this.getZ() + Math.sin(a) * q, 0, 0.05, 0);
            }
            case PENTAGRAM -> {
                if (on) for (int i = 0; i < 2 + r / 2; i++, a = this.random.nextDouble() * Math.PI * 2) this.level().addParticle(i % 3 == 0 ? ParticleTypes.SMOKE : ParticleTypes.FLAME, this.getX() + Math.cos(a) * q, this.getY() + 0.1, this.getZ() + Math.sin(a) * q, 0, 0.06, 0);
                else if (this.tickCount % 2 == 0) this.level().addParticle(ParticleTypes.SMOKE, this.getX() + Math.cos(a) * r, this.getY() + 0.1, this.getZ() + Math.sin(a) * r, 0, 0.03, 0);
            }
            case CHAIN -> {
                Entity e = this.held();
                if (e != null) this.level().addParticle(ParticleTypes.FLAME, e.getRandomX(0.6), e.getRandomY(), e.getRandomZ(0.6), 0, 0.02, 0);
            }
            default -> {
            }
        }
    }

    /** What the light is like now, from 0 to 1. */
    public float strength(float partial) {
        float t = this.tickCount + partial;
        return Math.clamp(Math.min(t / 6, (this.life() - t) / 10), 0, 1);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    /** Those who are bound to that place by a sign of this kind. */
    public static List<Sign> here(Level level, Kind kind, Vec3 at, double radius) {
        return level.getEntitiesOfClass(Sign.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius), s -> s.kind() == kind);
    }
}
