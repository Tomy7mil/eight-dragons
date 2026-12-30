package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** The places around one, also those where nobody has been yet: people know their neighbours. Asks the generator itself, a bit at a time and never in the thread of the server. */
public final class Neighbours {
    /** seconds that one search may take altogether */
    private static final int PATIENCE = 25;

    private record Try(StructureSet set, ChunkPos chunk, double far) {
    }

    private Neighbours() {
    }

    /**
     * @param reach blocks from there
     * @param most  how many of them at most, the closest ones
     * @param then  is called with them some moments later, in another thread
     */
    public static void around(ServerLevel level, BlockPos from, int reach, int most, Consumer<List<Realm>> then) {
        var state = level.getChunkSource().getGeneratorState();
        List<Try> tries = new ArrayList<>();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement spread) || spread instanceof ClusterPlacement || !(set.value().structures().getFirst().structure().value() instanceof PlaceStructure)) continue;
            int cells = reach / 16 / spread.spacing() + 1;
            for (int x = -cells; x <= cells; x++) for (int z = -cells; z <= cells; z++) {
                ChunkPos chunk = spread.getPotentialStructureChunk(state.getLevelSeed(), (from.getX() >> 4) + x * spread.spacing(), (from.getZ() >> 4) + z * spread.spacing());
                double far = Math.hypot(chunk.getMiddleBlockX() - from.getX(), chunk.getMiddleBlockZ() - from.getZ());
                if (far <= reach && far > 60) tries.add(new Try(set.value(), chunk, far));
            }
        }
        tries.sort(Comparator.comparingDouble(Try::far));
        Climate.Sampler sampler = state.randomState().createClimateSampler(SamplerContext.builder().enableCaches().build());
        step(level, sampler, tries, 0, new ArrayList<>(), most, System.nanoTime() + PATIENCE * 1_000_000_000L, then);
    }

    /** One after the other, so that who waits for the map of a place does not wait for all of this. */
    private static void step(ServerLevel level, Climate.Sampler sampler, List<Try> tries, int i, List<Realm> found, int most, long until, Consumer<List<Realm>> then) {
        if (i >= tries.size() || found.size() >= most || System.nanoTime() > until || !level.getServer().isRunning()) {
            then.accept(List.copyOf(found));
            return;
        }
        Guides.later(() -> {
            try {
                Try t = tries.get(i);
                var source = level.getChunkSource();
                var state = source.getGeneratorState();
                if (t.set.placement().isStructureChunk(state, t.chunk.x(), t.chunk.z())) {
                    StructureStart start = t.set.tryGenerateStartInChunk(source.getGenerator(), level.registryAccess(), state, t.chunk, level, level.getServer().getStructureTemplateManager(), level.dimension(), sampler);
                    Realm realm = start == null ? null : Beginnings.realm(start);
                    if (realm != null && realm.race() != Race.TRITON && found.stream().noneMatch(r -> r.centre().equals(realm.centre()))) found.add(realm);
                }
            } finally {
                step(level, sampler, tries, i + 1, found, most, until, then);
            }
        });
    }
}
