package dragonaether.world;

import dragonaether.DragonAether;
import dragonaether.block.Ground;
import dragonaether.block.Works;
import dragonaether.world.RuinStructure.Dress;
import dragonaether.world.RuinStructure.Lie;
import dragonaether.world.draw.Ruins;
import dragonaether.world.draw.Sketch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.material.Fluids;

/** Puts one of the {@link Ruins} into the land, all at once: the ground around it has turned, and the land has grown over it. */
public final class RuinPiece extends StructurePiece {
    /** how sure it is that the ground has turned, by the distance from the middle */
    private static final float[] TURNED = {1, 1, 1, 1, 1, 1, 1, 0.9F, 0.9F, 0.8F, 0.7F, 0.6F, 0.4F, 0.2F};

    private final Ruins ruin;
    private final Lie lie;
    private final Dress dress;
    private final boolean hollow;
    private final BlockPos centre;
    private final long seed;

    RuinPiece(Ruins ruin, Lie lie, Dress dress, boolean hollow, BlockPos centre, long seed) {
        super(RuinStructure.PIECE.get(), 0, new BoundingBox(centre.getX() - ruin.radius, centre.getY() - 6, centre.getZ() - ruin.radius, centre.getX() + ruin.radius, centre.getY() + ruin.up, centre.getZ() + ruin.radius));
        this.ruin = ruin;
        this.lie = lie;
        this.dress = dress;
        this.hollow = hollow;
        this.centre = centre;
        this.seed = seed;
    }

    RuinPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(RuinStructure.PIECE.get(), tag);
        this.ruin = Ruins.valueOf(tag.getStringOr("ruin", Ruins.LONE.name()));
        this.lie = Lie.valueOf(tag.getStringOr("lie", Lie.STANDING.name()));
        this.dress = Dress.valueOf(tag.getStringOr("dress", Dress.PLAIN.name()));
        this.hollow = tag.getBooleanOr("hollow", false);
        this.centre = BlockPos.of(tag.getLongOr("centre", 0));
        this.seed = tag.getLongOr("seed", 0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("ruin", this.ruin.name());
        tag.putString("lie", this.lie.name());
        tag.putString("dress", this.dress.name());
        tag.putBoolean("hollow", this.hollow);
        tag.putLong("centre", this.centre.asLong());
        tag.putLong("seed", this.seed);
    }

