package dragonaether.mob;

import dragonaether.Content;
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
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What a skyray spits, and what somebody throws who has a frost charge: the ball of a ghast, in hail. A blow sends it back. It bursts as hard as that one, leaves white fire, and breaks no blocks. */
public class HailBall extends LargeFireball {
    private static final float POWER = 1;
    private static final ExplosionDamageCalculator CALM = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldBlockExplode(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state, float power) {
            return false;
        }
    };

    public HailBall(EntityType<? extends HailBall> type, Level level) {
        super(type, level);
    }

    /** Out of a hand or a dispenser. */
    public static HailBall thrown(Level level, @Nullable LivingEntity by, Vec3 at, Vec3 way) {
        HailBall ball = new HailBall(Creatures.HAIL_BALL.get(), level);
        ball.setOwner(by);
        ball.setPos(at);
        ball.setDeltaMovement(way);
        return ball;
    }

    /** Takes the place of the ball of a ghast. */
    public static HailBall insteadOf(LargeFireball fire) {
        return FrostShot.take(new HailBall(Creatures.HAIL_BALL.get(), fire.level()), fire);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(this.level() instanceof ServerLevel level)) return;
        Entity met = hit.getEntity();
        DamageSource source = Colds.source(level, Colds.HAIL, this, this.getOwner());
        if (met.hurtServer(level, source, 6) && met instanceof LivingEntity who) Frost.ignite(who, Frost.SHOT);
        EnchantmentHelper.doPostAttackEffects(level, met, source);
    }

    /** Where the ball of a ghast would explode: called by the mixin. */
    public void burst(ServerLevel level) {
        Vec3 at = this.position();
        level.explode(this, Colds.source(level, Colds.BURST, this, this.getOwner()), CALM, at.x, at.y, at.z, POWER, false, Level.ExplosionInteraction.NONE);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 50, 0.8, 0.8, 0.8, 0.12);
        level.playSound(null, at.x, at.y, at.z, Content.CHILL.get(), this.getSoundSource(), 2, 0.6F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 3, 3, 3), e -> e != this.getOwner())) Frost.ignite(e, 3);
        // the ball of the other one leaves a third of the free places around it on fire
        if (FrostShot.mayBurn(level, this)) for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(at).offset(-1, -1, -1), BlockPos.containing(at).offset(1, 1, 1)))
            if (this.random.nextInt(3) == 0 && level.getBlockState(p.below()).isSolidRender()) FrostShot.kindle(level, p.immutable());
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
