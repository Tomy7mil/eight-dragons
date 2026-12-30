package dragonlegends.fight;

import dragonlegends.DragonLegends;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.warden.Warden;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/** Finds the fight that belongs to a creature. */
@EventBusSubscriber(modid = DragonLegends.ID)
public final class Legends {
    private static final Map<Entity, Legend> ALL = new WeakHashMap<>();

    private Legends() {
    }

    @Nullable
    public static Legend of(@Nullable Entity e) {
        if (e == null || e.level().isClientSide()) return null;
        if (!(e instanceof EnderDragon) && !(e instanceof WitherBoss) && !(e instanceof Warden)) return null;
        return ALL.computeIfAbsent(e, x -> x instanceof EnderDragon d ? new DragonFight(d) : x instanceof WitherBoss w ? new WitherFight(w) : new WardenFight((Warden) x));
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof Mob mob) || mob.isNoAi()) return;
        Legend legend = of(mob);
        if (legend != null) legend.tick();
    }

    /** What it does with its body anyway does not count while it is busy with something that has been announced. */
    @SubscribeEvent
    public static void onStrike(LivingIncomingDamageEvent event) {
        Entity by = event.getSource().getDirectEntity();
        if (by == null || !event.getSource().is(DamageTypes.MOB_ATTACK) || !(by instanceof WitherBoss || by instanceof Warden || by instanceof EnderDragon)) return;
        Legend legend = of(by);
        if (legend != null && legend.busy()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHit(LivingIncomingDamageEvent event) {
        Legend legend = of(event.getEntity());
        if (legend != null && legend.immune && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public static void onHurt(LivingDamageEvent.Pre event) {
        Legend legend = of(event.getEntity());
        if (legend != null && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setNewDamage(legend.hurt(event.getNewDamage()));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Legend legend = ALL.get(dead);
        if (legend != null) legend.end();
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        Legend legend = ALL.remove(event.getEntity());
        if (legend != null) legend.end();
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ALL.clear();
    }

    /** /legend: to try the blows of the nearest one. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var root = Commands.literal("legend").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
        java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>(java.util.List.of("a_stars", "a_dive", "a_breath", "a_orbs", "g_bite", "g_claws", "g_tail", "g_wings", "g_stomp", "g_stars", "g_flame", "g_ray", "g_void",
                "volley", "charge", "graves", "nova", "army", "ray", "blight", "slam", "spikes", "leap", "chorus", "hands", "breath"));
        for (String name : names) root.then(Commands.literal(name).executes(c -> near(c.getSource().getEntityOrException(), l -> l.force(name))));
        root.then(Commands.literal("testing").executes(c -> near(c.getSource().getEntityOrException(), l -> l.testing = !l.testing)));
        root.then(Commands.literal("phase").executes(c -> near(c.getSource().getEntityOrException(), l -> {
            float[] t = l.thresholds();
            if (l.phase <= t.length) l.self.setHealth(l.self.getMaxHealth() * t[l.phase - 1] + 1);
        })));
        root.then(Commands.literal("land").executes(c -> near(c.getSource().getEntityOrException(), l -> {
            if (l instanceof DragonFight d) d.land();
        })));
        root.then(Commands.literal("move").executes(c -> near(c.getSource().getEntityOrException(), l -> {
            if (l instanceof DragonFight d) d.descendNow();
        })));
        root.then(Commands.literal("tell").executes(c -> near(c.getSource().getEntityOrException(), l -> c.getSource().sendSystemMessage(Component.literal(l.self.getType().toShortString() + " phase " + l.phase + " health " + l.self.getHealth() + "/" + l.self.getMaxHealth() + " " + l.names())))));
        event.getDispatcher().register(root);
    }

    private static int near(Entity who, java.util.function.Consumer<Legend> what) {
        return who.level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(200), m -> m instanceof EnderDragon || m instanceof WitherBoss || m instanceof Warden).stream().min(java.util.Comparator.comparingDouble(who::distanceToSqr)).map(m -> {
            what.accept(of(m));
            return 1;
        }).orElse(0);
    }
}
