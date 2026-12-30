package dragonelements.arcane;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonUtils;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import com.iafenvoy.iceandfire.registry.IafSounds;
import dragonelements.GroundBurstEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Child of the dragon of the End. Its breath is a beam of light; it opens singularities, calls stars and wards itself with runes. */
public class ArcaneDragonEntity extends FireDragonEntity {
    /** whether there is a beam, and where it ends */
    private static final EntityDataAccessor<Boolean> BEAM = SynchedEntityData.defineId(ArcaneDragonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> BEAM_X = SynchedEntityData.defineId(ArcaneDragonEntity.class, EntityDataSerializers.FLOAT), BEAM_Y = SynchedEntityData.defineId(ArcaneDragonEntity.class, EntityDataSerializers.FLOAT),
            BEAM_Z = SynchedEntityData.defineId(ArcaneDragonEntity.class, EntityDataSerializers.FLOAT);
    /** ticks of ward that are left, and ticks in which its runes are lit for any other reason */
    private static final EntityDataAccessor<Integer> WARD = SynchedEntityData.defineId(ArcaneDragonEntity.class, EntityDataSerializers.INT), MAGIC = SynchedEntityData.defineId(ArcaneDragonEntity.class, EntityDataSerializers.INT);
    public static final int WARD_TIME = 160;
    private int singularityCooldown = 80, starCooldown = 120, wardCooldown, beamUntil;
    /** client: how much the runes shine, now and a tick ago, and where the beam ends */
    private float runes, oldRunes;
    private Vec3 beamEnd, oldBeamEnd;

    public ArcaneDragonEntity(EntityType<? extends ArcaneDragonEntity> type, Level level) {
        super(type, level, ArcaneElement.SET.type);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BEAM, false).define(BEAM_X, 0F).define(BEAM_Y, 0F).define(BEAM_Z, 0F).define(WARD, 0).define(MAGIC, 0);
    }

    // ---- what is seen

    /** The end of the beam, or null if it is not breathing. */
    public Vec3 beamEnd(float partial) {
        return this.beamEnd == null ? null : this.oldBeamEnd == null ? this.beamEnd : this.oldBeamEnd.lerp(this.beamEnd, partial);
    }

    /** How long the breath has lasted, from 0 to 1. */
    public float beamPower() {
        return Math.clamp(this.burnProgress / 20F, 0.35F, 1F);
    }

    public float runes(float partial) {
        return Mth.lerp(partial, this.oldRunes, this.runes);
    }

    public int ward() {
        return this.entityData.get(WARD);
    }

    /** Lights the runes for a while. */
    private void light(int ticks) {
        this.entityData.set(MAGIC, Math.max(ticks, this.entityData.get(MAGIC)));
    }

