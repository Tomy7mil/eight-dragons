package dragonrealms.build;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every structure of our mods needs its own ground: a temple of the gods must not stand in a forge. Who comes first in this list
 * takes it, and whoever comes later looks for another place. Villages and cities come before all of them: see {@link Claims}.
 */
final class Grounds {
    /** @param reach from its middle, in blocks */
    private record Ground(ResourceKey<StructureSet> set, int reach) {
        static Ground of(String id, int reach) {
            return new Ground(ResourceKey.create(Registries.STRUCTURE_SET, Identifier.parse(id)), reach);
        }
    }

    private static final List<Ground> ALL = List.of(Ground.of("olympus_wrath:underworld", 32), Ground.of("olympus_wrath:thrones", 44), Ground.of("olympus_wrath:trials", 36), Ground.of("olympus_wrath:seas", 35), Ground.of("olympus_wrath:abyss", 32),
            Ground.of("olympus_wrath:north_thrones", 44), Ground.of("olympus_wrath:north_storms", 42), Ground.of("olympus_wrath:north_depths", 38),
            Ground.of("dragon_dungeons:sea", 38), Ground.of("dragon_dungeons:land", 34), Ground.of("dragon_dungeons:end", 34),
            Ground.of("dragon_grimoires:mage_towers", 24), Ground.of("iceandfire:gorgon_temple", 20), Ground.of("iceandfire:mausoleum", 22), Ground.of("iceandfire:mausoleums", 32), Ground.of("iceandfire:mausoleum_end", 32), Ground.of("iceandfire:graveyard", 26), Ground.of("iceandfire:siren_island", 28), Ground.of("iceandfire:dragon_cave", 42),
            Ground.of("iceandfire:cyclops_cave", 24), Ground.of("iceandfire:hydra_cave", 24), Ground.of("iceandfire:dragon_roost", 18), Ground.of("olympus_wrath:shrines", 11), Ground.of("olympus_wrath:north_shrines", 11), Ground.of("dragon_realms:sights", 26), Ground.of("dragon_realms:bridges", 30), Ground.of("iceandfire:pixie_village", 20));
    /** those of the game that go down as deep as our dungeons do, and how broad they are */
    private static final Map<String, Integer> DEEP = Map.of("trial_chambers", 60);

    /** those that are made late and lie deep, but whose way opens under the sky: no such hole in a market place */
    private static final java.util.Set<String> MOUTHS = java.util.Set.of("olympus_wrath:cave_of_bonds");

    static boolean opens(Structure other, Structure.GenerationContext context) {
        var structures = context.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        return MOUTHS.stream().anyMatch(id -> structures.get(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(id))).filter(h -> h.value() == other).isPresent());
    }

    private record Key(int source, long seed, ResourceKey<StructureSet> set, long chunk) {
    }

    private static final Map<Key, Optional<BlockPos>> KNOWN = new ConcurrentHashMap<>();

    private Grounds() {
    }

    /** Something greater would stand where this structure wants to. */
    static boolean taken(Structure other, Structure.GenerationContext context, BlockPos at) {
        var sets = context.registryAccess().lookup(Registries.STRUCTURE_SET).orElse(null);
        if (sets == null) return false;
        int rank = ALL.size(), reach = 30;
        for (int i = 0; i < ALL.size() && rank == ALL.size(); i++) {
            var set = sets.get(ALL.get(i).set).orElse(null);
            if (set != null && set.value().structures().stream().anyMatch(e -> e.structure().value() == other)) {
                rank = i;
                reach = ALL.get(i).reach;
            }
        }
        if (rank == ALL.size() && other.step() != GenerationStep.Decoration.SURFACE_STRUCTURES) {
            var structures = context.registryAccess().lookupOrThrow(Registries.STRUCTURE);
            Integer deep = null;
            for (Map.Entry<String, Integer> e : DEEP.entrySet()) if (structures.get(ResourceKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace(e.getKey()))).filter(h -> h.value() == other).isPresent()) deep = e.getValue();
            if (deep == null) return false;
            reach = deep;
        }
        for (int i = 0; i < rank; i++) {
            Ground ground = ALL.get(i);
            var set = sets.get(ground.set).map(h -> h.value()).orElse(null);
            if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) continue;
            int far = ground.reach + reach + 4, chunks = far / 16 + 1, x = at.getX() >> 4, z = at.getZ() >> 4, space = spread.spacing();
            for (int a = Math.floorDiv(x - chunks, space); a <= Math.floorDiv(x + chunks, space); a++) for (int b = Math.floorDiv(z - chunks, space); b <= Math.floorDiv(z + chunks, space); b++) {
                ChunkPos there = spread.getPotentialStructureChunk(context.seed(), a * space, b * space);
                if (Math.max(Math.abs(there.getMiddleBlockX() - at.getX()), Math.abs(there.getMiddleBlockZ() - at.getZ())) >= far + 8 || !spread.applyAdditionalChunkRestrictions(there.x(), there.z(), context.seed())) continue;
                BlockPos p = seat(context, ground.set, set, there);
                if (p != null && Math.max(Math.abs(p.getX() - at.getX()), Math.abs(p.getZ() - at.getZ())) < far) return true;
            }
        }
        return false;
    }

    private static BlockPos seat(Structure.GenerationContext context, ResourceKey<StructureSet> id, StructureSet set, ChunkPos chunk) {
        Key key = new Key(System.identityHashCode(context.biomeSource()), context.seed(), id, chunk.pack());
        Optional<BlockPos> known = KNOWN.get(key);
        if (known == null) {
            Choice choice = Claims.ask(() -> choose(context, set, chunk));
            if (KNOWN.size() > 8192) KNOWN.clear();
            KNOWN.put(key, known = Optional.ofNullable(choice == null ? null : choice.at));
        }
        return known.orElse(null);
    }

    record Choice(@Nullable Identifier what, BlockPos at) {
    }

    /** Which structure of a set the game will make in a chunk that has been chosen: throws the same dice. Null if none finds its ground. */
    @Nullable
    static Choice choose(Structure.GenerationContext context, StructureSet set, ChunkPos chunk) {
        List<StructureSet.StructureSelectionEntry> options = new ArrayList<>(set.structures());
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
        random.setLargeFeatureSeed(context.seed(), chunk.x(), chunk.z());
        int total = options.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
        while (!options.isEmpty()) {
            int index = 0;
            if (options.size() > 1) {
                int choice = random.nextInt(total);
                for (StructureSet.StructureSelectionEntry option : options) {
                    choice -= option.weight();
                    if (choice < 0) break;
                    index++;
                }
            }
            StructureSet.StructureSelectionEntry chosen = options.remove(index);
            total -= chosen.weight();
            Structure structure = chosen.structure().value();
            var stub = structure.findValidGenerationPoint(new Structure.GenerationContext(context.registryAccess(), context.chunkGenerator(), context.biomeSource(), context.climateSampler(), context.randomState(), context.structureTemplateManager(), context.seed(), chunk, context.heightAccessor(), structure.biomes()::contains));
            if (stub.isPresent()) return new Choice(chosen.structure().unwrapKey().map(ResourceKey::identifier).orElse(null), stub.get().position());
        }
        return null;
    }
}
