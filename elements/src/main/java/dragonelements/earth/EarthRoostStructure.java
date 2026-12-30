package dragonelements.earth;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonelements.ElementSet;
import dragonelements.den.RoostStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A crater with a crown of rock fangs that lean over it, where a young earth dragon lives. */
public class EarthRoostStructure extends RoostStructure {
    public static final MapCodec<EarthRoostStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i)).apply(i, EarthRoostStructure::new));

    protected EarthRoostStructure(StructureSettings settings) {
        super(settings);
    }

    /** Mountains have no flat ground. */
    @Override
    protected boolean fits(int lowest, int highest, int sea) {
        return lowest >= sea - 1 && highest - lowest <= 18;
    }

    @Override
    public double chance() {
        return 1.0;
    }

    @Override
    protected RoostPiece piece(BlockPos center, long seed, boolean mesa) {
        return new Piece(center, seed, mesa);
    }

    @Override
    public StructureType<?> type() {
        return EarthElement.ROOST.get();
    }

    public static class Piece extends RoostPiece {
        private final boolean mesa;

        Piece(BlockPos center, long seed, boolean mesa) {
            super(EarthElement.ROOST_PIECE.get(), center, seed);
            this.mesa = mesa;
        }

        public Piece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(EarthElement.ROOST_PIECE.get(), context, tag);
            this.mesa = tag.getBooleanOr("mesa", false);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            super.addAdditionalSaveData(context, tag);
            tag.putBoolean("mesa", this.mesa);
        }

        @Override
        protected ElementSet element() {
            return EarthElement.SET;
        }

        @Override
        protected double ground(double r, double angle) {
            return r < 6.5 ? -1 : r < 8 ? 0 : 1.5 + 0.9 * Math.sin(angle * 6 + this.turn);
        }

        @Override
        protected BlockState soil(int x, int y, int z, double r, boolean top) {
            RandomSource dice = this.at(x, y, z);
            if (r > 7.5 && r < 12) return dice.nextInt(12) == 0 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : Strata.at(this.mesa, x, y, z);
            if (r <= 7.5) return switch (dice.nextInt(14)) {
                case 0 -> Blocks.RAW_GOLD_BLOCK.defaultBlockState();
                case 1, 2 -> Blocks.AMETHYST_BLOCK.defaultBlockState();
                case 3, 4, 5 -> this.covered(Blocks.GRAVEL);
                case 6, 7 -> this.covered(Blocks.COBBLESTONE);
                default -> this.covered(Blocks.STONE);
            };
            return top && this.mesa && dice.nextBoolean() ? Blocks.RED_SAND.defaultBlockState() : this.covered(dice.nextInt(3) == 0 ? Blocks.GRAVEL : Blocks.DIRT);
        }

        @Override
        protected BlockState above(int x, int y, int z, double r) {
            double fang = this.horn(x, y, z, 9, 10.5, 5.5, 13, 2.3);
            if (fang < 0) return null;
            // some of them have a heart of crystal that comes out at the tip
            return y > 7 && this.at((int) Math.round(Math.atan2(z, x) * 1.4), 3, 9).nextInt(5) < 2 ? Strata.crystal(fang * 2, this.at(x, y, z).nextInt(21)) : Strata.at(this.mesa, x, y, z);
        }

        @Override
        protected void furnish(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, double r) {
            RandomSource dice = this.at(x, 777, z);
            int roll = dice.nextInt(100);
            if (this.chestAt(x, z, 2, 4)) this.chest(level, pos, dice, "roost");
            else if (r < 7 && roll < 38) level.setBlock(pos, pile(dice, 5), Block.UPDATE_CLIENTS);
            else if (level.getBlockState(pos.below()).is(Blocks.AMETHYST_BLOCK))
                level.setBlock(pos, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP), Block.UPDATE_CLIENTS);
            else if (r > 11 && roll < 6) {
                BlockState plant = (roll < 3 ? EarthElement.SET.lily.get() : Blocks.DEAD_BUSH).defaultBlockState();
                if (plant.canSurvive(level, pos)) level.setBlock(pos, plant, Block.UPDATE_CLIENTS);
            }
        }
    }
}
