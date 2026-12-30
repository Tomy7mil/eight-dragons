package dragonheroes.tale;

import dragonheroes.Chronicle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Where a mission leads to. "cast": to whoever has to be spoken with. "realm" and "realm:thing": to the closest place with people. "place:a|b" and "fresh:a|b", with * for
 * anything: to a structure, the second one only to those that this player has not conquered yet. The world is asked in other threads, one spot after the other, so the
 * server never waits; and it is asked for what really is there, also in land that was made before these mods came.
 */
public final class Finder {
    /** blocks that it looks far, and how many spots at most */
    private static final int REACH = 14600, TRIES = 240;
    /** the count that says that this player does not want to be led */
    private static final String OFF = "nolead";

    /** @param cell of the structure: its chunk */
    private record Try(ChunkPos cell, List<Holder<Structure>> structures, double far) {
    }

    /** What is being looked for, for one player. */
    private static final class Search {
        final String mission;
        /** spots that this player does not want */
        final Set<Long> not;
        Aim aim;
        /** where the player was when it began */
        BlockPos from = BlockPos.ZERO;
        @Nullable
        ChunkPos found;
        boolean busy, over;

        Search(String mission, Set<Long> not) {
            this.mission = mission;
            this.not = not;
            this.aim = new Aim(mission, Aim.LOOKING, BlockPos.ZERO, "", "");
        }
    }

    private static final Map<UUID, Search> SEARCHES = new HashMap<>();
    private static final Map<UUID, Aim> SENT = new HashMap<>();

    private Finder() {
    }

    /** Whether the name of a structure is one of those. */
    static boolean fits(String patterns, String id) {
        for (String p : patterns.split("\\|")) {
            int star = p.indexOf('*');
            if (star < 0 ? id.equals(p) : id.length() >= p.length() - 1 && id.startsWith(p.substring(0, star)) && id.endsWith(p.substring(star + 1))) return true;
        }
        return false;
    }

    static void forget(UUID player) {
        SEARCHES.remove(player);
        SENT.remove(player);
    }

    static void clear() {
        SEARCHES.clear();
        SENT.clear();
    }

    /** There is something else to do. */
    static void renew(ServerPlayer player) {
        SEARCHES.remove(player.getUUID());
    }

    /** On and off. */
    static void lead(ServerPlayer player) {
        Tale tale = Tale.of(player);
        player.setData(dragonheroes.Content.TALE, tale.count(OFF, 1 - tale.count(OFF)));
        renew(player);
        tick(player);
    }

    public static boolean leads(Tale tale) {
        return tale.count(OFF) == 0;
    }

    /** Not that one: the next. */
    static void other(ServerPlayer player) {
        Search old = SEARCHES.get(player.getUUID());
        Set<Long> not = old == null ? new HashSet<>() : old.not;
        if (old != null) {
            old.over = true;
            if (old.found != null) not.add(old.found.pack());
        }
        Story.Mission now = Story.now(Tale.of(player));
        if (now == null) return;
        // whoever asks for another place wants to be led
        if (!leads(Tale.of(player))) player.setData(dragonheroes.Content.TALE, Tale.of(player).count(OFF, 0));
        SEARCHES.put(player.getUUID(), new Search(now.id(), not));
        tick(player);
    }

    /** Once a second. */
    static void tick(ServerPlayer player) {
        Tale tale = Tale.of(player);
        Story.Mission now = Story.now(tale);
        if (now == null) {
            send(player, Aim.NOTHING);
            return;
        }
        String guide = now.guide();
        Story.Scene scene = Story.scene(now.scene());
        // whoever has lost the egg can ask for another one
        if (now.id().equals("hatch") && Tales.again(player, "egg")) scene = Story.scene("egg");
        Cast cast = Tales.cast;
        // somebody of the story comes also to those who do not want an arrow
        if (scene != null) {
            Cast.Spot spot = cast == null ? Cast.Spot.NOWHERE : cast.call(player, scene);
            send(player, leads(tale) ? of(now.id(), spot, player) : new Aim(now.id(), Aim.OFF, BlockPos.ZERO, "", ""));
            return;
        }
        if (guide.isEmpty() || !leads(tale)) {
            send(player, new Aim(now.id(), guide.isEmpty() ? Aim.NONE : Aim.OFF, BlockPos.ZERO, "", ""));
            return;
        }
        if (guide.startsWith("realm")) {
            send(player, of(now.id(), cast == null ? Cast.Spot.NOWHERE : cast.realm(player, guide.length() > 6 ? guide.substring(6) : ""), player));
            return;
        }
        Search search = SEARCHES.get(player.getUUID());
        if (search == null || !search.mission.equals(now.id())) SEARCHES.put(player.getUUID(), search = new Search(now.id(), new HashSet<>()));
        // from far away the world looks different
        boolean moved = search.from != BlockPos.ZERO && !search.from.closerThan(player.blockPosition(), 1500);
        if (!search.busy && (search.from == BlockPos.ZERO || moved && search.aim.state() != Aim.FOUND || !search.aim.place().equals(world(player.level())) && search.aim.state() != Aim.LOOKING)) begin(player, search, guide);
        send(player, search.aim);
    }

