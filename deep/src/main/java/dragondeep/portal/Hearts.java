package dragondeep.portal;

import dragondeep.Content;
import dragondeep.DragonDeep;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** A warden that falls leaves its heart, one for each player who fought it: whoever struck it, or was struck by it, and has not gone far. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Hearts {
    private static final double NEAR = 64;
    private static final Map<Entity, Set<UUID>> FOUGHT = new WeakHashMap<>();

    private Hearts() {
    }

    @SubscribeEvent
    public static void onBlow(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Warden warden && owner(event.getSource().getEntity()) instanceof ServerPlayer player) note(warden, player);
        else if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof Warden warden) note(warden, player);
    }

    private static Entity owner(Entity entity) {
        return entity instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwner() instanceof LivingEntity owner ? owner : entity;
    }

    private static void note(Warden warden, ServerPlayer player) {
        FOUGHT.computeIfAbsent(warden, _ -> new HashSet<>()).add(player.getUUID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Warden warden) || !(warden.level() instanceof ServerLevel level)) return;
        Set<UUID> fought = FOUGHT.remove(warden);
        List<ServerPlayer> players = new ArrayList<>(level.getPlayers(p -> !p.isSpectator() && p.distanceTo(warden) < NEAR && fought != null && fought.contains(p.getUUID())));
        if (players.isEmpty() && event.getSource().getEntity() instanceof ServerPlayer killer) players.add(killer);
        Vec3 at = warden.position().add(0, 1.2, 0);
        for (ServerPlayer player : players) {
            ItemEntity heart = new ItemEntity(level, at.x, at.y, at.z, Content.HEART.toStack());
            heart.setDeltaMovement((level.getRandom().nextDouble() - 0.5) * 0.2, 0.3, (level.getRandom().nextDouble() - 0.5) * 0.2);
            heart.setUnlimitedLifetime();
            heart.setGlowingTag(true);
            if (players.size() > 1) heart.setTarget(player.getUUID());
            level.addFreshEntity(heart);
            dragonheroes.Chronicle.learn(player, "echo.heart");
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        FOUGHT.clear();
    }
}
