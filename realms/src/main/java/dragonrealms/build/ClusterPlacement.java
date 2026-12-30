package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

import java.util.ArrayList;
import java.util.List;

/**
 * For what is too big for the game, which looks for the beginning of a structure only eight chunks far: many beginnings in a square
 * around the chunk that has been chosen, and each of them makes the piece of the whole that lies around it.
 */
public final class ClusterPlacement extends RandomSpreadStructurePlacement {
    /** chunks from one beginning to the next, and how many there are to every side of the one in the middle */
    static final int PITCH = 9, REACH = 3;

    static final MapCodec<ClusterPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.intRange(64, 4096).fieldOf("spacing").forGetter(ClusterPlacement::spacing), Codec.intRange(56, 4096).fieldOf("separation").forGetter(ClusterPlacement::separation),
            Codec.INT.fieldOf("salt").forGetter(p -> p.salt)).apply(i, ClusterPlacement::new));

    private final int salt;

    private ClusterPlacement(int spacing, int separation, int salt) {
        super(spacing, separation, RandomSpreadType.LINEAR, salt);
        this.salt = salt;
    }

    /** the chunk in the middle of the cluster that this one belongs to, or null */
    ChunkPos middle(long seed, int x, int z) {
        int far = PITCH * REACH;
        for (int a = Math.floorDiv(x - far, this.spacing()); a <= Math.floorDiv(x + far, this.spacing()); a++) for (int b = Math.floorDiv(z - far, this.spacing()); b <= Math.floorDiv(z + far, this.spacing()); b++) {
            ChunkPos c = this.getPotentialStructureChunk(seed, a * this.spacing(), b * this.spacing());
            int dx = x - c.x(), dz = z - c.z();
            if (Math.abs(dx) <= far && Math.abs(dz) <= far && dx % PITCH == 0 && dz % PITCH == 0) return c;
        }
        return null;
    }

    static List<ChunkPos> all(ChunkPos middle) {
        List<ChunkPos> all = new ArrayList<>();
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) all.add(new ChunkPos(middle.x() + x * PITCH, middle.z() + z * PITCH));
        return all;
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return this.middle(state.getLevelSeed(), x, z) != null;
    }

    @Override
    public MapCodec<RandomSpreadStructurePlacement> codec() {
        // the game only needs it to write it down again
        @SuppressWarnings("unchecked") MapCodec<RandomSpreadStructurePlacement> codec = (MapCodec<RandomSpreadStructurePlacement>) (MapCodec<?>) CODEC;
        return codec;
    }
}
