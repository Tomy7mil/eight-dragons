package dragonrealms.build;

import dragonrealms.DragonRealms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Where the small things of the wild are, for whoever needs one: a camp of bandits, for instance. */
public final class Wilds {
    public static final Identifier BANDIT_CAMP = DragonRealms.id("bandit_camp");
    private static final int REACH = 4;
    private static final Map<Key, Optional<BlockPos>> KNOWN = new ConcurrentHashMap<>();
    private static final Optional<BlockPos> WAIT = Optional.of(BlockPos.ZERO);

    private record Key(Object world, Identifier what, int x, int z) {
    }

    private Wilds() {
    }

    static void forget() {
        KNOWN.clear();
    }

    /**
     * The middle of the closest one of a kind, also where nobody has been yet, some 1200 blocks far at most. Null if there is none, and
     * null too while it is being looked for: ask again some seconds later. It never makes the server wait nor loads anything.
     */
    @Nullable
    public static BlockPos closest(ServerLevel level, Identifier what, BlockPos from) {
        Key key = new Key(level.dimension(), what, from.getX() >> 8, from.getZ() >> 8);
        Optional<BlockPos> known = KNOWN.putIfAbsent(key, WAIT);
        if (known == null) {
            Structure.GenerationContext context = Crowns.context(level, ChunkPos.containing(from));
            Guides.later(() -> KNOWN.put(key, Optional.ofNullable(search(context, what, from))));
            return null;
        }
        return known == WAIT ? null : known.orElse(null);
    }

    private static BlockPos search(Structure.GenerationContext context, Identifier what, BlockPos from) {
        StructureSet set = context.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).get(ResourceKey.create(Registries.STRUCTURE_SET, DragonRealms.id("sights"))).map(h -> h.value()).orElse(null);
        if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) return null;
        BlockPos best = null;
        for (int ring = 0; ring <= REACH; ring++) {
            for (int x = -ring; x <= ring; x++) for (int z = -ring; z <= ring; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
                ChunkPos chunk = spread.getPotentialStructureChunk(context.seed(), (from.getX() >> 4) + x * spread.spacing(), (from.getZ() >> 4) + z * spread.spacing());
                Grounds.Choice choice = Grounds.choose(context, set, chunk);
                BlockPos at = choice == null || !what.equals(choice.what()) ? null : choice.at();
                if (at != null && (best == null || at.distSqr(from) < best.distSqr(from))) best = at;
            }
            if (best != null && Math.sqrt(best.distSqr(from)) < ring * spread.spacing() * 16) break;
        }
        return best;
    }
}
