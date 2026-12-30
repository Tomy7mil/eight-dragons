package dragonrealms.roam;

import dragonrealms.DragonRealms;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Where those who are out in the world find out what happens. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class RoamEvents {
    private RoamEvents() {
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) dragonrealms.Safely.run("Parties", () -> Parties.tick(level));
    }

    /** Wherever a player puts something, nobody else touches anything from then on. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void place(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Land.mark(player.level(), event.getPos());
        Party p = Fellows.of(player);
        if (p != null && p.guide != null) p.guide.outing().put(event.getPos());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void broken(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        Land.gone(player.level(), event.getPos());
        Party p = Fellows.of(player);
        if (p != null && p.guide != null) p.guide.outing().broke(player, event.getPos(), event.getState());
    }

    /** What one of them has killed is theirs, and what a player had a hand in is not. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void drops(LivingDropsEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() instanceof net.minecraft.world.entity.animal.Animal && Fellows.of(player) instanceof Party p && p.purpose == Purpose.HUNT) {
            int n = 0;
            for (ItemEntity e : event.getDrops()) if (Work.Hunt.meat(e.getItem())) n += e.getItem().getCount();
            Fellows.helped(player, Math.max(1, n));
        }
        if (!(event.getSource().getEntity() instanceof Wanderer w) || w.guide() == null || event.getEntity().getKillCredit() instanceof ServerPlayer p && !w.party.fellow(p.getUUID())) return;
        for (ItemEntity e : event.getDrops()) w.guide().prizes.add(e);
    }

    @SubscribeEvent
    static void death(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Wanderer w && w.guide() != null && event.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) w.guide().slew();
        if (event.getSource().getEntity() instanceof ServerPlayer player && Fellows.of(player) instanceof Party p && p.guide != null) p.guide.outing().slew(player, event.getEntity());
    }

    /** They never kill whom they could let go: the first time that somebody is at the end of their strength there is a choice again. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void hurt(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getSource().getEntity() instanceof Wanderer w) || w.guide() == null) return;
        float damage = w.guide().meetings.share(player, event.getNewDamage()), left = player.getHealth() + player.getAbsorptionAmount() - damage;
        event.setNewDamage(damage);
        if (left > player.getMaxHealth() * 0.3F || !w.guide().meetings.spares(player)) return;
        if (left < 4) event.setNewDamage(Math.max(0, player.getHealth() + player.getAbsorptionAmount() - 4));
    }

    /** Beasts that came with a party go with it. */
    @SubscribeEvent
    static void join(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().entityTags().contains(Guide.TAG)) event.setCanceled(true);
    }

    @SubscribeEvent
    static void left(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Fellows.fresh(player);
    }

    @SubscribeEvent
    static void came(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Fellows.fresh(player);
    }

    @SubscribeEvent
    static void stopping(ServerStoppingEvent event) {
        Parties.stopping(event.getServer());
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        Fellows.clear();
        Land.clear();
        Meetings.forced = null;
        Meetings.tries = false;
        Plea.forced = null;
    }
}
