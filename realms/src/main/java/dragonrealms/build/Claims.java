package dragonrealms.build;

import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Whose land it is, before anything is built: cities come first, then towns, then hamlets, and then everything else that stands on the ground. */
public final class Claims {
    private record Seat(int source, long seed, Kind kind, long chunk) {
    }

    private static final Map<Seat, BlockPos> SEATS = new ConcurrentHashMap<>();
    private static final BlockPos NOBODY = BlockPos.ZERO.below(9999);

    private Claims() {
    }

    /** Something of others would stand in a village or a city. */
    public static boolean taken(Structure other, Structure.GenerationContext context, BlockPos at) {
        if (other instanceof PlaceStructure) return false;
        if (other.step() == GenerationStep.Decoration.SURFACE_STRUCTURES || Grounds.opens(other, context)) for (Kind kind : Kind.values()) if (near(context, kind, at, 44)) return true;
        return Grounds.taken(other, context, at);
    }

    static String set(Kind kind) {
        return switch (kind) {
            case HAMLET -> "hamlets";
            case TOWN -> "towns";
            case CITY -> "cities";
            case KINGDOM -> "kingdoms";
            case BIG_HAMLET -> "big_hamlets";
            case INN -> "inns";
        };
    }

    /** a place of that kind reaches closer to a point than so many blocks */
    static boolean near(Structure.GenerationContext context, Kind kind, BlockPos at, int margin) {
        var sets = context.registryAccess().lookup(Registries.STRUCTURE_SET).orElse(null);
        Holder.Reference<StructureSet> set = sets == null ? null : sets.get(ResourceKey.create(Registries.STRUCTURE_SET, Identifier.fromNamespaceAndPath("dragon_realms", set(kind)))).orElse(null);
        if (set == null || !(set.value().placement() instanceof RandomSpreadStructurePlacement spread)) return false;
        int reach = Places.reach(kind) + margin, chunks = kind == Kind.KINGDOM ? ClusterPlacement.PITCH * ClusterPlacement.REACH + 5 + margin / 16 : (reach + 48) / 16 + 1, x = at.getX() >> 4, z = at.getZ() >> 4, space = spread.spacing();
        for (int a = Math.floorDiv(x - chunks, space); a <= Math.floorDiv(x + chunks, space); a++) for (int b = Math.floorDiv(z - chunks, space); b <= Math.floorDiv(z + chunks, space); b++) {
            ChunkPos there = spread.getPotentialStructureChunk(context.seed(), a * space, b * space);
            if (Math.max(Math.abs(there.x() - x), Math.abs(there.z() - z)) > chunks) continue;
            BlockPos centre = seat(context, set.value(), kind, there);
            if (centre == NOBODY) continue;
            if (kind == Kind.KINGDOM) {
                Court court = court(context, there);
                int mask = Frontier.verdict(context.chunkGenerator(), there);
                if (court == null || (mask & 1) == 0) continue;
                for (int i = 0; i < court.vassals.size(); i++) {
                    Realm v = court.vassals.get(i).realm;
                    if ((mask >> i + 1 & 1) != 0 && Math.hypot(v.centre().getX() - at.getX(), v.centre().getZ() - at.getZ()) < Places.reach(v.kind()) + margin) return true;
                }
            }
            if (Math.hypot(centre.getX() - at.getX(), centre.getZ() - at.getZ()) < reach) return true;
        }
        return false;
    }

    /** while somebody only asks where something would stand, it does not matter what has been made already */
    private static final ThreadLocal<Boolean> ASKING = ThreadLocal.withInitial(() -> false);

    static <T> T ask(java.util.function.Supplier<T> question) {
        boolean before = ASKING.get();
        ASKING.set(true);
        try {
            return question.get();
        } finally {
            ASKING.set(before);
        }
    }

    static boolean asking() {
        return ASKING.get();
    }

    private static StructureSet set(Structure.GenerationContext context, Kind kind) {
        var sets = context.registryAccess().lookup(Registries.STRUCTURE_SET).orElse(null);
        return sets == null ? null : sets.get(ResourceKey.create(Registries.STRUCTURE_SET, Identifier.fromNamespaceAndPath("dragon_realms", set(kind)))).map(Holder::value).orElse(null);
    }

    static ClusterPlacement cluster(Structure.GenerationContext context) {
        StructureSet set = set(context, Kind.KINGDOM);
        return set != null && set.placement() instanceof ClusterPlacement cluster ? cluster : null;
    }

    /** a village that belongs to a capital, and the gate that its road comes from */
    record Vassal(Realm realm, Rotation gate) {
    }

    record Court(Realm capital, List<Vassal> vassals) {
    }

    private static final Map<Seat, Optional<Court>> CAPITALS = new ConcurrentHashMap<>();

