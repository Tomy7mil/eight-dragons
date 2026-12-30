package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.Content;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Realm;
import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Places grow a little: the houses that they were drawn with half built are finished when they prosper, block by block, if somebody is
 * there to see it. Nothing that a player has changed is touched.
 */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Growth extends SavedData {
    /** @param state what is known of a place: that its houses are to be finished, that they are, that it has none, or that people are at it */
    private record Entry(Realm realm, int state) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(Realm.CODEC.fieldOf("realm").forGetter(Entry::realm), Codec.INT.fieldOf("state").forGetter(Entry::state)).apply(i, Entry::new));
    }

    private static final Codec<Growth> CODEC = Entry.CODEC.listOf().xmap(Growth::new, g -> List.copyOf(g.known.values()));
    private static final SavedDataType<Growth> TYPE = new SavedDataType<>(DragonRealms.id("growth"), Growth::new, CODEC, null);
    private final Map<BlockPos, Entry> known = new HashMap<>();
    /** the same for the threads that make the world */
    private static final Map<ResourceKey<Level>, Set<BlockPos>> DONE = new ConcurrentHashMap<>();
    private static final int PACE = 5, WANTED = 0, DONE_ALL = 1, NOTHING = 2, WORKING = 3;

    /** a house that is going up */
    private record Work(ServerLevel level, Realm realm, Site.Half half, ArrayDeque<Map.Entry<BlockPos, BlockState>> left) {
    }

    private static final ArrayDeque<Work> WORKS = new ArrayDeque<>();
    /** places whose drawing somebody is looking at, so that nobody asks twice */
    private static final Set<BlockPos> ASKED = ConcurrentHashMap.newKeySet();

    Growth() {
    }

    private Growth(List<Entry> all) {
        for (Entry e : all) this.known.put(e.realm.centre(), e);
    }

    private static Growth of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Set<BlockPos> done = ConcurrentHashMap.newKeySet();
        for (Entry e : of(level).known.values()) if (e.state == DONE_ALL || e.state == WORKING) done.add(e.realm.centre());
        DONE.put(level.dimension(), done);
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        DONE.clear();
        WORKS.clear();
        ASKED.clear();
    }

    /** whether a place is drawn with its houses finished; may be asked by any thread */
    static boolean done(ResourceKey<Level> world, BlockPos centre) {
        Set<BlockPos> done = DONE.get(world);
        return done != null && done.contains(centre);
    }

    /** Whether a place still has something half built, and nobody has decided yet that it will be finished. False as long as its map is not at hand. */
    public static boolean pending(ServerLevel level, Realm realm) {
        Guide guide = Guides.known(realm);
        return guide != null && guide.halves > 0 && !of(level).known.containsKey(realm.centre());
    }

    /**
     * Finishes the building sites of a place that prospers, as soon as somebody is there to see it. What players have changed stays as
     * it is. May be called again and again.
     *
     * @return whether this is news; nobody has to know yet whether there is a building site at all
     */
    public static boolean prosper(ServerLevel level, Realm realm) {
        Growth growth = of(level);
        if (!Places.fresh(realm.seed()) || growth.known.containsKey(realm.centre())) return false;
        growth.known.put(realm.centre(), new Entry(realm, WANTED));
        growth.setDirty();
        return true;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) dragonrealms.Safely.run("Building sites", () -> tick(level));
    }

    private static void tick(ServerLevel level) {
        if (level.getGameTime() % 100 == 37) for (Entry e : List.copyOf(of(level).known.values())) if ((e.state == WANTED || e.state == WORKING) && !ASKED.contains(e.realm.centre()) && level.players().stream().anyMatch(p -> p.blockPosition().closerThan(e.realm.centre(), e.realm.kind().radius))) begin(level, e.realm);
        Work work = WORKS.peek();
        if (work == null || work.level != level) return;
        if (!work.left.isEmpty() && !level.isLoaded(work.left.peek().getKey())) {
            // nobody is there any more: the others first
            WORKS.add(WORKS.poll());
            return;
        }
        for (int i = 0; i < PACE && !work.left.isEmpty(); i++) put(work, work.left.poll(), level.getGameTime() % 6 == 0 && i == 0);
        if (!work.left.isEmpty()) return;
        WORKS.poll();
        moveIn(work);
    }

    /** its drawing is made on another thread, and then the houses go up one after another */
    private static void begin(ServerLevel level, Realm realm) {
        ASKED.add(realm.centre());
        var source = level.getChunkSource();
        Land.Ground draft = Guides.Drafts.of(level).ground(realm.centre()), ground = draft != null ? draft : new Relief(source.getGenerator(), source.randomState(), level);
        int sea = draft != null ? level.getSeaLevel() : source.getGenerator().getSeaLevel();
        Guides.later(() -> {
            Site site = Sites.get(level, realm, sea, ground, false);
            level.getServer().execute(() -> {
                if (site.halves.isEmpty()) {
                    of(level).known.put(realm.centre(), new Entry(realm, NOTHING));
                    of(level).setDirty();
                    return;
                }
                boolean all = true;
                for (Site.Half half : site.halves) all &= queue(level, realm, site, half);
                if (!all) {
                    // somebody stands in the way, or a piece of it is not loaded: later
                    ASKED.remove(realm.centre());
                    WORKS.removeIf(w -> w.realm.equals(realm));
                    return;
                }
                Growth growth = of(level);
                growth.known.put(realm.centre(), new Entry(realm, WORKING));
                growth.setDirty();
                DONE.computeIfAbsent(level.dimension(), _ -> ConcurrentHashMap.newKeySet()).add(realm.centre());
                Guides.forget(realm);
                LoggerFactory.getLogger("Dragon Realms").info("{} finishes {} houses at {}", realm.name(), site.halves.size(), site.halves.stream().map(h -> site.building(h.lot()).door).filter(java.util.Objects::nonNull).map(d -> d.offset(realm.centre()).toShortString()).toList());
            });
        });
    }

    /** @return false if it has to wait */
    private static boolean queue(ServerLevel level, Realm realm, Site site, Site.Half half) {
        BlockPos c = realm.centre();
        int seen = 0, other = 0;
        List<Map.Entry<BlockPos, BlockState>> todo = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> e : half.whole().entrySet()) {
            BlockPos p = e.getKey(), at = p.offset(c);
            if (!level.isLoaded(at)) return false;
            BlockState now = site.plan.get(p.getX(), p.getY(), p.getZ()), there = level.getBlockState(at);
            // it was finished before the game was closed
            if (there.is(e.getValue().getBlock()) && !there.isAir()) {
                seen++;
                continue;
            }
            boolean same = now == null || now.isAir() ? there.isAir() || there.canBeReplaced() && there.getFluidState().isEmpty() : there.is(now.getBlock());
            seen++;
            if (!same) other++;
            else if (now == null || !now.equals(e.getValue())) todo.add(Map.entry(at, e.getValue()));
        }
        // somebody has made something of their own out of it: it is theirs
        if (other * 25 > seen) return true;
        net.minecraft.world.phys.AABB box = null;
        for (Map.Entry<BlockPos, BlockState> e : todo) box = box == null ? new net.minecraft.world.phys.AABB(e.getKey()) : box.minmax(new net.minecraft.world.phys.AABB(e.getKey()));
        if (box != null) {
            net.minecraft.world.phys.AABB near = box.inflate(0.5);
            if (level.players().stream().anyMatch(p -> p.getBoundingBox().intersects(near))) return false;
        }
        if (box != null) for (var animal : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box)) {
            BlockPos door = site.building(half.lot()).door;
            if (door != null) animal.teleportTo(door.getX() + c.getX() + 0.5, door.getY() + c.getY(), door.getZ() + c.getZ() + 0.5);
        }
        // from the ground up; what hangs on something comes after it
        todo.sort(Comparator.comparingInt((Map.Entry<BlockPos, BlockState> e) -> e.getValue().isAir() ? -999 : e.getKey().getY() * 2 + (e.getValue().isSolidRender() ? 0 : 9)));
        WORKS.add(new Work(level, realm, half, new ArrayDeque<>(todo)));
        return true;
    }

    private static void put(Work work, Map.Entry<BlockPos, BlockState> e, boolean loud) {
        BlockPos at = e.getKey();
        BlockState s = e.getValue();
        work.level.setBlock(at, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE);
        String loot = work.half.loot().get(at.subtract(work.realm.centre()));
        if (s.hasBlockEntity() && work.level.getBlockEntity(at) instanceof BlockEntity entity && entity instanceof Container) {
            entity.setData(Builds.OWNED, true);
            if (entity instanceof RandomizableContainer) RandomizableContainer.setBlockEntityLootTable(work.level, work.level.getRandom(), at, ResourceKey.create(Registries.LOOT_TABLE, DragonRealms.id("chests/" + (loot == null ? "house_junk" : loot))));
        }
        if (loud && !s.isAir()) work.level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK, at, Block.getId(s));
    }

    /** fences and panes look at what stands beside them, and new neighbours come */
    private static void moveIn(Work work) {
        BlockPos c = work.realm.centre();
        for (Map.Entry<BlockPos, BlockState> e : work.half.whole().entrySet()) {
            BlockPos at = e.getKey().offset(c);
            BlockState s = work.level.getBlockState(at);
            if (!(s.getBlock() instanceof net.minecraft.world.level.block.CrossCollisionBlock) && !(s.getBlock() instanceof net.minecraft.world.level.block.WallBlock) && !(s.getBlock() instanceof net.minecraft.world.level.block.StairBlock)) continue;
            BlockState now = Block.updateFromNeighbourShapes(s, work.level, at);
            if (now != s && !now.isAir()) work.level.setBlock(at, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        for (Plan.Spot spot : work.half.people()) {
            BlockPos at = spot.at().offset(c);
            if (!work.level.isLoaded(at) || !work.level.getBlockState(at).isAir() && !work.level.getBlockState(at).canBeReplaced()) continue;
            work.level.setBlock(at, Content.SPOT.get().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (work.level.getBlockEntity(at) instanceof SpotBlockEntity entity) entity.settle(work.realm, spot.job(), spot.race(), spot.home().offset(c));
        }
        Guides.forget(work.realm);
        if (WORKS.stream().anyMatch(w -> w.realm.equals(work.realm))) return;
        Growth growth = of(work.level);
        growth.known.put(work.realm.centre(), new Entry(work.realm, DONE_ALL));
        growth.setDirty();
        for (var player : work.level.players()) if (work.realm.contains(player.position())) player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.dragon_realms.grows", work.realm.name()));
    }
}
