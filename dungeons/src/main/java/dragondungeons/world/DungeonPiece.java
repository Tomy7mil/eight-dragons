package dragondungeons.world;

import dragondungeons.Content;
import dragondungeons.seal.SealBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.LinkedHashMap;
import java.util.Map;

/** Copies the plan of a dungeon into the world, chunk by chunk, turned to one of four sides, and puts its feet on the ground. */
public final class DungeonPiece extends StructurePiece {
    private record Key(Dungeon dungeon, long seed) {
    }

    /** the plans that chunks nearby are still asking for; several threads build the world */
    private static final Map<Key, Plan> PLANS = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Plan> eldest) {
            return this.size() > 4;
        }
    };

    /** how far the way to the door may go on, down or up to where the ground is */
    private static final int STEPS = 14;

    private final Dungeon dungeon;
    private final BlockPos centre;
    private final long seed;
    private final Rotation turn;

    DungeonPiece(Dungeon dungeon, BlockPos centre, long seed) {
        super(DungeonStructure.PIECE.get(), 0, box(dungeon, centre));
        this.dungeon = dungeon;
        this.centre = centre;
        this.seed = seed;
        this.turn = Rotation.values()[(int) Math.floorMod(seed >> 7, 4)];
    }

    DungeonPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(DungeonStructure.PIECE.get(), tag);
        this.dungeon = Dungeon.values()[Math.floorMod(tag.getIntOr("dungeon", 0), Dungeon.values().length)];
        this.centre = BlockPos.of(tag.getLongOr("centre", 0));
        this.seed = tag.getLongOr("seed", 0);
        this.turn = Rotation.values()[(int) Math.floorMod(this.seed >> 7, 4)];
    }

    /** Now and here, whatever the ground is like. */
    public static void build(ServerLevel level, Dungeon dungeon, BlockPos centre) {
        DungeonPiece piece = new DungeonPiece(dungeon, centre, level.getRandom().nextLong());
        BoundingBox box = piece.getBoundingBox();
        ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(c -> {
            level.getChunk(c.x(), c.z());
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), new BoundingBox(c.getMinBlockX(), level.getMinY(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxY(), c.getMaxBlockZ()), c, centre);
        });
    }

    private static BoundingBox box(Dungeon d, BlockPos c) {
        int r = Architect.reach(d) + STEPS;
        return new BoundingBox(c.getX() - r, c.getY() - Architect.below(d), c.getZ() - r, c.getX() + r, c.getY() + Architect.above(d), c.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("dungeon", this.dungeon.ordinal());
        tag.putLong("centre", this.centre.asLong());
        tag.putLong("seed", this.seed);
    }

    private Plan plan() {
        synchronized (PLANS) {
            return PLANS.computeIfAbsent(new Key(this.dungeon, this.seed), k -> Architect.draw(k.dungeon, k.seed));
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        Plan plan = this.plan();
        Rotation back = this.turn == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : this.turn == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : this.turn;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(this.centre.getX() - plan.radius, chunkBox.minX()); x <= Math.min(this.centre.getX() + plan.radius, chunkBox.maxX()); x++)
            for (int z = Math.max(this.centre.getZ() - plan.radius, chunkBox.minZ()); z <= Math.min(this.centre.getZ() + plan.radius, chunkBox.maxZ()); z++) {
                BlockPos local = new BlockPos(x - this.centre.getX(), 0, z - this.centre.getZ()).rotate(back);
                this.column(level, plan, pos, x, z, local.getX(), local.getZ());
            }
        if (this.dungeon.place != Dungeon.Place.SEA) this.steps(level, plan, chunkBox, pos);
        for (int floor = 0; floor < this.dungeon.floors; floor++) {
            BlockPos at = SealBlockEntity.place(this.dungeon, this.centre, floor);
            if (chunkBox.isInside(at) && level.getBlockEntity(at) instanceof SealBlockEntity seal) seal.found(this.dungeon, floor, this.turn);
        }
    }

    /** From the end of the way to the front door, down or up to the ground. Each column looks only at the ground below it. */
    private void steps(WorldGenLevel level, Plan plan, BoundingBox chunkBox, BlockPos.MutableBlockPos pos) {
        Style.Blocks3 b = this.dungeon.style(0).blocks();
        int base = this.centre.getY(), door = -Dungeon.side(0) * 3;
        for (int k = 1; k <= STEPS; k++) for (int lx = door - 1; lx <= door + 1; lx++) {
            BlockPos at = this.centre.offset(new BlockPos(lx, 0, plan.radius + k).rotate(this.turn));
            if (at.getX() < chunkBox.minX() || at.getX() > chunkBox.maxX() || at.getZ() < chunkBox.minZ() || at.getZ() > chunkBox.maxZ()) continue;
            int ground = this.dungeon.place == Dungeon.Place.HOLLOW ? ground(level, at, base) : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), down = base + 1 - k, up = base + k;
            if (ground <= down && ground > down - 24) {
                level.setBlock(pos.set(at.getX(), down, at.getZ()), Plan.stairs(b.stairs(), Direction.NORTH, false).rotate(this.turn), Block.UPDATE_CLIENTS);
                for (int y = down - 1; y >= ground; y--) level.setBlock(pos.setY(y), b.trim().defaultBlockState(), Block.UPDATE_CLIENTS);
            } else if (ground > up + 1) {
                level.setBlock(pos.set(at.getX(), up, at.getZ()), Plan.stairs(b.stairs(), Direction.SOUTH, false).rotate(this.turn), Block.UPDATE_CLIENTS);
                for (int y = up + 1; y <= up + 4; y++) level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Above the highest firm block near the door, where a vault hides it from the height map. */
    private static int ground(WorldGenLevel level, BlockPos at, int base) {
        BlockPos.MutableBlockPos p = at.mutable();
        for (int y = base + 16; y > base - 30; y--) if (level.getBlockState(p.setY(y)).is(BlockTags.BLOCKS_MOTION_NO_LEAVES)) return y + 1;
        return base - 30;
    }

    private void column(WorldGenLevel level, Plan plan, BlockPos.MutableBlockPos pos, int x, int z, int lx, int lz) {
        int base = this.centre.getY();
        if (this.dungeon == Dungeon.CATACOMBS && Math.max(Math.abs(lx), Math.abs(lz)) > this.dungeon.outer() + 1 && plan.get(lx, 1, lz) != null && plan.get(lx, 1, lz).getBlock() instanceof WallBlock) {
            // the graves stand where the ground is
            level.setBlock(pos.set(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z), plan.get(lx, 1, lz), Block.UPDATE_CLIENTS);
            return;
        }
        BlockState lowest = null;
        int foot = 0;
        for (int y = -plan.down; y <= plan.up; y++) {
            BlockState state = plan.get(lx, y, lz);
            if (state == null || level.isOutsideBuildHeight(pos.set(x, base + y, z)) || level.getBlockState(pos).is(Blocks.BEDROCK)) continue;
            if (lowest == null && !state.isAir()) {
                lowest = state;
                foot = y;
            }
            level.setBlock(pos, state.rotate(this.turn), Block.UPDATE_CLIENTS);
            if (state.getBlock() instanceof WallBlock || state.getBlock() instanceof CrossCollisionBlock) level.getChunk(pos).markPosForPostProcessing(pos);
            else if (!state.getFluidState().isEmpty()) level.scheduleTick(pos.immutable(), state.getFluidState().getType(), 0);
        }
        if (lowest == null || foot > 0 || this.dungeon.place == Dungeon.Place.END || !lowest.is(BlockTags.BLOCKS_MOTION)) return;
        BlockState rock = Blocks.STONE.defaultBlockState();
        for (int y = foot - 1; y > foot - 40; y--) {
            if (level.isOutsideBuildHeight(pos.set(x, base + y, z)) || level.getBlockState(pos).is(BlockTags.BLOCKS_MOTION_NO_LEAVES)) break;
            // on a slope the foundations can be seen: they are of the same stone
            level.setBlock(pos, y > foot - 16 && lowest.isSolidRender() && !(lowest.getBlock() instanceof net.minecraft.world.level.block.FallingBlock) ? lowest.rotate(this.turn) : rock, Block.UPDATE_CLIENTS);
        }
    }
}
