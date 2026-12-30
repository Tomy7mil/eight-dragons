package dragonelements.den;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.world.structure.DragonCaveStructure;
import com.iafenvoy.iceandfire.world.structure.DragonRoostStructure;
import dragonelements.mixin.CaveChanceAccessor;
import dragonelements.mixin.RoostChanceAccessor;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * Dragons do not like neighbours. The lairs of old ones and the nests of young ones are spread by two sets that know nothing of each other,
 * so they came out side by side. Here every one of the seven kinds has to pass the same: a die, and nobody stronger close by.
 */
public final class Territory {
    /** Chunks between two lairs, and between a nest and whatever there is. */
    private static final int APART = 20, NEST = 17;
    private static final ResourceKey<StructureSet> CAVES = set("dragon_cave"), ROOSTS = set("dragon_roost");

    /** A lair of this mod. */
    public interface Lair {
        /** How often it comes out where the land is right for it. */
        double chance();
    }

    private Territory() {
    }

    private static ResourceKey<StructureSet> set(String name) {
        return ResourceKey.create(Registries.STRUCTURE_SET, Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, name));
    }

    private static double chance(Structure structure) {
        return switch (structure) {
            case Lair lair -> lair.chance();
            case DragonCaveStructure cave -> ((CaveChanceAccessor) cave).dragonElements$chance();
            case DragonRoostStructure roost -> ((RoostChanceAccessor) roost).dragonElements$chance();
            default -> 0;
        };
    }

    /** The die of a chunk: the first one that is thrown for any structure in it, so it can be known from outside. */
    private static double die(long seed, ChunkPos chunk) {
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
        random.setLargeFeatureSeed(seed, chunk.x(), chunk.z());
        return random.nextDouble();
    }

    /**
     * Whether a lair may be here. Those of old dragons go before nests; among equals the one with the luckier die for its kind stays,
     * so rare kinds lose no more often than common ones.
     *
     * @param cave whether it is for an old one
     */
    public static boolean free(Structure.GenerationContext context, Structure structure, boolean cave) {
        ChunkPos here = context.chunkPos();
        double luck = die(context.seed(), here) / chance(structure);
        return luck < 1 && !crowded(context, here, luck, true, cave) && (cave || !crowded(context, here, luck, false, false));
    }

    /** Whether there is one of this set close by that goes before the one that asks. */
    private static boolean crowded(Structure.GenerationContext context, ChunkPos here, double luck, boolean caves, boolean cave) {
        StructureSet set = context.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).get(caves ? CAVES : ROOSTS).map(Holder::value).orElse(null);
        if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) return false;
        int apart = cave ? APART : NEST, cells = apart / spread.spacing() + 1;
        for (int x = -cells; x <= cells; x++) for (int z = -cells; z <= cells; z++) {
            ChunkPos there = spread.getPotentialStructureChunk(context.seed(), here.x() + x * spread.spacing(), here.z() + z * spread.spacing());
            int dx = there.x() - here.x(), dz = there.z() - here.z();
            if (dx * dx + dz * dz >= apart * apart || dx == 0 && dz == 0 && caves == cave) continue;
            // a nest gives way to every lair; between two of the same set the luckier one stays
            if (die(context.seed(), there) / chance(context, set, there) < (caves == cave ? luck : 1)) return true;
        }
        return false;
    }

    /** How likely a lair of this set is in the land of a chunk. */
    private static double chance(Structure.GenerationContext context, StructureSet set, ChunkPos chunk) {
        Holder<Biome> land = land(context, QuartPos.fromBlock(chunk.getMiddleBlockX()), QuartPos.fromBlock(context.chunkGenerator().getSeaLevel()), QuartPos.fromBlock(chunk.getMiddleBlockZ()));
        for (StructureSet.StructureSelectionEntry entry : set.structures()) if (entry.structure().value().biomes().contains(land)) return chance(entry.structure().value());
        return 0;
    }

    /** What grows on the surface: at depth 0, or else there would be caves under every mountain. */
    private static Holder<Biome> land(Structure.GenerationContext context, int x, int y, int z) {
        if (!(context.biomeSource() instanceof MultiNoiseBiomeSource noise)) return context.noiseBiomeResolver().getNoiseBiome(x, y, z);
        Climate.TargetPoint at = context.climateSampler().sample(x, y, z);
        return noise.getNoiseBiome(new Climate.TargetPoint(at.temperature(), at.humidity(), at.continentalness(), at.erosion(), 0, at.weirdness()));
    }
}
