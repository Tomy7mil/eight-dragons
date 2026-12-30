package dragondeep.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragondeep.DragonDeep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;

/** Looks for the ground of a {@link Place}, or for the vault from which it hangs. */
public final class EchoStructure extends Structure {
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, DragonDeep.ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, DragonDeep.ID);
    private static final MapCodec<EchoStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Place.CODEC.fieldOf("place").forGetter(s -> s.place)).apply(i, EchoStructure::new));
    public static final DeferredHolder<StructureType<?>, StructureType<EchoStructure>> TYPE = TYPES.register("place", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("place", () -> EchoPiece::new);
    private static final int AIR = 140;

    private final Place place;

    private EchoStructure(StructureSettings settings, Place place) {
        super(settings);
        this.place = place;
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    /** The first air over the floor or below the vault, or -1 where a column stands. */
    private static int look(GenerationContext context, int x, int z, boolean up) {
        var column = context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
        int y = AIR - column.minBlockY(), step = up ? 1 : -1;
        if (column.getBlockForIndex(y) == null) return -1;
        while (y + step >= 0 && y + step < column.sizeY() && column.getBlockForIndex(y + step) != null && (up || column.getBlockForIndex(y + step).isAir())) y += step;
        return y + column.minBlockY();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getBlockX(8), z = context.chunkPos().getBlockZ(8), sea = context.chunkGenerator().getSeaLevel();
        int y = look(context, x, z, this.place.hangs);
        if (y < 0) return Optional.empty();
        if (this.place.hangs) {
            int ground = look(context, x, z, false);
            if (y - ground < 60 || y > 226) return Optional.empty();
        } else if (this.place == Place.SILENT_LIGHTHOUSE) y = sea;
        else {
            int least = y, most = y, sum = y;
            for (int i = 0; i < 8; i++) {
                int f = look(context, x + (int) (Math.cos(i * Math.PI / 4) * this.place.radius * 0.8), z + (int) (Math.sin(i * Math.PI / 4) * this.place.radius * 0.8), false);
                least = Math.min(least, f);
                most = Math.max(most, f);
                sum += f;
            }
            if (least <= sea || most - least > this.place.slope) return Optional.empty();
            y = Math.round(sum / 9F);
        }
        BlockPos at = new BlockPos(x, y, z);
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(at, pieces -> pieces.addPiece(new EchoPiece(this.place, at, seed))));
    }
}
