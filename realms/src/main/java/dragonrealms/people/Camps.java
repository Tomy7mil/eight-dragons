package dragonrealms.people;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.build.Wilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Who lives in the camps of the woods: a handful of bandits around the fire. Once they are all dead the camp is empty for some days, until others find it. */
final class Camps extends SavedData {
    /** blocks from the closest player: they are there within the first one, and gone past the second one */
    private static final int COME = 72, GO = 120, REACH = 7;
    /** days that a camp stays empty */
    static final int EMPTY = 12;

    /** @param left how many there still are, @param day when the last one fell, if there is none */
    private record Camp(BlockPos at, int left, int day) {
        static final Codec<Camp> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("at").forGetter(Camp::at), Codec.INT.fieldOf("left").forGetter(Camp::left), Codec.INT.optionalFieldOf("day", 0).forGetter(Camp::day)).apply(i, Camp::new));
    }

    private static final SavedDataType<Camps> TYPE = new SavedDataType<>(DragonRealms.id("camps"), Camps::new, Camp.CODEC.listOf().xmap(Camps::new, c -> List.copyOf(c.all.values())), null);

    private final Map<BlockPos, Camp> all = new HashMap<>();
    /** who is there now */
    private static final Map<BlockPos, List<Citizen>> HERE = new HashMap<>();

    private Camps() {
    }

    private Camps(List<Camp> camps) {
        for (Camp c : camps) this.all.put(c.at, c);
    }

    static void clear() {
        HERE.clear();
    }

    static List<Citizen> folk(BlockPos camp) {
        return HERE.getOrDefault(camp, List.of());
    }

    /** Every couple of seconds. */
    static void tick(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD || !PeopleConfig.CAMPS.get()) return;
        for (Map.Entry<BlockPos, List<Citizen>> e : List.copyOf(HERE.entrySet())) tend(level, e.getKey(), e.getValue());
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            for (BlockPos camp : around(level, player)) if (!HERE.containsKey(camp) && flat(player, camp) < COME) fill(level, camp);
        }
    }

    /** The middles of the camps that begin in one of the chunks close by. */
    private static List<BlockPos> around(ServerLevel level, ServerPlayer player) {
        Structure kind = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Wilds.BANDIT_CAMP);
        if (kind == null) return List.of();
        List<BlockPos> all = new ArrayList<>();
        int cx = player.getBlockX() >> 4, cz = player.getBlockZ() >> 4;
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx + x, cz + z);
            StructureStart start = chunk == null ? null : chunk.getStartForStructure(kind);
            if (start != null && !start.getPieces().isEmpty()) all.add(start.getBoundingBox().getCenter().atY(0));
        }
        return all;
    }

    private static double flat(ServerPlayer player, BlockPos at) {
        return Math.hypot(player.getX() - at.getX(), player.getZ() - at.getZ());
    }

    private static void tend(ServerLevel level, BlockPos camp, List<Citizen> here) {
        Camps camps = level.getDataStorage().computeIfAbsent(TYPE);
        int fallen = 0;
        for (Citizen c : List.copyOf(here)) if (!c.isAlive() || c.isRemoved()) {
            here.remove(c);
            if (c.isDeadOrDying() || c.getRemovalReason() == Entity.RemovalReason.KILLED) fallen++;
        }
        if (fallen > 0) {
            Camp now = camps.all.get(camp);
            int left = Math.max(0, now.left - fallen);
            camps.all.put(camp, new Camp(camp, left, Minds.day(level)));
            camps.setDirty();
        }
        if (level.players().stream().anyMatch(p -> !p.isSpectator() && flat(p, camp) < GO)) return;
        for (Citizen c : here) c.discard();
        HERE.remove(camp);
    }

    private static BlockPos ground(ServerLevel level, BlockPos camp) {
        return level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, camp);
    }

    private static void fill(ServerLevel level, BlockPos camp) {
        if (!level.isPositionEntityTicking(camp)) return;
        Camps camps = level.getDataStorage().computeIfAbsent(TYPE);
        Camp now = camps.all.get(camp);
        if (now == null || now.left == 0 && Minds.day(level) - now.day >= EMPTY) {
            now = new Camp(camp, 4 + level.getRandom().nextInt(3), 0);
            camps.all.put(camp, now);
            camps.setDirty();
        }
        List<Citizen> here = new ArrayList<>();
        BlockPos fire = ground(level, camp);
        for (int i = 0; i < now.left; i++) {
            // around the fire, on the floor of the camp and not on the roofs of the tents
            BlockPos at = null;
            for (int n = 0; n < 16 && at == null; n++) {
                double turn = level.getRandom().nextDouble() * Math.PI * 2, far = 3 + level.getRandom().nextDouble() * 7;
                BlockPos p = Room.start(level, fire.offset((int) (Math.cos(turn) * far), 0, (int) (Math.sin(turn) * far)));
                if (p != null && Math.abs(p.getY() - fire.getY()) <= 1 && level.canSeeSky(p)) at = p;
            }
            Citizen one = at == null ? null : Bandit.at(level, at);
            if (one == null) continue;
            one.leaves = Long.MAX_VALUE;
            here.add(one);
        }
        HERE.put(camp, here);
    }
}
