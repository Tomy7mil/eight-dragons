package dragonrealms.bond;

import dragonrealms.DragonRealms;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Where the band finds out what happens. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class BondEvents {
    private BondEvents() {
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int t = player.tickCount + player.getId();
        Band.step(player);
        if (t % 10 == 0) dragonrealms.Safely.run("Bands", () -> Band.tick(player));
        if (t % 10 == 5) dragonrealms.Safely.run("Expeditions", () -> Expeditions.tick(player));
        dragonrealms.Safely.run("Manners", () -> Manners.tick(player));
        if (t % 40 == 3) dragonrealms.Safely.run("Care", () -> Care.tick(player));
        if (t % 100 == 57) dragonrealms.Safely.run("Baskets", () -> Nest.tick(player));
        if (t % 20 == 15) dragonrealms.Safely.run("Scenes that waited", () -> BondNet.calm(player));
        if (t % 20 == 7) dragonrealms.Safely.run("Ideas", () -> Ideas.tick(player));
        if (t % 40 == 21) dragonrealms.Safely.run("Family of players", () -> Kinship.tick(player));
    }

    /** by player: the last day on which their people were looked after */
    private static final java.util.Map<java.util.UUID, Integer> DAYS = new java.util.HashMap<>();

    @SubscribeEvent
    static void onServer(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        var server = event.getServer();
        int t = server.getTickCount();
        dragonrealms.Safely.run("Small shows", () -> Shows.tick(server));
        dragonrealms.Safely.run("Ideas", Ideas::tick);
        if (t % 20 == 7) dragonrealms.Safely.run("Houses", () -> House.tick(server));
        if (t % 20 == 13) Heirs.tick(server);
        if (t % 100 == 71) dragonrealms.Safely.run("Cradles in the morning", () -> Kinship.morning(server));
        if (t % 200 == 111) dragonrealms.Safely.run("Expeditions of others", () -> Expeditions.tick(server));
        if (t % 200 == 11) dragonrealms.Safely.run("Children", () -> Nursery.grow(server));
        if (t % 100 != 31) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            int day = Friendship.day(player);
            if (player.tickCount < 200 || DAYS.getOrDefault(player.getUUID(), -1) == day) continue;
            DAYS.put(player.getUUID(), day);
            dragonrealms.Safely.run("The day of a couple", () -> Courtship.day(player));
            dragonrealms.Safely.run("The day of children", () -> Nursery.day(player));
            dragonrealms.Safely.run("What people in love do", () -> dragonrealms.date.Whims.day(player));
            dragonrealms.Safely.run("Letters", () -> Friendship.post(player));
        }
    }

    @SubscribeEvent
    static void onLevel(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) dragonrealms.Safely.run("Weddings", () -> Wedding.tick(level));
    }

    /** The basket of a child does not lie about in the world: it is in the hands of its parent again in a moment, see {@link Nest#tick}. */
    @SubscribeEvent
    static void onDrop(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity item && item.getItem().getItem() instanceof Nest) event.setCanceled(true);
    }

    /** Whoever has a child in the arms puts it down with a click on the ground, crouching: a crouch by itself does not let go of it. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGH)
    static void onGround(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        var player = event.getEntity();
        if (!player.isSecondaryUseActive() || player.getPassengers().stream().noneMatch(e -> e instanceof Child)) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (player instanceof ServerPlayer p) for (var e : java.util.List.copyOf(p.getPassengers())) if (e instanceof Child child) Nursery.down(p, child, event.getPos().relative(event.getFace()));
    }

    /** First of all: Ice and Fire takes down everything that sits on somebody who leaves, and then nobody knows any more who had the baby. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer gone) Heirs.left(gone);
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (var e : java.util.List.copyOf(player.getPassengers())) if (e instanceof Child baby) Nursery.away(player, baby);
        Band.gone(player);
        Kinship.gone(player);
        Ideas.gone(player);
        Manners.gone(player);
        Care.gone(player);
        Eyes.gone(player);
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        Band.clear();
        Orders.clear();
        Dangers.clear();
        Repertoire.clear();
        Wits.clear();
        Quips.clear();
        Shows.clear();
        Manners.clear();
        Care.clear();
        Eyes.clear();
        Ideas.clear();
        Scenes.clear();
        Wedding.clear();
        Vows.clear();
        Heirs.clear();
        Kinship.clear();
        DAYS.clear();
    }

    // ---- what they notice

    /** The chat is for everybody who can read. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onChat(net.neoforged.neoforge.event.ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String raw = event.getRawText();
        player.level().getServer().execute(() -> dragonrealms.Safely.run("The chat", () -> Hearing.hear(player, raw)));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onToss(net.neoforged.neoforge.event.entity.item.ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) dragonrealms.Safely.run("What is thrown", () -> Care.thrown(player, event.getEntity()));
    }

    @SubscribeEvent
    static void onAdvance(net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent event) {
        dragonrealms.Safely.run("Cheers", () -> Care.achieved(event.getEntity(), event.getAdvancement()));
    }

    @SubscribeEvent
    static void onBroken(net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) dragonrealms.Safely.run("A broken tool", () -> Care.broke(player, event.getOriginal().copy()));
    }

    @SubscribeEvent
    static void onHands(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player) Berth.works(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDig(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) Berth.works(player);
        if (!event.isCanceled() && event.getPlayer() instanceof ServerPlayer player) dragonrealms.Safely.run("What is dug", () -> Care.dug(player, event.getState()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onBuild(net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Berth.works(player);
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) dragonrealms.Safely.run("What is built", () -> Care.built(player));
    }

    @SubscribeEvent
    static void onWound(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) dragonrealms.Safely.run("A wound", () -> Care.hurt(player, event.getHealthDamage(), event.getSource()));
    }

    @SubscribeEvent
    static void onXp(PlayerXpEvent.XpChange event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // side by side with the family one learns a little more
        if (event.getAmount() > 0 && Kinship.near(player) && player.getRandom().nextFloat() < event.getAmount() * 0.05F % 1) event.setAmount(event.getAmount() + 1 + (int) (event.getAmount() * 0.05F));
        Band.learn(player, event.getAmount());
    }

    /** Friends do not hurt each other, whatever flies between them. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onHit(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Companion companion)) return;
        LivingEntity target = event.getEntity();
        if (Companion.ally(companion, target)) event.setCanceled(true);
        else if (!target.level().isClientSide()) event.setAmount(event.getAmount() * companion.power(target, event.getSource()));
    }

    /** Whom a hunter has marked takes a little more from all of them. */
    @SubscribeEvent
    static void onMarked(LivingIncomingDamageEvent event) {
        float more = Repertoire.marked(event.getEntity(), event.getSource().getEntity());
        if (more > 1) event.setAmount(event.getAmount() * more);
    }

    /** Arrows of one's own side go past. */
    @SubscribeEvent
    static void onFly(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(event.getProjectile() instanceof Projectile shot)) return;
        if (shot.getOwner() instanceof Companion companion && Companion.ally(companion, hit.getEntity()) || hit.getEntity() instanceof Companion friend && Companion.ally(friend, shot.getOwner()) && !(friend instanceof dragonrealms.roam.Wanderer && shot.getOwner() instanceof net.minecraft.world.entity.player.Player)) event.setCanceled(true);
        // an arrow of theirs is not lost because the player has just struck, nor the next blow of the player because of the arrow
        else if (shot.getOwner() instanceof Companion && !shot.level().isClientSide() && hit.getEntity() instanceof LivingEntity target && target instanceof net.minecraft.world.entity.monster.Enemy && !(target instanceof dragonrealms.people.Citizen) && !Reflex.boss(target)) {
            int rests = target.damageCooldownTime;
            target.damageCooldownTime = 0;
            Shows.after(0, () -> {
                if (target.isAlive()) target.damageCooldownTime = Math.min(target.damageCooldownTime, rests);
            });
        }
    }

    /** Whoever lies on the floor is left alone; and on tiptoe behind the player nobody notices them first. */
    @SubscribeEvent
    static void onTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewAboutToBeSetTarget() instanceof Companion companion)) return;
        ServerPlayer lead = companion.lead();
        if (companion.down() || lead != null && lead.isCrouching() && !companion.battle.on() && event.getEntity().getLastHurtByMob() != companion && event.getEntity().distanceToSqr(companion) > 16) event.setCanceled(true);
    }

    /** What the band brings down teaches the player too. */
    @SubscribeEvent(priority = EventPriority.LOW)
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer dead) Heirs.fell(dead);
        if (event.getSource().getEntity() instanceof ServerPlayer slayer) dragonrealms.Safely.run("A deed", () -> Care.slew(slayer, event.getEntity()));
        ServerPlayer by = event.getSource().getEntity() instanceof ServerPlayer p ? p : event.getSource().getEntity() instanceof Companion c ? c.lead() : event.getEntity().getKillCredit() instanceof ServerPlayer p ? p : null;
        if (by != null) for (Soul soul : Bonds.of(by).band(by.getUUID())) if (soul.body instanceof Companion c && c.level() == by.level() && c.distanceToSqr(by) < 40 * 40) Quest.slain(by, c, event.getEntity());
        // runes and what it teaches come by themselves, as from the beasts of the player
        if (event.getSource().getEntity() instanceof Companion companion && companion.lead() instanceof ServerPlayer lead && event.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) Band.learn(lead, 2);
    }

    /** They count as the player for what the fallen leave. */
    @SubscribeEvent
    static void onHurt(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof Companion companion && companion.lead() instanceof ServerPlayer lead) event.getEntity().setLastHurtByPlayer(lead, 100);
    }
}
