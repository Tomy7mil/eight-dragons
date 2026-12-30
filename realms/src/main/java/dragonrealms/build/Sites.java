package dragonrealms.build;

import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.LongAdder;

/** The drawings that chunks nearby are still asking for; several threads build the world, and only one of them draws each place. */
final class Sites {
    /** @param grown whether what was half built has been finished */
    private record Key(ResourceKey<Level> world, BlockPos centre, long seed, boolean grown) {
    }

    /** what is left of a place once drawn: where no tree may grow */
    private record Trace(BlockPos centre, Land land) {
    }

    private static final Map<Key, FutureTask<Site>> DRAWN = new LinkedHashMap<>(8, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, FutureTask<Site>> eldest) {
            return this.size() > 6 && eldest.getValue().isDone();
        }
    };
    private static final Map<Key, Trace> TRACES = new ConcurrentHashMap<>();

    /** how long it takes to draw places and to put them into chunks, for the curious */
    static final LongAdder drawings = new LongAdder(), drawing = new LongAdder(), chunks = new LongAdder(), time = new LongAdder();

    private Sites() {
    }

    static Site get(ServerLevel level, Realm realm, int sea, Land.Ground ground) {
        return get(level, realm, sea, ground, Growth.done(level.dimension(), realm.centre()));
    }

    static Site get(ServerLevel level, Realm realm, int sea, Land.Ground ground, boolean grown) {
        return get(level, realm.centre(), realm.seed(), grown, () -> Places.draw(realm.kind(), realm.race(), realm.faith(), realm.seed(), sea, ground, realm.centre(), grown));
    }

    /** @param draw is only asked if it is not at hand; for the same centre and seed it has to give the same */
    static Site get(ServerLevel level, BlockPos centre, long seed, java.util.function.Supplier<Site> draw) {
        return get(level, centre, seed, false, draw);
    }

    private static Site get(ServerLevel level, BlockPos centre, long seed, boolean grown, java.util.function.Supplier<Site> draw) {
        Key key = new Key(level.dimension(), centre, seed, grown);
        FutureTask<Site> task;
        boolean mine = false;
        synchronized (DRAWN) {
            task = DRAWN.get(key);
            if (task == null) {
                task = new FutureTask<>(() -> {
                    long time = System.nanoTime();
                    Site site = draw.get();
                    drawings.increment();
                    drawing.add(System.nanoTime() - time);
                    return site;
                });
                DRAWN.put(key, task);
                mine = true;
            }
        }
        if (mine) task.run();
        try {
            Site site = task.get();
            if (TRACES.size() > 64) TRACES.clear();
            TRACES.putIfAbsent(key, new Trace(centre, site.land));
            return site;
        } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
            throw new IllegalStateException("Could not draw what stands at " + centre, e);
        }
    }

    /** Whether something big of the wild, like a tree, would stand in the way here. */
    static boolean forbids(Level level, BlockPos at) {
        for (Map.Entry<Key, Trace> entry : TRACES.entrySet()) {
            if (entry.getKey().world != level.dimension()) continue;
            Trace t = entry.getValue();
            int x = at.getX() - t.centre.getX(), z = at.getZ() - t.centre.getZ();
            if (Math.abs(x) <= t.land.radius && Math.abs(z) <= t.land.radius && t.land.near(x, z) < Land.WILD) return true;
        }
        return false;
    }

    static void forget() {
        synchronized (DRAWN) {
            DRAWN.clear();
        }
        TRACES.clear();
    }
}