    // ---- life

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level)) {
            this.shine();
            return;
        }
        if (this.tickCount > this.beamUntil && this.entityData.get(BEAM)) this.entityData.set(BEAM, false);
        if (this.entityData.get(MAGIC) > 0) this.entityData.set(MAGIC, this.entityData.get(MAGIC) - 1);
        if (this.isModelDead()) {
            this.entityData.set(WARD, 0);
            return;
        }
        if (this.ward() > 0) this.entityData.set(WARD, this.ward() - 1);
        if (this.isBreathingFire() || this.getAnimation() == ANIMATION_FIRECHARGE) this.light(15);
        if (this.tickCount % 100 == 0 && this.getHealth() < this.getMaxHealth() && (level.dimension() == Level.END || level.isDarkOutside() && level.canSeeSky(this.blockPosition().above((int) this.getBbHeight() + 1)))) {
            this.heal(2 * this.getDragonStage());
            this.light(30);
            level.sendParticles(new StarParticleType(0.9F), this.getX(), this.getY(0.7), this.getZ(), 10, this.getBbWidth() * 0.6, this.getBbHeight() * 0.4, this.getBbWidth() * 0.6, 0.01);
        }
        if (this.wardCooldown > 0) this.wardCooldown--;
        if (this.starCooldown > 0) this.starCooldown--;
        if (this.singularityCooldown > 0) this.singularityCooldown--;
        if (this.getDragonStage() < 2 || this.isSleeping()) return;
        if (this.wardCooldown == 0 && this.hurtTime > 0 && this.getHealth() < this.getMaxHealth() * 0.5F) this.raiseWard(level);
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || this.getControllingPassenger() != null) return;
        double distance = this.distanceTo(target);
        if (this.singularityCooldown == 0 && distance < 28 && this.hasLineOfSight(target)) this.openSingularity(level, target);
        else if (this.starCooldown == 0 && distance < 45) this.callStars(level, target);
    }

    /** Client: runes that light up and go out slowly, sparks that fall from it, and the beam. */
    private void shine() {
        boolean magic = !this.isModelDead() && (this.entityData.get(MAGIC) > 0 || this.ward() > 0 || this.isBreathingFire());
        this.oldRunes = this.runes;
        this.runes = Math.clamp(this.runes + (magic ? 0.12F : -0.05F), 0F, 1F);
        this.oldBeamEnd = this.beamEnd;
        this.beamEnd = this.entityData.get(BEAM) && !this.isModelDead() ? new Vec3(this.entityData.get(BEAM_X), this.entityData.get(BEAM_Y), this.entityData.get(BEAM_Z)) : null;
        if (this.isModelDead()) return;
        boolean moving = this.getDeltaMovement().lengthSqr() > 0.01;
        if (this.random.nextInt(this.isSleeping() ? 40 : moving ? 5 : 12) == 0)
            this.level().addParticle(new StarParticleType(0.6F), this.getRandomX(1), this.getY() + this.getBbHeight() * (0.3 + this.random.nextDouble() * 0.7), this.getRandomZ(1), 0, -0.015, 0);
        if (this.beamEnd != null) {
            Vec3 mouth = this.getMouthPosition(), way = this.beamEnd.subtract(mouth);
            for (int i = 0; i < 3; i++) {
                Vec3 at = mouth.add(way.scale(this.random.nextDouble()));
                this.level().addParticle(new StarParticleType(0.8F), at.x + this.random.nextGaussian() * 0.25, at.y + this.random.nextGaussian() * 0.25, at.z + this.random.nextGaussian() * 0.25, this.random.nextGaussian() * 0.04, this.random.nextGaussian() * 0.04, this.random.nextGaussian() * 0.04);
            }
            for (int i = 0; i < 4; i++)
                this.level().addParticle(new StarParticleType(1.1F), this.beamEnd.x, this.beamEnd.y, this.beamEnd.z, this.random.nextGaussian() * 0.16, this.random.nextDouble() * 0.2, this.random.nextGaussian() * 0.16);
        }
    }

    // ---- its magic when nobody rides it

    /** At half of its life the runes close around it for a while and stop half of what hits it. */
    private void raiseWard(ServerLevel level) {
        this.wardCooldown = 700;
        this.entityData.set(WARD, WARD_TIME);
        if (this.getAnimation() == NO_ANIMATION && this.getControllingPassenger() == null) this.setAnimation(ANIMATION_EPIC_ROAR);
        level.sendParticles(new StarParticleType(1.6F), this.getX(), this.getY(0.5), this.getZ(), 60, this.getBbWidth() * 0.7, this.getBbHeight() * 0.5, this.getBbWidth() * 0.7, 0.05);
        level.playSound(null, this.blockPosition(), ArcaneElement.OPEN, SoundSource.HOSTILE, 3, 1.3F);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return super.hurtServer(level, source, this.ward() > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount * 0.5F : amount);
    }

    private void openSingularity(ServerLevel level, LivingEntity target) {
        int stage = this.getDragonStage();
        this.singularityCooldown = 200 + this.random.nextInt(120);
        this.light(50);
        if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_ROAR);
        // where the target will be, so that running in a straight line does not get away from it
        Vec3 ahead = target.getBoundingBox().getCenter().add(target.getDeltaMovement().multiply(8, 0, 8));
        ArcaneElement.singularity(level, this, ahead.add(0, 0.6, 0), 3.4F + stage * 0.7F, 2.0F * stage, 44);
    }

    /** Stars that rise from its back and go for its enemy one after another. */
    private void callStars(ServerLevel level, LivingEntity target) {
        int stage = this.getDragonStage(), count = 2 + stage;
        this.starCooldown = 200 + this.random.nextInt(140);
        this.light(60);
        if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_WINGBLAST);
        level.playSound(null, this.blockPosition(), ArcaneElement.CHIME, SoundSource.HOSTILE, 3, 0.7F);
        for (int i = 0; i < count; i++) {
            ArcaneStarEntity star = ArcaneElement.STAR.get().create(level, EntitySpawnReason.TRIGGERED);
            if (star == null) continue;
            double a = Math.PI * 2 * i / count, wide = this.getBbWidth() * 0.4 + 0.5;
            star.start(this, target, this.position().add(Math.cos(a) * wide, this.getBbHeight() * 0.9, Math.sin(a) * wide), new Vec3(Math.cos(a) * 0.22, 0.5, Math.sin(a) * 0.22), 1.1F * stage, 16 + i * 5);
            level.addFreshEntity(star);
        }
    }

    // ---- the breath

    /** The same rhythm and reach as the breath of the others, but in a straight line that also burns whoever is in its way. */
    @Override
    protected void performNormalBreathAttack(double burnX, double burnY, double burnZ) {
        this.getNavigation().stop();
        this.burnParticleX = burnX;
        this.burnParticleY = burnY;
        this.burnParticleZ = burnZ;
        if (!(this.level() instanceof ServerLevel level)) return;
        Vec3 aim = new Vec3(burnX, burnY, burnZ), mouth = this.getHeadPosition(), way = aim.subtract(mouth);
        double grown = Math.min(1, this.burnProgress / 16D);
        if (way.length() * grown < 0.5) return;
        HitResult wall = level.clip(new ClipContext(new Vec3(this.getX(), this.getEyeY(), this.getZ()), aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean blocked = wall.getType() != HitResult.Type.MISS && wall.getLocation().distanceToSqr(aim) > 1;
        Vec3 end = mouth.add((blocked ? wall.getLocation() : aim).subtract(mouth).scale(grown));
        this.beam(end);
        if (this.tickCount % 2 == 0 && (this.burningTarget == null || this.getControllingPassenger() != null || this.getTarget() != null)) this.pierce(level, mouth, end);
        if (blocked && grown >= 1) IafDragonDestructionManager.destroyAreaBreath(level, BlockPos.containing(wall.getLocation()), this);
        else if (this.burnProgress >= 40)
            IafDragonDestructionManager.destroyAreaBreath(level, BlockPos.containing(burnX + this.random.nextFloat() * 2 - 1, burnY + this.random.nextFloat() * 2 - 1, burnZ + this.random.nextFloat() * 2 - 1), this);
    }

    private void beam(Vec3 end) {
        this.beamUntil = this.tickCount + 4;
        this.entityData.set(BEAM_X, (float) end.x);
        this.entityData.set(BEAM_Y, (float) end.y);
        this.entityData.set(BEAM_Z, (float) end.z);
        this.entityData.set(BEAM, true);
    }

    /** Those who are between the mouth and the end of the beam get three fifths of the damage. */
    private void pierce(ServerLevel level, Vec3 mouth, Vec3 end) {
        float damage = this.getDragonStage() * new ArcaneBreath().damageScale(this) * 0.6F;
        DamageSource source = ArcaneElement.damage(this.getRidingPlayer() != null ? this.getRidingPlayer() : this);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, end).inflate(1.2), e -> !DragonUtils.onSameTeam(this, e) && GroundBurstEntity.canHurt(this, e))) {
            AABB box = target.getBoundingBox().inflate(0.35 + this.getDragonStage() * 0.08);
            if (!box.contains(mouth) && box.clip(mouth, end).isEmpty()) continue;
            target.hurtServer(level, source, damage);
            new ArcaneBreath().affect(target, this, new ArcaneBreath().streamDuration(this));
        }
    }

    @Override
    protected Entity newCharge(double x, double y, double z) {
        return new ArcaneChargeEntity(this.level(), this, x, y, z);
    }

    @Override
    protected SoundEvent getBreathSound() {
        return ArcaneElement.BEAM;
    }

    @Override
    public ParticleOptions createBreathParticle() {
        return new StarParticleType(this.getAgeScale());
    }

    @Override
    protected ParticleOptions getDeathParticle() {
        return new StarParticleType(1.4F);
    }

    // ---- what it is

    @Override
    public String getVariantName(int variant) {
        return ArcaneElement.SET.colors.get(Math.clamp(variant, 0, 3)).getName() + "_";
    }

    @Override
    public int getStartMetaForType() {
        return IafRegistries.DRAGON_COLOR.getId(ArcaneElement.SET.colors.getFirst());
    }

    @Override
    public Identifier getDeadLootTable() {
        String kind = this.getDeathStage() >= this.getAgeInDays() / 5 / 2 ? "skeleton" : this.isMale() ? "male" : "female";
        return Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "entities/dragon/arcane_dragon_" + kind);
    }

    /** The voice of its father once it is grown; until then, that of the other hatchlings, a bit higher. */
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTeen() || this.isMature() ? SoundEvents.ENDER_DRAGON_AMBIENT : IafSounds.ICEDRAGON_CHILD_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return this.isTeen() || this.isMature() ? SoundEvents.ENDER_DRAGON_HURT : IafSounds.ICEDRAGON_CHILD_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isTeen() ? IafSounds.ICEDRAGON_TEEN_DEATH.get() : this.isMature() ? IafSounds.ICEDRAGON_ADULT_DEATH.get() : IafSounds.ICEDRAGON_CHILD_DEATH.get();
    }

    @Override
    public SoundEvent getRoarSound() {
        return this.isTeen() || this.isMature() ? SoundEvents.ENDER_DRAGON_GROWL : IafSounds.ICEDRAGON_CHILD_ROAR.get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (this.isTeen() ? 1.3F : 1.1F);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ArcaneElement.SET.stew.get());
    }

    @Override
    public Item getSkull() {
        return ArcaneElement.SET.skull.get();
    }

    @Override
    public Item getBloodItem() {
        return ArcaneElement.SET.blood.get();
    }

    @Override
    public Item getFleshItem() {
        return ArcaneElement.SET.flesh.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return ArcaneElement.SET.heart.get();
    }
}
