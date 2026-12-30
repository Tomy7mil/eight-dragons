package dragonrealms.people;

import dragonrealms.DragonRealms;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Good manners. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class PeopleEvents {
    private PeopleEvents() {
    }

    /** Those who work the land know where to step. */
    @SubscribeEvent
    static void trample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getEntity() instanceof Citizen) event.setCanceled(true);
    }

    /** Not in a bed where somebody lies already. */
    @SubscribeEvent
    static void sleep(CanPlayerSleepEvent event) {
        var level = event.getEntity().level();
        if (!level.getEntitiesOfClass(Citizen.class, new net.minecraft.world.phys.AABB(event.getPos()).inflate(1.2), c -> c.isSleeping() && c.getSleepingPos().filter(p -> p.distManhattan(event.getPos()) <= 1).isPresent()).isEmpty())
            event.setProblem(new Player.BedSleepingProblem(Component.translatable("people.dragon_realms.taken")));
    }

    /** Neighbours at war do not kill each other: who can go on no more gives up. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    static void yield(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof Citizen who && !who.level().isClientSide() && event.getNewDamage() >= who.getHealth() - 0.5F && Fray.yields(who, event.getSource().getEntity())) event.setNewDamage(0);
    }

    /** In a tournament nobody dies, whatever the last blow is worth. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    static void spare(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof Citizen who && who.role().equals("champion")) event.setNewDamage(Tourney.spares(who, player, event.getNewDamage()));
    }

    /** What everything is worth takes a moment to work out: better now than at the first counter. */
    @SubscribeEvent
    static void started(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        dragonrealms.Safely.run("Prices", () -> Prices.learn(event.getServer().overworld()));
    }

    /** Nothing that was put there for a while stays in the world. */
    @SubscribeEvent
    static void stopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        Happenings.stopping();
    }

    @SubscribeEvent
    static void join(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().entityTags().contains(Happenings.BEAST) || event.loadedFromDisk() && event.getEntity().entityTags().contains("dragon_realms_quest")) event.setCanceled(true);
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        dragonrealms.Safely.run("Towns", () -> Town.tickAll(level));
        if (level.getGameTime() % 20 == 9) dragonrealms.Safely.run("Happenings", () -> Happenings.tick(level));
        if (level.getGameTime() % 20 == 13) dragonrealms.Safely.run("Tourneys", () -> Tourney.tick(level));
        if (level.getGameTime() % 40 == 21) dragonrealms.Safely.run("Camps", () -> Camps.tick(level));
        if (level.getGameTime() % 40 == 33) dragonrealms.Safely.run("Callers", () -> Callers.tick(level));
    }

    @SubscribeEvent
    static void punch(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getFace() != null && player.level().getBlockState(event.getPos().relative(event.getFace())).getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock) near(player, t -> t.helps(player));
    }

    @SubscribeEvent
    static void pour(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItemStack().is(net.minecraft.world.item.Items.WATER_BUCKET)) near(player, t -> {
            if (t.fire() != null && t.fire().closerToCenterThan(player.position(), 9)) t.helps(player);
        });
    }

    private static void near(ServerPlayer player, java.util.function.Consumer<Town> what) {
        var realm = dragonrealms.realm.Realms.of(player.level()).at(player.position());
        if (realm != null) what.accept(Town.of(player.level(), realm));
    }

    /** What players do with their weapons is talked about. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    static void death(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        var dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof ServerPlayer player || dead.getKillCredit() instanceof ServerPlayer)) return;
        ServerPlayer player = event.getSource().getEntity() instanceof ServerPlayer p ? p : (ServerPlayer) dead.getKillCredit();
        if (!(dead instanceof net.minecraft.world.entity.player.Player)) Town.blood(player);
        Happenings.killed(player, dead);
        if (great(dead)) {
            Tidings.tell(level, null, Tidings.Sort.FEAT, 0, player.getGameProfile().name(), dead.getType().getDescription(), player.getUUID());
            return;
        }
        // whoever it was after will not forget
        if (dead instanceof net.minecraft.world.entity.Mob mob && Beasts.danger(mob)) near(player, town -> {
            Citizen saved = mob.getTarget() instanceof Citizen c ? c : null;
            for (Citizen c : town.people()) if (c.fear.of() == mob) saved = c;
            if (saved == null || !saved.isAlive() || !saved.fair() || Minds.since(player, saved, Deed.SAVED) == 0) return;
            Minds.remember(player, saved, Deed.SAVED);
            Said.tell(saved, Said.pick("people.dragon_realms.saved", saved.getRandom()));
            dragonrealms.crime.Law.regard(player, town.realm, 5, 80);
            town.tell(Tidings.tell(level, town.realm, Tidings.Sort.SAVED, saved.soul(), player.getGameProfile().name(), saved.getDisplayName(), player.getUUID()), saved.position());
        });
    }

    private static boolean great(net.minecraft.world.entity.LivingEntity dead) {
        for (String tag : new String[]{"errand/titans", "errand/hydra", "errand/dragons"}) if (dead.is(net.minecraft.tags.TagKey.<net.minecraft.world.entity.EntityType<?>>create(net.minecraft.core.registries.Registries.ENTITY_TYPE, DragonRealms.id(tag))) && dead.getMaxHealth() >= 80) return true;
        return dead instanceof dragonrealms.faith.mob.Knight knight && knight.order.commands;
    }

    /** With somebody on the shoulder the hands do nothing else. */
    @SubscribeEvent
    static void put(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) return;
        Body body = Body.carried(player);
        if (body == null) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        body.put(player, event.getPos(), event.getPos().relative(event.getFace()));
    }

    @SubscribeEvent
    static void strike(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Body.carried(player) instanceof Body body) body.drop(null);
    }

    @SubscribeEvent
    static void stop(ServerStoppedEvent event) {
        Town.forgetAll();
        Chat.clear();
        Thieves.clear();
        Guild.clear();
        Camps.clear();
        Hints.clear();
        Talk.forget();
        Tourney.clear();
        Happenings.clear();
        Callers.clear();
        Dreams.clear();
        Minds.clear();
        Senses.clear();
        Banter.clear();
    }
}
