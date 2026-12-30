package dragonrelics.effect;

import dragonrelics.DragonRelics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What the relics have to remember about a player for a while; nothing here is saved. Times are game times. */
@EventBusSubscriber(modid = DragonRelics.ID)
final class Memory {
    private static final Map<UUID, Memory> ALL = new HashMap<>();

    record Moment(Vec3 at, float yRot, float xRot, float health, int food, ResourceKey<Level> level) {
    }

    /** hits in a row, for what happens every few of them */
    int hits, shots, airJumps;
    long hitAt;
    /** hits on the same creature */
    int target, targetHits;
    int quick, digging;
    long quickUntil, digUntil;
    int still, sprint, crouch, aim, aimedAt;
    Vec3 last = Vec3.ZERO;
    /** last place where they stood on firm ground */
    Vec3 safe;
    ResourceKey<Level> safeLevel;
    int souls, swords;
    long soulsUntil, swordsUntil, frenzyUntil, stoneUntil, breathUntil, shadowUntil;
    boolean charged, shadowed;
    /** of those who are no players: wore something the last time */
    boolean dressed;
    /** where the player was, once each half second */
    final Deque<Moment> past = new ArrayDeque<>();

    static Memory of(LivingEntity player) {
        return ALL.computeIfAbsent(player.getUUID(), _ -> new Memory());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ALL.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onGone(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && dragonrelics.Guests.of(event.getEntity()) != null) ALL.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        ALL.remove(event.getEntity().getUUID());
    }
}