    /** The kingdom that is looked for in this chunk, of which lineage and faith it is, or null if there is no land for one. */
    static Court court(Structure.GenerationContext context, ChunkPos chunk) {
        Seat key = new Seat(System.identityHashCode(context.biomeSource()), context.seed(), Kind.KINGDOM, chunk.pack());
        Optional<Court> known = CAPITALS.get(key);
        if (known != null) return known.orElse(null);
        Court court = null;
        int x = chunk.getMiddleBlockX(), z = chunk.getMiddleBlockZ(), sea = context.chunkGenerator().getSeaLevel();
        var biome = context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(sea + 12), QuartPos.fromBlock(z));
        LegacyRandomSource dice = new LegacyRandomSource(context.seed() ^ chunk.x() * 341873128712L ^ chunk.z() * 132897987541L ^ 0xC0201L);
        List<Crowns.Crown> fit = Crowns.ALL.stream().filter(c -> biome.is(TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("dragon_realms", "has_structure/kingdom_" + c.id())))).toList();
        if (!fit.isEmpty()) {
            Crowns.Crown crown = fit.get(dice.nextInt(fit.size()));
            Relief relief = new Relief(context.chunkGenerator(), context.randomState(), context.heightAccessor());
            BlockPos centre = Survey.seat(Kind.KINGDOM, crown.race(), relief, sea, x, z);
            if (centre != null && centre.getY() + 130 <= context.heightAccessor().getMaxY()) {
                // one that was decided on or begun before version 20 is drawn as it was then, to its last chunk
                boolean old = Frontier.edition(context.chunkGenerator(), chunk) < 20;
                Design.Soil soil = Design.soil(biome);
                boolean woods = Design.woods(biome);
                long random = dice.nextLong();
                Realm capital = new Realm(Kind.KINGDOM, crown.race(), crown.faith(), centre, old ? Places.stamp(random) : Design.choose(Kind.KINGDOM, crown.race(), relief, centre, sea, soil, woods, random, null));
                List<Vassal> vassals = new ArrayList<>();
                int cover = ClusterPlacement.PITCH * ClusterPlacement.REACH * 16 + 56 - Places.reach(Kind.HAMLET);
                for (Rotation gate : CityShape.openings(Kind.KINGDOM, capital.seed()).stream().map(Outline.Gate::turn).toList()) {
                    int[] exit = Road.exit(capital.seed(), gate);
                    double far = Math.hypot(exit[0], exit[1]);
                    for (int t = 0; t < 4; t++) {
                        double out = (318 + t * 14) / far, side = (dice.nextInt(81) - 40) / far;
                        BlockPos seat = Survey.seat(Kind.HAMLET, crown.race(), relief, sea, centre.getX() + (int) (exit[0] * out - exit[1] * side), centre.getZ() + (int) (exit[1] * out + exit[0] * side));
                        if (seat == null || Math.max(Math.abs(seat.getX() - x), Math.abs(seat.getZ() - z)) > cover || seat.getY() + 100 > context.heightAccessor().getMaxY()) continue;
                        if (vassals.stream().anyMatch(o -> o.realm.centre().distSqr(seat) < 150 * 150)) continue;
                        random = dice.nextLong();
                        vassals.add(new Vassal(new Realm(Kind.HAMLET, crown.race(), crown.faith(), seat, old ? Places.stamp(random) : Design.choose(Kind.HAMLET, crown.race(), relief, seat, sea, soil, woods, random, null)), gate));
                        break;
                    }
                }
                court = new Court(capital, List.copyOf(vassals));
            }
        }
        if (CAPITALS.size() > 512) CAPITALS.clear();
        CAPITALS.put(key, Optional.ofNullable(court));
        return court;
    }

    private static BlockPos seat(Structure.GenerationContext context, StructureSet set, Kind kind, ChunkPos chunk) {
        Seat key = new Seat(System.identityHashCode(context.biomeSource()), context.seed(), kind, chunk.pack());
        BlockPos known = SEATS.get(key);
        if (known != null) return known;
        BlockPos found = NOBODY;
        for (StructureSet.StructureSelectionEntry entry : set.structures()) {
            Structure structure = entry.structure().value();
            Structure.GenerationContext its = new Structure.GenerationContext(context.registryAccess(), context.chunkGenerator(), context.biomeSource(), context.climateSampler(), context.randomState(), context.structureTemplateManager(), context.seed(), chunk, context.heightAccessor(), structure.biomes()::contains);
            Optional<Structure.GenerationStub> stub = ask(() -> structure.findValidGenerationPoint(its));
            if (stub.isEmpty()) continue;
            found = stub.get().position();
            break;
        }
        if (SEATS.size() > 4096) SEATS.clear();
        SEATS.put(key, found);
        return found;
    }
}
