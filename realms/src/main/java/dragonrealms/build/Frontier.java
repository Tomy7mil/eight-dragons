package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where a world that has been lived in ends: nothing great begins on land that has been made already, for it would be cut off at
 * the edge. What has been decided for a kingdom is kept, for its chunks come in the course of many days.
 */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Frontier {
    /** The kingdoms that may stand and those that may not, by the chunk where each was looked for. */
    static final class Decided extends SavedData {
        /** @param edition the version of whose drawings it is made; before 20 nobody wrote it down */
        private record Entry(long chunk, int stands, int edition) {
            static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("chunk").forGetter(Entry::chunk), Codec.INT.fieldOf("stands").forGetter(Entry::stands), Codec.INT.optionalFieldOf("edition", 19).forGetter(Entry::edition)).apply(i, Entry::new));
        }

        private static final Codec<Decided> CODEC = Entry.CODEC.listOf().xmap(Decided::new, c -> c.known.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue(), c.editions.getOrDefault(e.getKey(), 19))).toList());
        static final SavedDataType<Decided> TYPE = new SavedDataType<>(DragonRealms.id("crowns"), Decided::new, CODEC, null);
        final Map<Long, Integer> known = new ConcurrentHashMap<>(), editions = new ConcurrentHashMap<>();

        Decided() {
        }

        private Decided(List<Entry> all) {
            for (Entry e : all) {
                this.known.put(e.chunk, e.stands);
                this.editions.put(e.chunk, e.edition);
            }
        }
    }

    /** @param old the places from before version 19: they may have been made in part only */
    private record Land(ServerLevel level, Path regions, Decided decided, List<Realm> old, Map<Long, Integer> begun) {
    }

    private static final Map<ChunkGenerator, Land> LANDS = new WeakHashMap<>();

    private Frontier() {
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Path regions = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
        synchronized (LANDS) {
            LANDS.put(level.getChunkSource().getGenerator(), new Land(level, regions, level.getDataStorage().computeIfAbsent(Decided.TYPE), Realms.of(level).all().stream().filter(r -> !Places.modern(r.seed())).toList(), new ConcurrentHashMap<>()));
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        synchronized (LANDS) {
            LANDS.remove(level.getChunkSource().getGenerator());
        }
    }

    @Nullable
    private static Land land(ChunkGenerator generator) {
        synchronized (LANDS) {
            return LANDS.get(generator);
        }
    }

    /**
     * Which of the parts of a kingdom that was looked for in this chunk may stand, one bit for each. The first answer holds for
     * ever; without the first part, which is the capital, there is nothing.
     */
    static int crown(ChunkGenerator generator, ChunkPos chunk, List<BoundingBox> boxes, Iterable<ChunkPos> starts) {
        Land land = land(generator);
        if (land == null) return -1;
        Integer known = land.decided.known.get(chunk.pack());
        if (known != null) return known;
        synchronized (land.decided) {
            known = land.decided.known.get(chunk.pack());
            if (known != null) return known;
            int mask = 0;
            for (int i = 0; i < boxes.size(); i++) if ((i == 0 || (mask & 1) != 0) && free(land, boxes.get(i), i == 0 ? starts : List.of())) mask |= 1 << i;
            land.decided.editions.put(chunk.pack(), edition(generator, chunk));
            land.decided.known.put(chunk.pack(), mask);
            land.decided.setDirty();
            return mask;
        }
    }

    /**
     * Of which version the drawings of a kingdom are that is looked for in this chunk: 19 if it was decided or begun before there were
     * others. All of its chunks have to agree, however many days pass between them.
     */
    static int edition(ChunkGenerator generator, ChunkPos chunk) {
        Land land = land(generator);
        if (land == null) return 20;
        Integer known = land.decided.editions.get(chunk.pack());
        if (known != null) return known;
        // the game may have broken down before anybody wrote it down: then what is on the disk says it
        known = land.begun.computeIfAbsent(chunk.pack(), _ -> {
            try {
                for (ChunkPos start : ClusterPlacement.all(chunk)) {
                    ByteBuffer header = headers(land, start.x() >> 5, start.z() >> 5);
                    if (header == null || header.getInt(((start.z() & 31) * 32 + (start.x() & 31)) * 4) == 0) continue;
                    CollectFields fields = new CollectFields(new FieldSelector("structures", CompoundTag.TYPE, "starts"));
                    land.level.getChunkSource().chunkScanner().scanChunk(start, fields).join();
                    if (!(fields.getResult() instanceof CompoundTag tag)) continue;
                    var children = tag.getCompoundOrEmpty("structures").getCompoundOrEmpty("starts").getCompoundOrEmpty(DragonRealms.ID + ":kingdom").getListOrEmpty("Children");
                    for (int i = 0; i < children.size(); i++) {
                        long seed = children.getCompoundOrEmpty(i).getCompoundOrEmpty("realm").getLongOr("seed", 0);
                        if (seed != 0) return Places.fresh(seed) ? 20 : 19;
                    }
                }
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("Dragon Realms").warn("Could not look at what has begun of a kingdom", e);
            }
            return 20;
        });
        return known;
    }

    /** what has been decided about a kingdom, or everything if nobody has come near yet */
    static int verdict(ChunkGenerator generator, ChunkPos chunk) {
        Land land = land(generator);
        Integer known = land == null ? null : land.decided.known.get(chunk.pack());
        return known == null ? -1 : known;
    }

    /** nothing in this box has been made on a day before */
    static boolean free(ChunkGenerator generator, BoundingBox box) {
        Land land = land(generator);
        return land == null || free(land, box, List.of());
    }

    private static boolean free(Land land, BoundingBox box, Iterable<ChunkPos> starts) {
        for (Realm r : land.old) if (PlacePiece.box(r.kind(), r.centre()).intersects(box.minX() - 8, box.minZ() - 8, box.maxX() + 8, box.maxZ() + 8)) return false;
        int x0 = box.minX() >> 4, z0 = box.minZ() >> 4, x1 = box.maxX() >> 4, z1 = box.maxZ() >> 4;
        try {
            // one that has begun goes on, also if the game broke down before it was written here
            int most = 0;
            for (ChunkPos start : starts) most = Math.max(most, state(land, start, headers(land, start.x() >> 5, start.z() >> 5)));
            if (most == BEGUN) return true;
            if (most > 0) return false;
            for (int rx = x0 >> 5; rx <= x1 >> 5; rx++) for (int rz = z0 >> 5; rz <= z1 >> 5; rz++) {
                ByteBuffer header = headers(land, rx, rz);
                if (header == null) continue;
                for (int x = Math.max(x0, rx << 5); x <= Math.min(x1, (rx << 5) + 31); x++) for (int z = Math.max(z0, rz << 5); z <= Math.min(z1, (rz << 5) + 31); z++) if (state(land, new ChunkPos(x, z), header) > 1) return false;
            }
            return true;
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("Dragon Realms").warn("Could not look at the edge of the known world", e);
            return false;
        }
    }

    /** the first page of a region file: where each chunk is, or 0 */
    @Nullable
    private static ByteBuffer headers(Land land, int rx, int rz) throws IOException {
        Path file = land.regions.resolve("r." + rx + "." + rz + ".mca");
        if (!Files.exists(file) || Files.size(file) < 4096) return null;
        ByteBuffer header = ByteBuffer.allocate(4096);
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            while (header.hasRemaining() && channel.read(header) >= 0) {
            }
        }
        return header;
    }

    private static final int BEGUN = 3;

    /** @return 0 if a chunk is not on the disk, 1 if only the beginning of it is, 2 if there is land in it or a place of ours, {@link #BEGUN} if a kingdom is */
    private static int state(Land land, ChunkPos pos, @Nullable ByteBuffer header) {
        if (header == null || header.getInt(((pos.z() & 31) * 32 + (pos.x() & 31)) * 4) == 0) return 0;
        CollectFields fields = new CollectFields(new FieldSelector(StringTag.TYPE, "status"), new FieldSelector("structures", CompoundTag.TYPE, "starts"));
        land.level.getChunkSource().chunkScanner().scanChunk(pos, fields).join();
        if (!(fields.getResult() instanceof CompoundTag tag)) return 2;
        var starts = tag.getCompoundOrEmpty("structures").getCompoundOrEmpty("starts").keySet();
        if (starts.contains(DragonRealms.ID + ":kingdom")) return BEGUN;
        ChunkStatus status = BuiltInRegistries.CHUNK_STATUS.getValue(Identifier.parse(tag.getStringOr("status", "minecraft:full")));
        if (status == ChunkStatus.EMPTY) return 0;
        if (status.getIndex() <= ChunkStatus.BIOMES.getIndex()) {
            for (String key : starts) if (key.startsWith(DragonRealms.ID + ":")) return 2;
            return 1;
        }
        return 2;
    }
}
