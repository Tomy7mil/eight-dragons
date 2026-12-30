package dragondungeons.mob;

import dragondungeons.DragonDungeons;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import olympus.Wrath;
import olympus.net.FxKind;
import olympus.net.Payloads;
import olympus.rig.Rig;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** What a spell makes grow out of the floor: teeth of ice, or roots that close around somebody. */
public class Sprout extends Entity {
    public enum Kind {
        ICE(3, 1.1), ROOTS(17, 1.2);

        /** tick when it comes out */
        final int out;
        final double radius;

        Kind(int out, double radius) {
            this.out = out;
            this.radius = radius;
        }

        public Rig rig() {
            return Rig.get(DragonDungeons.ID + ":" + this.name().toLowerCase(Locale.ROOT));
        }
    }

    private static final int HOLD = 38;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Sprout.class, EntityDataSerializers.INT), LATE = SynchedEntityData.defineId(Sprout.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(Sprout.class, EntityDataSerializers.FLOAT);

    @Nullable
    private Creature owner;
    @Nullable
    private LivingEntity held;

    public Sprout(EntityType<? extends Sprout> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** @param late ticks before it begins; without a floor there it does not grow */
    static void grow(Creature owner, Kind kind, Vec3 at, float scale, int late) {
        Vec3 floor = Wrath.floor(owner.level(), at);
        if (Math.abs(floor.y - at.y) > 2.2) return;
        Sprout s = new Sprout(Creatures.SPROUT.get(), owner.level());
        s.owner = owner;
        s.setPos(floor);
        s.setYRot(owner.getRandom().nextFloat() * 360);
        s.entityData.set(KIND, kind.ordinal());
        s.entityData.set(LATE, late);
        s.entityData.set(SCALE, scale);
        owner.level().addFreshEntity(s);
        if (kind == Kind.ROOTS) Payloads.fx(owner.world(), FxKind.TELL_CIRCLE, owner.theme, floor, (float) kind.radius * scale, kind.out);
    }

    public Kind kind() {
        return Kind.values()[this.entityData.get(KIND)];
    }

    public float scale() {
        return this.entityData.get(SCALE);
    }

    /** Ticks since it began, negative while it waits. */
    public int age() {
        return this.tickCount - this.entityData.get(LATE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(LATE, 0).define(SCALE, 1F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) return;
        Kind kind = this.kind();
        int age = this.age();
        if (this.owner == null || age > kind.rig().move("grow").length) {
            this.discard();
            return;
        }
        double r = kind.radius * this.scale();
        if (age == kind.out) {
            List<LivingEntity> hurt = Wrath.near(this.owner, level, this.position(), r, 2).stream().filter(e -> Wrath.hit(this.owner.theme, this, this.owner, e, this.owner.damage(kind == Kind.ICE ? 0.9 : 0.8), 0.15, kind == Kind.ICE ? 0.4 : 0)).toList();
            level.playSound(null, this.blockPosition(), kind == Kind.ICE ? Noises.GLASS : Noises.ROOTS, SoundSource.HOSTILE, 1.2F, 0.6F);
            if (kind == Kind.ICE) FrostKnight.chill(hurt);
            else if (!hurt.isEmpty()) {
                this.held = hurt.getFirst();
                this.held.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, HOLD, 6), this.owner);
            }
        }
        if (this.held == null || age > kind.out + HOLD || !this.held.isAlive()) return;
        Vec3 back = this.position().subtract(this.held.position());
        if (back.horizontalDistance() < 0.35 && back.y > -0.3) return;
        this.held.setDeltaMovement(back.x * 0.4, Math.min(0, back.y * 0.4), back.z * 0.4);
        this.held.syncVelocity = true;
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
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
