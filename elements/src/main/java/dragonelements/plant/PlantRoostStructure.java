package dragonelements.plant;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonelements.ElementSet;
import dragonelements.den.RoostStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A nest of roots and leaves in the forest with flowers as tall as trees around it, where a young plant dragon lives. */
public class PlantRoostStructure extends RoostStructure {
    public static final MapCodec<PlantRoostStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i)).apply(i, PlantRoostStructure::new));

    protected PlantRoostStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public double chance() {
        return 0.6;
    }

    @Override
    protected RoostPiece piece(BlockPos center, long seed, boolean mesa) {
        return new Piece(center, seed);
    }

    @Override
    public StructureType<?> type() {
        return PlantElement.ROOST.get();
    }

    public static class Piece extends RoostPiece {
        private static final int FLOWERS = 6;

        Piece(BlockPos center, long seed) {
            super(PlantElement.ROOST_PIECE.get(), center, seed);
        }

        public Piece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(PlantElement.ROOST_PIECE.get(), context, tag);
        }

        @Override
        protected ElementSet element() {
            return PlantElement.SET;
        }

        @Override
        protected double ground(double r, double angle) {
            return r < 6 ? 0 : r < 8.6 ? 1.4 + 0.7 * Math.sin(angle * 7 + this.turn) : 0.3;
        }

        @Override
        protected BlockState soil(int x, int y, int z, double r, boolean top) {
            RandomSource dice = this.at(x, y, z);
            if (r >= 6 && r < 8.6 && y > 0) return dice.nextInt(3) == 0 ? PlantCaveStructure.CavePiece.leaves(dice) : root();
            if (!top) return (dice.nextBoolean() ? Blocks.ROOTED_DIRT.defaultBlockState() : this.covered(Blocks.DIRT));
            if (r < 6) return dice.nextInt(4) == 0 ? root() : Blocks.MOSS_BLOCK.defaultBlockState();
            return dice.nextInt(3) == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : dice.nextInt(5) == 0 ? Blocks.PODZOL.defaultBlockState() : this.covered(Blocks.GRASS_BLOCK);
        }

        /** Stems that lean outwards and a flower on top of each, that looks at the nest. */
        @Override
        protected BlockState above(int x, int y, int z, double r) {
            for (int i = 0; i < FLOWERS; i++) {
                double a = this.turn + Math.PI * 2 * i / FLOWERS, tall = 7.5 + 3 * Math.abs(Math.sin(i * 2.7 + this.turn));
                double along = x * Math.cos(a) + z * Math.sin(a), side = -x * Math.sin(a) + z * Math.cos(a), t = (y + 1) / (tall + 1);
                double d = Math.hypot(along - 12.2 + 3.2 * t * t, side), up = y - tall;
                if (t <= 1 && d < 1.25 - 0.55 * t) return (this.at(x, y, z).nextInt(4) == 0 ? Blocks.MOSS_BLOCK : Blocks.JUNGLE_WOOD).defaultBlockState();
                // a dish of petals that tilts to the inside
                double out = along - 9, tilt = up - out * 0.45, flat = Math.hypot(out, side);
                double petal = 3.1 + 1.0 * Math.cos(Math.atan2(side, out) * 5);
                if (flat < 1.2 && Math.abs(tilt) < 0.9) return Blocks.SHROOMLIGHT.defaultBlockState();
                if (flat < petal && Math.abs(tilt - flat * flat * 0.09) < 0.62)
                    return (i % 3 == 0 ? Blocks.CHERRY_LEAVES : i % 3 == 1 ? Blocks.YELLOW_POPLAR_LEAVES : Blocks.PALE_OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            }
            return null;
        }

        @Override
        protected void furnish(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, double r) {
            RandomSource dice = this.at(x, 777, z);
            int roll = dice.nextInt(100);
            if (this.chestAt(x, z, 2, 4)) this.chest(level, pos, dice, "roost");
            else if (r < 5.8) {
                if (roll < 38) level.setBlock(pos, pile(dice, 5), Block.UPDATE_CLIENTS);
            } else if (r > 8.6 && roll < 45) {
                Block plant = switch (roll % 9) {
                    case 0, 1 -> Blocks.FERN;
                    case 2 -> Blocks.FLOWERING_AZALEA;
                    case 3 -> Blocks.PINK_TULIP;
                    case 4 -> PlantElement.SET.lily.get();
                    case 5 -> Blocks.ALLIUM;
                    case 6 -> Blocks.MOSS_CARPET;
                    default -> Blocks.SHORT_GRASS;
                };
                if (plant.defaultBlockState().canSurvive(level, pos)) level.setBlock(pos, plant.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        private static BlockState root() {
            return Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false);
        }
    }
}
