package dragonelements.plant;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lives in the jungle, inside a hollow giant tree. The sun heals it, and thorns grow out of the ground at its call. */
public class PlantDragonEntity extends FireDragonEntity {
    private int thornCooldown = 120;

    public PlantDragonEntity(EntityType<? extends PlantDragonEntity> type, Level level) {
        super(type, level, PlantElement.SET.type);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.isModelDead()) return;
        if (!(this.level() instanceof ServerLevel level)) {
            // petals and leaves fall from it now and then
            if (!this.isBaby() && this.random.nextInt(this.isSleeping() ? 14 : 6) == 0)
                this.level().addParticle(new LeafParticleType(0.9F), this.getRandomX(1.1), this.getY() + this.getBbHeight() * (0.5 + this.random.nextDouble() * 0.6), this.getRandomZ(1.1), 0, -0.02, 0);
            return;
        }
        if (this.tickCount % 100 == 0 && this.getHealth() < this.getMaxHealth() && level.isBrightOutside() && level.canSeeSky(this.blockPosition().above((int) this.getBbHeight() + 1))) {
            this.heal(2 * this.getDragonStage());
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY(0.7), this.getZ(), 10, this.getBbWidth() * 0.6, this.getBbHeight() * 0.4, this.getBbWidth() * 0.6, 0);
        }
        LivingEntity target = this.getTarget();
        if (this.thornCooldown > 0) this.thornCooldown--;
        else if (target != null && target.isAlive() && this.getControllingPassenger() == null && this.getDragonStage() >= 2 && !this.isSleeping() && this.distanceTo(target) < 40)
            this.callThorns(level, target);
    }

    /** The mothers stay on their hoard, by day too, until somebody disturbs them. */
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

    /** Either a row that runs towards the enemy, or a ring that closes around it. */
    private void callThorns(ServerLevel level, LivingEntity target) {
        int stage = this.getDragonStage();
        this.thornCooldown = 150 + this.random.nextInt(120);
        if (this.getAnimation() == NO_ANIMATION) this.setAnimation(ANIMATION_ROAR);
        level.playSound(null, target.blockPosition(), PlantElement.sound(SoundEvents.ROOTED_DIRT), SoundSource.HOSTILE, 3, 0.5F);
        float damage = 2.5F * stage, size = 1.1F + stage * 0.35F;
        Vec3 to = target.position().subtract(this.position()).multiply(1, 0, 1);
        if (to.length() > this.getBbWidth() + 6 && this.random.nextBoolean()) {
            Vec3 way = to.normalize();
            double from = this.getBbWidth() * 0.5 + 2, length = Math.min(to.length() + 5, 34);
            Vec3 side = new Vec3(-way.z, 0, way.x);
            int k = 0;
            for (double d = from; d < length; d += size * 0.85, k++) {
                Vec3 at = this.position().add(way.scale(d)).add(side.scale(Math.sin(k * 1.9) * 0.7));
                BrambleEntity.grow(level, this, null, at.x, target.getY(), at.z, size * (0.85F + this.random.nextFloat() * 0.35F), 14 + k, damage, 80);
            }
        } else {
            Vec3 c = target.position();
            for (int ring = 2; ring >= 0; ring--) {
                int n = ring == 0 ? 1 : 5 + ring * 3;
                for (int i = 0; i < n; i++) {
                    double a = Math.PI * 2 * i / n + ring, r = ring * (1.3 + size * 0.45);
                    BrambleEntity.grow(level, this, null, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, ring == 0 ? size * 1.4F : size * 0.9F, 14 + (2 - ring) * 9, damage, 80);
                }
            }
        }
    }

    @Override
    public String getVariantName(int variant) {
        return PlantElement.SET.colors.get(Math.clamp(variant, 0, 3)).getName() + "_";
    }

    @Override
    public int getStartMetaForType() {
        return IafRegistries.DRAGON_COLOR.getId(PlantElement.SET.colors.getFirst());
    }

    @Override
    public Identifier getDeadLootTable() {
        String kind = this.getDeathStage() >= this.getAgeInDays() / 5 / 2 ? "skeleton" : this.isMale() ? "male" : "female";
        return Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "entities/dragon/plant_dragon_" + kind);
    }

    @Override
    protected Entity newCharge(double x, double y, double z) {
        return new PlantChargeEntity(this.level(), this, x, y, z);
    }

    @Override
    protected SoundEvent getBreathSound() {
        return PlantElement.sound(SoundEvents.AZALEA_LEAVES);
    }

    @Override
    public ParticleOptions createBreathParticle() {
        return new LeafParticleType(this.getAgeScale());
    }

    @Override
    protected ParticleOptions getDeathParticle() {
        return new LeafParticleType(1.2F);
    }

    /** The voice of an old forest. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.72F;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(PlantElement.SET.stew.get());
    }

    @Override
    public Item getSkull() {
        return PlantElement.SET.skull.get();
    }

    @Override
    public Item getBloodItem() {
        return PlantElement.SET.blood.get();
    }

    @Override
    public Item getFleshItem() {
        return PlantElement.SET.flesh.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return PlantElement.SET.heart.get();
    }
}
