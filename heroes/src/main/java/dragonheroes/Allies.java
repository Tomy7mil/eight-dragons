package dragonheroes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.BiPredicate;

/** Who is on the side of a player and who is not: for gifts, trades and everything that touches all around. */
public final class Allies {
    /** Set by who knows of companions that are nobody's pets: whether that one walks with the player. */
    public static BiPredicate<ServerPlayer, LivingEntity> companion = (_, _) -> false;

    private Allies() {
    }

    @Nullable
    public static ServerPlayer owner(@Nullable Entity entity) {
        return entity instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer player && player != entity ? player : null;
    }

    public static boolean pet(ServerPlayer player, LivingEntity e) {
        return owner(e) == player;
    }

    public static boolean with(ServerPlayer player, LivingEntity e) {
        return e != player && e.isAlive() && !e.isSpectator() && (e instanceof Player || pet(player, e) || companion.test(player, e));
    }

    /** Who a blow that goes all around spares: friends, and whoever has done nothing. */
    public static boolean spared(ServerPlayer player, LivingEntity e) {
        if (e == player || e instanceof Player || owner(e) != null || e == player.getVehicle() || player.isAlliedTo(e) || !(e instanceof Mob mob) || companion.test(player, e)) return true;
        return !(mob instanceof Enemy) && mob.getTarget() == null && player.getLastHurtMob() != mob && mob.getMaxHealth() < 60;
    }

    /** Friends within some blocks, without the player. */
    public static List<LivingEntity> near(ServerPlayer player, double r) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(r), e -> with(player, e));
    }
}
