package dragonelements.water;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonUtils;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonAttacks;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Lives at the bottom of the ocean. Swims like the ice dragon, but also breathes under water, and opens whirlpools
 * that drag its enemies in and then burst.
 */
public class WaterDragonEntity extends IceDragonEntity {
    private static final int WHIRLPOOL_TIME = 70;
    private static final double WHIRLPOOL_RADIUS = 11;

    private int whirlpool;
    private int whirlpoolCooldown = 200;
    private Vec3 whirlpoolPos = Vec3.ZERO;
    /** The second of warning, and then 45 ticks of water. */
    private static final int JET_TIME = 65;
    private int jet;

    public WaterDragonEntity(EntityType<? extends WaterDragonEntity> type, Level level) {
        super(type, level, WaterElement.SET.type);
    }

    @Override
    public void aiStep() {
        // Do not leave the water just because it has been in it for a while: this is its home
        LivingEntity target = this.getTarget();
        if (this.isInWater() && (target == null || target.isInWater())) this.ticksSwiming = Math.min(this.ticksSwiming, 1000);
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level) || this.isModelDead()) return;
        if (this.tickCount % 200 == 0 && this.isInWater() && this.getHealth() < this.getMaxHealth()) this.heal(2 * this.getDragonStage());
        if (target != null && target.isAlive() && this.getControllingPassenger() == null) this.fight(level, target);
        else this.endJet();
        if (this.guardsCave()) this.returnToNest();
        this.tickWhirlpool(level);
    }

    /** The mothers stay on their hoard until somebody disturbs them. */
    private boolean guardsCave() {
        return this.hasHomePosition && this.homePos != null && !this.isTame() && this.getTarget() == null && this.isInWater() && !this.isModelDead();
    }

    private void returnToNest() {
        if (this.isSleeping()) return;
        this.setHovering(false);
        this.setFlying(false);
        Vec3 way = Vec3.atBottomCenterOf(this.homePos.getPosition()).subtract(this.position());
        double distance = way.horizontalDistance();
        if (distance > 3) {
            this.setYRot(Mth.approachDegrees(this.getYRot(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), 4));
            this.setDeltaMovement(way.x / distance * 0.25, way.y > 2 ? 0.15 : distance > 12 ? 0 : -0.12, way.z / distance * 0.25);
        } else if (this.onGround()) this.setInSittingPose(true);
        else this.setDeltaMovement(way.x * 0.05, -0.18, way.z * 0.05);
    }

    @Override
    public boolean canSleepInWater() {
        return true;
    }

    @Override
    public boolean isAllowedToTriggerFlight() {
        return !this.guardsCave() && super.isAllowedToTriggerFlight();
    }

    @Override
    public boolean useFlyingPathFinder() {
        return !this.guardsCave() && super.useFlyingPathFinder();
    }

    private void fight(ServerLevel level, LivingEntity target) {
        double distance = this.distanceTo(target);
        // with its feet on the bottom it may already breathe as it does on land: one breath at a time
        boolean breathes = this.groundAttack == IafDragonAttacks.Ground.FIRE && (this.usingGroundAttack || this.onGround());
        if (this.isInWater() && !this.isBaby() && !breathes && distance > this.getBbWidth() + 3 && distance < 48) {
            if (this.jet > 0) {
                // the chest swells for a second, like before every breath, and then it is the same stream as on land
                this.setBreathingFire(true);
                this.lookAt(target, 30, 30);
                if (this.isActuallyBreathingFire()) {
                    this.breathAttack(target.getX(), target.getY(0.5), target.getZ(), false);
                    if (this.jet % 6 == 0) this.playSound(this.getBreathSound(), 4, 1);
                }
                if (--this.jet == 0) this.setBreathingFire(false);
            } else if (this.random.nextInt(70) == 0 && this.hasLineOfSight(target)) {
                if (this.random.nextInt(3) == 0) this.shootOrb(target);
                else this.jet = JET_TIME;
            }
        } else if (breathes) this.jet = 0;
        else this.endJet();
        if (this.whirlpoolCooldown > 0) this.whirlpoolCooldown--;
        else if (this.getDragonStage() >= 3 && distance < 40 && this.whirlpool == 0 && this.hasLineOfSight(target)) {
            this.whirlpool = WHIRLPOOL_TIME;
            this.whirlpoolCooldown = 320 + this.random.nextInt(160);
            this.whirlpoolPos = target.position();
            if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_ROAR);
            level.playSound(null, target.blockPosition(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, SoundSource.HOSTILE, 4, 0.6F);
        }
    }

    private void endJet() {
        if (this.jet > 0) this.setBreathingFire(false);
        this.jet = 0;
    }

    private void shootOrb(LivingEntity target) {
        Vec3 head = this.getHeadPosition();
        Vec3 way = target.getBoundingBox().getCenter().subtract(head);
        Entity orb = this.createCharge(way.x, way.y, way.z);
        orb.setPos(head);
        this.level().addFreshEntity(orb);
        this.setAnimation(ANIMATION_FIRECHARGE);
    }

    private void tickWhirlpool(ServerLevel level) {
        if (this.whirlpool <= 0) return;
        this.whirlpool--;
        Vec3 c = this.whirlpoolPos;
        double done = 1 - this.whirlpool / (double) WHIRLPOOL_TIME;
        boolean wet = level.getFluidState(BlockPos.containing(c)).is(FluidTags.WATER);
        for (int arm = 0; arm < 4; arm++)
            for (int k = 0; k < 4; k++) {
                double r = 1 + (WHIRLPOOL_RADIUS - 1) * (k + this.random.nextDouble()) / 4;
                double a = arm * Math.PI / 2 + this.whirlpool * 0.28 + r * 0.35;
                double x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r, y = c.y + 0.2 + r * 0.28;
                level.sendParticles(wet && k % 2 == 0 ? ParticleTypes.BUBBLE : new WaterParticleType(1.8F), x, y, z, 0, Math.sin(a) - Math.cos(a) * 0.5, 0.1, -Math.cos(a) - Math.sin(a) * 0.5, 0.35);
            }
        for (LivingEntity victim : this.victims(level, c, WHIRLPOOL_RADIUS)) {
            Vec3 in = c.subtract(victim.position());
            double r = Math.max(in.horizontalDistance(), 0.6);
            Vec3 way = in.multiply(1 / r, 0, 1 / r);
            double strength = 0.05 + 0.09 * done;
            victim.push(way.x * strength - way.z * 0.06, wet ? Math.clamp(in.y, -1, 1) * 0.03 : 0, way.z * strength + way.x * 0.06);
            victim.syncVelocity = true;
        }
        if (this.whirlpool > 0) return;
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI / 30, r = 0.5 + this.random.nextDouble() * 3;
            level.sendParticles(new WaterParticleType(3), c.x + Math.cos(a) * r, c.y + 0.2, c.z + Math.sin(a) * r, 0, Math.cos(a) * 0.15, 0.6 + this.random.nextDouble() * 0.7, Math.sin(a) * 0.15, 1);
        }
        level.playSound(null, BlockPos.containing(c), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 5, 0.5F);
        for (LivingEntity victim : this.victims(level, c, 5)) {
            victim.hurtServer(level, WaterElement.damage(this), 3F * this.getDragonStage());
            victim.addEffect(new MobEffectInstance(WaterElement.SOAKED, 200), this);
            victim.setDeltaMovement(victim.getDeltaMovement().x, 1.1, victim.getDeltaMovement().z);
            victim.syncVelocity = true;
        }
    }

    private Iterable<LivingEntity> victims(ServerLevel level, Vec3 center, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 6, radius),
                e -> e != this && e.isAlive() && !DragonUtils.onSameTeam(this, e) && !(e instanceof WaterDragonEntity)
                        && !(e instanceof net.minecraft.world.entity.player.Player p && (p.isCreative() || p.isSpectator())));
    }

    @Override
    public String getVariantName(int variant) {
        return WaterElement.SET.colors.get(Math.clamp(variant, 0, 3)).getName() + "_";
    }

    @Override
    public int getStartMetaForType() {
        return IafRegistries.DRAGON_COLOR.getId(WaterElement.SET.colors.getFirst());
    }

    @Override
    public Identifier getDeadLootTable() {
        String kind = this.getDeathStage() >= this.getAgeInDays() / 5 / 2 ? "skeleton" : this.isMale() ? "male" : "female";
        return Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "entities/dragon/water_dragon_" + kind);
    }

    @Override
    protected Entity newCharge(double x, double y, double z) {
        return new WaterChargeEntity(this.level(), this, x, y, z);
    }

    @Override
    protected SoundEvent getBreathSound() {
        return this.isInWater() ? SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE : SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
    }

    @Override
    public ParticleOptions createBreathParticle() {
        return new WaterParticleType(this.getAgeScale());
    }

    /** The voice of the sea is deeper. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.8F;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(WaterElement.SET.stew.get());
    }

    @Override
    public Item getSkull() {
        return WaterElement.SET.skull.get();
    }

    @Override
    public Item getBloodItem() {
        return WaterElement.SET.blood.get();
    }

    @Override
    public Item getFleshItem() {
        return WaterElement.SET.flesh.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return WaterElement.SET.heart.get();
    }
}
