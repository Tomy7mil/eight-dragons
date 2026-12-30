package dragondungeons.seal;

import dragondungeons.DragonDungeons;
import dragondungeons.world.Dungeon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/** The rules of the dungeons: nobody digs or jumps past a floor that has not been won. */
@EventBusSubscriber(modid = DragonDungeons.ID)
public final class Seals {
    /** on every creature that a seal has called */
    public static final String MOB = DragonDungeons.ID + ".mob";
    /** what can always be broken and put: torches, webs, jars, crystals */
    private static final TagKey<Block> LOOSE = TagKey.create(Registries.BLOCK, DragonDungeons.id("loose"));
    private static final Map<Level, Set<SealBlockEntity>> LOADED = new WeakHashMap<>();

    private Seals() {
    }

    static synchronized void add(SealBlockEntity seal) {
        if (seal.getLevel() instanceof ServerLevel level) LOADED.computeIfAbsent(level, _ -> ConcurrentHashMap.newKeySet()).add(seal);
    }

    static synchronized void remove(SealBlockEntity seal) {
        Set<SealBlockEntity> seals = LOADED.get(seal.getLevel());
        if (seals != null) seals.remove(seal);
    }

    private static synchronized Set<SealBlockEntity> of(Level level) {
        return LOADED.getOrDefault(level, Set.of());
    }

    /** The seal of the floor that a place belongs to, walls and all. */
    @Nullable
    public static SealBlockEntity at(Level level, BlockPos pos) {
        for (SealBlockEntity seal : of(level)) {
            Dungeon d = seal.dungeon();
            if (d == null || seal.isRemoved()) continue;
            BlockPos c = seal.centre();
            int y = pos.getY() - c.getY();
            if (Math.max(Math.abs(pos.getX() - c.getX()), Math.abs(pos.getZ() - c.getZ())) > d.outer() + 1 || d.at(y) != seal.floor()) continue;
            if (y >= (d.climbs ? d.floors : 1) * Dungeon.STEP + 2 || y < (d.climbs ? 0 : d.height(d.floors - 1)) - 1) continue;
            return seal;
        }
        return null;
    }

    /** The seal of any floor of the closest dungeon that is loaded. */
    @Nullable
    public static SealBlockEntity closest(Level level, BlockPos pos) {
        return of(level).stream().filter(s -> s.dungeon() != null && !s.isRemoved()).min(java.util.Comparator.comparingDouble(s -> Math.hypot(s.getBlockPos().getX() - pos.getX(), s.getBlockPos().getZ() - pos.getZ()))).orElse(null);
    }

    private static boolean kept(Level level, BlockPos pos) {
        SealBlockEntity seal = at(level, pos);
        return seal != null && !seal.won();
    }

    private static void refuse(@Nullable Player player) {
        if (player instanceof ServerPlayer p) p.sendOverlayMessage(Component.translatable("message.dragon_dungeons.kept").withColor(0xFF9060));
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getPlayer().isCreative() || event.getState().is(LOOSE) || !kept(level, event.getPos())) return;
        event.setCanceled(true);
        refuse(event.getPlayer());
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getEntity() instanceof Player p && p.isCreative() || event.getPlacedBlock().is(LOOSE) || !kept(level, event.getPos())) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof Player p) refuse(p);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!of(event.getLevel()).isEmpty()) event.getAffectedBlocks().removeIf(p -> kept(event.getLevel(), p));
    }

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator() || !(event instanceof EntityTeleportEvent.EnderPearl || event instanceof EntityTeleportEvent.ItemConsumption)) return;
        SealBlockEntity to = at(player.level(), BlockPos.containing(event.getTarget()));
        if (to == null || to.won() || to.floor() == 0 && to.state() == SealBlockEntity.State.SLEEPING) return;
        SealBlockEntity from = at(player.level(), player.blockPosition());
        if (from != to) {
            event.setCanceled(true);
            refuse(player);
        }
    }

    /** Those of a fight that nobody finished do not come back with the world. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().entityTags().contains(MOB)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && event.getEntity() instanceof Player && attacker.entityTags().contains(MOB)) Elite.struck(attacker, event.getEntity(), event.getInflictedDamage());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().entityTags().contains(MOB)) Elite.died(event.getEntity());
    }
}
