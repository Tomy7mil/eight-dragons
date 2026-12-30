package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The kingdoms that there can be, and where they are. Where each of them may stand is said by the tag of biomes with its name. */
public final class Crowns {
    record Crown(String id, Race race, Faith faith) {
    }

    static final List<Crown> ALL = List.of(new Crown("catholic", Race.HUMAN, Faith.CATHOLIC), new Crown("satanic", Race.HUMAN, Faith.SATANIC), new Crown("elf", Race.ELF, Faith.OLD), new Crown("dwarf", Race.DWARF, Faith.OLD), new Crown("orc", Race.ORC, Faith.OLD), new Crown("feline", Race.FELINE, Faith.OLD));

    /** @param capital the closest one, or null if there is none far and wide */
    public record Near(@Nullable Realm capital, List<Realm> villages) {
        private static final Near WAIT = new Near(null, List.of());
    }

    /** regions around the asker where a capital is looked for */
    private static final int REACH = 2;
    private static final Map<Object, Near> KNOWN = new ConcurrentHashMap<>();

    private record Key(Object world, int x, int z) {
    }

    private Crowns() {
    }

    static void forget() {
        KNOWN.clear();
    }

    /** Runs something once all that has been asked until now is answered. */
    public static void after(ServerLevel level, Runnable then) {
        Guides.later(() -> level.getServer().execute(then));
    }

    /**
     * The capital that is closest to a point, also where nobody has been yet. The first question about a region is answered some
     * moments later: until then this is null. It never makes the server wait.
     */
    @Nullable
    public static Near closest(ServerLevel level, BlockPos from) {
        Key key = new Key(level.dimension(), from.getX() >> 9, from.getZ() >> 9);
        Near known = KNOWN.putIfAbsent(key, Near.WAIT);
        if (known == null) {
            Structure.GenerationContext context = context(level, ChunkPos.containing(from));
            Guides.later(() -> KNOWN.put(key, search(context, from)));
        }
        return known == Near.WAIT ? null : known;
    }

    /** what the generator of a world needs to say where something would stand; may be used in any thread */
    static Structure.GenerationContext context(ServerLevel level, ChunkPos chunk) {
        var source = level.getChunkSource();
        Climate.Sampler sampler = source.randomState().createClimateSampler(SamplerContext.builder().enableCaches().build());
        return new Structure.GenerationContext(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), sampler, source.randomState(), level.getServer().getStructureTemplateManager(), source.getGeneratorState().getLevelSeed(), chunk, level, _ -> true);
    }

    private static Near search(Structure.GenerationContext context, BlockPos from) {
        ClusterPlacement cluster = Claims.cluster(context);
        if (cluster == null) return new Near(null, List.of());
        Near best = new Near(null, List.of());
        double least = Double.MAX_VALUE;
        for (int ring = 0; ring <= REACH; ring++) {
            for (int x = -ring; x <= ring; x++) for (int z = -ring; z <= ring; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
                ChunkPos chunk = cluster.getPotentialStructureChunk(context.seed(), (from.getX() >> 4) + x * cluster.spacing(), (from.getZ() >> 4) + z * cluster.spacing());
                double far = Math.hypot(chunk.getMiddleBlockX() - from.getX(), chunk.getMiddleBlockZ() - from.getZ());
                if (far >= least) continue;
                Claims.Court court = Claims.court(context, chunk);
                if (court == null || (PlaceStructure.decide(context, chunk, court) & 1) == 0) continue;
                least = far;
                best = new Near(court.capital(), court.vassals().stream().map(Claims.Vassal::realm).toList());
            }
            if (best.capital != null && least < ring * cluster.spacing() * 16) break;
        }
        return best;
    }
}
