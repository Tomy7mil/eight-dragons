package dragonrealms.people;

import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Where to find something worth the walk: other realms that somebody has been to, dungeons, and the lairs of the great ones. */
final class Hints {
    private static final String KEY = "people.dragon_realms.hint.";
    /** what there is to tell of each part of the pack */
    private static final Set<String> TOLD = Set.of("dragon_dungeons", "olympus_wrath", "iceandfire");
    /** how far they have heard of, in steps of how far these places are from each other */
    private static final int REACH = 2;

    private Hints() {
    }

    @Nullable
    static Component any(ServerPlayer player, Citizen who) {
        var dice = who.getRandom();
        ServerLevel level = player.level();
        // everybody has heard of the closest capital
        var crown = dragonrealms.build.Crowns.closest(level, who.blockPosition());
        if (crown != null && crown.capital() != null && !crown.capital().equals(who.realm()) && dice.nextInt(5) == 0) return Component.translatable(KEY + "realm.kingdom", crown.capital().name(), crown.capital().race().title(), where(who.position(), crown.capital().centre()));
        if (dice.nextInt(3) == 0) {
            List<Realm> others = Realms.of(level).all().stream().filter(r -> !r.equals(who.realm())).toList();
            if (!others.isEmpty()) {
                Realm other = others.get(dice.nextInt(others.size()));
                return Component.translatable(KEY + "realm." + other.kind().id(), other.name(), other.race().title(), where(who.position(), other.centre()));
            }
        }
        if (who.town() == null) return null;
        if (who.town().places == null) who.town().places = around(level, who.town().realm.centre());
        List<Place> places = who.town().places;
        if (places.isEmpty()) return null;
        // more often of what is close
        Place place = places.get(Math.min(dice.nextInt(places.size()), dice.nextInt(places.size())));
        Identifier id = place.id;
        boolean dungeon = id.getNamespace().equals("dragon_dungeons");
        Component name = Component.translatable(dungeon ? "structure." + id.getNamespace() + "." + id.getPath() : "people.dragon_realms.place." + id.getNamespace() + "." + id.getPath());
        return Component.translatable(KEY + (dungeon ? "dungeon" : id.getNamespace().equals("iceandfire") ? "lair" : "boss"), name, where(who.position(), place.at));
    }

    private static List<Place> seen = List.of();
    private static BlockPos seenFrom;

    /** The same for those who belong to no place: what there is around here. */
    @Nullable
    static Component around(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        var dice = who.getRandom();
        if (dice.nextInt(3) == 0) {
            Component any = any(player, who);
            if (any != null) return any;
        }
        if (seenFrom == null || seenFrom.distSqr(who.blockPosition()) > 400 * 400) {
            seen = around(level, who.blockPosition());
            seenFrom = who.blockPosition();
        }
        if (seen.isEmpty()) return any(player, who);
        Place place = seen.get(Math.min(dice.nextInt(seen.size()), dice.nextInt(seen.size())));
        boolean dungeon = place.id.getNamespace().equals("dragon_dungeons");
        Component name = Component.translatable(dungeon ? "structure." + place.id.getNamespace() + "." + place.id.getPath() : "people.dragon_realms.place." + place.id.getNamespace() + "." + place.id.getPath());
        return Component.translatable(KEY + (dungeon ? "dungeon" : place.id.getNamespace().equals("iceandfire") ? "lair" : "boss"), name, where(who.position(), place.at));
    }

    static void clear() {
        seen = List.of();
        seenFrom = null;
    }

    /** What people have heard of. */
    record Place(Identifier id, BlockPos at) {
    }

    /**
     * The closest place of every kind where the world may have put one, by the land it needs. Not more than hearsay: asking the game for sure
     * would work out whole mountains and stop everything for a second.
     */
    private static List<Place> around(ServerLevel level, BlockPos from) {
        List<Place> all = new ArrayList<>();
        var state = level.getChunkSource().getGeneratorState();
        var biomes = level.getChunkSource().getGenerator().getBiomeSource().createCachingResolver(state.randomState());
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement spread)) continue;
            var entries = set.value().structures();
            if (entries.stream().anyMatch(e -> e.structure().unwrapKey().filter(k -> TOLD.contains(k.identifier().getNamespace())).isEmpty())) continue;
            Place best = null;
            double close = Double.MAX_VALUE;
            for (int x = -REACH; x <= REACH; x++)
                for (int z = -REACH; z <= REACH; z++) {
                    ChunkPos chunk = spread.getPotentialStructureChunk(state.getLevelSeed(), (from.getX() >> 4) + x * spread.spacing(), (from.getZ() >> 4) + z * spread.spacing());
                    BlockPos at = new BlockPos(chunk.getMiddleBlockX(), 70, chunk.getMiddleBlockZ());
                    double far = at.distSqr(from);
                    if (far >= close || far < 120 * 120 || !spread.applyAdditionalChunkRestrictions(chunk.x(), chunk.z(), state.getLevelSeed())) continue;
                    Holder<Biome> land = biomes.getNoiseBiome(QuartPos.fromBlock(at.getX()), QuartPos.fromBlock(at.getY()), QuartPos.fromBlock(at.getZ()));
                    var fits = entries.stream().filter(e -> e.structure().value().biomes().contains(land)).toList();
                    // several could be there: nobody knows which
                    if (fits.size() != 1) continue;
                    close = far;
                    best = new Place(fits.getFirst().structure().unwrapKey().orElseThrow().identifier(), at);
                }
            if (best != null) all.add(best);
        }
        all.sort(java.util.Comparator.comparingDouble(p -> p.at.distSqr(from)));
        return all;
    }

    /** "To the north, some 400 paces away" */
    static Component where(Vec3 from, BlockPos to) {
        return where(from, to, 50);
    }

    /** The same for what is close. */
    static Component steps(Vec3 from, BlockPos to) {
        return where(from, to, 5);
    }

    private static Component where(Vec3 from, BlockPos to, int round) {
        double x = to.getX() - from.x, z = to.getZ() - from.z;
        int side = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(x, -z)) / 45), 8);
        return Component.translatable(KEY + "where", Component.translatable(KEY + "side." + side), Math.max(round, Math.round(Math.hypot(x, z) / round) * round));
    }
}
