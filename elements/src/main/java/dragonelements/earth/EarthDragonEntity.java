package dragonelements.earth;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lives in the mesas and mountains, inside a giant geode. It shakes the ground, calls spikes out of it, and gets as hard as rock. */
public class EarthDragonEntity extends FireDragonEntity {
    private int spikeCooldown = 100, quakeCooldown = 60, shellCooldown;

    public EarthDragonEntity(EntityType<? extends EarthDragonEntity> type, Level level) {
        super(type, level, EarthElement.SET.type);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.isModelDead()) return;
        if (!(this.level() instanceof ServerLevel level)) {
            // pebbles fall from its plates now and then
            if (!this.isBaby() && this.random.nextInt(this.isSleeping() ? 30 : 9) == 0)
                this.level().addParticle(new RockParticleType(0.7F), this.getRandomX(0.9), this.getY() + this.getBbHeight() * (0.5 + this.random.nextDouble() * 0.5), this.getRandomZ(0.9), 0, 0, 0);
            return;
        }
        if (this.tickCount % 100 == 0 && this.getHealth() < this.getMaxHealth() && !level.canSeeSky(this.blockPosition().above((int) this.getBbHeight() + 1))) {
            this.heal(2 * this.getDragonStage());
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY(0.7), this.getZ(), 10, this.getBbWidth() * 0.6, this.getBbHeight() * 0.4, this.getBbWidth() * 0.6, 0);
        }
        if (this.hasEffect(MobEffects.RESISTANCE) && this.tickCount % 2 == 0) {  // stones that turn around it while it is hard
            double a = this.tickCount * 0.25;
            for (int i = 0; i < 3; i++, a += Math.PI * 2 / 3)
                level.sendParticles(new RockParticleType(1.4F), this.getX() + Math.cos(a) * this.getBbWidth() * 1.1, this.getY(0.3 + i * 0.25), this.getZ() + Math.sin(a) * this.getBbWidth() * 1.1, 0, -Math.sin(a), 0.2, Math.cos(a), 0.25);
        }
        if (this.shellCooldown > 0) this.shellCooldown--;
        if (this.quakeCooldown > 0) this.quakeCooldown--;
        if (this.spikeCooldown > 0) this.spikeCooldown--;
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || this.getControllingPassenger() != null || this.getDragonStage() < 2 || this.isSleeping()) return;
        double distance = this.distanceTo(target);
        if (this.shellCooldown == 0 && this.getHealth() < this.getMaxHealth() * 0.5F) this.harden(level);
        else if (this.quakeCooldown == 0 && this.onGround() && distance < 5 + this.getDragonStage() * 2.4) this.stomp(level);
        else if (this.spikeCooldown == 0 && distance < 40) this.callSpikes(level, target);
    }

    /** The mothers stay on their hoard until somebody disturbs them. */
    private boolean guardsCave() {
        return this.hasHomePosition && this.homePos != null && !this.isTame() && this.getTarget() == null && !this.isModelDead() && this.getDragonStage() > 3
                && this.homePos.getPosition().distToCenterSqr(this.position()) < 40 * 40;
    }

    @Override
    public boolean isTimeToWake() {
        return !this.guardsCave() && super.isTimeToWake();
    }

    @Override
    public boolean isAllowedToTriggerFlight() {
        return !this.guardsCave() && super.isAllowedToTriggerFlight();
    }

    /** At half of its life it covers itself with stone for a while. */
    private void harden(ServerLevel level) {
        this.shellCooldown = 700;
        this.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 1, false, false));
        if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_EPIC_ROAR);
        level.sendParticles(new RockParticleType(2), this.getX(), this.getY(0.6), this.getZ(), 60, this.getBbWidth() * 0.7, this.getBbHeight() * 0.4, this.getBbWidth() * 0.7, 0.1);
        level.playSound(null, this.blockPosition(), EarthElement.sound(SoundEvents.DEEPSLATE), SoundSource.HOSTILE, 5, 0.35F);
    }

    /** A wave around it. Whoever jumps in time is not hurt. */
    private void stomp(ServerLevel level) {
        int stage = this.getDragonStage();
        this.quakeCooldown = 140 + this.random.nextInt(100);
        if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_ROAR);
        QuakeEntity.start(level, this, null, this.getX(), this.getY(), this.getZ(), 7 + stage * 2.2F, 2.2F * stage, 160);
    }

    /** Either two rows that run towards the enemy, or a ring that closes around it. */
    private void callSpikes(ServerLevel level, LivingEntity target) {
        int stage = this.getDragonStage();
        this.spikeCooldown = 150 + this.random.nextInt(120);
        if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_ROAR);
        level.playSound(null, target.blockPosition(), EarthElement.sound(SoundEvents.GRAVEL), SoundSource.HOSTILE, 3, 0.5F);
        float damage = 2.5F * stage, size = 1.1F + stage * 0.35F;
        Vec3 to = target.position().subtract(this.position()).multiply(1, 0, 1);
        if (to.length() > this.getBbWidth() + 6 && this.random.nextBoolean()) {
            Vec3 way = to.normalize(), side = new Vec3(-way.z, 0, way.x);
            double from = this.getBbWidth() * 0.5 + 2, length = Math.min(to.length() + 5, 34);
            int k = 0;
            for (double d = from; d < length; d += size * 0.95, k++) {  // both rows meet where the enemy is
                double open = (1 - Math.min(1, d / to.length())) * 5;
                for (int row = -1; row <= 1; row += 2) {
                    Vec3 at = this.position().add(way.scale(d)).add(side.scale(row * open));
                    EarthElement.spike(level, this, null, at.x, target.getY(), at.z, size * (0.8F + this.random.nextFloat() * 0.35F), 14 + k, damage, 140);
                }
            }
        } else {
            Vec3 c = target.position();
            for (int ring = 2; ring >= 0; ring--) {
                int n = ring == 0 ? 1 : 4 + ring * 3;
                for (int i = 0; i < n; i++) {
                    double a = Math.PI * 2 * i / n + ring, r = ring * (1.3 + size * 0.5);
                    EarthElement.spike(level, this, null, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, ring == 0 ? size * 1.5F : size * 0.9F, 14 + (2 - ring) * 9, damage, 140);
                }
            }
        }
    }

    @Override
    public String getVariantName(int variant) {
        return EarthElement.SET.colors.get(Math.clamp(variant, 0, 3)).getName() + "_";
    }

    @Override
    public int getStartMetaForType() {
        return IafRegistries.DRAGON_COLOR.getId(EarthElement.SET.colors.getFirst());
    }

    @Override
    public Identifier getDeadLootTable() {
        String kind = this.getDeathStage() >= this.getAgeInDays() / 5 / 2 ? "skeleton" : this.isMale() ? "male" : "female";
        return Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "entities/dragon/earth_dragon_" + kind);
    }

    @Override
    protected Entity newCharge(double x, double y, double z) {
        return new EarthChargeEntity(this.level(), this, x, y, z);
    }

    @Override
    protected SoundEvent getBreathSound() {
        return EarthElement.sound(SoundEvents.GRAVEL);
    }

    @Override
    public ParticleOptions createBreathParticle() {
        return new RockParticleType(this.getAgeScale());
    }

    @Override
    protected ParticleOptions getDeathParticle() {
        return new RockParticleType(1.2F);
    }

    /** The voice of a mountain. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6F;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(EarthElement.SET.stew.get());
    }

    @Override
    public Item getSkull() {
        return EarthElement.SET.skull.get();
    }

    @Override
    public Item getBloodItem() {
        return EarthElement.SET.blood.get();
    }

    @Override
    public Item getFleshItem() {
        return EarthElement.SET.flesh.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return EarthElement.SET.heart.get();
    }
}
