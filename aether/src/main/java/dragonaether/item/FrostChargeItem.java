package dragonaether.item;

import dragonaether.Content;
import dragonaether.mob.HailBall;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** On a block it lights white fire and doors of snow, as a fire charge lights fire. Into the air one throws it, and it bursts like the ball of a skyray; so it does out of a dispenser. */
public class FrostChargeItem extends IceLighterItem implements ProjectileItem {
    public FrostChargeItem(Properties properties) {
        super(properties);
    }

    /** Where nothing can be lit it is thrown. */
    @Override
    public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        InteractionResult lit = super.useOn(context);
        return lit == InteractionResult.FAIL ? InteractionResult.PASS : lit;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            Projectile.spawnProjectileFromRotation((l, _, _) -> HailBall.thrown(l, player, player.getEyePosition().add(player.getLookAngle().scale(0.8)), Vec3.ZERO), server, stack, player, 0, 1.2F, 1);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), Content.BLAZE_SHOOT.get(), SoundSource.PLAYERS, 1, 1);
        }
        player.getCooldowns().addCooldown(stack, 10);
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Projectile asProjectile(Level level, Position at, ItemStack stack, Direction way) {
        RandomSource random = level.getRandom();
        Vec3 to = new Vec3(random.triangle(way.getStepX(), 0.11485), random.triangle(way.getStepY(), 0.11485), random.triangle(way.getStepZ(), 0.11485)).normalize();
        return HailBall.thrown(level, null, new Vec3(at.x(), at.y(), at.z()), to.scale(0.6));
    }

    /** It has its speed already. */
    @Override
    public void shoot(Projectile projectile, double x, double y, double z, float power, float uncertainty) {
    }
}
