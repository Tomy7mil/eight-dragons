package dragonrealms.saga;

import dragonrealms.DragonRealms;
import dragonrealms.bond.Companion;
import dragonrealms.people.Citizen;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** What happens in the world and has to do with what people learn. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class SagaEvents {
    private SagaEvents() {
    }

    /** In a bout nobody is hurt, and a blow of the people is worth what they have learnt. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;
        if (event.getSource().getEntity() instanceof LivingEntity by && !(target instanceof Citizen) && Bouts.touched(target, by, event.getSource())) {
            event.setCanceled(true);
            return;
        }
        // companions have a head of their own for it
        if (event.getSource().getEntity() instanceof Citizen who && !(who instanceof Companion)) event.setAmount(event.getAmount() * Blows.power(who, target, event.getSource().getDirectEntity() == who));
    }

    /** However good somebody is, no single blow of theirs takes more than a part of the life of a player: there is always time to do something about it. */
    @SubscribeEvent(priority = EventPriority.LOW)
    static void onWound(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player player && event.getSource().getEntity() instanceof Citizen) event.setNewDamage(Math.min(event.getNewDamage(), Math.max(6, player.getMaxHealth() * 0.38F)));
    }

    /** Whoever brings something down has learnt from it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        // people are seen to where they die
        if (dead instanceof Citizen || !(event.getSource().getEntity() instanceof Citizen who)) return;
        float much = Math.min(45, 3 + dead.getMaxHealth() * 0.14F);
        Sagas.earn(who, who.saga().arms(), who instanceof Companion mate && mate.bond() != null && mate.bond().owner != null ? much * 0.4F : much);
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % 5 == 2) dragonrealms.Safely.run("Bouts", () -> Bouts.tick(level));
        if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % 20 == 3) dragonrealms.Safely.run("Lessons", () -> Mentor.tick(level));
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        Bouts.clear();
        Mentor.clear();
    }
}
