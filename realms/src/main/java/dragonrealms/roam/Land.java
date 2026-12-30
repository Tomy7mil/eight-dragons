package dragonrealms.roam;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Realms;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where strangers may put their hands. What a player has built is sacred: from this version on every part of the world in which a player puts a block is remembered,
 * and besides nobody touches anything close to things that were made by hands (which is all that is left of what was built before).
 */
final class Land extends SavedData {
    /** blocks around anything made by hands or put by a player in which nothing is touched */
    static final int FAR = 24;
    private static final Codec<List<Long>> LONGS = Codec.LONG.listOf();
    /** in worlds from before version 27 there is only the first of the three lists */
    private static final Codec<Land> CODEC = Codec.withAlternative(RecordCodecBuilder.create(i -> i.group(LONGS.fieldOf("touched").forGetter(l -> List.copyOf(l.touched)), LONGS.optionalFieldOf("placed", List.of()).forGetter(l -> List.copyOf(l.placed)),
            LONGS.optionalFieldOf("ours", List.of()).forGetter(l -> List.copyOf(l.ours))).apply(i, Land::new)), LONGS.xmap(l -> new Land(l, List.of(), List.of()), l -> List.copyOf(l.touched)));
    private static final SavedDataType<Land> TYPE = new SavedDataType<>(DragonRealms.id("land"), Land::new, CODEC, null);
    /** more than this nobody keeps in mind */
    private static final int MOST = 120000;
    /** cubes of 16 blocks in which a player has put something */
    private final LongOpenHashSet touched = new LongOpenHashSet();
    /** single blocks that look as if they had always been there, and were put there by a player; and what companions have put into the rock to shore it up, which is nobody's house */
    private final LongOpenHashSet placed = new LongOpenHashSet(), ours = new LongOpenHashSet();
    private static final Map<Block, Boolean> MADE = new IdentityHashMap<>();

    /** what has been found out lately, by quarters of a cube; not kept */
    private record Answer(boolean free, long until) {
    }

