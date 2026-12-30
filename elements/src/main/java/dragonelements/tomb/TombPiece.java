package dragonelements.tomb;

import com.iafenvoy.iceandfire.IceAndFire;
import com.mojang.logging.LogUtils;
import dragonelements.tomb.draw.Dice;
import dragonelements.tomb.draw.Sketch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.TagValueInput;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Copies the drawing of a {@link Tomb} into the world, chunk by chunk, puts its feet on the ground and leads the way in to it. */
public final class TombPiece extends StructurePiece {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** how far the way to the door may go on, down or up to where the ground is */
    private static final int STEPS = 14;
    private static final Map<String, BlockState> KNOWN = new ConcurrentHashMap<>();

    private record Key(Tomb tomb, long seed) {
    }

    /** the drawings that chunks nearby are still asking for; several threads build the world */
    private static final Map<Key, Sketch> DRAWN = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Sketch> eldest) {
            return this.size() > 4;
        }
    };

    private final Tomb tomb;
    private final BlockPos centre;
    private final Rotation turn;
    private final long seed;

    TombPiece(Tomb tomb, BlockPos centre, Rotation turn, long seed) {
        super(TombStructure.PIECE.get(), 0, box(tomb, centre, turn));
        this.tomb = tomb;
        this.centre = centre;
        this.turn = turn;
        this.seed = seed;
    }

    TombPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(TombStructure.PIECE.get(), tag);
        this.tomb = Tomb.valueOf(tag.getStringOr("tomb", Tomb.FIRE.name()));
        this.centre = BlockPos.of(tag.getLongOr("centre", 0));
        this.turn = Rotation.valueOf(tag.getStringOr("turn", Rotation.NONE.name()));
        this.seed = tag.getLongOr("seed", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("tomb", this.tomb.name());
        tag.putLong("centre", this.centre.asLong());
        tag.putString("turn", this.turn.name());
        tag.putLong("seed", this.seed);
    }

    /** all of the drawing, and the way that leads to it */
    private static BoundingBox box(Tomb tomb, BlockPos c, Rotation turn) {
        int r = tomb.radius();
        BlockPos way = tomb.place == Tomb.Place.SEA ? BlockPos.ZERO : door(tomb, STEPS).rotate(turn);
        return new BoundingBox(c.getX() - r, c.getY() - tomb.down(), c.getZ() - r, c.getX() + r, c.getY() + tomb.up(), c.getZ() + r).encapsulate(c.offset(way));
    }

    /** So far in front of where one comes in, as it is drawn. */
    static BlockPos door(Tomb tomb, int far) {
        return tomb == Tomb.EARTH ? new BlockPos(tomb.front + far, 0, tomb.side) : new BlockPos(tomb.side, 0, tomb.front + far);
    }

    /** Now and here, whatever the ground is like. */
    public static void build(ServerLevel level, Tomb tomb, BlockPos centre, Rotation turn, long seed) {
        TombPiece piece = new TombPiece(tomb, centre, turn, seed);
        BoundingBox box = piece.getBoundingBox();
        ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(c -> {
            level.getChunk(c.x(), c.z());
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), new BoundingBox(c.getMinBlockX(), level.getMinY(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxY(), c.getMaxBlockZ()), c, centre);
        });
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), Math.max(level.getMinY(), box.minY()), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (joins(state)) level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** Its look depends on what is beside it. */
    private static boolean joins(BlockState state) {
        return state.getBlock() instanceof WallBlock || state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof LeavesBlock;
    }

    private Sketch sketch() {
        synchronized (DRAWN) {
            return DRAWN.computeIfAbsent(new Key(this.tomb, this.seed), k -> k.tomb.draw(k.seed));
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        Sketch s = this.sketch();
        BlockState[] blocks = new BlockState[s.names().size()];
        for (int i = 1; i < blocks.length; i++) blocks[i] = state(s.names().get(i)).rotate(this.turn);
        Rotation back = this.turn == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : this.turn == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : this.turn;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(this.centre.getX() - s.radius, chunkBox.minX()); x <= Math.min(this.centre.getX() + s.radius, chunkBox.maxX()); x++)
            for (int z = Math.max(this.centre.getZ() - s.radius, chunkBox.minZ()); z <= Math.min(this.centre.getZ() + s.radius, chunkBox.maxZ()); z++) {
                BlockPos local = new BlockPos(x - this.centre.getX(), 0, z - this.centre.getZ()).rotate(back);
                this.column(level, s, blocks, pos, x, z, local.getX(), local.getZ());
            }
        if (this.tomb.place != Tomb.Place.SEA) this.way(level, chunkBox, pos);
        Dice dice = new Dice(this.seed ^ 0x6A09E667F3BCC909L);
        for (Sketch.Mark mark : s.marks) {
            BlockPos at = this.centre.offset(new BlockPos(mark.x(), mark.y(), mark.z()).rotate(this.turn));
            String guard = this.tomb.guard(dice);
            if (!chunkBox.isInside(at)) continue;
            if (mark.what().equals("chest")) RandomizableContainer.setBlockEntityLootTable(level, random, at, ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "chest/mausoleum_" + this.tomb.getSerializedName())));
            else if (level.getBlockEntity(at) instanceof SpawnerBlockEntity cage) cage(level, cage, guard);
        }
    }

    /** They come whatever the light is, as the dread does. */
    private static void cage(WorldGenLevel level, SpawnerBlockEntity cage, String guard) {
        CompoundTag tag = new CompoundTag(), data = new CompoundTag(), entity = new CompoundTag(), light = new CompoundTag(), rules = new CompoundTag();
        entity.putString("id", guard.equals(Tomb.TRIDENT) ? "minecraft:drowned" : guard);
        if (guard.equals(Tomb.TRIDENT)) {
            CompoundTag held = new CompoundTag(), hand = new CompoundTag(), drops = new CompoundTag();
            held.putString("id", "minecraft:trident");
            held.putInt("count", 1);
            hand.put("mainhand", held);
            drops.putFloat("mainhand", 0.03F);
            entity.put("equipment", hand);
            entity.put("drop_chances", drops);
        }
        light.putInt("min_inclusive", 0);
        light.putInt("max_inclusive", 15);
        rules.put("block_light_limit", light);
        rules.put("sky_light_limit", light.copy());
        data.put("entity", entity);
        data.put("custom_spawn_rules", rules);
        tag.put("SpawnData", data);
        cage.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
    }

    private void column(WorldGenLevel level, Sketch s, BlockState[] blocks, BlockPos.MutableBlockPos pos, int x, int z, int lx, int lz) {
        int base = this.centre.getY(), foot = 0;
        BlockState lowest = null;
        for (int y = -s.down; y <= s.up; y++) {
            int n = s.number(lx, y, lz);
            if (n == 0 || level.isOutsideBuildHeight(pos.set(x, base + y, z)) || level.getBlockState(pos).is(BlockTags.FEATURES_CANNOT_REPLACE)) continue;
            BlockState state = blocks[n];
            if (lowest == null && !state.isAir()) {
                lowest = state;
                foot = y;
            }
            if (state.isAir() && y > 0 && level.isEmptyBlock(pos)) continue;
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            if (joins(state) && !(level instanceof ServerLevel)) level.getChunk(pos).markPosForPostProcessing(pos);
            else if (!state.getFluidState().isEmpty()) level.scheduleTick(pos.immutable(), state.getFluidState().getType(), 0);
        }
        if (lowest == null || foot > 0 || this.tomb.place == Tomb.Place.END && foot >= 0 || !lowest.isSolidRender() || lowest.getBlock() instanceof FallingBlock || lowest.getBlock() instanceof StairBlock) return;
        // on a slope the foundations can be seen: they are of the same stone
        for (int y = foot - 1; y > foot - (this.tomb.place == Tomb.Place.END ? 8 : 24); y--) {
            if (level.isOutsideBuildHeight(pos.set(x, base + y, z)) || level.getBlockState(pos).is(BlockTags.BLOCKS_MOTION_NO_LEAVES)) break;
            level.setBlock(pos, lowest, Block.UPDATE_CLIENTS);
        }
    }

    /** From where the drawing ends to the ground, down or up; each column looks only at the ground below it. */
    private void way(WorldGenLevel level, BoundingBox chunkBox, BlockPos.MutableBlockPos pos) {
        int base = this.centre.getY();
        Direction in = this.turn.rotate(this.tomb == Tomb.EARTH ? Direction.WEST : Direction.NORTH);
        BlockState stairs = state(this.tomb.stairs), step = state(this.tomb.step);
        for (int k = 1; k <= STEPS; k++) for (int w = -1; w <= 1; w++) {
            BlockPos d = door(this.tomb, k), at = this.centre.offset((this.tomb == Tomb.EARTH ? d.offset(0, 0, w) : d.offset(w, 0, 0)).rotate(this.turn));
            if (at.getX() < chunkBox.minX() || at.getX() > chunkBox.maxX() || at.getZ() < chunkBox.minZ() || at.getZ() > chunkBox.maxZ()) continue;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), down = base + 1 - k, up = base + k;
            if (ground <= down && ground > down - 24) {
                level.setBlock(pos.set(at.getX(), down, at.getZ()), stairs.setValue(StairBlock.FACING, in), Block.UPDATE_CLIENTS);
                for (int y = down - 1; y >= ground; y--) level.setBlock(pos.setY(y), step, Block.UPDATE_CLIENTS);
            } else if (ground > up + 1) {
                level.setBlock(pos.set(at.getX(), up, at.getZ()), stairs.setValue(StairBlock.FACING, in.getOpposite()), Block.UPDATE_CLIENTS);
                for (int y = up + 1; y <= up + 4; y++) level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    // ---- from the names in the drawings to blocks

    private static BlockState state(String name) {
        return KNOWN.computeIfAbsent(name, TombPiece::read);
    }

    private static BlockState read(String name) {
        int open = name.indexOf('[');
        String id = open < 0 ? name : name.substring(0, open);
        Block block = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(id)).orElse(null);
        if (block == null) {
            LOGGER.error("No block {} for a mausoleum", name);
            return Blocks.AIR.defaultBlockState();
        }
        BlockState state = block.defaultBlockState();
        if (open > 0) for (String part : name.substring(open + 1, name.length() - 1).split(",")) {
            String[] q = part.split("=");
            Property<?> property = block.getStateDefinition().getProperty(q[0]);
            if (property == null || property.getValue(q[1]).isEmpty()) LOGGER.error("No property {} of {}", part, id);
            else state = with(state, property, q[1]);
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return state.setValue(property, property.getValue(value).orElseThrow());
    }
}
