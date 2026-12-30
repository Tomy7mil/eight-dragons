package olympus.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import olympus.Content;
import olympus.Sounds;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/** Everything that flies through the air: weapons with a model of their own, and fire, venom, souls or water that the client paints. */
public class Missile extends Projectile {
    public enum Kind {
        // with a model
        AXE("labrys", 0, 0.7F, 90), SPEAR("spear", 0.02, 0.3F, 80), TRIDENT("trident", 0.012, 0.4F, 80), ROCK("rock", 0.045, 0.8F, 100), SICKLE("harpe", 0, 0.6F, 80), ARROW("arrow", 0.02, 0.2F, 80), SKULL("skull", 0, 0.35F, 120),
        // painted
        BOLT(null, 0, 0.3F, 60), FIREBALL(null, 0, 0.5F, 90), GLOB(null, 0.05, 0.4F, 90), WEB(null, 0.03, 0.5F, 70), ORB(null, 0, 0.5F, 110), GUST(null, 0, 0.9F, 40), FEATHER(null, 0.004, 0.25F, 60),
        // of the North
        HAMMER("mjolnir", 0, 0.7F, 130), GUNGNIR("gungnir", 0, 0.4F, 90), KNIFE("loki_knife", 0, 0.3F, 40);

        @Nullable
        public final String model;
        final double gravity;
        public final float size;
        final int life;

