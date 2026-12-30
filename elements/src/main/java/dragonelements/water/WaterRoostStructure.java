package dragonelements.water;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import com.iafenvoy.iceandfire.item.block.PileBlock;

/** A bowl of coral on the sea floor, under the ribs of something that was even bigger, where a young water dragon lives. */
public class WaterRoostStructure extends RoostStructure {
    public static final MapCodec<WaterRoostStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i)).apply(i, WaterRoostStructure::new));

    protected WaterRoostStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected boolean fits(int lowest, int highest, int sea) {
        return highest < sea - 13 && highest - lowest <= 12;
    }

    @Override
    public double chance() {
        return 0.5;
    }

    @Override
    protected RoostPiece piece(BlockPos center, long seed, boolean mesa) {
        return new Piece(center, seed);
    }

    @Override
    public StructureType<?> type() {
        return WaterElement.ROOST.get();
    }

    public static class Piece extends RoostPiece {
        Piece(BlockPos center, long seed) {
            super(WaterElement.ROOST_PIECE.get(), center, seed);
        }

        public Piece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(WaterElement.ROOST_PIECE.get(), context, tag);
        }

        @Override
        protected ElementSet element() {
            return WaterElement.SET;
        }

        @Override
        protected BlockState empty() {
            return Blocks.WATER.defaultBlockState();
        }

        @Override
        protected double ground(double r, double angle) {
            return r < 6.5 ? -1 : r < 8 ? 0 : 1.6 + 0.8 * Math.sin(angle * 5 + this.turn);
        }

        @Override
        protected BlockState soil(int x, int y, int z, double r, boolean top) {
            RandomSource dice = this.at(x, y, z);
            if (r > 7.5 && r < 11.5) return dice.nextInt(3) == 0 ? Blocks.PRISMARINE.defaultBlockState() : WaterCaveStructure.CavePiece.coral(dice, false);
            if (r < 7.5) return switch (dice.nextInt(6)) {
                case 0 -> Blocks.DARK_PRISMARINE.defaultBlockState();
                case 1 -> Blocks.PRISMARINE_BRICKS.defaultBlockState();
                case 2 -> top ? Blocks.SAND.defaultBlockState() : this.covered(Blocks.STONE);
                default -> Blocks.PRISMARINE.defaultBlockState();
            };
            return dice.nextInt(3) == 0 ? this.covered(Blocks.GRAVEL) : dice.nextInt(4) == 0 ? this.covered(Blocks.COBBLESTONE) : Blocks.SAND.defaultBlockState();
        }

        @Override
        protected BlockState above(int x, int y, int z, double r) {
            double rib = this.horn(x, y, z, 7, 10.5, 4.5, 12, 1.6);
            if (rib < 0) return null;
            // bones of the sea with a light in the tips
            if (y >= 8 && rib > 0.35) return Blocks.SEA_LANTERN.defaultBlockState();
            return (this.at(x, y, z).nextInt(5) == 0 ? Blocks.PRISMARINE_BRICKS : Blocks.DARK_PRISMARINE).defaultBlockState();
        }

        @Override
        protected void furnish(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, double r) {
            RandomSource dice = this.at(x, 777, z);
            int roll = dice.nextInt(100);
            if (this.chestAt(x, z, 2, 4)) this.chest(level, pos, dice, "roost");
            else if (r < 7) {
                if (roll < 38) level.setBlock(pos, pile(dice, 5).setValue(PileBlock.WATERLOGGED, true), Block.UPDATE_CLIENTS);
            } else if (roll < 30) level.setBlock(pos, WaterCaveStructure.CavePiece.coral(dice, true), Block.UPDATE_CLIENTS);
            else if (roll < 60) level.setBlock(pos, Blocks.SEAGRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
