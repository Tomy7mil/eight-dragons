package dragonaether.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonaether.DragonAether;
import dragonaether.world.draw.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;

/** Looks for the ground of one of the {@link Places}: a hall with enough room in the Aether, or the surface of the Overworld. */
public final class AetherStructure extends Structure {
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, DragonAether.ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, DragonAether.ID);
    private static final Codec<Places> PLACE = Codec.STRING.xmap(Places::byName, Places::id);
    private static final MapCodec<AetherStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), PLACE.fieldOf("place").forGetter(s -> s.place)).apply(i, AetherStructure::new));
    public static final DeferredHolder<StructureType<?>, StructureType<AetherStructure>> TYPE = TYPES.register("place", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("place", () -> AetherPiece::new);

    private final Places place;

    private AetherStructure(StructureSettings settings, Places place) {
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

    /** The best floor of a column: the one with most room over it. @return the first air over it, or -1 */
    private int hall(GenerationContext context, int x, int z) {
        var column = context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
        int air = 0, best = -1, most = 0;
        for (int y = 150; y > AetherFeature.SEA; y--) {
            var block = column.getBlockForIndex(y - column.minBlockY());
            if (block != null && block.isAir()) air++;
            else {
                if (air > most && block == null) {
                    most = air;
                    best = y + 1;
                }
                air = 0;
            }
        }
        return most >= this.place.room ? best : -1;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getBlockX(8), z = context.chunkPos().getBlockZ(8), y;
        if (this.place.above) {
            int least = Integer.MAX_VALUE, most = Integer.MIN_VALUE;
            for (int i = 0; i < 5; i++) {
                int h = context.chunkGenerator().getFirstFreeHeight(x + (i == 1 ? 5 : i == 2 ? -5 : 0), z + (i == 3 ? 5 : i == 4 ? -5 : 0), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                least = Math.min(least, h);
                most = Math.max(most, h);
            }
            if (least < context.chunkGenerator().getSeaLevel() || most - least > this.place.slope) return Optional.empty();
            y = least;
        } else if (this.place.fixed > 0) y = this.place.fixed;
        else {
            y = this.hall(context, x, z);
            if (y < 0 || y > 112) return Optional.empty();
        }
        BlockPos at = new BlockPos(x, y, z);
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(at, pieces -> pieces.addPiece(new AetherPiece(this.place, at, seed))));
    }
}