        Kind(@Nullable String model, double gravity, float size, int life) {
            this.model = model;
            this.gravity = gravity;
            this.size = size;
            this.life = life;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Missile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> THEME = SynchedEntityData.defineId(Missile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(Missile.class, EntityDataSerializers.FLOAT);
    /** a model instead of the one of its kind */
    private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(Missile.class, EntityDataSerializers.STRING);
    /** who is quick can strike it down in the air */
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(Missile.class, EntityDataSerializers.BOOLEAN);
    /** it sticks in the floor and waits there */
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(Missile.class, EntityDataSerializers.BOOLEAN);

    /** client: last positions, newest first, for the trail */
    public final Deque<Vec3> trail = new ArrayDeque<>();
    private final Set<Integer> hit = new HashSet<>();
    private float damage;
    private double push = 0.4, blast, homing;
    private float blastDamage;
    private int back = -1, stuck;
    private boolean pierce;
    @Nullable
    private Entity prey;
    @Nullable
    private Consumer<LivingEntity> onHit;
    @Nullable
    private Consumer<Vec3> onLand;
    @Nullable
    private Consumer<Vec3> onStruck;

    public Missile(EntityType<? extends Missile> type, Level level) {
        super(type, level);
    }

    public static Missile shoot(LivingEntity owner, Kind kind, Theme theme, Vec3 from, Vec3 motion, float damage) {
        Missile m = new Missile(Content.MISSILE.get(), owner.level());
        m.setOwner(owner);
        m.setPos(from);
        m.entityData.set(KIND, kind.ordinal());
        m.entityData.set(THEME, theme.ordinal());
        m.damage = damage;
        m.setDeltaMovement(motion);
        m.look();
        owner.level().addFreshEntity(m);
        return m;
    }

    private void look() {
        Vec3 d = this.getDeltaMovement();
        if (d.lengthSqr() < 1.0E-6) return;
        this.setYRot((float) Math.toDegrees(Math.atan2(d.x, d.z)));
        this.setXRot((float) Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        if (this.tickCount == 0) {
            this.yRotO = this.getYRot();
            this.xRotO = this.getXRot();
        }
    }

    /** Turns back to its owner after some ticks, and can hit everybody again. */
    public Missile returning(int after) {
        this.back = after;
        this.pierce = true;
        return this;
    }

    public Missile pierce() {
        this.pierce = true;
        return this;
    }

    /** Looks like another rig, but flies like its kind. */
    public Missile skin(String rig) {
        this.entityData.set(SKIN, rig);
        return this;
    }

    @Nullable
    public String model() {
        String skin = this.entityData.get(SKIN);
        return skin.isEmpty() ? this.kind().model : skin;
    }

    public Missile scale(float scale) {
        this.entityData.set(SCALE, scale);
        this.refreshDimensions();
        return this;
    }

    /** @param strength how much of its direction it corrects every tick */
    public Missile seek(@Nullable Entity prey, double strength) {
        this.prey = prey;
        this.homing = strength;
        return this;
    }

    public Missile blast(double radius, float damage) {
        this.blast = radius;
        this.blastDamage = damage;
        return this;
    }

    public Missile push(double push) {
        this.push = push;
        return this;
    }

    /** Stays in the floor for some ticks. */
    public Missile stick(int ticks) {
        this.stuck = ticks;
        return this;
    }

    public Missile onHit(Consumer<LivingEntity> action) {
        this.onHit = action;
        return this;
    }

    public Missile onLand(Consumer<Vec3> action) {
        this.onLand = action;
        return this;
    }

    /** Whoever strikes it in its flight ends it. */
    public Missile strikable(Consumer<Vec3> action) {
        this.onStruck = action;
        this.entityData.set(OPEN, true);
        return this;
    }

    @Override
    public boolean isPickable() {
        return this.entityData.get(OPEN) && !this.isStuck();
    }

    @Override
    public float getPickRadius() {
        return this.entityData.get(OPEN) ? 1 : 0;
    }

    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float damage) {
        if (this.onStruck == null || !this.isPickable() || source.getEntity() == null || source.getEntity() == this.getOwner() || !Wrath.canHit(this.getOwner(), source.getEntity())) return false;
        this.onStruck.accept(this.position());
        this.discard();
        return true;
    }

    public Kind kind() {
        return Kind.values()[this.entityData.get(KIND)];
    }

    public Theme theme() {
        return Theme.values()[this.entityData.get(THEME)];
    }

    public float scale() {
        return this.entityData.get(SCALE);
    }

    public boolean isStuck() {
        return this.entityData.get(STUCK);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(THEME, 0).define(SCALE, 1F).define(SKIN, "").define(STUCK, false).define(OPEN, false);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !this.hit.contains(entity.getId()) && Wrath.canHit(this.getOwner(), entity);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.trail.addFirst(this.position());
            while (this.trail.size() > 9) this.trail.removeLast();
        }
        if (this.isStuck()) {
            if (!this.level().isClientSide() && --this.stuck <= 0) this.discard();
            return;
        }
        Kind kind = this.kind();
        Vec3 motion = this.getDeltaMovement();
        if (this.level() instanceof ServerLevel level) {
            if (this.tickCount > kind.life || this.getOwner() == null || !this.getOwner().isAlive()) {
                this.discard();
                return;
            }
            if (this.back > 0 && this.tickCount >= this.back) {
                if (this.tickCount == this.back) this.hit.clear();
                Vec3 to = this.getOwner().position().add(0, this.getOwner().getBbHeight() * 0.6, 0).subtract(this.position());
                if (to.length() < 1.6 + this.getOwner().getBbWidth()) {
                    this.discard();
                    return;
                }
                motion = motion.scale(0.82).add(to.normalize().scale(Math.min(0.32, 0.05 + 0.02 * (this.tickCount - this.back))));
            } else if (this.prey != null && this.prey.isAlive() && this.homing > 0) {
                double speed = motion.length();
                motion = motion.normalize().lerp(this.prey.getBoundingBox().getCenter().subtract(this.position()).normalize(), this.homing).normalize().scale(speed);
            }
            this.setDeltaMovement(motion);
            // a stone that keeps it away, or a reflection
            for (Figure figure : level.getEntitiesOfClass(Figure.class, this.getBoundingBox().expandTowards(motion).inflate(0.3), Figure::isWall)) {
                if (this.back > 0 || figure.getBoundingBox().inflate(0.2).clip(this.position(), this.position().add(motion)).isEmpty() && !figure.getBoundingBox().inflate(0.2).contains(this.position())) continue;
                this.land(level, this.position(), true);
                figure.leave("fall");
                return;
            }
            HitResult result = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (result instanceof EntityHitResult e) {
                this.strike(level, (LivingEntity) e.getEntity());
                if (!this.pierce) return;
            } else if (result.getType() == HitResult.Type.BLOCK && !(this.back > 0 && this.tickCount >= this.back)) {
                if (this.back > 0) {
                    this.back = this.tickCount;
                    motion = motion.scale(-0.5);
                    this.land(level, result.getLocation(), false);
                } else {
                    this.land(level, result.getLocation(), true);
                    return;
                }
            }
        }
        this.setPos(this.position().add(motion));
        this.setDeltaMovement(motion.x, motion.y - kind.gravity, motion.z);
        this.look();
    }

    private void strike(ServerLevel level, LivingEntity target) {
        this.hit.add(target.getId());
        boolean hurt = Wrath.hit(this.theme(), this, this.getOwner(), target, this.damage, 0, 0);
        if (hurt) Wrath.push(target, this.getDeltaMovement(), this.push, 0.12 + this.push * 0.25);
        if (hurt && this.onHit != null) this.onHit.accept(target);
        if (this.pierce) Payloads.fx(level, FxKind.IMPACT, this.theme(), target.getBoundingBox().getCenter(), 0.9F, 10);
        else this.land(level, target.getBoundingBox().getCenter(), true);
    }

    private void land(ServerLevel level, Vec3 at, boolean ends) {
        float size = Math.max((float) this.blast, 0.9F * this.scale());
        // the axe of a common warrior is an axe: no cloud of light where it strikes
        if (this.getOwner() instanceof olympus.mob.Guardian && this.kind() == Kind.AXE) level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.15);
        else Payloads.fx(level, FxKind.IMPACT, this.theme(), at, size, this.blast > 1 ? 18 : 10);
        level.playSound(null, at.x, at.y, at.z, this.noise(), this.getSoundSource(), 1 + size * 0.2F, 0.8F + this.random.nextFloat() * 0.3F);
        if (this.blast > 0) for (LivingEntity e : Wrath.near(this.getOwner(), level, at, this.blast, this.blast + 1)) if (this.hit.add(e.getId())) Wrath.hit(this.theme(), this, this.getOwner(), e, this.blastDamage, 0.6, 0.3);
        if (this.onLand != null) this.onLand.accept(at);
        if (!ends) return;
        if (this.stuck > 0) {
            this.setPos(at);
            this.setDeltaMovement(Vec3.ZERO);
            this.entityData.set(STUCK, true);
        } else this.discard();
    }

    private SoundEvent noise() {
        return switch (this.kind()) {
            case AXE, SICKLE, SPEAR, TRIDENT, GUNGNIR, KNIFE -> SoundEvents.TRIDENT_HIT_GROUND;
            case HAMMER -> SoundEvents.ANVIL_LAND;
            case ROCK -> Sounds.STONE_BREAK;
            case ARROW, FEATHER -> SoundEvents.ARROW_HIT;
            case SKULL -> SoundEvents.SKELETON_HURT;
            case BOLT -> SoundEvents.TRIDENT_THUNDER.value();
            case FIREBALL -> SoundEvents.GENERIC_EXPLODE.value();
            case GLOB, WEB -> Sounds.SLIME;
            case ORB -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
            case GUST -> SoundEvents.WIND_CHARGE_BURST.value();
        };
    }
}
