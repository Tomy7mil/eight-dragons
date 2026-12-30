package olympus.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import olympus.Olympus;
import olympus.boss.Boss;
import olympus.mob.Guardian;

import java.util.LinkedHashMap;
import java.util.Map;

/** Copies the plan of a lair into the world, chunk by chunk, turned to one of four sides, and puts its feet on the ground. */
public final class LairPiece extends StructurePiece {
    private record Key(Lair lair, long seed) {
    }

    /** the plans that chunks nearby are still asking for; several threads build the world */
    private static final Map<Key, Plan> PLANS = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Plan> eldest) {
            return this.size() > 5;
        }
    };

    private final Lair lair;
    private final BlockPos centre;
    private final long seed;
    private final Rotation turn;

    LairPiece(Lair lair, BlockPos centre, long seed) {
        super(LairStructure.PIECE.get(), 0, new BoundingBox(centre.getX() - reach(lair), centre.getY() + 1, centre.getZ() - reach(lair), centre.getX() + reach(lair), centre.getY() + lair.up, centre.getZ() + reach(lair)));
        this.lair = lair;
        this.centre = centre;
        this.seed = seed;
        this.turn = turn(seed);
    }

    static Rotation turn(long seed) {
        return Rotation.values()[(int) Math.floorMod(seed >> 7, 4)];
    }

    /** how long the way is that is dug through the bottom of the sea to the door of the sunken temple */
    private static final int DUG = 13;
    /** how far a boulder reaches over the border of its chunk */
    private static final int SPILL = 5;

    private static int reach(Lair lair) {
        return lair.radius + (lair == Lair.SUNKEN_TEMPLE ? DUG : 0);
    }

    LairPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(LairStructure.PIECE.get(), tag);
        this.lair = Lair.values()[Math.floorMod(tag.getIntOr("lair", 0), Lair.values().length)];
        this.centre = BlockPos.of(tag.getLongOr("centre", 0));
        this.seed = tag.getLongOr("seed", 0);
        this.turn = turn(this.seed);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("lair", this.lair.ordinal());
        tag.putLong("centre", this.centre.asLong());
        tag.putLong("seed", this.seed);
    }

    private Plan plan() {
        synchronized (PLANS) {
            return PLANS.computeIfAbsent(new Key(this.lair, this.seed), k -> k.lair.draw(k.seed));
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
        if (this.lair == Lair.SUNKEN_TEMPLE) this.dig(level, plan, chunkBox, pos);
        if (this.lair.compareTo(Lair.NORTH_SHRINE) >= 0) this.tidy(level, plan, chunkBox, back, pos);
        for (Plan.Chest chest : plan.chests) {
            BlockPos at = this.world(chest.at());
            if (!chunkBox.isInside(at)) continue;
            level.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, this.turn.rotate(chest.facing())), Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(at) instanceof ChestBlockEntity box) box.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Olympus.id("chests/" + this.lair.chests)), this.seed ^ chest.at().asLong());
        }
        for (Plan.Guard guard : plan.guards) {
            BlockPos at = this.world(guard.at());
            if (chunkBox.isInside(at)) this.add(level, guard.kind().type.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE), at);
        }
        BlockPos lair = this.world(plan.boss);
        if (this.lair.boss != null && chunkBox.isInside(lair)) {
            Boss boss = this.lair.boss.type.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (boss != null) boss.settle(lair);
            this.add(level, boss, lair);
        }
    }

    /** Boulders and the like of this chunk have rolled over its border, into rooms that stood there already: out with them. */
    private void tidy(WorldGenLevel level, Plan plan, BoundingBox chunkBox, Rotation back, BlockPos.MutableBlockPos pos) {
        for (int x = Math.max(this.centre.getX() - plan.radius, chunkBox.minX() - SPILL); x <= Math.min(this.centre.getX() + plan.radius, chunkBox.maxX() + SPILL); x++)
            for (int z = Math.max(this.centre.getZ() - plan.radius, chunkBox.minZ() - SPILL); z <= Math.min(this.centre.getZ() + plan.radius, chunkBox.maxZ() + SPILL); z++) {
                if (x >= chunkBox.minX() && x <= chunkBox.maxX() && z >= chunkBox.minZ() && z <= chunkBox.maxZ() || !level.getChunk(x >> 4, z >> 4).getPersistedStatus().isOrAfter(ChunkStatus.FEATURES)) continue;
                BlockPos local = new BlockPos(x - this.centre.getX(), 0, z - this.centre.getZ()).rotate(back);
                for (int y = 1; y <= Math.min(plan.up, 12); y++) {
                    BlockState state = plan.get(local.getX(), y, local.getZ());
                    if (state == null || !state.isAir() || level.isOutsideBuildHeight(pos.set(x, this.centre.getY() + y, z))) continue;
                    BlockState there = level.getBlockState(pos);
                    if (there.isSolidRender() || there.is(BlockTags.LEAVES)) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                }
            }
    }

    /** Where the ground is higher than the door, a way climbs out of the mud. */
    private void dig(WorldGenLevel level, Plan plan, BoundingBox chunkBox, BlockPos.MutableBlockPos pos) {
        for (int k = 1; k <= DUG; k++) for (int lx = -2; lx <= 2; lx++) {
            BlockPos at = this.centre.offset(new BlockPos(lx, 0, plan.radius + k).rotate(this.turn));
            if (at.getX() < chunkBox.minX() || at.getX() > chunkBox.maxX() || at.getZ() < chunkBox.minZ() || at.getZ() > chunkBox.maxZ()) continue;
            for (int y = 1 + k; y <= 6 + k; y++) if (level.getBlockState(pos.set(at.getX(), at.getY() + y, at.getZ())).is(BlockTags.BLOCKS_MOTION)) level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void column(WorldGenLevel level, Plan plan, BlockPos.MutableBlockPos pos, int x, int z, int lx, int lz) {
        int base = this.centre.getY();
        boolean floats = this.lair.place == Lair.Place.SKY || this.lair.place == Lair.Place.END || this.lair.place == Lair.Place.BELOW;
        BlockState lowest = null;
        int foot = 0;
        for (int y = -plan.down; y <= plan.up; y++) {
            BlockState state = plan.get(lx, y, lz);
            if (state == null) continue;
            if (level.isOutsideBuildHeight(pos.set(x, base + y, z)) || level.getBlockState(pos).is(Blocks.BEDROCK)) continue;
            if (this.lair.place == Lair.Place.SKY && y < -28 && !level.getBlockState(pos).canBeReplaced()) continue;   // the stairs of Olympus end where they meet the hill
            if (lowest == null && !state.isAir()) {
                lowest = state;
                foot = y;
            }
            level.setBlock(pos, state.rotate(this.turn), Block.UPDATE_CLIENTS);
            if (state.getBlock() instanceof WallBlock || state.getBlock() instanceof FenceBlock) level.getChunk(pos).markPosForPostProcessing(pos);
            else if (!state.getFluidState().isEmpty()) level.scheduleTick(pos.immutable(), state.getFluidState().getType(), 0);
        }
        if (lowest == null || floats || foot > 0 || !lowest.is(BlockTags.BLOCKS_MOTION)) return;
        BlockState rock = this.lair.place == Lair.Place.AETHER ? NorthHalls.aether("whitestone", Blocks.CALCITE) : (this.lair.place == Lair.Place.NETHER ? Blocks.BLACKSTONE : Blocks.STONE).defaultBlockState();
        for (int y = foot - 1; y > foot - 48; y--) {
            BlockState there = level.getBlockState(pos.set(x, base + y, z));
            if (level.isOutsideBuildHeight(pos) || there.is(BlockTags.BLOCKS_MOTION_NO_LEAVES)) break;
            // on a slope the foundations can be seen: they are of the same stone
            level.setBlock(pos, lowest.is(Blocks.GRASS_BLOCK) ? y > foot - 4 ? Blocks.DIRT.defaultBlockState() : rock : y > foot - 14 && lowest.isSolidRender() && !(lowest.getBlock() instanceof net.minecraft.world.level.block.FallingBlock) ? lowest.rotate(this.turn) : rock, Block.UPDATE_CLIENTS);
        }
    }

    private BlockPos world(BlockPos local) {
        return this.centre.offset(local.rotate(this.turn));
    }

    private void add(WorldGenLevel level, Mob mob, BlockPos at) {
        if (mob == null) return;
        float yaw = this.turn == Rotation.CLOCKWISE_90 ? 90 : this.turn == Rotation.CLOCKWISE_180 ? 180 : this.turn == Rotation.COUNTERCLOCKWISE_90 ? 270 : 0;
        mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;
        if (mob instanceof Guardian) mob.setPersistenceRequired();
        level.addFreshEntity(mob);
    }
}