    /** Now and here, whatever the ground is like. */
    public static void build(ServerLevel level, Ruins ruin, Lie lie, Dress dress, boolean hollow, BlockPos centre) {
        RuinPiece piece = new RuinPiece(ruin, lie, dress, hollow, centre, level.getRandom().nextLong());
        piece.raise(level);
        BoundingBox box = piece.getBoundingBox();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), Math.max(level.getMinY(), box.minY()), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (joins(state)) level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        // it lies in the middle of its chunk, and what reaches beyond is in the ones around it
        if (chunkBox.isInside(this.centre)) this.raise(level);
    }

    /** Its look depends on what is beside it. */
    private static boolean joins(BlockState state) {
        return state.getBlock() instanceof WallBlock || state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof StairBlock;
    }

    private void raise(WorldGenLevel level) {
        RandomSource dice = new LegacyRandomSource(this.seed ^ 0x5DEECE66DL);
        Rotation turn = Rotation.getRandom(dice);
        Mirror mirror = dice.nextBoolean() ? Mirror.FRONT_BACK : Mirror.NONE;
        Sketch s = this.ruin.sketch(this.seed);
        BlockState[] blocks = new BlockState[s.names().size()];
        for (int i = 1; i < blocks.length; i++) blocks[i] = Palette.of(this.dressed(s.names().get(i))).mirror(mirror).rotate(turn);
        if (this.hollow) this.hollow(level);
        boolean buried = this.lie == Lie.BURIED && this.ruin != Ruins.PIT;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -s.radius; x <= s.radius; x++) for (int z = -s.radius; z <= s.radius; z++) {
            boolean stands = false;
            for (int y = -s.down; y <= s.up; y++) {
                int n = s.number(x, y, z);
                if (n == 0 || !this.free(level, this.at(pos, x, y, z, mirror, turn))) continue;
                boolean water = level.getFluidState(pos).is(Fluids.WATER);
                BlockState state = blocks[n];
                if (state.isAir()) {
                    if (!water && !buried) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    continue;
                }
                if (!stands && y <= 0) this.legs(level, pos.below(), dice);
                stands = true;
                if (water && state.hasProperty(BlockStateProperties.WATERLOGGED)) state = state.setValue(BlockStateProperties.WATERLOGGED, true);
                level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                if (joins(state) && !(level instanceof ServerLevel)) level.getChunk(pos).markPosForPostProcessing(pos);
                else if (state.is(Works.LIQUID.get())) level.scheduleTick(pos.immutable(), state.getFluidState().getType(), 0);
            }
        }
        this.turn(level, dice);
        for (int x = -s.radius; x <= s.radius; x++) for (int z = -s.radius; z <= s.radius; z++) for (int y = -s.down; y <= s.up; y++) {
            int n = s.number(x, y, z);
            if (n != 0 && !blocks[n].isAir()) this.grow(level, this.at(pos, x, y, z, mirror, turn).immutable(), dice);
        }
        for (Sketch.Mark mark : s.marks) this.chest(level, this.at(pos, mark.x(), mark.y(), mark.z(), mirror, turn).immutable(), dice, turn);
    }

    private BlockPos.MutableBlockPos at(BlockPos.MutableBlockPos pos, int x, int y, int z, Mirror mirror, Rotation turn) {
        BlockPos p = new BlockPos(mirror == Mirror.NONE ? x : -x, y, z).rotate(turn);
        return pos.set(this.centre.getX() + p.getX(), this.centre.getY() + p.getY(), this.centre.getZ() + p.getZ());
    }

    /** In the Aether it is built of the stone of the cowlings; the white liquid does not run under water. */
    private String dressed(String name) {
        if (this.lie == Lie.SUNKEN && name.equals("liquid_aether")) return "rime_block";
        if (this.dress != Dress.AETHER) return name;
        return name.startsWith("azure") ? name : name.replace("chiseled_aether_bricks", "chiseled_polished_whitestone").replace("aether_brick", "polished_whitestone_brick");
    }

    private boolean free(WorldGenLevel level, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos) && !level.getBlockState(pos).is(BlockTags.FEATURES_CANNOT_REPLACE);
    }

    /** What stands over a slope goes on below, less and less, as roots do. */
    private void legs(WorldGenLevel level, BlockPos from, RandomSource dice) {
        BlockPos.MutableBlockPos pos = from.mutable();
        for (int i = 0; i < 14 && (i < 2 || dice.nextInt(5) != 0) && !level.isOutsideBuildHeight(pos) && !level.getBlockState(pos).isSolidRender(); i++, pos.move(Direction.DOWN)) level.setBlock(pos, Ground.AETHERRACK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Air around what lies in the rock. Where water runs it is left alone. */
    private void hollow(WorldGenLevel level) {
        double r = this.ruin.radius + 0.5, h = this.ruin.up + 1.5;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = (int) -r; x <= r; x++) for (int z = (int) -r; z <= r; z++) for (int y = 0; y <= h; y++) {
            if ((x * x + z * z) / (r * r) + y * y / (h * h) > 1 || !this.free(level, pos.setWithOffset(this.centre, x, y, z)) || !level.getFluidState(pos).isEmpty()) continue;
            level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The cold has crept out of it into the ground. */
    private void turn(WorldGenLevel level, RandomSource dice) {
        int wide = this.ruin.radius > 10 ? 4 : 0, less = dice.nextInt(3), reach = TURNED.length + wide;
        boolean follows = this.lie == Lie.STANDING || this.lie == Lie.SUNKEN || this.lie == Lie.BURIED;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            int far = Math.max(0, Math.abs(x) + Math.abs(z) + less - wide);
            if (far >= TURNED.length || dice.nextFloat() >= TURNED[far] || Math.abs(x) > 22 || Math.abs(z) > 22) continue;
            int top = level.getHeight(this.lie.map(), this.centre.getX() + x, this.centre.getZ() + z) - 1, y = follows ? top : Math.min(this.centre.getY() - 1, top);
            if (Math.abs(y - this.centre.getY() + 1) > (this.lie == Lie.BURIED ? this.ruin.up : 4)) continue;
            for (int i = 0, n = 1 + dice.nextInt(3); i < n; i++) {
                pos.set(this.centre.getX() + x, y - i, this.centre.getZ() + z);
                BlockState there = level.getBlockState(pos);
                // only the ground itself: neither what was built nor what is full of something
                if (!this.free(level, pos) || !there.isSolidRender() || there.is(BlockTags.LOGS) || there.hasBlockEntity() || DragonAether.ID.equals(there.typeHolder().unwrapKey().map(k -> k.identifier().getNamespace()).orElse("")) && !there.is(Ground.NATURAL)) break;
                float f = dice.nextFloat();
                level.setBlock(pos, (f < 0.12F ? Blocks.PACKED_ICE : f < 0.17F && this.lie != Lie.SUNKEN ? Ground.RIME.get() : Ground.AETHERRACK.get()).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            BlockPos over = pos.set(this.centre.getX() + x, y + 1, this.centre.getZ() + z).immutable();
            if (this.dress == Dress.JUNGLE && dice.nextInt(3) == 0 && level.isEmptyBlock(over)) level.setBlock(over, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), Block.UPDATE_CLIENTS);
            if (this.dress == Dress.DESERT && far < 11) this.drift(level, over, dice);
        }
    }

    /** Sand that the wind has left against it: more on one side. */
    private void drift(WorldGenLevel level, BlockPos pos, RandomSource dice) {
        double from = (this.seed >>> 9 & 1023) / 1023.0 * Math.PI * 2, dx = pos.getX() - this.centre.getX(), dz = pos.getZ() - this.centre.getZ();
        int high = (int) Math.round(1.1 + (dx * Math.cos(from) + dz * Math.sin(from)) * 0.22 + Math.sin(dx * 0.7) * 0.5 + Math.cos(dz * 0.8) * 0.5);
        Block sand = level.getBiome(pos).is(net.minecraft.tags.BiomeTags.IS_BADLANDS) ? Blocks.RED_SAND : Blocks.SAND;
        for (int i = 0; i < Math.min(high, 3) && level.isEmptyBlock(pos.above(i)); i++) level.setBlock(pos.above(i), sand.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** What has settled on a block of the ruin, and beside it. */
    private void grow(WorldGenLevel level, BlockPos pos, RandomSource dice) {
        BlockState on = level.getBlockState(pos);
        BlockPos over = pos.above();
        boolean flat = Block.isFaceFull(on.getCollisionShape(level, pos), Direction.UP);
        float vines = switch (this.dress) {
            case JUNGLE -> 0.3F;
            case SWAMP -> 0.2F;
            case PLAIN -> 0.03F;
            default -> 0;
        }, moss = this.dress == Dress.JUNGLE || this.dress == Dress.SWAMP ? 0.22F : this.dress == Dress.PLAIN ? 0.05F : 0;
        if (this.lie == Lie.UNDERGROUND || this.lie == Lie.MOUNTAIN) vines = 0;
        if (flat && level.isEmptyBlock(over)) {
            if (dice.nextFloat() < moss) level.setBlock(over, Blocks.MOSS_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
            else if (this.dress == Dress.MOUNTAIN && this.lie == Lie.STANDING && dice.nextInt(3) == 0) level.setBlock(over, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + dice.nextInt(3)), Block.UPDATE_CLIENTS);
        }
        if (flat && level.getBlockState(over).is(Blocks.WATER) && dice.nextInt(5) == 0)
            level.setBlock(over, dice.nextInt(4) == 0 ? Blocks.SEA_PICKLE.defaultBlockState().setValue(BlockStateProperties.PICKLES, 1 + dice.nextInt(3)) : Blocks.SEAGRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (dice.nextFloat() >= vines) return;
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(dice);
        BlockPos beside = pos.relative(side);
        if (!Block.isFaceFull(on.getCollisionShape(level, pos), side)) return;
        for (int i = 0, n = 1 + dice.nextInt(4); i < n && level.isEmptyBlock(beside); i++, beside = beside.below()) level.setBlock(beside, Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side.getOpposite()), true), Block.UPDATE_CLIENTS);
    }

    private void chest(WorldGenLevel level, BlockPos at, RandomSource dice, Rotation turn) {
        if (!this.free(level, at)) return;
        boolean water = level.getFluidState(at).is(Fluids.WATER);
        level.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, turn.rotate(Direction.SOUTH)).setValue(ChestBlock.WATERLOGGED, water), Block.UPDATE_CLIENTS);
        RandomizableContainer.setBlockEntityLootTable(level, dice, at, ResourceKey.create(Registries.LOOT_TABLE, DragonAether.id("chests/ruined_portal")));
        // one can open it
        if (!level.getBlockState(at.above()).isAir() && !water && !level.getBlockState(at.above()).is(BlockTags.FEATURES_CANNOT_REPLACE)) level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
