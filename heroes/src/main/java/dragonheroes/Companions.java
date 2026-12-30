package dragonheroes;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Tells everybody how the others are, once a second. */
@EventBusSubscriber(modid = DragonHeroes.ID)
final class Companions {
    private Companions() {
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) return;
        List<ServerPlayer> players = event.getServer().getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            var others = players.stream().filter(p -> p != player && !p.isSpectator()).sorted(java.util.Comparator.comparingDouble(p -> p.level() == player.level() ? p.distanceToSqr(player) : Double.MAX_VALUE)).limit(6)
                    .map(p -> new Payloads.Member(p.getUUID(), p.getGameProfile().name(), p.getHealth(), p.getMaxHealth(), Hero.of(p).born() ? Stat.level(Hero.of(p)) : 0, p.level().dimension().identifier().toString(), p.getBlockX(), p.getBlockZ())).toList();
            PacketDistributor.sendToPlayer(player, new Payloads.Party(others));
        }
    }
}
