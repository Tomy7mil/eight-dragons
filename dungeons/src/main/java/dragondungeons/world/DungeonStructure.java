package dragondungeons.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragondungeons.DragonDungeons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;

/** Looks for the ground of a {@link Dungeon}; which one is written in the data pack. */
public final class DungeonStructure extends Structure {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, DragonDungeons.ID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, DragonDungeons.ID);
    private static final MapCodec<DungeonStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Dungeon.CODEC.fieldOf("dungeon").forGetter(s -> s.dungeon)).apply(i, DungeonStructure::new));
    public static final DeferredHolder<StructureType<?>, StructureType<DungeonStructure>> TYPE = TYPES.register("dungeon", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("dungeon", () -> DungeonPiece::new);

    private final Dungeon dungeon;

    private DungeonStructure(StructureSettings settings, Dungeon dungeon) {
        super(settings);
        this.dungeon = dungeon;
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    /** The floor under the vault, or something impossible where a column stands. */
    private static int below(GenerationContext context, int x, int z) {
        var column = context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
        int y = 150 - column.minBlockY();
        if (y >= column.sizeY() || column.getBlockForIndex(y) == null) return -1000;
        while (y > 0 && column.getBlockForIndex(y) != null) y--;
        return y + column.minBlockY();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getBlockX(8), z = context.chunkPos().getBlockZ(8), sea = context.chunkGenerator().getSeaLevel();
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE, sum = 0;
        double r = this.dungeon.outer();
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI / 4;
            int px = i == 8 ? x : x + Mth.floor(Math.cos(a) * r), pz = i == 8 ? z : z + Mth.floor(Math.sin(a) * r);
            int y = this.dungeon.place == Dungeon.Place.HOLLOW ? below(context, px, pz) : context.chunkGenerator().getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            lowest = Math.min(lowest, y);
            highest = Math.max(highest, y);
            sum += y;
        }
        int y = switch (this.dungeon.place) {
            case LAND -> lowest >= sea - 1 && highest - lowest <= 12 ? Math.max(Math.round(sum / 9F), sea) : Integer.MIN_VALUE;
            case SEA -> highest < sea - 8 && lowest > sea - 40 ? sea : Integer.MIN_VALUE;
            case END -> lowest > 40 ? highest : Integer.MIN_VALUE;
            case HOLLOW -> lowest >= sea && highest - lowest <= 13 ? Math.round(sum / 9F) : Integer.MIN_VALUE;
        };
        if (y == Integer.MIN_VALUE || y + Architect.above(this.dungeon) >= context.heightAccessor().getMaxY() || y - Architect.below(this.dungeon) <= context.heightAccessor().getMinY() + 5) return Optional.empty();
        BlockPos floor = new BlockPos(x, y, z);
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(floor, pieces -> pieces.addPiece(new DungeonPiece(this.dungeon, floor, seed))));
    }
}
