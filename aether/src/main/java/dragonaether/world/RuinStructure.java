package dragonaether.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonaether.DragonAether;
import dragonaether.world.draw.Dice;
import dragonaether.world.draw.Ruins;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Optional;

/** One of the {@link Ruins}, in one of the ways in which the ruined portals of the Nether lie about. */
public final class RuinStructure extends Structure {
    /** How it lies in the land. */
    public enum Lie implements StringRepresentable {
        STANDING, BURIED, SUNKEN, MOUNTAIN, UNDERGROUND, AETHER;

        static final Codec<Lie> CODEC = StringRepresentable.fromEnum(Lie::values);

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }

        Heightmap.Types map() {
            return this == SUNKEN ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.WORLD_SURFACE_WG;
        }
    }

    /** What the land has made of it. */
    public enum Dress implements StringRepresentable {
        PLAIN, DESERT, JUNGLE, SWAMP, OCEAN, MOUNTAIN, AETHER;

        static final Codec<Dress> CODEC = StringRepresentable.fromEnum(Dress::values);

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** @param hollow how often there is air around it, where it lies in the rock */
    public record Way(Lie lie, float hollow, int weight) {
        static final Codec<Way> CODEC = RecordCodecBuilder.create(i -> i.group(Lie.CODEC.fieldOf("lie").forGetter(Way::lie), Codec.floatRange(0, 1).optionalFieldOf("hollow", 0F).forGetter(Way::hollow), Codec.INT.optionalFieldOf("weight", 1).forGetter(Way::weight)).apply(i, Way::new));
    }

    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, DragonAether.ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, DragonAether.ID);
    private static final MapCodec<RuinStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Dress.CODEC.fieldOf("dress").forGetter(s -> s.dress), Way.CODEC.listOf().fieldOf("ways").forGetter(s -> s.ways)).apply(i, RuinStructure::new));
    public static final DeferredHolder<StructureType<?>, StructureType<RuinStructure>> TYPE = TYPES.register("ruin", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("ruin", () -> RuinPiece::new);

    private final Dress dress;
    private final List<Way> ways;

    private RuinStructure(StructureSettings settings, Dress dress, List<Way> ways) {
        super(settings);
        this.dress = dress;
        this.ways = ways;
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    private Way way(RandomSource random) {
        int pick = random.nextInt(this.ways.stream().mapToInt(Way::weight).sum());
        for (Way way : this.ways) if ((pick -= way.weight) < 0) return way;
        return this.ways.getLast();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        RandomSource random = context.random();
        Way way = this.way(random);
        boolean hollow = random.nextFloat() < way.hollow;
        long seed = random.nextLong();
        Ruins ruin = Ruins.any(new Dice(seed));
        // from the middle of the chunk it reaches everywhere without leaving the chunks around
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ(), low = context.heightAccessor().getMinY() + 15;
        int ground = context.chunkGenerator().getFirstFreeHeight(x, z, way.lie.map(), context.heightAccessor(), context.randomState()), top = ground - ruin.up - 1;
        int from = switch (way.lie) {
            case STANDING, SUNKEN -> ground;
            // the higher half looks out
            case BURIED -> ground - Mth.randomBetweenInclusive(random, ruin.up / 4, ruin.up / 2);
            case MOUNTAIN -> top > 70 ? Mth.randomBetweenInclusive(random, 70, top) : top;
            case UNDERGROUND -> top > low ? Mth.randomBetweenInclusive(random, low, top) : top;
            // at the shore of the white sea, or anywhere up to the vault
            case AETHER -> !hollow && random.nextBoolean() ? AetherFeature.SEA + random.nextInt(3) : Mth.randomBetweenInclusive(random, AetherFeature.SEA + 1, 118);
        };
        int r = Math.max(3, ruin.radius * 2 / 3);
        List<NoiseColumn> corners = List.of(this.column(context, x - r, z - r), this.column(context, x + r, z - r), this.column(context, x - r, z + r), this.column(context, x + r, z + r));
        // down until three of its corners stand on something
        int y = from;
        while (y > low && corners.stream().filter(this.holds(way.lie, y - 1)).count() < 3) y--;
        if (y <= low && way.lie == Lie.AETHER) return Optional.empty();
        BlockPos at = new BlockPos(x, y, z);
        return Optional.of(new GenerationStub(at, pieces -> pieces.addPiece(new RuinPiece(ruin, way.lie, this.dress, hollow, at, seed))));
    }

    private NoiseColumn column(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
    }

    private java.util.function.Predicate<NoiseColumn> holds(Lie lie, int y) {
        return lie == Lie.SUNKEN ? c -> c.isSolid(y) : c -> !c.isEmpty(y);
    }
}
