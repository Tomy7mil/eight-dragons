package olympus.world;

import com.iafenvoy.iceandfire.world.DangerousGeneration;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import olympus.Olympus;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Looks for the ground of a {@link Lair}; which one is written in the data pack. */
public final class LairStructure extends Structure implements DangerousGeneration {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Olympus.ID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Olympus.ID);
    private static final MapCodec<LairStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Lair.CODEC.fieldOf("lair").forGetter(s -> s.lair)).apply(i, LairStructure::new));
    public static final DeferredHolder<StructureType<?>, StructureType<LairStructure>> TYPE = TYPES.register("lair", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("lair", () -> LairPiece::new);

    private final Lair lair;

    private LairStructure(StructureSettings settings, Lair lair) {
        super(settings);
        this.lair = lair;
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getBlockX(8), z = context.chunkPos().getBlockZ(8), sea = context.chunkGenerator().getSeaLevel();
        boolean north = this.lair.ordinal() >= Lair.NORTH_SHRINE.ordinal();
        if (north && this.taken(context)) return Optional.empty();
        boolean open = north && !this.lair.place.vaulted() && this.lair.place != Lair.Place.BELOW;
        int y = this.lair.place.vaulted() ? cavern(context, x, z, this.lair.place == Lair.Place.AETHER) : this.lair.place == Lair.Place.BELOW ? 0 : open && !right(context, x, z, sea) ? Integer.MIN_VALUE : this.ground(context, x, z, sea);
        // their lands are steep and full of lakes: who builds there looks around first
        for (int i = 0; i < 8 && y == Integer.MIN_VALUE && open; i++) {
            int px = x + AROUND[i][0] * STEP, pz = z + AROUND[i][1] * STEP;
            if (!right(context, px, pz, sea)) continue;
            y = this.ground(context, px, pz, sea);
            if (y == Integer.MIN_VALUE) continue;
            x = px;
            z = pz;
        }
        if (y == Integer.MIN_VALUE) return Optional.empty();
        if (this.lair.place == Lair.Place.BELOW) return this.below(context, x, z, sea);
        BlockPos floor = new BlockPos(x, y, z);
        if (this.lair.boss != null && !this.lair.place.vaulted() && this.lair.place != Lair.Place.END && !this.isFarEnoughFromSpawn(floor)) return Optional.empty();
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(floor, pieces -> pieces.addPiece(new LairPiece(this.lair, floor, seed))));
    }

    /** Whether it may live in this land at all. To ask this costs next to nothing, to measure the ground does not. */
    private static boolean right(GenerationContext context, int x, int z, int sea) {
        return context.validBiome().test(context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(sea + 8), QuartPos.fromBlock(z)));
    }

    /** @return the height of its floor, or the smallest number when the land is not good for it */
    private int ground(GenerationContext context, int x, int z, int sea) {
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE, sum = 0;
        double r = this.lair.radius * 0.75;
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI / 4;
            int px = i == 8 ? x : x + Mth.floor(Math.cos(a) * r), pz = i == 8 ? z : z + Mth.floor(Math.sin(a) * r);
            int y = context.chunkGenerator().getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            lowest = Math.min(lowest, y);
            highest = Math.max(highest, y);
            sum += y;
        }
        int mean = Math.round(sum / 9F), spread = highest - lowest;
        boolean good = switch (this.lair.place) {
            case LAND -> lowest >= sea - 2 && spread <= 11;
            case HILLS -> lowest >= sea - 4 && spread <= (this.lair == Lair.BILSKIRNIR ? 26 : 20);   // where the wind blows nothing is flat
            case SWAMP -> lowest >= sea - 6 && highest <= sea + 6;
            case SEA -> highest < sea - 3 && lowest > sea - 36;
            case DEEP -> highest <= sea - 24;
            case SKY -> lowest >= sea - 1 && highest + Lair.SKY_HEIGHT + this.lair.up < context.heightAccessor().getMaxY();
            default -> lowest > 40;
        };
        if (!good) return Integer.MIN_VALUE;
        return switch (this.lair.place) {
            case SWAMP -> sea - 1;
            case SEA -> sea + 1;
            case DEEP -> lowest + 1;
            case SKY -> mean + Lair.SKY_HEIGHT;
            default -> Math.max(mean, sea);
        };
    }

    /** What came first keeps its land, so many chunks around its middle: those of the North stand aside for the lairs of the Greeks, for dungeons and villages, and the small ones among them for the great. */
    private static final List<Map.Entry<String, Integer>> BEFORE = List.of(Map.entry("olympus_wrath:trials", 3), Map.entry("olympus_wrath:thrones", 3), Map.entry("olympus_wrath:seas", 3), Map.entry("dragon_dungeons:land", 3), Map.entry("minecraft:villages", 4),
            Map.entry("olympus_wrath:north_thrones", 5), Map.entry("olympus_wrath:north_storms", 5), Map.entry("olympus_wrath:north_depths", 3));

    /** how far it looks for better ground, and where */
    private static final int STEP = 24;
    private static final int[][] AROUND = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};

    private boolean taken(GenerationContext context) {
        var sets = context.registryAccess().lookup(Registries.STRUCTURE_SET).orElse(null);
        if (sets == null || this.lair.place == Lair.Place.AETHER) return false;
        int most = switch (this.lair) {
            case NORTH_SHRINE -> 8;
            case CAVE_OF_BONDS -> 7;
            case BILSKIRNIR -> 6;
            default -> 5;
        }, own = (this.lair.radius + (this.lair.place == Lair.Place.BELOW ? 0 : STEP) + 15) / 16;
        ChunkPos here = context.chunkPos();
        var biomes = context.biomeSource().createResolver(context.climateSampler());
        for (int i = 0; i < most; i++) {
            var set = sets.get(ResourceKey.create(Registries.STRUCTURE_SET, Identifier.parse(BEFORE.get(i).getKey()))).orElse(null);
            if (set == null || !(set.value().placement() instanceof RandomSpreadStructurePlacement spread)) continue;
            int far = BEFORE.get(i).getValue() + own;
            for (int cx = Math.floorDiv(here.x() - far, spread.spacing()); cx <= Math.floorDiv(here.x() + far, spread.spacing()); cx++)
                for (int cz = Math.floorDiv(here.z() - far, spread.spacing()); cz <= Math.floorDiv(here.z() + far, spread.spacing()); cz++) {
                    ChunkPos other = spread.getPotentialStructureChunk(context.seed(), cx * spread.spacing(), cz * spread.spacing());
                    if (Math.max(Math.abs(other.x() - here.x()), Math.abs(other.z() - here.z())) > far) continue;
                    var land = biomes.getNoiseBiome(QuartPos.fromBlock(other.getMiddleBlockX()), QuartPos.fromBlock(70), QuartPos.fromBlock(other.getMiddleBlockZ()));
                    if (set.value().structures().stream().anyMatch(e -> e.structure().value().biomes().contains(land))) return true;
                }
        }
        return false;
    }

    /**
     * The mouth of its way decides how deep it lies, and in which land. It opens at the height of the ground before it, so that one walks in as one walks out,
     * and turns to the side where that ground is even.
     */
    private Optional<GenerationStub> below(GenerationContext context, int x, int z, int sea) {
        long seed = context.random().nextLong();
        for (int side = 0; side < 4; side++) {
            long turned = seed + ((long) side << 7);
            var turn = LairPiece.turn(turned);
            BlockPos mouth = new BlockPos(0, 0, NorthHalls.MOUTH).rotate(turn).offset(x, 0, z);
            if (!right(context, mouth.getX(), mouth.getZ(), sea)) continue;
            int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
            for (int i = -2; i <= 2; i += 2) {
                BlockPos front = new BlockPos(i, 0, NorthHalls.MOUTH + 9).rotate(turn).offset(x, 0, z);
                int y = top(context, front.getX(), front.getZ());
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
            if (high - low > 2 || low < sea - 4) continue;
            int level = Math.max(high, sea - 1), depth = level - NorthHalls.DEPTH;
            if (depth < context.heightAccessor().getMinY() + 12) continue;
            boolean good = true;
            for (int i = 0; i < 5 && good; i++) {
                int around = top(context, mouth.getX() + (i == 1 ? 6 : i == 2 ? -6 : 0), mouth.getZ() + (i == 3 ? 6 : i == 4 ? -6 : 0));
                // no valley may lay its vault bare
                int over = top(context, x + (i == 1 ? 18 : i == 2 ? -18 : 0), z + (i == 3 ? 18 : i == 4 ? -18 : 0));
                good = Math.abs(around - level) <= 9 && over >= depth + 25;
            }
            BlockPos open = mouth.atY(level), floor = new BlockPos(x, depth, z);
            if (!good || !this.isFarEnoughFromSpawn(open)) continue;
            return Optional.of(new GenerationStub(open, pieces -> pieces.addPiece(new LairPiece(this.lair, floor, turned))));
        }
        return Optional.empty();
    }

    private static int top(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    /** the floor of the highest cave of the Nether here, over its sea of lava. @param open whether solid rock will not do */
    private static int cavern(GenerationContext context, int x, int z, boolean open) {
        NoiseColumn column = context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
        int best = 48, room = 0, tallest = 6;
        // the Nether is 128 high, the Aether 160
        int top = context.chunkGenerator().getGenDepth() - 32;
        for (int y = top; y >= 36; y--) {
            BlockState state = column.getBlock(y);
            if (state != null && state.isAir()) room++;   // nothing at all means rock
            else {
                if (room > tallest && (state == null || state.getFluidState().isEmpty())) {
                    best = y;
                    tallest = room;
                }
                room = 0;
            }
        }
        return open && tallest < 14 ? Integer.MIN_VALUE : Math.min(best, top - 12);
    }
}
