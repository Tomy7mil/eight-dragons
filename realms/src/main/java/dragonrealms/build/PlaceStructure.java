package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.Race;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Looks for the ground of a village or a city; which kind, of whom and of what faith is written in the data pack. */
public final class PlaceStructure extends Structure {
    private static <T extends Enum<T>> Codec<T> named(T[] all, java.util.function.Function<T, String> id) {
        return Codec.STRING.xmap(s -> Arrays.stream(all).filter(t -> id.apply(t).equals(s)).findFirst().orElseThrow(() -> new IllegalArgumentException(s)), id);
    }

    static final MapCodec<PlaceStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), named(Kind.values(), Kind::id).fieldOf("kind").forGetter(s -> s.kind), named(Race.values(), Race::id).fieldOf("race").forGetter(s -> s.race),
            named(Faith.values(), Faith::id).listOf(1, 32).fieldOf("faiths").forGetter(s -> s.faiths)).apply(i, PlaceStructure::new));

    private final Kind kind;
    private final Race race;
    private final List<Faith> faiths;

    private PlaceStructure(StructureSettings settings, Kind kind, Race race, List<Faith> faiths) {
        super(settings);
        this.kind = kind;
        this.race = race;
        this.faiths = faiths;
    }

    Kind kind() {
        return this.kind;
    }

    @Override
    public StructureType<?> type() {
        return Builds.STRUCTURE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (this.kind == Kind.KINGDOM) return kingdom(context);
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ(), sea = context.chunkGenerator().getSeaLevel();
        if (!context.validBiome().test(context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(sea + 12), QuartPos.fromBlock(z)))) return Optional.empty();
        Relief relief = new Relief(context.chunkGenerator(), context.randomState(), context.heightAccessor());
        BlockPos seat = Survey.seat(this.kind, this.race, relief, sea, x, z);
        if (seat == null || seat.getY() + 100 > context.heightAccessor().getMaxY()) return Optional.empty();
        BlockPos centre = Design.lean(this.kind, this.race, relief, seat, sea);
        long random = context.random().nextLong();
        // the smaller gives way to the bigger
        for (Kind bigger : Kind.values()) if (bigger.rank() > this.kind.rank() && Claims.near(context, bigger, centre, this.kind.radius + 24)) return Optional.empty();
        if (!Claims.asking() && !Frontier.free(context.chunkGenerator(), PlacePiece.box(this.kind, centre))) return Optional.empty();
        Faith faith = this.faiths.get((int) Math.floorMod(random >> 13, (long) this.faiths.size()));
        // who only asks where it would stand does not need to know what it is like
        var biome = context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(centre.getX()), QuartPos.fromBlock(centre.getY() + 4), QuartPos.fromBlock(centre.getZ()));
        long seed = Claims.asking() ? Places.FRESH : Design.choose(this.kind, this.race, relief, centre, sea, Design.soil(biome), Design.woods(biome), random, null);
        return Optional.of(new GenerationStub(centre, pieces -> pieces.addPiece(new PlacePiece(this.kind, this.race, faith, centre, seed))));
    }

    /** The part of a kingdom that lies around this chunk. */
    private static Optional<GenerationStub> kingdom(GenerationContext context) {
        ClusterPlacement cluster = Claims.cluster(context);
        ChunkPos here = context.chunkPos(), middle = cluster == null ? null : cluster.middle(context.seed(), here.x(), here.z());
        Claims.Court court = middle == null ? null : Claims.court(context, middle);
        if (court == null) return Optional.empty();
        List<BoundingBox> boxes = boxes(court);
        int mask = Claims.asking() ? -1 : decide(context, middle, court);
        if ((mask & 1) == 0) return Optional.empty();
        List<StructurePiece> parts = new ArrayList<>();
        for (int i = 0; i < boxes.size(); i++) {
            if ((mask >> i & 1) == 0) continue;
            BoundingBox part = part(here, boxes.get(i));
            if (part != null) parts.add(new PlacePiece(i == 0 ? court.capital() : court.vassals().get(i - 1).realm(), part));
            if (i == 0) continue;
            // and the road between them
            BoundingBox way = part(here, RoadPiece.box(court.capital(), court.vassals().get(i - 1)));
            if (way != null) parts.add(new RoadPiece(court.capital(), court.vassals().get(i - 1), way));
        }
        if (parts.isEmpty()) return Optional.empty();
        return Optional.of(new GenerationStub(court.capital().centre(), pieces -> parts.forEach(pieces::addPiece)));
    }

    /** the capital first, and then its villages */
    private static List<BoundingBox> boxes(Claims.Court court) {
        List<BoundingBox> boxes = new ArrayList<>();
        boxes.add(PlacePiece.box(Kind.KINGDOM, court.capital().centre()));
        for (Claims.Vassal v : court.vassals()) boxes.add(PlacePiece.box(v.realm().kind(), v.realm().centre()));
        return boxes;
    }

    /** which parts of a kingdom may stand, one bit for each; the first answer holds for ever */
    static int decide(GenerationContext context, ChunkPos middle, Claims.Court court) {
        List<BoundingBox> boxes = boxes(court);
        return Frontier.crown(context.chunkGenerator(), middle, boxes, ClusterPlacement.all(middle).stream().filter(c -> part(c, boxes.getFirst()) != null).toList());
    }

    /** the chunks that belong to one beginning, as far as they are in the whole */
    private static BoundingBox part(ChunkPos start, BoundingBox whole) {
        int half = ClusterPlacement.PITCH / 2, x0 = Math.max(whole.minX(), start.x() - half << 4), z0 = Math.max(whole.minZ(), start.z() - half << 4), x1 = Math.min(whole.maxX(), (start.x() + half << 4) + 15), z1 = Math.min(whole.maxZ(), (start.z() + half << 4) + 15);
        return x0 > x1 || z0 > z1 ? null : new BoundingBox(x0, whole.minY(), z0, x1, whole.maxY(), z1);
    }
}
