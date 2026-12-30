package dragonrealms.build;

import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;

/** The road between a capital and one of its villages. */
public final class RoadPiece extends StructurePiece {
    private final Realm capital, vassal;
    private final Rotation gate;

    RoadPiece(Realm capital, Claims.Vassal vassal, BoundingBox part) {
        super(Builds.ROAD.get(), 0, part);
        this.capital = capital;
        this.vassal = vassal.realm();
        this.gate = vassal.gate();
    }

    RoadPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(Builds.ROAD.get(), tag);
        this.capital = tag.read("capital", Realm.CODEC).orElseThrow();
        this.vassal = tag.read("vassal", Realm.CODEC).orElseThrow();
        this.gate = Rotation.values()[tag.getIntOr("gate", 0) & 3];
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.store("capital", Realm.CODEC, this.capital);
        tag.store("vassal", Realm.CODEC, this.vassal);
        tag.putInt("gate", this.gate.ordinal());
    }

    /** wherever it may go */
    static BoundingBox box(Realm capital, Claims.Vassal vassal) {
        BlockPos c = capital.centre(), v = vassal.realm().centre();
        int[] exit = Road.exit(capital.seed(), vassal.gate());
        int x = c.getX() + exit[0], z = c.getZ() + exit[1];
        return new BoundingBox(Math.min(x, v.getX()) - 62, Math.min(c.getY(), v.getY()) - 40, Math.min(z, v.getZ()) - 62, Math.max(x, v.getX()) + 62, Math.max(c.getY(), v.getY()) + 60, Math.max(z, v.getZ()) + 62);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        int sea = generator.getSeaLevel();
        Road road = Road.of(level.getLevel(), this.capital, this.vassal, this.gate, sea, new Relief(generator, level.getLevel().getChunkSource().randomState(), level));
        road.place(PlacePiece.canvas(level, new ArrayList<>()), Math.max(chunkBox.minX(), this.boundingBox.minX()), Math.max(chunkBox.minZ(), this.boundingBox.minZ()), Math.min(chunkBox.maxX(), this.boundingBox.maxX()), Math.min(chunkBox.maxZ(), this.boundingBox.maxZ()), sea);
    }
}
