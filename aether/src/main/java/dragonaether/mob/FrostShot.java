package dragonaether.mob;

import dragonaether.block.Works;
import dragonaether.effect.Colds;
import dragonaether.effect.Frost;
import dragonaether.item.Carried;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

/** One of the three shots of an ice blaze: the small ball of fire of the other one, in frost. As much damage, and as long a burning. */
public class FrostShot extends Fireball {
    public FrostShot(EntityType<? extends FrostShot> type, Level level) {
        super(type, level);
    }

    /** Takes the place of one of fire, on its way. */
    public static FrostShot insteadOf(AbstractHurtingProjectile fire) {
        return take(new FrostShot(Creatures.FROST_SHOT.get(), fire.level()), fire);
    }

    static <T extends AbstractHurtingProjectile> T take(T ours, AbstractHurtingProjectile fire) {
        ours.setOwner(fire.getOwner());
        ours.snapTo(fire.getX(), fire.getY(), fire.getZ(), fire.getYRot(), fire.getXRot());
        ours.accelerationPower = fire.accelerationPower;
        ours.setDeltaMovement(fire.getDeltaMovement());
        return ours;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(this.level() instanceof ServerLevel level)) return;
        Entity met = hit.getEntity(), owner = this.getOwner();
        DamageSource source = Colds.source(level, Colds.SHOT, this, owner);
        if (!met.hurtServer(level, source, 5)) return;
        if (met instanceof LivingEntity who) Frost.ignite(who, Frost.SHOT);
        EnchantmentHelper.doPostAttackEffects(level, met, source);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (this.level() instanceof ServerLevel level && mayBurn(level, this)) kindle(level, hit.getBlockPos().relative(hit.getDirection()));
    }

    static boolean mayBurn(ServerLevel level, Projectile shot) {
        return !(shot.getOwner() instanceof Mob owner) || EventHooks.canEntityGrief(level, owner);
    }

    /** White fire where there is room for it. */
    static void kindle(ServerLevel level, BlockPos pos) {
        var fire = Works.WHITE_FIRE.get().defaultBlockState();
        if (level.isEmptyBlock(pos) && fire.canSurvive(level, pos)) level.setBlockAndUpdate(pos, fire);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!this.level().isClientSide()) this.discard();
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected @Nullable ParticleOptions getTrailParticle() {
        return ParticleTypes.SNOWFLAKE;
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(Carried.FROST_CHARGE.get());
    }
}
