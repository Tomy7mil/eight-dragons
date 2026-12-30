package dragonrealms.people;

import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BedBlock;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Who is who to whom in a place: those who sleep in the same house are a household, two of them may be a couple; and some of the others are friends
 * or cannot stand each other, which comes out of their seeds. Worked out from the spots that are loaded, and again now and then.
 */
final class Kin {
    private static final int LASTS = 20 * 60;

    /** by spot: who lives there */
    private final Map<BlockPos, Guise> guises = new HashMap<>();
    private final Map<BlockPos, BlockPos> couples = new HashMap<>();
    private final Map<BlockPos, List<BlockPos>> houses = new HashMap<>();
    final long old;

    Kin(Town town, Collection<SpotBlockEntity> spots) {
        this.old = town.level.getGameTime() + LASTS;
        List<SpotBlockEntity> all = new ArrayList<>();
        for (SpotBlockEntity spot : spots) {
            if (spot.isRemoved()) continue;
            this.guises.put(spot.getBlockPos(), Settling.guise(town.level, spot, town.realm));
            if (!spot.job().fights && town.level.isLoaded(spot.home()) && town.level.getBlockState(spot.home()).getBlock() instanceof BedBlock) all.add(spot);
        }
        for (int i = 0; i < all.size(); i++) for (int j = i + 1; j < all.size(); j++) {
            BlockPos a = all.get(i).home(), b = all.get(j).home();
            if (Math.abs(a.getX() - b.getX()) > 7 || Math.abs(a.getZ() - b.getZ()) > 7 || Math.abs(a.getY() - b.getY()) > 4) continue;
            BlockPos one = all.get(i).getBlockPos(), two = all.get(j).getBlockPos();
            this.houses.computeIfAbsent(one, _ -> new ArrayList<>()).add(two);
            this.houses.computeIfAbsent(two, _ -> new ArrayList<>()).add(one);
            Guise g = this.guises.get(one), h = this.guises.get(two);
            if (g.woman() != h.woman() && !this.couples.containsKey(one) && !this.couples.containsKey(two) && pair(g.seed(), h.seed()) % 10 < 7) {
                this.couples.put(one, two);
                this.couples.put(two, one);
            }
        }
        // weddings of their own choice
        for (Map.Entry<BlockPos, Guise> e : this.guises.entrySet()) {
            long spouse = Fates.spouse(town.level, e.getValue().seed());
            BlockPos other = spouse == 0 ? null : this.spot(spouse);
            if (other == null || other.equals(this.couples.get(e.getKey()))) continue;
            for (BlockPos one : new BlockPos[]{e.getKey(), other}) if (this.couples.remove(one) instanceof BlockPos old) this.couples.remove(old);
            this.couples.put(e.getKey(), other);
            this.couples.put(other, e.getKey());
        }
    }

    /** The same number whoever is asked first. */
    static int pair(long a, long b) {
        long h = ((a ^ b) + (a & b) * 3) * 0xBF58476D1CE4E5B9L;
        return (int) ((h ^ h >>> 31) >>> 33);
    }

    static boolean friends(Citizen a, Citizen b) {
        return a != b && pair(a.soul(), b.soul()) % 100 < 14;
    }

    static boolean rivals(Citizen a, Citizen b) {
        return a != b && pair(a.soul(), b.soul()) % 100 > 94;
    }

    long spouse(BlockPos spot) {
        BlockPos other = this.couples.get(spot);
        Guise guise = other == null ? null : this.guises.get(other);
        return guise == null ? 0 : guise.seed();
    }

    @Nullable
    BlockPos spouseSpot(BlockPos spot) {
        return this.couples.get(spot);
    }

    Collection<Guise> all() {
        return this.guises.values();
    }

    @Nullable
    BlockPos spot(long soul) {
        for (Map.Entry<BlockPos, Guise> e : this.guises.entrySet()) if (e.getValue().seed() == soul) return e.getKey();
        return null;
    }

    /** Those who live under the same roof, by their spots. */
    List<BlockPos> house(BlockPos spot) {
        return this.houses.getOrDefault(spot, List.of());
    }

    @Nullable
    Guise guise(BlockPos spot) {
        return this.guises.get(spot);
    }
}
