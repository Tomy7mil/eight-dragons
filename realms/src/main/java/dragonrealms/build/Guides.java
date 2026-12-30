package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The guides of the places that somebody is asking for. They are drawn again on a thread of their own; nobody waits for them. */
final class Guides {
    private record Key(BlockPos centre, long seed) {
    }

    private static final class Entry {
        @Nullable
        volatile Guide guide;
        /** what stands in the world is this drawing: yes, no, or nobody has been able to look yet */
        @Nullable
        volatile Boolean true_;
    }

    private static final Map<Key, Entry> KNOWN = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Entry> eldest) {
            return this.size() > 40;
        }
    };
    private static final ExecutorService HAND = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Dragon Realms cartographer");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });

    private Guides() {
    }

    /** something that takes a while and that nobody has to wait for */
    static void later(Runnable work) {
        HAND.execute(() -> {
            try {
                work.run();
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("Dragon Realms").error("The cartographer has failed", e);
            }
        });
    }

    /** The guide of a place, or null: it is being drawn, or the place is not as it would be drawn. */
    @Nullable
    static Guide of(ServerLevel level, Realm realm) {
        Entry entry;
        synchronized (KNOWN) {
            Key key = new Key(realm.centre(), realm.seed());
            entry = KNOWN.get(key);
            if (entry == null) {
                Entry made = entry = new Entry();
                KNOWN.put(key, made);
                var source = level.getChunkSource();
                Land.Ground draft = Drafts.of(level).ground(realm.centre());
                Land.Ground ground = draft != null ? draft : new Relief(source.getGenerator(), source.randomState(), level);
                int sea = draft != null ? level.getSeaLevel() : source.getGenerator().getSeaLevel();
                HAND.execute(() -> {
                    try {
                        made.guide = new Guide(Sites.get(level, realm, sea, ground));
                    } catch (RuntimeException e) {
                        LoggerFactory.getLogger("Dragon Realms").error("Could not draw the guide of {}", realm, e);
                    }
                });
            }
        }
        return Boolean.FALSE.equals(entry.true_) ? null : entry.guide;
    }

    /** The same at once, however long it takes: only while a world is being made. */
    static Guide now(ServerLevel level, Realm realm) {
        var source = level.getChunkSource();
        Guide guide = new Guide(Sites.get(level, realm, source.getGenerator().getSeaLevel(), new Relief(source.getGenerator(), source.randomState(), level)));
        synchronized (KNOWN) {
            KNOWN.computeIfAbsent(new Key(realm.centre(), realm.seed()), _ -> new Entry()).guide = guide;
        }
        return guide;
    }

    /** What is known already, without asking for it. */
    @Nullable
    static Guide known(Realm realm) {
        Entry entry;
        synchronized (KNOWN) {
            entry = KNOWN.get(new Key(realm.centre(), realm.seed()));
        }
        return entry == null || Boolean.FALSE.equals(entry.true_) ? null : entry.guide;
    }

    /** Compares some beds and doors with the world where it is loaded. @return whether this place is known to be as it is drawn */
    static boolean proven(ServerLevel level, Realm realm) {
        Entry entry;
        synchronized (KNOWN) {
            entry = KNOWN.get(new Key(realm.centre(), realm.seed()));
        }
        if (entry == null || entry.guide == null) return false;
        if (entry.true_ != null) return entry.true_;
        int seen = 0, same = 0;
        for (Guide.Proof proof : entry.guide.proofs) {
            BlockPos at = proof.at().offset(realm.centre());
            if (!level.isLoaded(at)) continue;
            seen++;
            if (level.getBlockState(at).getBlock() == proof.state().getBlock()) same++;
            if (seen >= 60) break;
        }
        if (seen < 5) return false;
        entry.true_ = same * 2 >= seen;
        return entry.true_;
    }

    /** something has changed there: it is drawn again when somebody asks */
    static void forget(Realm realm) {
        synchronized (KNOWN) {
            KNOWN.remove(new Key(realm.centre(), realm.seed()));
        }
    }

    static void forget() {
        synchronized (KNOWN) {
            KNOWN.clear();
        }
    }

    /** The ground on which places were built by command: they were not drawn on the hills of the generator, but on what was there. */
    static final class Drafts extends SavedData {
        private record Draft(BlockPos centre, List<Integer> heights) {
            static final Codec<Draft> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("centre").forGetter(Draft::centre), Codec.INT.listOf().fieldOf("heights").forGetter(Draft::heights)).apply(i, Draft::new));
        }

        private static final Codec<Drafts> CODEC = Draft.CODEC.listOf().xmap(Drafts::new, d -> List.copyOf(d.drafts.values()));
        private static final SavedDataType<Drafts> TYPE = new SavedDataType<>(DragonRealms.id("drafts"), Drafts::new, CODEC, null);
        private final Map<BlockPos, Draft> drafts = new HashMap<>();

        Drafts() {
        }

        private Drafts(List<Draft> drafts) {
            for (Draft draft : drafts) this.drafts.put(draft.centre, draft);
        }

        static Drafts of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(TYPE);
        }

        /** the ground as it was, or null if this place came with the world */
        Land.@Nullable Ground ground(BlockPos centre) {
            Draft draft = this.drafts.get(centre);
            if (draft == null) return null;
            int[] heights = draft.heights.stream().mapToInt(Integer::intValue).toArray();
            return new Land.Ground() {
                @Override
                public int at(int x, int z) {
                    return centre.getY();
                }

                @Override
                public int[] grid(int x0, int z0, int n, int step) {
                    return n * n == heights.length ? heights.clone() : Land.Ground.super.grid(x0, z0, n, step);
                }
            };
        }

        /** the same ground, but what is asked of it for the drawing is kept */
        Land.Ground keep(BlockPos centre, Land.Ground ground) {
            return new Land.Ground() {
                @Override
                public int at(int x, int z) {
                    return ground.at(x, z);
                }

                @Override
                public int[] grid(int x0, int z0, int n, int step) {
                    int[] heights = ground.grid(x0, z0, n, step);
                    Drafts.this.drafts.put(centre, new Draft(centre, java.util.Arrays.stream(heights).boxed().toList()));
                    Drafts.this.setDirty();
                    return heights;
                }
            };
        }
    }
}
