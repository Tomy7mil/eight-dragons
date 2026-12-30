package olympus.entity;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import olympus.Content;
import olympus.Sounds;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

/** A place that is dangerous for a while: fire, venom, whirlpools, sand that swallows, storms that walk. */
public class Zone extends Entity {
    public enum Kind {FLAMES, VENOM, WEB, WHIRLPOOL, GEYSER, SAND, STORM, HURRICANE, CLOCK, SERPENTS, FROST}

    /** a geyser and the serpents come out after this time */
    public static final int BURST = 22;

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Zone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> THEME = SynchedEntityData.defineId(Zone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(Zone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(Zone.class, EntityDataSerializers.FLOAT);

    @Nullable
    private Entity owner, prey;
    private float damage;
    private double speed;

    public Zone(EntityType<? extends Zone> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static Zone place(LivingEntity owner, Kind kind, Theme theme, Vec3 at, float radius, int life, float damage) {
        Zone zone = new Zone(Content.ZONE.get(), owner.level());
        zone.setPos(at);
        zone.owner = owner;
        zone.damage = damage;
        zone.entityData.set(KIND, kind.ordinal());
        zone.entityData.set(THEME, theme.ordinal());
        zone.entityData.set(RADIUS, radius);
        zone.entityData.set(LIFE, life);
        owner.level().addFreshEntity(zone);
        return zone;
    }

    /** Walks towards somebody. */
    public Zone follow(@Nullable Entity prey, double speed) {
        this.prey = prey;
        this.speed = speed;
        return this;
    }

    public Kind kind() {
        return Kind.values()[this.entityData.get(KIND)];
    }

    public Theme theme() {
        return Theme.values()[this.entityData.get(THEME)];
    }

    public float radius() {
        return this.entityData.get(RADIUS);
    }

    public int life() {
        return this.entityData.get(LIFE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(THEME, 0).define(LIFE, 100).define(RADIUS, 2F);
    }

    /** Beam number {@code i} of the clock: its direction at an age. */
    public static double beam(int i, float age) {
        return i * Math.PI * 2 / 3 + Math.max(0, age - 24) * 0.026;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) return;
        int age = this.tickCount;
        if (age > this.life() || this.owner == null || !this.owner.isAlive()) {
            this.discard();
            return;
        }
        if (this.prey != null && this.speed > 0) {
            Vec3 to = this.prey.position().subtract(this.position()).multiply(1, 0, 1);
            if (to.length() > 0.5) this.setPos(Wrath.floor(level, this.position().add(to.normalize().scale(this.speed))));
        }
        float r = this.radius();
        Theme theme = this.theme();
        switch (this.kind()) {
            case FLAMES -> {
                if (age > 8 && age % 10 == 0) for (LivingEntity e : this.inside(r, 1.6)) if (this.hurt(e) && theme != Theme.SOUL) e.igniteForSeconds(3);
            }
            case VENOM -> {
                if (age > 8 && age % 12 == 0) for (LivingEntity e : this.inside(r, 1.6)) if (this.hurt(e)) e.addEffect(new MobEffectInstance(MobEffects.POISON, 70, 1), this.owner);
            }
            case FROST -> {
                if (age > 8 && age % 10 == 0) for (LivingEntity e : this.inside(r, 1.4)) {
                    e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 60, e.getTicksFrozen() + 34));
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 24, 1), this.owner);
                    if (age % 20 == 0) this.hurt(e);
                }
            }
            case WEB -> {
                if (age % 5 == 0) for (LivingEntity e : this.inside(r, 1.6)) {
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 16, 3), this.owner);
                    if (age % 20 == 0) this.hurt(e);
                }
            }
            case SAND -> {
                for (LivingEntity e : this.inside(r, 1.2)) {
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 8, 2), this.owner);
                    this.pull(e, 0.045, 0);
                    if (age % 12 == 0) this.hurt(e);
                }
            }
            case WHIRLPOOL -> {
                for (LivingEntity e : this.inside(r * 1.5, 5)) {
                    this.pull(e, 0.07, 0.11);
                    if (age % 10 == 0 && this.near(e) < r * 0.55) this.hurt(e);
                }
            }
            case HURRICANE -> {
                for (LivingEntity e : this.inside(r * 1.8, 8)) {
                    this.pull(e, 0.09, 0.13);
                    if (this.near(e) > r * 0.6 || age % 10 != 0) continue;
                    this.hurt(e);
                    Wrath.push(e, e.position().subtract(this.position()), 0.5, 0.85);
                }
            }
            case GEYSER, SERPENTS -> {
                if (age != BURST) break;
                boolean snakes = this.kind() == Kind.SERPENTS;
                for (LivingEntity e : this.inside(r, 5)) if (this.hurt(e)) {
                    Wrath.push(e, e.position().subtract(this.position()), 0.15, snakes ? 0.35 : 1.05);
                    if (snakes) e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), this.owner);
                }
                level.playSound(null, this.getX(), this.getY(), this.getZ(), theme == Theme.WATER ? SoundEvents.GENERIC_SPLASH : theme == Theme.FIRE ? SoundEvents.FIRECHARGE_USE : snakes ? Sounds.HISS : SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.4F, 0.7F);
            }
            case STORM -> {
                if (age < 30 || age % 14 != 0) break;
                LivingEntity near = this.inside(r, 12).stream().findAny().orElse(null);
                double a = this.random.nextDouble() * Math.PI * 2, d = this.random.nextDouble() * r;
                Vec3 at = Wrath.floor(level, near != null && this.random.nextBoolean() ? near.position() : this.position().add(Math.cos(a) * d, 0, Math.sin(a) * d));
                Payloads.fx(level, FxKind.TELL_CIRCLE, theme, at, 2, 16);
                this.strikes.add(new Strike(age + 16, at));
            }
            case CLOCK -> {
                if (age < 24) break;
                for (int i = 0; i < 3; i++) {
                    double a = beam(i, age);
                    Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                    for (LivingEntity e : this.inside(r, 1.3)) {
                        Vec3 to = e.position().subtract(this.position());
                        if (to.dot(d) > 0.5 && Math.abs(to.x * d.z - to.z * d.x) < 0.55 + e.getBbWidth() / 2 && e.getY() - this.getY() < 0.7) this.hurt(e);
                    }
                }
            }
        }
        this.strikes.removeIf(s -> {
            if (s.time > age) return false;
            Payloads.fx(level, FxKind.STRIKE, theme, s.at, 2, 14);
            level.playSound(null, s.at.x, s.at.y, s.at.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 1.2F, 1.2F);
            for (LivingEntity e : Wrath.near(this.owner, level, s.at, 2, 4)) this.hurt(e);
            return true;
        });
    }

    private record Strike(int time, Vec3 at) {
    }

    private final java.util.List<Strike> strikes = new java.util.ArrayList<>();

    private double near(Entity e) {
        return e.position().subtract(this.position()).horizontalDistance();
    }

    private java.util.List<LivingEntity> inside(double radius, double up) {
        return Wrath.near(this.owner, this.level(), this.position(), radius, up);
    }

    private boolean hurt(LivingEntity e) {
        return Wrath.hit(this.theme(), this, this.owner, e, this.damage, 0, 0);
    }

    /** Towards the middle and around it. */
    private void pull(LivingEntity e, double in, double round) {
        Vec3 to = this.position().subtract(e.position()).multiply(1, 0, 1);
        if (to.lengthSqr() < 0.2) return;
        to = to.normalize();
        e.setDeltaMovement(e.getDeltaMovement().add(to.x * in - to.z * round * 0.5, 0, to.z * in + to.x * round * 0.5));
        e.syncVelocity = true;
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
