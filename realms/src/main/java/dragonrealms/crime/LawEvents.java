package dragonrealms.crime;

import dragonrealms.DragonRealms;
import dragonrealms.build.Property;
import dragonrealms.people.Person;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Where the law finds out what players do. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class LawEvents {
    /** A chest of others that is open, and what it had. */
    private static final class Hand {
        final AbstractContainerMenu menu;
        final Realm realm;
        float worth;

        Hand(AbstractContainerMenu menu, Realm realm, float worth) {
            this.menu = menu;
            this.realm = realm;
            this.worth = worth;
        }
    }

    private record Touched(BlockPos pos, long time) {
    }

    private static final Map<UUID, Touched> TOUCHED = new HashMap<>();
    private static final Map<UUID, Hand> HANDS = new HashMap<>();

    private LawEvents() {
    }

    // ---- taking what is not one's own

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTouch(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && Property.owned(player.level(), event.getPos())) TOUCHED.put(player.getUUID(), new Touched(event.getPos().immutable(), player.level().getGameTime()));
    }

    private static float worth(AbstractContainerMenu menu) {
        float sum = 0;
        for (Slot slot : menu.slots) if (!(slot.container instanceof Inventory)) sum += Worth.of(slot.getItem());
        return sum;
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Touched touched = TOUCHED.remove(player.getUUID());
        if (touched == null || player.level().getGameTime() - touched.time > 5 || Law.free(player)) return;
        Realm realm = Realms.of(player.level()).at(Vec3.atCenterOf(touched.pos));
        if (realm == null) return;
        HANDS.put(player.getUUID(), new Hand(event.getContainer(), realm, worth(event.getContainer())));
        Law.tell(player, Law.text("not_yours"), 0xFFC860);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Hand hand = HANDS.get(player.getUUID());
        if (hand != null) {
            boolean over = player.containerMenu != hand.menu;
            if (over || player.tickCount % 5 == 0) {
                float now = worth(hand.menu), gone = hand.worth - now;
                if (gone > 0.01F && !Law.commit(player, hand.realm, Crime.THEFT, gone, null)) dragonrealms.people.Guild.stole(player, gone);
                hand.worth = now;
            }
            if (over) HANDS.remove(player.getUUID());
        }
        Law.tick(player);
        Stealth.look(player);
        if ((player.level().getGameTime() + player.getId()) % 20 == 7) Quests.tick(player);
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level) || !Property.owned(level, event.getPos())) return;
        Realm realm = Realms.of(level).at(Vec3.atCenterOf(event.getPos()));
        if (realm != null) Law.commit(player, realm, Crime.THEFT, 6, null);
    }

    // ---- blows

    /** They were at each other already: the one who hits first is to blame, not who hits back. */
    private static boolean defence(ServerPlayer player, LivingEntity victim) {
        return player.getLastHurtByMob() == victim && !Law.wanted(player) && !Law.witnessed(player) && player.tickCount - player.getLastHurtByMobTimestamp() < 200;
    }

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof dragonrealms.roam.Wanderer || !(event.getEntity() instanceof Person person) || person.realm() == null || !(event.getSource().getEntity() instanceof ServerPlayer player) || event.getInflictedDamage() <= 0 || !event.getEntity().isAlive()) return;
        // a hand on one who runs with the purse of others is no crime
        if (event.getEntity() instanceof dragonrealms.people.Citizen c && (dragonrealms.people.Thieves.grab(player, c) || dragonrealms.people.Thieves.guilty(c))) return;
        if (event.getEntity() instanceof dragonrealms.people.Citizen who && who.awake()) dragonrealms.people.Minds.remember(player, who, dragonrealms.people.Deed.HURT);
        if (!defence(player, event.getEntity())) Law.commit(player, person.realm(), Crime.ASSAULT, 0, person);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        boolean stab = Stealth.struck(dead);
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            if (dead instanceof dragonrealms.roam.Wanderer) return;      // far from home: those who were there will tell it
            if (dead instanceof Person person && person.realm() != null) {
                Law.died(dead);
                boolean defence = defence(player, dead) || dead instanceof dragonrealms.people.Citizen c && dragonrealms.people.Thieves.guilty(c), known = !defence && Law.commit(player, person.realm(), Crime.MURDER, 0, null);
                if (dead instanceof dragonrealms.people.Citizen who) who.slain(player, known || defence);
                if (stab && !known) Law.tell(player, Law.text("silent"), 0xA8E8C8);
            } else if (stab) Law.tell(player, Law.text("silent"), 0xA8E8C8);
            else if (dead instanceof Enemy) {
                Realm here = Realms.of(player.level()).at(dead.position());
                if (here != null) Law.regard(player, here, 1, 45);
            }
        } else if (dead instanceof Person) Law.died(dead);
    }

    // ---- the rest

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Law.gates(level);
        Law.home(level);
    }

    /** Nobody remembers whom they were after. */
    @SubscribeEvent
    public static void onLoad(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().entityTags().contains(Law.CALLED)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        Law.forget(event.getEntity());
        HANDS.remove(event.getEntity().getUUID());
        Stealth.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        Law.clear();
        HANDS.clear();
        TOUCHED.clear();
        Stealth.clear();
    }
}
