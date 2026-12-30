package dragonelements.water;

import com.iafenvoy.iceandfire.item.block.PileBlock;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.world.DangerousGeneration;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonelements.ElementSet;
import dragonelements.den.DenPiece;
import dragonelements.den.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.Optional;

/**
 * A huge block of prismarine on the bottom of the deep ocean, closed on all sides and full of water, where a mother
 * water dragon sleeps on her treasure. It is one piece, built chunk by chunk from the same seed.
 */
public class WaterCaveStructure extends Structure implements DangerousGeneration, Territory.Lair {
    public static final MapCodec<WaterCaveStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i)).apply(i, WaterCaveStructure::new));
    /** half the width, and how far it is sunk in the sea floor */
    private static final int RADIUS = 28, DEPTH = 9;

    protected WaterCaveStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public double chance() {
        return 0.4;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!Territory.free(context, this, true)) return Optional.empty();
        int x = context.chunkPos().getBlockX(8), z = context.chunkPos().getBlockZ(8);
        int sea = context.chunkGenerator().getSeaLevel(), lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int y = context.chunkGenerator().getFirstOccupiedHeight(x + dx * 20, z + dz * 20, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
            }
        BlockPos floor = new BlockPos(x, (lowest * 2 + highest) / 3, z);
        // Deep open water all around, so that the whole roof stays under the surface
        if (highest > sea - 14 || floor.getY() > sea - 20 || !this.isFarEnoughFromSpawn(floor)) return Optional.empty();
        int height = Math.min(24, sea - 5 - floor.getY());
        return Optional.of(new GenerationStub(floor, pieces -> pieces.addPiece(new CavePiece(floor, height, context.random().nextLong()))));
    }

    @Override
    public StructureType<?> type() {
        return WaterElement.CAVE.get();
    }

    public static class CavePiece extends DenPiece {
        private final int height;

        CavePiece(BlockPos center, int height, long seed) {
            super(WaterElement.CAVE_PIECE.get(), new BoundingBox(center.getX() - RADIUS - 2, center.getY() - DEPTH - 4, center.getZ() - RADIUS - 2,
                    center.getX() + RADIUS + 2, center.getY() + height + 2, center.getZ() + RADIUS + 2), center, seed);
            this.height = height;
        }

        public CavePiece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(WaterElement.CAVE_PIECE.get(), tag);
            this.height = tag.getIntOr("height", 20);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            super.addAdditionalSaveData(context, tag);
            tag.putInt("height", this.height);
        }

        /** Between 0 in the middle and 1 on the surface of a cube with round edges; the sizes shrink by {@code less}. */
        private double shape(double x, double y, double z, double less) {
            double r = RADIUS - less, h = (y > 0 ? this.height : DEPTH + 3) - less;
            return Math.pow(Math.abs(x / r), 4) + Math.pow(Math.abs(z / r), 4) + Math.pow(Math.abs(y / h), 4);
        }

        @Override
        protected ElementSet element() {
            return WaterElement.SET;
        }

        @Override
        protected void addDragon(WorldGenLevel level) {
            this.addMother(level, this.center.above(this.ground(0, 0) + 2));
        }

        @Override
        protected void column(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z) {
            int ground = this.ground(x, z);
            for (int y = -DEPTH - 3; y <= this.height; y++) {
                if (this.shape(x, y, z, 0) > 1) continue;
                pos.set(px, this.center.getY() + y, pz);
                if (level.getBlockState(pos).is(Blocks.BEDROCK)) continue;
                boolean inside = this.shape(x, y, z, 3) < 1;
                BlockState state;
                RandomSource dice = this.at(px, pos.getY(), pz);
                if (!inside) state = this.wall(x, y, z, dice);
                else if (this.pillar(x, z)) state = Math.floorMod(y, 7) == 3 ? Blocks.SEA_LANTERN.defaultBlockState() : Math.floorMod(y, 7) == 2 || Math.floorMod(y, 7) == 4 ? Blocks.DARK_PRISMARINE.defaultBlockState() : Blocks.PRISMARINE_BRICKS.defaultBlockState();
                else if (y <= ground) state = this.floor(x, z, y == ground, dice);
                else state = Blocks.WATER.defaultBlockState();
                level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }
            this.decorate(level, pos, px, pz, x, z, ground);
        }

        /** Height of the floor over the centre: a bowl with a mound in the middle for the nest. */
        private int ground(int x, int z) {
            double r = Math.sqrt(x * x + z * z);
            double y = -DEPTH + 1.5 + Math.pow(r / RADIUS, 3) * 5 + (r < 9 ? (9 - r) * 0.35 : 0) + Math.sin(x * 0.35 + this.seed % 7) * 0.7 + Math.cos(z * 0.31) * 0.7;
            return Mth.floor(y);
        }

        private boolean pillar(int x, int z) {
            int ax = Math.abs(x), az = Math.abs(z);
            return Math.abs(ax - 15) + Math.abs(az - 15) <= 2;
        }

        private BlockState wall(int x, int y, int z, RandomSource dice) {
            boolean outer = this.shape(x, y, z, 1) >= 1;
            int ax = Math.abs(x), az = Math.abs(z), along = Math.min(ax, az), level = y - 7;
            // round windows in the middle of each wall and on the roof, to look at her from outside
            if (y > 0 && (along * along + level * level <= 12 && Math.max(ax, az) > 20 || x * x + z * z <= 20 && y > this.height - 5))
                return (outer || this.shape(x, y, z, 2) < 1 ? Blocks.WATER : Blocks.STAINED_GLASS.cyan()).defaultBlockState();
            if (y > 0 && (along * along + level * level <= 22 && Math.max(ax, az) > 20 || x * x + z * z <= 34 && y > this.height - 5))
                return Blocks.DARK_PRISMARINE.defaultBlockState();
            if (outer) {
                boolean rib = ax == 12 || az == 12 || ax == 13 || az == 13 || y == 1;
                if (rib) return ((ax + az + y) % 9 == 0 ? Blocks.SEA_LANTERN : Blocks.DARK_PRISMARINE).defaultBlockState();
                return switch (dice.nextInt(12)) {
                    case 0, 1, 2, 3 -> Blocks.PRISMARINE_BRICKS.defaultBlockState();
                    case 4 -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                    case 5 -> coral(dice, false);
                    default -> Blocks.PRISMARINE.defaultBlockState();
                };
            }
            BlockState ore = this.ore(dice);
            if (ore != null) return dice.nextInt(3) == 0 ? Blocks.PRISMARINE_BRICKS.defaultBlockState() : ore;
            return soaked(dice.nextInt(3) == 0 ? Blocks.COBBLESTONE : Blocks.STONE);
        }

        private BlockState floor(int x, int z, boolean top, RandomSource dice) {
            if (!top) return soaked(Blocks.STONE);
            double r = Math.sqrt(x * x + z * z);
            if (r < 10) return (dice.nextInt(4) == 0 ? Blocks.DARK_PRISMARINE : dice.nextInt(5) == 0 ? Blocks.BONE_BLOCK : Blocks.PRISMARINE).defaultBlockState();
            return switch (dice.nextInt(10)) {
                case 0, 1 -> soaked(Blocks.GRAVEL);
                case 2 -> soaked(Blocks.COBBLESTONE);
                case 3 -> Blocks.CLAY.defaultBlockState();
                default -> Blocks.SAND.defaultBlockState();
            };
        }

        /** Treasure, corals, seagrass, air bubbles to breathe, hanging rock, and life on the roof. */
        private void decorate(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z, int ground) {
            RandomSource dice = this.at(px, 777, pz);
            double r = Math.sqrt(x * x + z * z);
            if (this.shape(x, ground + 1, z, 3) < 1 && !this.pillar(x, z)) {
                pos.set(px, this.center.getY() + ground + 1, pz);
                if (Math.floorMod(px * 7 + pz * 13, 97) == 0 && r > 11) {
                    level.setBlock(pos.below(), Blocks.SOUL_SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
                    for (int y = ground + 1; this.shape(x, y, z, 3) < 1; y++)
                        level.setBlock(pos.set(px, this.center.getY() + y, pz), Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, false), Block.UPDATE_CLIENTS);
                    return;
                }
                double gold = r < 12 ? 0.75 : 0.18;
                int roll = dice.nextInt(100);
                if (roll == 0 || r > 4 && r < 12 && roll < 4) this.chest(level, pos, dice, "female_cave");
                else if (dice.nextDouble() < gold)
                    level.setBlock(pos, (dice.nextInt(3) == 0 ? IafBlocks.SILVER_PILE : IafBlocks.GOLD_PILE).get().defaultBlockState()
                            .setValue(PileBlock.LAYERS, 1 + dice.nextInt(r < 12 ? 8 : 4)).setValue(PileBlock.WATERLOGGED, true), Block.UPDATE_CLIENTS);
                else if (r > 12 && roll < 14) {
                    int tall = 1 + dice.nextInt(3);
                    BlockState block = coral(dice, false);
                    for (int i = 0; i < tall; i++) level.setBlock(pos.set(px, this.center.getY() + ground + 1 + i, pz), block, Block.UPDATE_CLIENTS);
                    level.setBlock(pos.above(), coral(dice, true), Block.UPDATE_CLIENTS);
                } else if (r > 12 && roll < 30) level.setBlock(pos, Blocks.SEAGRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            int top = 0;
            while (this.shape(x, top + 1, z, 3) < 1) top++;
            if (top > 6 && r > 7 && !this.pillar(x, z) && dice.nextInt(22) == 0) {
                int length = 2 + dice.nextInt(4);
                for (int i = 0; i < length; i++)
                    level.setBlock(pos.set(px, this.center.getY() + top - i, pz), i == length - 1 && dice.nextInt(3) == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : soaked(Blocks.STONE), Block.UPDATE_CLIENTS);
            }
            while (this.shape(x, top + 1, z, 0) <= 1) top++;
            pos.set(px, this.center.getY() + top, pz);
            if (dice.nextInt(7) == 0 && level.getBlockState(pos).canOcclude() && level.getBlockState(pos.above()).is(Blocks.WATER))
                level.setBlock(pos.above(), dice.nextInt(3) == 0 ? coral(dice, true) : Blocks.SEAGRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        private static BlockState soaked(Block block) {
            return WaterElement.SET.covered.get(block).get().defaultBlockState();
        }

        static BlockState coral(RandomSource dice, boolean plant) {
            Block[] blocks = plant ? new Block[]{Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL, Blocks.HORN_CORAL_FAN, Blocks.TUBE_CORAL}
                    : new Block[]{Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};
            return blocks[dice.nextInt(blocks.length)].defaultBlockState();
        }
    }
}
