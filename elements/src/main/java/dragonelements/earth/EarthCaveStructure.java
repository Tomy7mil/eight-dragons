package dragonelements.earth;

import com.iafenvoy.iceandfire.world.DangerousGeneration;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonelements.ElementSet;
import dragonelements.den.DenPiece;
import dragonelements.den.RoostStructure;
import dragonelements.den.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A mesa that is a geode inside: terraces of layered rock with two clefts to go in, a hall of amethyst full of
 * crystals as thick as trees where a mother earth dragon sleeps on her treasure, and a crown of crystals that broke
 * through the roof and is seen from far away.
 */
public class EarthCaveStructure extends Structure implements DangerousGeneration, Territory.Lair {
    public static final MapCodec<EarthCaveStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i)).apply(i, EarthCaveStructure::new));
    /** half the width of everything, depth, height of the hall, of the mesa and of the crystals */
    private static final int RADIUS = 40, DEPTH = 13, HALL = 27, TOP = 33, HEIGHT = 60;

    protected EarthCaveStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public double chance() {
        return 0.75;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!Territory.free(context, this, true)) return Optional.empty();
        int x = context.chunkPos().getBlockX(8), z = context.chunkPos().getBlockZ(8);
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE, sum = 0;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int y = context.chunkGenerator().getFirstOccupiedHeight(x + dx * 22, z + dz * 22, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
                sum += y;
            }
        BlockPos floor = new BlockPos(x, (sum / 9 + lowest) / 2, z);
        // Mountains are steep: it is enough that it does not hang in the air on one side nor drown on the other
        if (lowest < context.chunkGenerator().getSeaLevel() - 8 || highest - lowest > 46 || floor.getY() + HEIGHT > context.heightAccessor().getMaxY() - 4 || !this.isFarEnoughFromSpawn(floor))
            return Optional.empty();
        return Optional.of(new GenerationStub(floor, pieces -> pieces.addPiece(new CavePiece(floor, context.random().nextLong(), RoostStructure.isMesa(context, floor)))));
    }

    @Override
    public StructureType<?> type() {
        return EarthElement.CAVE.get();
    }

    public static class CavePiece extends DenPiece {
        private final boolean mesa;
        private final double turn;
        private final List<Strata.Crystal> crystals = new ArrayList<>();

        CavePiece(BlockPos center, long seed, boolean mesa) {
            super(EarthElement.CAVE_PIECE.get(), box(center, RADIUS, DEPTH, HEIGHT), center, seed);
            this.mesa = mesa;
            this.turn = turn(seed);
            this.growCrystals();
        }

        public CavePiece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(EarthElement.CAVE_PIECE.get(), tag);
            this.mesa = tag.getBooleanOr("mesa", false);
            this.turn = turn(this.seed);
            this.growCrystals();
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
        protected void addDragon(WorldGenLevel level) {
            this.addMother(level, this.center.above(this.ground(0, 0, 0) + 2));
        }

        // ---- shapes

        private void growCrystals() {
            RandomSource dice = new LegacyRandomSource(this.seed ^ 0x6E0DEL);
            // the crown: they start in the roof of the hall and open to the sky
            for (int i = 0; i < 8; i++) {
                double a = this.turn + i * Math.PI / 4 + dice.nextDouble() * 0.4, lean = i == 0 ? 0.06 : 0.25 + dice.nextDouble() * 0.5;
                double from = i == 0 ? 0 : 4 + dice.nextDouble() * 5;
                this.crystals.add(Strata.Crystal.of(Math.cos(a) * from, HALL - 3, Math.sin(a) * from, Math.cos(a) * lean, 1, Math.sin(a) * lean, i == 0 ? 35 : 18 + dice.nextInt(12), i == 0 ? 4.4 : 2.2 + dice.nextDouble() * 1.4));
            }
            // on the terraces outside
            for (int i = 0; i < 9; i++) {
                double a = this.turn + (i + 0.5) * Math.PI * 2 / 9 + dice.nextDouble() * 0.3, y = 2 + dice.nextInt(18), r = this.mesa(a, y) - 3;
                if (this.door(Math.cos(a) * r, Math.sin(a) * r, 3) || this.door(Math.cos(a + 0.12) * r, Math.sin(a + 0.12) * r, 3) || this.door(Math.cos(a - 0.12) * r, Math.sin(a - 0.12) * r, 3)) continue;
                this.crystals.add(Strata.Crystal.of(Math.cos(a) * r, y, Math.sin(a) * r, Math.cos(a), 0.7 + dice.nextDouble(), Math.sin(a), 8 + dice.nextInt(7), 1.3 + dice.nextDouble() * 1.1));
            }
            // inside, out of the walls and the roof
            for (int i = 0; i < 16; i++) {
                double a = this.turn + i * 2.4, y = i % 2 == 0 ? 1 + dice.nextInt(5) : 10 + dice.nextInt(12), r = this.hall(y) + 1;
                if (y < 16 && (this.door(Math.cos(a) * 24, Math.sin(a) * 24, 1) || this.door(Math.cos(a + 0.15) * 24, Math.sin(a + 0.15) * 24, 1) || this.door(Math.cos(a - 0.15) * 24, Math.sin(a - 0.15) * 24, 1))) continue;
                double up = i % 2 == 0 ? 0.6 + dice.nextDouble() : -0.7 + dice.nextDouble() * 0.6;
                this.crystals.add(Strata.Crystal.of(Math.cos(a) * r, y, Math.sin(a) * r, -Math.cos(a), up, -Math.sin(a), 8 + dice.nextInt(7), 1.1 + dice.nextDouble() * 1.3));
            }
        }

        /** Radius of the mesa: terraces of five blocks that get narrower. */
        private double mesa(double angle, double y) {
            double step = Math.max(0, Math.floor(y / 5)) * 5;
            double edge = Math.floorMod((int) Math.floor(y), 5) == 4 ? 0.9 : 0;
            return 35.5 - Math.pow(step / 32, 1.4) * 15 + 2.4 * Math.sin(angle * 4 + this.turn) + 1.3 * Math.sin(angle * 9 + step * 0.6) + edge;
        }

        private double hall(double y) {
            return y <= 4 ? 24.5 : y >= HALL ? 0 : 24.5 * Math.sqrt(1 - Math.pow((y - 4) / (HALL - 4), 2));
        }

        /** Blocks between a point and the wall of the hall, negative inside of it. */
        private double wall(double r, double angle, double y) {
            double rough = 0.8 * Math.sin(angle * 7 + y * 0.5) + 0.6 * Math.cos(y * 0.9 - angle * 3);
            if (y <= 4) return r - 24.5 - rough;
            return (Math.sqrt(Math.pow(r / 24.5, 2) + Math.pow((y - 4) / (HALL - 4), 2)) - 1) * 23.5 - rough;
        }

        /** Two clefts that go through the mesa, narrower towards the top. */
        private boolean door(double x, double z, double y) {
            if (y < 0) return false;
            for (int i = 0; i < 2; i++) {
                double a = this.turn + i * 2.7, along = x * Math.cos(a) + z * Math.sin(a), side = -x * Math.sin(a) + z * Math.cos(a);
                if (along > 14 && Math.abs(side + Math.sin(along * 0.4 + y * 0.2) * 1.1) < 5.2 * (1 - y / 21)) return true;
            }
            return false;
        }

        private boolean pillar(double x, double y, double z) {
            for (int i = 0; i < 4; i++) {
                double a = this.turn + 0.75 + i * Math.PI / 2, d = Math.hypot(x - Math.cos(a) * 16.5, z - Math.sin(a) * 16.5);
                if (d < 1.5 + Math.pow((y - 9) / 9.0, 2) * 1.7 && !this.door(x, z, Math.max(y, 0))) return true;
            }
            return false;
        }

        /** Height of the floor of the hall, with a mound for the nest. */
        private int ground(double r, int x, int z) {
            return Mth.floor((r < 10 ? (10 - r) * 0.3 : 0) + Math.sin(x * 0.4 + this.turn) * 0.45 + Math.cos(z * 0.37) * 0.45 + 0.2);
        }

        // ---- building

        @Override
        protected void column(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z) {
            double r = Math.hypot(x, z), angle = Math.atan2(z, x);
            int ground = this.ground(r, x, z);
            for (int y = -DEPTH; y < HEIGHT; y++) {
                BlockState state = this.block(x, y, z, r, angle, ground);
                if (state != null) put(level, pos.set(px, this.center.getY() + y, pz), state);
            }
            if (this.wall(r, angle, 1) < -0.5) this.furnish(level, pos, px, pz, x, z, r, angle, ground);
            else this.weather(level, pos, px, pz, r, angle);
        }

        private BlockState block(int x, int y, int z, double r, double angle, int ground) {
            RandomSource dice = this.at(x, y, z);
            double wall = this.wall(r, angle, Math.max(y, 0));
            boolean inside = y >= 0 && wall < 0 && y < HALL + 1, door = this.door(x, z, y);
            if (inside && y <= ground) return this.floor(r, y == ground, dice);
            if (!door || y > 14)
                for (Strata.Crystal crystal : this.crystals) {
                    double depth = crystal.depth(x, y, z);
                    if (depth > 0) return Strata.crystal(depth, dice.nextInt(21));
                }
            if (inside) return this.pillar(x, y, z) ? Strata.at(this.mesa, x, y, z) : Blocks.AIR.defaultBlockState();
            if (door && r < RADIUS - 1) return Blocks.AIR.defaultBlockState();
            // the cracks from which the crown came out
            if (y > HALL - 6 && r < 5.5 + 3.5 * Math.pow(Math.abs(Math.cos(angle * 2.5 + this.turn)), 3)) return Blocks.AIR.defaultBlockState();
            if (y >= TOP || r > this.mesa(angle, y)) return null;
            if (y < 0) {
                if (r > this.mesa(angle, 0) - 2 && dice.nextInt(3) > 0) return null;
                BlockState ore = this.ore(dice);
                return ore != null ? ore : y > -3 && r < 27 ? this.covered(dice.nextInt(3) == 0 ? Blocks.COBBLESTONE : Blocks.STONE) : Strata.at(this.mesa, x, y, z);
            }
            if (wall < 1.5) return (dice.nextInt(9) == 0 ? Blocks.BUDDING_AMETHYST : dice.nextInt(14) == 0 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.AMETHYST_BLOCK).defaultBlockState();
            if (wall < 2.6) return Blocks.CALCITE.defaultBlockState();
            if (wall < 3.6) return Blocks.SMOOTH_BASALT.defaultBlockState();
            BlockState ore = r < this.mesa(angle, y) - 1.5 ? this.ore(dice) : null;
            return ore != null ? ore : Strata.at(this.mesa, x, y, z);
        }

        private BlockState floor(double r, boolean top, RandomSource dice) {
            if (!top) return this.covered(Blocks.STONE);
            if (r < 9.5) return switch (dice.nextInt(9)) {
                case 0 -> Blocks.RAW_GOLD_BLOCK.defaultBlockState();
                case 1 -> Blocks.BONE_BLOCK.defaultBlockState();
                case 2, 3 -> Blocks.CALCITE.defaultBlockState();
                case 4 -> Blocks.RAW_COPPER_BLOCK.defaultBlockState();
                default -> Blocks.SMOOTH_BASALT.defaultBlockState();
            };
            return switch (dice.nextInt(9)) {
                case 0, 1 -> this.covered(Blocks.GRAVEL);
                case 2 -> this.covered(Blocks.COBBLESTONE);
                case 3 -> Blocks.AMETHYST_BLOCK.defaultBlockState();
                case 4, 5 -> Blocks.SMOOTH_BASALT.defaultBlockState();
                default -> this.covered(Blocks.STONE);
            };
        }

        /** Treasure, chests, buds on the floor and on every wall. */
        private void furnish(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z, double r, double angle, int ground) {
            RandomSource dice = this.at(px, 777, pz);
            int base = this.center.getY(), roll = dice.nextInt(100);
            pos.set(px, base + ground + 1, pz);
            if (level.getBlockState(pos).isAir()) {
                if (roll == 0 || r > 4 && r < 9 && roll < 4) this.chest(level, pos, dice, "female_cave");
                else if (dice.nextDouble() < (r < 9.5 ? 0.75 : 0.14)) level.setBlock(pos, pile(dice, r < 9.5 ? 8 : 4), Block.UPDATE_CLIENTS);
                else if (r > 10 && roll < 16) level.setBlock(pos, bud(dice, Direction.UP), Block.UPDATE_CLIENTS);
            }
            for (int y = ground + 2; y < HALL; y++) {
                double wall = this.wall(r, angle, y);
                if (wall > 0 || wall < -2.5 || dice.nextInt(4) != 0 || !level.getBlockState(pos.set(px, base + y, pz)).isAir()) continue;
                Direction out = y > 20 ? Direction.UP : Direction.getApproximateNearest(x, 0, z);
                pos.move(out);
                BlockState behind = level.getBlockState(pos);
                pos.move(out.getOpposite());
                if (behind.is(Blocks.AMETHYST_BLOCK) || behind.is(Blocks.BUDDING_AMETHYST)) level.setBlock(pos, bud(dice, out.getOpposite()), Block.UPDATE_CLIENTS);
            }
        }

        private static BlockState bud(RandomSource dice, Direction facing) {
            Block block = switch (dice.nextInt(5)) {
                case 0 -> Blocks.MEDIUM_AMETHYST_BUD;
                case 1 -> Blocks.LARGE_AMETHYST_BUD;
                default -> Blocks.AMETHYST_CLUSTER;
            };
            return block.defaultBlockState().setValue(AmethystClusterBlock.FACING, facing);
        }

        /** Dust, dead bushes and lilies on the terraces. */
        private void weather(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, double r, double angle) {
            RandomSource dice = this.at(px, 555, pz);
            if (r > this.mesa(angle, 0) || dice.nextInt(3) != 0) return;
            int y = TOP + 1;
            while (y > 0 && level.getBlockState(pos.set(px, this.center.getY() + y, pz)).isAir()) y--;
            if (y == 0 || r > this.mesa(angle, y)) return;
            boolean plant = dice.nextInt(7) == 0;
            BlockState soil = this.mesa ? Blocks.RED_SAND.defaultBlockState() : dice.nextInt(3) == 0 ? this.covered(Blocks.GRAVEL) : Blocks.GRASS_BLOCK.defaultBlockState();
            if (level.getBlockState(pos).canOcclude() && !level.getBlockState(pos).is(Blocks.AMETHYST_BLOCK)) {
                level.setBlock(pos, soil, Block.UPDATE_CLIENTS);
                BlockState top = (dice.nextInt(3) == 0 ? EarthElement.SET.lily.get() : this.mesa ? Blocks.DEAD_BUSH : Blocks.SHORT_GRASS).defaultBlockState();
                pos.move(0, 1, 0);
                if (plant && top.canSurvive(level, pos)) level.setBlock(pos, top, Block.UPDATE_CLIENTS);
            }
        }
    }
}
