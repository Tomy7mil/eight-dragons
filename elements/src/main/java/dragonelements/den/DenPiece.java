package dragonelements.den;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.HomePosition;
import com.iafenvoy.iceandfire.item.block.PileBlock;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.registry.tag.IafBlockTags;
import dragonelements.ElementSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

import java.util.ArrayList;
import java.util.List;

/**
 * The home of a dragon in one piece. It is built chunk by chunk, column by column, and always out of the same seed,
 * so that the chunks fit together no matter in which order they are made.
 */
public abstract class DenPiece extends StructurePiece {
    protected final BlockPos center;
    protected final long seed;
    private List<Block> common = List.of(), uncommon = List.of(), rare = List.of();

    protected DenPiece(StructurePieceType type, BoundingBox box, BlockPos center, long seed) {
        super(type, 0, box);
        this.center = center;
        this.seed = seed;
    }

    protected DenPiece(StructurePieceType type, CompoundTag tag) {
        super(type, tag);
        this.center = BlockPos.of(tag.getLongOr("center", 0));
        this.seed = tag.getLongOr("seed", 0);
    }

    protected static BoundingBox box(BlockPos center, int radius, int down, int up) {
        return new BoundingBox(center.getX() - radius, center.getY() - down, center.getZ() - radius, center.getX() + radius, center.getY() + up, center.getZ() + radius);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("center", this.center.asLong());
        tag.putLong("seed", this.seed);
    }

    protected abstract ElementSet element();

    /** Builds one column; {@code pos} is free to use, x and z are measured from the centre. */
    protected abstract void column(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z);

    protected abstract void addDragon(WorldGenLevel level);

    @Override
    public final void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        this.common = blocks(IafBlockTags.DRAGON_CAVE_COMMON_ORES);
        this.uncommon = blocks(IafBlockTags.DRAGON_CAVE_UNCOMMON_ORES);
        this.rare = blocks(IafBlockTags.DRAGON_CAVE_RARE_ORES);
        BoundingBox box = this.boundingBox;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int px = Math.max(box.minX(), chunkBox.minX()); px <= Math.min(box.maxX(), chunkBox.maxX()); px++)
            for (int pz = Math.max(box.minZ(), chunkBox.minZ()); pz <= Math.min(box.maxZ(), chunkBox.maxZ()); pz++)
                this.column(level, pos, px, pz, px - this.center.getX(), pz - this.center.getZ());
        if (chunkBox.isInside(this.center)) this.addDragon(level);
    }

    protected final RandomSource at(int x, int y, int z) {
        return new LegacyRandomSource(this.seed ^ Mth.getSeed(x, y, z));
    }

    /** Some angle that is only of this one. */
    protected static double turn(long seed) {
        return Math.floorMod(seed, 628) / 100.0;
    }

    protected static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!level.getBlockState(pos).is(Blocks.BEDROCK)) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    protected static void put(WorldGenLevel level, BlockPos pos, Block block) {
        put(level, pos, block.defaultBlockState());
    }

    protected final BlockState covered(Block block) {
        return this.element().covered.get(block).get().defaultBlockState();
    }

    /** An ore as rich as the configuration of Ice and Fire says, or null. */
    protected final BlockState ore(RandomSource dice) {
        if (dice.nextDouble() >= IafCommonConfig.INSTANCE.dragon.generateOreRatio.getValue()) return null;
        double chance = dice.nextDouble();
        List<Block> ores = chance < 0.15 ? this.rare : chance < 0.45 ? this.uncommon : this.common;
        return ores.isEmpty() ? null : ores.get(dice.nextInt(ores.size())).defaultBlockState();
    }

    private static List<Block> blocks(TagKey<Block> tag) {
        List<Block> blocks = new ArrayList<>();
        for (Holder<Block> block : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) blocks.add(block.value());
        return blocks;
    }

    protected static BlockState pile(RandomSource dice, int layers) {
        return (dice.nextInt(3) == 0 ? IafBlocks.SILVER_PILE : IafBlocks.GOLD_PILE).get().defaultBlockState().setValue(PileBlock.LAYERS, 1 + dice.nextInt(layers));
    }

    /** @param kind female_cave, male_cave or roost */
    protected final void chest(WorldGenLevel level, BlockPos pos, RandomSource dice, String kind) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(dice))
                .setValue(BlockStateProperties.WATERLOGGED, level.getBlockState(pos).is(Blocks.WATER)), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest)
            chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "chest/" + this.element().name + "_dragon_" + kind)), dice.nextLong());
    }

    /** A sleeping mother of the last stages. */
    protected final void addMother(WorldGenLevel level, BlockPos nest) {
        RandomSource dice = new LegacyRandomSource(this.seed);
        this.addDragon(level, nest, dice, false, 80 + dice.nextInt(45), true);
    }

    /** A dragon of the third stage, of any gender, like in the roosts of Ice and Fire. */
    protected final void addYoung(WorldGenLevel level, BlockPos nest) {
        RandomSource dice = new LegacyRandomSource(this.seed);
        this.addDragon(level, nest, dice, dice.nextBoolean(), 52 + dice.nextInt(8), false);
    }

    private void addDragon(WorldGenLevel level, BlockPos nest, RandomSource dice, boolean male, int age, boolean asleep) {
        DragonBaseEntity dragon = this.element().type.createEntity(level.getLevel());
        if (dragon == null) return;
        dragon.setGender(male);
        dragon.growDragon(age);
        dragon.setAgingDisabled(true);
        dragon.setHealth(dragon.getMaxHealth());
        dragon.setVariant(this.element().colors.get(dice.nextInt(4)).getName());
        dragon.snapTo(nest.getX() + 0.5, nest.getY() + 0.5, nest.getZ() + 0.5, dice.nextFloat() * 360, 0);
        dragon.setInSittingPose(asleep);
        dragon.homePos = new HomePosition(nest, level.getLevel());
        dragon.hasHomePosition = true;
        dragon.setHunger(50);
        level.addFreshEntity(dragon);
    }
}