    private static Aim of(String mission, Cast.Spot spot, ServerPlayer player) {
        return new Aim(mission, spot.state(), spot.at() == null ? BlockPos.ZERO : spot.at(), world(player.level()), spot.name());
    }

    private static void send(ServerPlayer player, Aim aim) {
        if (aim.equals(SENT.put(player.getUUID(), aim))) return;
        PacketDistributor.sendToPlayer(player, aim);
    }

    static String world(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    // ---- structures

    private static void begin(ServerPlayer player, Search search, String guide) {
        ServerLevel level = player.level();
        search.busy = true;
        search.from = player.blockPosition();
        search.aim = new Aim(search.mission, Aim.LOOKING, BlockPos.ZERO, world(level), "");
        boolean fresh = guide.startsWith("fresh:");
        String patterns = guide.substring(6);
        List<String> known = Chronicle.of(player).known(), seen = Tale.of(player).seen();
        // no dungeon that has been conquered, and no old house that has been seen
        java.util.function.Predicate<Identifier> wanted = id -> fits(patterns, id.toString()) && !(fresh && known.contains("dungeon." + id.getPath())) && !seen.contains(id.toString());
        if (sets(level, wanted).isEmpty()) {
            for (ServerLevel other : level.getServer().getAllLevels()) if (other != level && !sets(other, wanted).isEmpty()) {
                search.aim = new Aim(search.mission, Aim.ELSEWHERE, BlockPos.ZERO, world(level), other.dimension().identifier().getPath());
                search.busy = false;
                return;
            }
            search.aim = new Aim(search.mission, Aim.NOWHERE, BlockPos.ZERO, world(level), "");
            search.busy = false;
            return;
        }
        BlockPos from = player.blockPosition();
        MinecraftServer server = level.getServer();
        CompletableFuture.supplyAsync(() -> tries(level, from, wanted, search.not), Util.backgroundExecutor()).whenCompleteAsync((tries, wrong) -> {
            if (wrong != null) LoggerFactory.getLogger("Dragon Heroes").warn("The way of the story could not be found", wrong);
            next(level, search, tries == null ? List.of() : tries, 0);
        }, server);
    }

    /** The kinds of spots in which one of these may stand. */
    private static List<StructureSet> sets(ServerLevel level, java.util.function.Predicate<Identifier> wanted) {
        List<StructureSet> all = new ArrayList<>();
        for (Holder<StructureSet> set : level.getChunkSource().getGeneratorState().possibleStructureSets())
            if (set.value().placement() instanceof RandomSpreadStructurePlacement && set.value().structures().stream().anyMatch(e -> e.structure().unwrapKey().filter(k -> wanted.test(k.identifier())).isPresent())) all.add(set.value());
        return all;
    }

    /** All spots around where the land would let one of them stand, the closest first. In any thread. */
    private static List<Try> tries(ServerLevel level, BlockPos from, java.util.function.Predicate<Identifier> wanted, Set<Long> not) {
        var state = level.getChunkSource().getGeneratorState();
        var biomes = level.getChunkSource().getGenerator().getBiomeSource().createCachingResolver(state.randomState());
        List<Try> all = new ArrayList<>();
        for (StructureSet set : sets(level, wanted)) {
            RandomSpreadStructurePlacement spread = (RandomSpreadStructurePlacement) set.placement();
            List<Holder<Structure>> fit = set.structures().stream().map(StructureSet.StructureSelectionEntry::structure).filter(s -> s.unwrapKey().filter(k -> wanted.test(k.identifier())).isPresent()).toList();
            int cells = Math.min(24, REACH / 16 / spread.spacing() + 1);
            for (int x = -cells; x <= cells; x++) for (int z = -cells; z <= cells; z++) {
                ChunkPos chunk = spread.getPotentialStructureChunk(state.getLevelSeed(), (from.getX() >> 4) + x * spread.spacing(), (from.getZ() >> 4) + z * spread.spacing());
                double far = Math.hypot(chunk.getMiddleBlockX() - from.getX(), chunk.getMiddleBlockZ() - from.getZ());
                if (far > REACH || not.contains(chunk.pack())) continue;
                List<Holder<Biome>> land = new ArrayList<>();
                for (int y : level.getMinY() < -32 ? new int[]{70, 130, 30, -40} : new int[]{70, 130, 30}) land.add(biomes.getNoiseBiome(QuartPos.fromBlock(chunk.getMiddleBlockX()), QuartPos.fromBlock(y), QuartPos.fromBlock(chunk.getMiddleBlockZ())));
                if (fit.stream().noneMatch(s -> land.stream().anyMatch(s.value().biomes()::contains))) continue;
                int others = others(set, fit, state.getLevelSeed(), chunk, land);
                if (others < 3) all.add(new Try(chunk, fit, far + others * 2500));
            }
        }
        all.sort(Comparator.comparingDouble(Try::far));
        return all.size() > TRIES ? List.copyOf(all.subList(0, TRIES)) : all;
    }

    /** How many others, in the order in which the generator asks them, would rather stand there than one of these. */
    private static int others(StructureSet set, List<Holder<Structure>> fit, long seed, ChunkPos chunk, List<Holder<Biome>> land) {
        List<StructureSet.StructureSelectionEntry> options = new ArrayList<>(set.structures());
        if (options.size() == 1) return 0;
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
        random.setLargeFeatureSeed(seed, chunk.x(), chunk.z());
        int total = options.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum(), others = 0;
        while (!options.isEmpty()) {
            int choice = random.nextInt(total), i = 0;
            while ((choice -= options.get(i).weight()) >= 0) i++;
            StructureSet.StructureSelectionEntry one = options.remove(i);
            total -= one.weight();
            if (land.stream().noneMatch(one.structure().value().biomes()::contains)) continue;
            if (fit.contains(one.structure())) return others;
            others++;
        }
        return 99;
    }

    /** Asks the world about one spot, and goes on with the next one if there is nothing. The answer comes when it comes. */
    private static void next(ServerLevel level, Search search, List<Try> tries, int i) {
        MinecraftServer server = level.getServer();
        if (search.over || !server.isRunning()) return;
        if (i >= tries.size()) {
            search.aim = new Aim(search.mission, Aim.NOWHERE, BlockPos.ZERO, world(level), "");
            search.busy = false;
            return;
        }
        Try t = tries.get(i);
        // held until it has been worked out: what the question itself holds is gone after one tick
        level.getChunkSource().addTicket(new Ticket(TicketType.PLAYER_SPAWN, ChunkLevel.byStatus(ChunkStatus.STRUCTURE_STARTS)), t.cell);
        // from the thread of the server it would be waited for
        CompletableFuture.supplyAsync(() -> level.getChunkSource().getChunkFuture(t.cell.x(), t.cell.z(), ChunkStatus.STRUCTURE_STARTS, true), Util.backgroundExecutor()).thenCompose(f -> f).whenCompleteAsync((result, wrong) -> {
            var chunk = result == null ? null : result.orElse(null);
            if (chunk != null) for (Holder<Structure> s : t.structures) {
                var start = chunk.getStartForStructure(s.value());
                if (start == null || start.getPieces().isEmpty()) continue;
                BlockPos at = start.getBoundingBox().getCenter();
                search.found = t.cell;
                search.aim = new Aim(search.mission, Aim.FOUND, at, world(level), s.unwrapKey().map(k -> k.identifier().toLanguageKey("structure")).orElse(""));
                search.busy = false;
                return;
            }
            next(level, search, tries, i + 1);
        }, server);
    }

    static String look(ServerPlayer player) {
        return String.valueOf(SENT.get(player.getUUID()));
    }
}
