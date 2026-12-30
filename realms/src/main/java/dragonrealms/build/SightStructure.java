package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.Race;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.List;
import java.util.Optional;

/** Something small that stands alone in the wild: see {@link Sights}. */
public final class SightStructure extends Structure {
    static final MapCodec<SightStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Sights.Sort.CODEC.fieldOf("sort").forGetter(s -> s.sort), Codec.STRING.listOf().fieldOf("races").forGetter(s -> s.races)).apply(i, SightStructure::new));

    private final Sights.Sort sort;
    private final List<String> races;

    private SightStructure(StructureSettings settings, Sights.Sort sort, List<String> races) {
        super(settings);
        this.sort = sort;
        this.races = races;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ(), sea = context.chunkGenerator().getSeaLevel(), r = this.sort.radius;
        Relief relief = new Relief(context.chunkGenerator(), context.randomState(), context.heightAccessor());
        int n = 5, step = (r * 2 - 8) / (n - 1), low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, mean = 0;
        int[] grid = relief.grid(x - step * 2, z - step * 2, n, step);
        for (int h : grid) {
            low = Math.min(low, h);
            high = Math.max(high, h);
            mean += h;
        }
        BlockPos centre;
        if (this.sort == Sights.Sort.TOLL_BRIDGE) {
            // only where a river is just as broad as it should be
            if (grid[12] >= sea - 1 || high > sea + 12) return Optional.empty();
            Land land = new Land(r, 7, 1, relief, x, sea - 1, z);
            if (Sights.across(land) == null) return Optional.empty();
            centre = new BlockPos(x, sea - 1, z);
        } else {
            if (low < sea || high - low > this.sort.steep) return Optional.empty();
            centre = new BlockPos(x, Math.round(mean / (float) grid.length), z);
        }
        for (Kind kind : Kind.values()) if (Claims.near(context, kind, centre, r + 12)) return Optional.empty();
        BoundingBox box = new BoundingBox(x - r, centre.getY() - Sights.DOWN, z - r, x + r, centre.getY() + Sights.UP, z + r);
        if (!Claims.asking() && !Frontier.free(context.chunkGenerator(), box)) return Optional.empty();
        long seed = Places.stamp(context.random().nextLong());
        Race race = Race.byId(this.races.get(context.random().nextInt(this.races.size())));
        return Optional.of(new GenerationStub(centre, pieces -> pieces.addPiece(new SightPiece(this.sort, race == null ? Race.HUMAN : race, centre, seed, box))));
    }

    @Override
    public StructureType<?> type() {
        return Builds.SIGHT.get();
    }
}
