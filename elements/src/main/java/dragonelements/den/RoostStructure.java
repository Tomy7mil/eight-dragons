package dragonelements.den;

import com.iafenvoy.iceandfire.world.DangerousGeneration;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

import java.util.Optional;

/** The small nest of a dragon that is not old yet, on the ground or on the sea floor, open to the sky. */
public abstract class RoostStructure extends Structure implements DangerousGeneration, Territory.Lair {

    protected RoostStructure(StructureSettings settings) {
        super(settings);
    }

    /** How often it comes out in its biomes, so that there are about as many dragons of every kind. */
    @Override
    public abstract double chance();

    protected abstract RoostPiece piece(BlockPos center, long seed, boolean mesa);

    /** Whether the ground, between these two heights, is good for this kind. */
    protected boolean fits(int lowest, int highest, int sea) {
        return lowest >= sea - 1 && highest - lowest <= 10;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!Territory.free(context, this, false)) return Optional.empty();
        int x = context.chunkPos().getBlockX(8), z = context.chunkPos().getBlockZ(8);
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE, sum = 0;
        for (int i = 0; i < 5; i++) {
            int y = context.chunkGenerator().getFirstOccupiedHeight(x + (i == 1 ? 9 : i == 2 ? -9 : 0), z + (i == 3 ? 9 : i == 4 ? -9 : 0), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            lowest = Math.min(lowest, y);
            highest = Math.max(highest, y);
            sum += y;
        }
        BlockPos floor = new BlockPos(x, Math.round(sum / 5F), z);
        if (!this.fits(lowest, highest, context.chunkGenerator().getSeaLevel()) || !this.isFarEnoughFromSpawn(floor)) return Optional.empty();
        return Optional.of(new GenerationStub(floor, pieces -> pieces.addPiece(this.piece(floor, context.random().nextLong(), isMesa(context, floor)))));
    }

    public static boolean isMesa(GenerationContext context, BlockPos pos) {
        return context.noiseBiomeResolver().getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2).is(BiomeTags.IS_BADLANDS);
    }

    public abstract static class RoostPiece extends DenPiece {
        protected static final int RADIUS = 17, UP = 16;
        /** the flat part of the nest */
        protected static final double INNER = 10.5;
        protected final double turn;

        protected RoostPiece(StructurePieceType type, BlockPos center, long seed) {
            super(type, box(center, RADIUS, 12, UP), center, seed);
            this.turn = turn(seed);
        }

        protected RoostPiece(StructurePieceType type, StructurePieceSerializationContext context, CompoundTag tag) {
            super(type, tag);
            this.turn = turn(this.seed);
        }

        /** Height of the ground of the nest over the centre. */
        protected abstract double ground(double r, double angle);

        protected abstract BlockState soil(int x, int y, int z, double r, boolean top);

        /** What stands on the nest above its ground, or null. */
        protected abstract BlockState above(int x, int y, int z, double r);

        /** Treasure and plants on the ground, once the column is done. */
        protected abstract void furnish(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, double r);

        protected BlockState empty() {
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        protected void column(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z) {
            double r = Math.hypot(x, z), angle = Math.atan2(z, x);
            if (r > RADIUS) return;
            int base = this.center.getY(), land = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, px, pz) - 1 - base;
            // the edge melts into the ground around
            double far = Math.clamp((r - INNER) / (RADIUS - 1 - INNER) + (this.at(px, 5, pz).nextDouble() - 0.5) * 0.12, 0, 1);
            double smooth = far * far * (3 - 2 * far);
            int ground = Mth.floor(Mth.lerp(smooth, this.ground(r, angle), land) + 0.5);
            boolean own = this.at(px, 6, pz).nextDouble() > smooth * 1.4 - 0.25;
            for (int y = Math.clamp(Math.min(ground, land) - 3, -11, 0); y <= ground; y++)
                if (own || y > land) put(level, pos.set(px, base + y, pz), this.soil(x, y, z, r, y == ground));
            for (int y = ground + 1; y < UP; y++) {
                BlockState state = this.above(x, y, z, r);
                if (state != null) put(level, pos.set(px, base + y, pz), state);
                else if (y <= land || r < INNER && !level.getBlockState(pos.set(px, base + y, pz)).is(this.empty().getBlock())) put(level, pos.set(px, base + y, pz), this.empty());
            }
            pos.set(px, base + ground + 1, pz);
            if (level.getBlockState(pos).is(this.empty().getBlock())) this.furnish(level, pos, x, z, r);
        }

        @Override
        protected void addDragon(WorldGenLevel level) {
            this.addYoung(level, this.center.above(Mth.floor(this.ground(0, 0) + 0.5) + 1));
        }

        /**
         * Curved horns that stand in a ring and lean over the nest.
         *
         * @param count how many, @param from distance to the centre of their foot, @param to of their tip
         * @return how deep inside of one the point is, from 0 on its skin to 1 in its core, or less than 0
         */
        protected final double horn(double x, double y, double z, int count, double from, double to, double height, double thick) {
            double best = -1;
            for (int i = 0; i < count; i++) {
                double a = this.turn + Math.PI * 2 * i / count, tall = height * (0.72 + 0.28 * Math.abs(Math.sin(i * 2.7 + this.turn)));
                double t = (y + 2) / (tall + 2);
                if (t < 0 || t > 1) continue;
                double along = x * Math.cos(a) + z * Math.sin(a), side = -x * Math.sin(a) + z * Math.cos(a);
                double lean = from + 1.2 * Math.sin(t * Math.PI) + (to - from) * t * t, size = thick * Math.pow(1 - t, 0.7) + 0.35;
                best = Math.max(best, 1 - Math.hypot(along - lean, side - 0.8 * Math.sin(t * 3 + i)) / size);
            }
            return best;
        }

        /** The place of one of the chests of the nest. */
        protected final boolean chestAt(int x, int z, int count, double r) {
            for (int i = 0; i < count; i++) {
                double a = this.turn + 0.8 + i * 2.6;
                if (Mth.floor(Math.cos(a) * r + 0.5) == x && Mth.floor(Math.sin(a) * r + 0.5) == z) return true;
            }
            return false;
        }
    }
}