    private final Map<Long, Answer> asked = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Answer> eldest) {
            return this.size() > 256;
        }
    };

    private Land() {
    }

    private Land(List<Long> touched, List<Long> placed, List<Long> ours) {
        this.touched.addAll(touched);
        this.placed.addAll(placed);
        this.ours.addAll(ours);
    }

    static Land of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** A player has put something there. */
    static void mark(ServerLevel level, BlockPos at) {
        Land land = of(level);
        BlockState state = level.getBlockState(at);
        land.ours.remove(at.asLong());
        if (!state.isAir() && !hands(state) && land.placed.size() < MOST && land.placed.add(at.asLong())) land.setDirty();
        if (!land.touched.add(SectionPos.asLong(at))) return;
        land.asked.clear();
        for (Party p : Parties.of(level).all()) p.land.clear();
        land.setDirty();
    }

    /** What stood there is gone. */
    static void gone(ServerLevel level, BlockPos at) {
        Land land = of(level);
        if (land.placed.remove(at.asLong()) | land.ours.remove(at.asLong())) land.setDirty();
    }

    /** Companions have shored something up with this. */
    static void shore(ServerLevel level, BlockPos at) {
        Land land = of(level);
        if (land.ours.size() < MOST && land.ours.add(at.asLong())) land.setDirty();
    }

    /** Whether somebody has put this very block there, as far as anybody knows. */
    static boolean built(ServerLevel level, BlockPos at, BlockState state) {
        Land land = of(level);
        return hands(state) ? !land.ours.contains(at.asLong()) : !land.placed.isEmpty() && land.placed.contains(at.asLong());
    }

    /** Made by hands, but for the few that also lie deep in the rock: strangers are more careful than one's own people. */
    static boolean hands(BlockState state) {
        return made(state) && !state.is(Blocks.SMOOTH_BASALT) && !state.is(Blocks.MOSS_CARPET) && !state.is(Blocks.PALE_MOSS_CARPET);
    }

    /** Whether the world may be changed at all. */
    static boolean allowed(ServerLevel level) {
        return RoamConfig.TOUCH.get() && level.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    /** Made by hands: it does not grow or lie anywhere by itself. */
    static boolean made(BlockState state) {
        if (state.isAir()) return false;
        return MADE.computeIfAbsent(state.getBlock(), Land::made);
    }

    private static final String[] WORDS = {"planks", "brick", "torch", "lantern", "polished", "smooth_", "cut_", "chiseled", "glass", "concrete", "carpet", "wool", "rail", "ladder", "scaffold", "furnace", "table", "lectern", "barrel", "crate", "pillar", "tile", "lamp", "stripped", "hopper", "piston",
            "dispenser", "dropper", "observer", "repeater", "comparator", "lever", "farmland", "dirt_path", "loom", "anvil", "grindstone", "stonecutter", "beacon", "conduit", "jukebox", "note_block", "target", "flower_pot", "potted", "banner", "shelf", "chain", "bell", "bars", "cauldron", "composter", "hay_block"};

    private static boolean made(Block block) {
        if (block instanceof AbstractBedBlock || block instanceof ChestBlock || block instanceof AbstractFurnaceBlock || block instanceof AbstractCandleBlock || block instanceof CropBlock || block instanceof StemBlock || block instanceof BaseRailBlock || block instanceof SignBlock || block instanceof DoorBlock || block instanceof TrapDoorBlock
                || block instanceof FenceBlock || block instanceof FenceGateBlock || block instanceof StairBlock || block instanceof SlabBlock || block instanceof WallBlock || block instanceof ButtonBlock || block instanceof BasePressurePlateBlock || block instanceof RedstoneWireBlock) return true;
        BlockState state = block.defaultBlockState();
        if (state.is(BlockTags.CAMPFIRES) || state.is(BlockTags.SHULKER_BOXES) || state.is(BlockTags.GLAZED_TERRACOTTA) || state.is(BlockTags.PORTALS)) return true;
        String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (id.equals("cobblestone") || id.equals("cobbled_deepslate") || id.endsWith("_block") && (id.startsWith("iron") || id.startsWith("gold") || id.startsWith("diamond") || id.startsWith("emerald") || id.startsWith("copper") || id.startsWith("coal") || id.startsWith("lapis") || id.startsWith("redstone"))) return true;
        for (String word : WORDS) if (id.contains(word)) return true;
        return false;
    }

    /**
     * Whether there is only wild land around: nothing of a player, nothing made by hands, no place and no ruin.
     *
     * @param own what the party has put there itself, which does not count
     */
    static boolean free(ServerLevel level, BlockPos at, LongSet own) {
        Land land = of(level);
        long key = BlockPos.asLong(at.getX() >> 2, at.getY() >> 2, at.getZ() >> 2);
        Answer known = own.isEmpty() ? land.asked.get(key) : null;
        if (known != null && known.until > level.getGameTime()) return known.free;
        boolean free = land.look(level, at, own);
        if (own.isEmpty()) land.asked.put(key, new Answer(free, level.getGameTime() + 600));
        return free;
    }

    static boolean free(ServerLevel level, BlockPos at) {
        return free(level, at, LongSets.EMPTY_SET);
    }

    /** For a party that has put something there itself: what it has found out holds for a while too. */
    static boolean free(ServerLevel level, BlockPos at, Party who) {
        if (who.own.isEmpty()) return free(level, at, who.own);
        long key = BlockPos.asLong(at.getX() >> 2, at.getY() >> 2, at.getZ() >> 2), now = level.getGameTime();
        Long known = who.land.get(key);
        if (known != null && Math.abs(known) > now) return known > 0;
        boolean free = free(level, at, who.own);
        if (who.land.size() > 400) who.land.clear();
        who.land.put(key, free ? now + 300 : -now - 300);
        return free;
    }

    private boolean look(ServerLevel level, BlockPos at, LongSet own) {
        if (Realms.of(level).at(Vec3.atCenterOf(at)) != null) return false;
        int x0 = at.getX() - FAR >> 4, x1 = at.getX() + FAR >> 4, z0 = at.getZ() - FAR >> 4, z1 = at.getZ() + FAR >> 4, y0 = Math.max(level.getMinSectionY(), at.getY() - FAR >> 4), y1 = Math.min(level.getMaxSectionY(), at.getY() + FAR >> 4);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = y0; y <= y1; y++) if (this.touched.contains(SectionPos.asLong(x, y, z))) return false;
        if (level.structureManager().getAllStructuresAt(at).entrySet().stream().anyMatch(e -> {
            var start = level.structureManager().getStructureAt(at, e.getKey());
            return start != null && !start.getPieces().isEmpty();
        })) return false;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) return false;
            for (int y = y0; y <= y1; y++) {
                LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(y));
                if (section.hasOnlyAir() || !section.maybeHas(Land::made)) continue;
                for (int i = 0; i < 4096; i++) {
                    int bx = (x << 4) + (i & 15), bz = (z << 4) + (i >> 4 & 15), by = (y << 4) + (i >> 8);
                    int dx = bx - at.getX(), dy = by - at.getY(), dz = bz - at.getZ();
                    if (dx * dx + dy * dy + dz * dz > FAR * FAR || !made(section.getBlockState(i & 15, i >> 8, i >> 4 & 15))) continue;
                    if (!own.contains(BlockPos.asLong(bx, by, bz))) return false;
                }
            }
        }
        return true;
    }

    static void clear() {
        MADE.clear();
    }
}
