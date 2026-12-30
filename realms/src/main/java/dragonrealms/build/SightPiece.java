package dragonrealms.build;

import dragonheroes.Race;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One of the {@link Sights}. */
public final class SightPiece extends StructurePiece {
    private final Sights.Sort sort;
    private final Race race;
    private final BlockPos centre;
    private final long seed;

    SightPiece(Sights.Sort sort, Race race, BlockPos centre, long seed, BoundingBox box) {
        super(Builds.SIGHT_PIECE.get(), 0, box);
        this.sort = sort;
        this.race = race;
        this.centre = centre;
        this.seed = seed;
    }

    SightPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(Builds.SIGHT_PIECE.get(), tag);
        this.sort = tag.read("sort", Sights.Sort.CODEC).orElse(Sights.Sort.WAYSIDE_SHRINE);
        Race race = Race.byId(tag.getStringOr("race", "human"));
        this.race = race == null ? Race.HUMAN : race;
        this.centre = tag.read("centre", BlockPos.CODEC).orElseThrow();
        this.seed = tag.getLongOr("seed", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.store("sort", Sights.Sort.CODEC, this.sort);
        tag.putString("race", this.race.id());
        tag.store("centre", BlockPos.CODEC, this.centre);
        tag.putLong("seed", this.seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        Relief relief = new Relief(generator, level.getLevel().getChunkSource().randomState(), level);
        Site site = Sites.get(level.getLevel(), this.centre, this.seed, () -> Sights.draw(this.sort, this.race, this.seed, generator.getSeaLevel(), relief, this.centre));
        PlacePiece.place(level, site, this.centre, null, chunkBox, random);
    }
}
