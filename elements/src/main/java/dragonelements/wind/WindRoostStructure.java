package dragonelements.wind;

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

/** A nest of straw and feathers on a mound combed by the wind, under arches of white rock that curl around it. */
public class WindRoostStructure extends RoostStructure {
    public static final MapCodec<WindRoostStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i)).apply(i, WindRoostStructure::new));
    private static final int ARCHES = 5;

    protected WindRoostStructure(StructureSettings settings) {
        super(settings);
    }

    /** Meadows are on slopes. */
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
        return new Piece(center, seed);
    }

    @Override
    public StructureType<?> type() {
        return WindElement.ROOST.get();
    }

    public static class Piece extends RoostPiece {
        Piece(BlockPos center, long seed) {
            super(WindElement.ROOST_PIECE.get(), center, seed);
        }

        public Piece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(WindElement.ROOST_PIECE.get(), context, tag);
        }

        @Override
        protected ElementSet element() {
            return WindElement.SET;
        }

        @Override
        protected double ground(double r, double angle) {
            return r < 6 ? 2 : r < 7.6 ? 3.4 : 2.6 + 0.5 * Math.sin(angle * 4 + this.turn);
        }

        @Override
        protected BlockState soil(int x, int y, int z, double r, boolean top) {
            RandomSource dice = this.at(x, y, z);
            if (r < 7.6) return (dice.nextInt(4) == 0 ? Blocks.WOOL.white() : dice.nextInt(12) == 0 ? Blocks.BONE_BLOCK : Blocks.HAY_BLOCK).defaultBlockState();
            // furrows in a spiral
            boolean furrow = Math.sin(Math.atan2(z, x) * 3 + r * 0.9 + this.turn) > 0.72;
            if (top) return furrow ? Blocks.CALCITE.defaultBlockState() : this.covered(dice.nextInt(7) == 0 ? Blocks.COBBLESTONE : Blocks.GRASS_BLOCK);
            BlockState ore = this.ore(dice);
            return ore != null ? ore : this.covered(y < -1 ? Blocks.STONE : Blocks.DIRT);
        }

        /** Each arch comes out of the ground at the edge, goes up while it turns around the nest and ends in a point over it. */
        @Override
        protected BlockState above(int x, int y, int z, double r) {
            double angle = Math.atan2(z, x);
            for (int i = 0; i < ARCHES; i++) {
                double from = this.turn + Math.PI * 2 * i / ARCHES, t = Math.floorMod((int) Math.round((angle - from) * 1000), 6283) / 1000.0 / 1.35;
                if (t > 1) continue;
                double away = Math.hypot(r - (13.2 - 5.2 * t * t), (y - 1 - 11.5 * Math.sin(t * Math.PI * 0.62)) * (0.75 + 0.25 * t)), size = 1.75 * Math.pow(1 - t, 0.6) + 0.45;
                if (away < size) return (away > size - 0.7 && Math.floorMod((int) (t * 14), 3) == 0 ? Blocks.SMOOTH_QUARTZ : (x + y + z) % 5 == 0 ? Blocks.POLISHED_DIORITE : Blocks.CALCITE).defaultBlockState();
            }
            return null;
        }

        @Override
        protected void furnish(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, double r) {
            RandomSource dice = this.at(x, 777, z);
            if (r < 6 && this.chestAt(x, z, 2, 4.4)) this.chest(level, pos, dice, "roost");
            else if (r < 6 && dice.nextInt(100) < 38) level.setBlock(pos, pile(dice, 4), Block.UPDATE_CLIENTS);
            else if (r > 8.4 && dice.nextInt(100) < 20) {
                BlockState plant = (dice.nextInt(4) == 0 ? WindElement.SET.lily.get() : dice.nextInt(3) == 0 ? Blocks.OXEYE_DAISY : Blocks.SHORT_GRASS).defaultBlockState();
                if (plant.canSurvive(level, pos)) level.setBlock(pos, plant, Block.UPDATE_CLIENTS);
            }
        }
    }
}
