package dragonrealms.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** What has been seen of one world by anybody who plays in it, and what has been found there. All of them draw on the same map. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Survey extends SavedData {
    /** Something worth a sign: which structure, and its middle. */
    public record Sight(String what, BlockPos at) {
        static final Codec<Sight> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("what").forGetter(Sight::what), BlockPos.CODEC.fieldOf("at").forGetter(Sight::at)).apply(i, Sight::new));
    }

    /** A portal that burns. @param to where one has come out of it, if anybody has gone through @param kind empty for those of the Nether, or what {@link Doors} says */
    public record Gate(BlockPos at, java.util.Optional<BlockPos> to, String kind) {
        static final Codec<Gate> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("at").forGetter(Gate::at), BlockPos.CODEC.optionalFieldOf("to").forGetter(Gate::to), Codec.STRING.optionalFieldOf("kind", "").forGetter(Gate::kind)).apply(i, Gate::new));
    }

    /** Portals of other mods. */
    public interface Doors {
        /** its name in the texts of the map: gate.&lt;kind&gt;.down and .up */
        String kind();

        /** All that are open around a place of this world, wherever that is. */
        List<BlockPos> near(ServerLevel level, BlockPos at, int far);
    }

    /** Put here by mods that have portals of their own, when the game starts. */
    public static final List<Doors> DOORS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private record Part(int x, int z, List<Long> seen) {
        static final Codec<Part> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("x").forGetter(Part::x), Codec.INT.fieldOf("z").forGetter(Part::z), Codec.LONG.listOf().fieldOf("seen").forGetter(Part::seen)).apply(i, Part::new));
    }

    private static final Codec<Survey> CODEC = RecordCodecBuilder.create(i -> i.group(Part.CODEC.listOf().optionalFieldOf("parts", List.of()).forGetter(Survey::parts), Sight.CODEC.listOf().optionalFieldOf("sights", List.of()).forGetter(s -> s.sights),
            Gate.CODEC.listOf().optionalFieldOf("gates", List.of()).forGetter(s -> s.gates), Codec.BOOL.optionalFieldOf("filled", false).forGetter(s -> s.filled)).apply(i, Survey::new));
    private static final SavedDataType<Survey> TYPE = new SavedDataType<>(DragonRealms.id("survey"), Survey::new, CODEC, null);

    /** how far one sees, in chunks */
    private static final int SIGHT = 8, SIGHT_BELOW = 5;
    /** what is too common or too small for a sign */
    private static final Set<String> COMMON = Set.of("minecraft:mineshaft", "minecraft:mineshaft_mesa", "minecraft:ruined_portal", "minecraft:ruined_portal_desert", "minecraft:ruined_portal_jungle", "minecraft:ruined_portal_swamp", "minecraft:ruined_portal_mountain",
            "minecraft:ruined_portal_ocean", "minecraft:ruined_portal_nether", "minecraft:shipwreck", "minecraft:shipwreck_beached", "minecraft:ocean_ruin_cold", "minecraft:ocean_ruin_warm", "minecraft:buried_treasure", "minecraft:nether_fossil", "minecraft:trail_ruins",
            "dragon_aether:ruined_portal", "dragon_aether:ruined_portal_desert", "dragon_aether:ruined_portal_jungle", "dragon_aether:ruined_portal_swamp", "dragon_aether:ruined_portal_mountain", "dragon_aether:ruined_portal_ocean", "dragon_aether:ruined_portal_aether");
    private static final int MOST = 400;

    private final Map<Long, long[]> seen = new HashMap<>();
    private final List<Sight> sights = new ArrayList<>();
    private final List<Gate> gates = new ArrayList<>();
    /** whether what had been explored before there were maps has been put in */
    private boolean filled;

    // what follows is worked out again every time

    /** how often each part has changed, and anything at all */
    private final Map<Long, Integer> editions = new HashMap<>();
    private int edition = 1;
    private final Map<Long, byte[]> lands = new java.util.concurrent.ConcurrentHashMap<>();
    @Nullable
    private Surveyor surveyor;

    private static final ExecutorService HAND = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Dragon Realms surveyor");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    /** where each player was a moment ago: which world and where. That is how one knows through which portal somebody has gone */
    private static final Map<UUID, Map.Entry<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>, BlockPos>> LAST = new HashMap<>();

    private Survey() {
    }

    private Survey(List<Part> parts, List<Sight> sights, List<Gate> gates, boolean filled) {
        for (Part p : parts) {
            long[] bits = new long[16];
            for (int i = 0; i < Math.min(16, p.seen.size()); i++) bits[i] = p.seen.get(i);
            this.seen.put(ChunkPos.pack(p.x, p.z), bits);
        }
        this.sights.addAll(sights);
        this.gates.addAll(gates);
        this.filled = filled;
    }

    private List<Part> parts() {
        return this.seen.entrySet().stream().map(e -> new Part(ChunkPos.getX(e.getKey()), ChunkPos.getZ(e.getKey()), Arrays.stream(e.getValue()).boxed().toList())).toList();
    }

    public static Survey of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    int edition() {
        return this.edition;
    }

    List<Sight> sights() {
        return this.sights;
    }

    List<Gate> gates() {
        return this.gates;
    }

    Collection<Long> regions() {
        return this.seen.keySet();
    }

    int edition(long region) {
        return this.editions.getOrDefault(region, 0);
    }

    long @Nullable [] seen(long region) {
        return this.seen.get(region);
    }

    /** Whether nothing at all is known. */
    boolean blank() {
        return this.seen.isEmpty();
    }

    private void change() {
        this.edition++;
        this.setDirty();
    }

    /** Gives the land of a part to somebody: at once, or as soon as it has been worked out. Always in the thread of the server. */
    void land(ServerLevel level, long region, Consumer<byte[]> then) {
        byte[] known = this.lands.get(region);
        if (known != null) {
            then.accept(known);
            return;
        }
        HAND.execute(() -> {
            try {
                byte[] land = this.lands.get(region);
                if (land == null) {
                    if (this.surveyor == null) this.surveyor = new Surveyor(level);
                    land = this.surveyor.sheet(ChunkPos.getX(region), ChunkPos.getZ(region));
                    this.lands.put(region, land);
                }
                byte[] done = land;
                level.getServer().execute(() -> then.accept(done));
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("Dragon Realms").error("A sheet of the map could not be drawn", e);
            }
        });
    }

    // ---- looking around

    private boolean see(int cx, int cz) {
        long region = ChunkPos.pack(cx >> 5, cz >> 5);
        long[] bits = this.seen.computeIfAbsent(region, _ -> new long[16]);
        int bit = (cx & 31) * 32 + (cz & 31);
        if ((bits[bit >> 6] >>> (bit & 63) & 1) != 0) return false;
        bits[bit >> 6] |= 1L << (bit & 63);
        this.editions.merge(region, 1, Integer::sum);
        return true;
    }

    private void look(ServerLevel level, ServerPlayer player) {
        int r = level.dimensionType().hasCeiling() ? SIGHT_BELOW : SIGHT, x = player.blockPosition().getX() >> 4, z = player.blockPosition().getZ() >> 4;
        boolean news = false;
        // the middle of a ceiling of rock shows nothing of the land above, but one knows that one has been there
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) if (i * i + j * j <= r * r + r) news |= this.see(x + i, z + j);
        if (news) this.change();
    }

    private void find(ServerLevel level, ServerPlayer player) {
        BlockPos at = player.blockPosition();
        if (!level.isLoaded(at) || this.sights.size() >= MOST) return;
        var manager = level.structureManager();
        var names = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        manager.getAllStructuresAt(at).forEach((structure, references) -> {
            Identifier id = names.getKey(structure);
            if (id == null || COMMON.contains(id.toString()) || settled(id)) return;
            manager.fillStartsForStructure(structure, references, start -> {
                BoundingBox box = start.getBoundingBox();
                // what is below the ground is only found by those who are in it
                int rim = box.minY() > at.getY() - 24 ? 10 : 0;
                if (!box.inflatedBy(rim).isInside(at)) return;
                Sight sight = new Sight(id.toString(), box.getCenter());
                if (this.sights.stream().anyMatch(s -> s.what.equals(sight.what) && s.at.distSqr(sight.at) < 40 * 40)) return;
                this.sights.add(sight);
                this.change();
            });
        });
    }

    /** Places where people live have signs of their own. */
    private static boolean settled(Identifier id) {
        String p = id.getPath();
        return id.getNamespace().equals(DragonRealms.ID) && (p.startsWith("hamlet") || p.startsWith("big_hamlet") || p.startsWith("town") || p.startsWith("city") || p.startsWith("kingdom") || p.startsWith("toll_bridge"));
    }

    /** Portals that burn close by, whoever has lit them, and those that burn no more. */
    private void portals(ServerLevel level, ServerPlayer player) {
        BlockPos at = player.blockPosition();
        List<BlockPos> lit = level.getPoiManager().getInRange(t -> t.is(PoiTypes.NETHER_PORTAL), at, 56, PoiManager.Occupancy.ANY).map(p -> p.getPos()).sorted(java.util.Comparator.comparingInt(BlockPos::getY)).toList();
        boolean news = false;
        for (BlockPos p : lit) {
            if (this.gates.stream().anyMatch(g -> near(g.at, p))) continue;
            this.gates.add(new Gate(p, java.util.Optional.empty(), ""));
            news = true;
        }
        for (Doors doors : DOORS) {
            List<BlockPos> open = doors.near(level, at, 56);
            for (BlockPos p : open) if (this.gates.stream().noneMatch(g -> g.kind.equals(doors.kind()) && near(g.at, p))) {
                this.gates.add(new Gate(p, java.util.Optional.empty(), doors.kind()));
                news = true;
            }
            news |= this.gates.removeIf(g -> g.kind.equals(doors.kind()) && g.at.closerThan(at, 40) && open.stream().noneMatch(p -> near(g.at, p)));
        }
        news |= this.gates.removeIf(g -> g.kind.isEmpty() && g.at.closerThan(at, 40) && level.isLoaded(g.at) && lit.stream().noneMatch(p -> near(g.at, p)));
        if (news) this.change();
    }

    private static boolean near(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) <= 22 && Math.abs(a.getZ() - b.getZ()) <= 22 && Math.abs(a.getY() - b.getY()) <= 24 && a.distManhattan(b) <= 26;
    }

    private void through(BlockPos at, BlockPos to) {
        for (int i = 0; i < this.gates.size(); i++) {
            Gate g = this.gates.get(i);
            if (!near(g.at, at) || g.to.isPresent() && g.to.get().closerThan(to, 8)) continue;
            this.gates.set(i, new Gate(g.at, java.util.Optional.of(to.immutable()), g.kind));
            this.change();
            return;
        }
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.players().isEmpty()) return;
        long time = level.getGameTime();
        if (time % 20 != 7) return;
        dragonrealms.Safely.run("map", () -> {
            Survey survey = of(level);
            if (!survey.filled) survey.fill(level);
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() && !player.isCreative()) continue;
                survey.look(level, player);
                if (time % 40 == 7) survey.find(level, player);
                if (time % 100 == 7) survey.portals(level, player);
                LAST.put(player.getUUID(), Map.entry(level.dimension(), player.blockPosition()));
            }
        });
    }

    /** From one world to the other: both portals are known now, and that they belong together. */
    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var before = LAST.remove(player.getUUID());
        ServerLevel now = player.level(), then = player.level().getServer().getLevel(event.getFrom());
        if (then == null) return;
        dragonrealms.Safely.run("map", () -> {
            Survey here = of(now);
            here.portals(now, player);
            if (before == null || !before.getKey().equals(event.getFrom())) return;
            BlockPos to = player.blockPosition();
            if (here.gates.stream().noneMatch(g -> near(g.at, to))) return;
            of(then).through(before.getValue(), to);
            here.through(to, before.getValue());
        });
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        LAST.clear();
    }

    // ---- worlds that are older than their map

    /** What is on the disk has been seen by somebody. The chunks at the rim are only half made: they do not count. */
    private void fill(ServerLevel level) {
        this.filled = true;
        this.setDirty();
        Path folder = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
        HAND.execute(() -> {
            Set<Long> made = new HashSet<>();
            try (var files = Files.isDirectory(folder) ? Files.list(folder) : java.util.stream.Stream.<Path>empty()) {
                for (Path file : files.toList()) {
                    String[] name = file.getFileName().toString().split("\\.");
                    if (name.length != 4 || !name[0].equals("r") || !name[3].equals("mca") || Files.size(file) < 8192) continue;
                    int rx = Integer.parseInt(name[1]), rz = Integer.parseInt(name[2]);
                    ByteBuffer header = ByteBuffer.allocate(4096);
                    try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
                        while (header.hasRemaining() && channel.read(header) >= 0) ;
                    }
                    header.flip();
                    for (int i = 0; i < header.limit() / 4; i++) if (header.getInt(i * 4) != 0) made.add(ChunkPos.pack(rx * 32 + (i & 31), rz * 32 + (i >> 5)));
                }
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("Dragon Realms").warn("What was explored before could not be read", e);
            }
            int rim = level.dimensionType().hasCeiling() ? 9 : 7;
            List<Long> whole = new ArrayList<>();
            for (long c : made) {
                int x = ChunkPos.getX(c), z = ChunkPos.getZ(c);
                boolean in = true;
                for (int i = -1; i <= 1 && in; i++) for (int j = -1; j <= 1 && in; j++) in = made.contains(ChunkPos.pack(x + i * rim, z + j * rim)) && made.contains(ChunkPos.pack(x + i * 3, z + j * 3));
                if (in) whole.add(c);
            }
            level.getServer().execute(() -> {
                boolean news = false;
                for (long c : whole) news |= this.see(ChunkPos.getX(c), ChunkPos.getZ(c));
                if (news) this.change();
            });
        });
    }
}
