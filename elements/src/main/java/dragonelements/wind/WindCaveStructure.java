package dragonelements.wind;

import com.iafenvoy.iceandfire.world.DangerousGeneration;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonelements.ElementSet;
import dragonelements.den.DenPiece;
import dragonelements.den.RoostStructure;
import dragonelements.den.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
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
 * An island in the sky with a ring of clouds: a hill hollowed out by the wind, with four arches and an eye open to the
 * sky, where a mother wind dragon sleeps on her treasure. A spiral of little islands goes up to it from the ground.
 */
public class WindCaveStructure extends Structure implements DangerousGeneration, Territory.Lair {
    public static final MapCodec<WindCaveStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i)).apply(i, WindCaveStructure::new));
    /** half the width of everything, height of the hall and of the hill, thickness of the island below its floor */
    private static final int RADIUS = 46, HALL = 23, HILL = 28, ROOT = 25;
    /** distance of the steps to the centre, and turn from one to the next */
    private static final double PATH = 37.5, TURN = 0.145;

    protected WindCaveStructure(StructureSettings settings) {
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
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int y = context.chunkGenerator().getFirstOccupiedHeight(x + dx * 30, z + dz * 30, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
            }
        BlockPos floor = new BlockPos(x, highest + ROOT + 5, z);
        if (highest - lowest > 50 || floor.getY() + HILL + 8 > context.heightAccessor().getMaxY() || !this.isFarEnoughFromSpawn(floor)) return Optional.empty();
        int drop = floor.getY() - lowest + 6;
        return Optional.of(new GenerationStub(floor, pieces -> pieces.addPiece(new CavePiece(floor, context.random().nextLong(), drop))));
    }

    @Override
    public StructureType<?> type() {
        return WindElement.CAVE.get();
    }

    public static class CavePiece extends DenPiece {
        private final double turn;
        private final List<double[]> clouds = new ArrayList<>(), trees = new ArrayList<>();

        CavePiece(BlockPos center, long seed, int drop) {
            super(WindElement.CAVE_PIECE.get(), box(center, RADIUS, drop, HILL + 6), center, seed);
            this.turn = turn(seed);
            this.scatter();
        }

        public CavePiece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(WindElement.CAVE_PIECE.get(), tag);
            this.turn = turn(this.seed);
            this.scatter();
        }

        @Override
        protected ElementSet element() {
            return WindElement.SET;
        }

        @Override
        protected void addDragon(WorldGenLevel level) {
            this.addMother(level, this.center.above(this.ground(0, 0, 0) + 2));
        }

        // ---- shapes

        private void scatter() {
            RandomSource dice = new LegacyRandomSource(this.seed ^ 0xC10D5L);
            for (int i = 0; i < 15; i++) {  // x, y, z, width, height
                double a = this.turn + i * Math.PI * 2 / 15 + dice.nextDouble() * 0.3, r = 33 + dice.nextDouble() * 7, wide = 3.6 + dice.nextDouble() * 2.8;
                this.clouds.add(new double[]{Math.cos(a) * r, -12 + dice.nextDouble() * 9, Math.sin(a) * r, wide, wide * 0.45});
                if (i % 2 == 0) this.clouds.add(new double[]{Math.cos(a + 0.13) * (r + 1), this.clouds.getLast()[1] + 1.4, Math.sin(a + 0.13) * (r + 1), wide * 0.65, wide * 0.42});
            }
            for (int i = 0; i < 4; i++) {  // cherry trees between the arches
                double a = this.turn + Math.PI / 4 + i * Math.PI / 2 + 0.12;
                this.trees.add(new double[]{Math.cos(a) * 29.2, Math.sin(a) * 29.2, 5 + dice.nextInt(3)});
            }
        }

        /** Radius of the island at some depth below its floor: a root of rock that hangs, twisted by the wind. */
        private double island(double angle, double down) {
            double t = down / ROOT;
            return t >= 1 ? 0 : 33.5 * Math.pow(1 - t, 0.72) + (2.0 * Math.sin(angle * 3 + this.turn + down * 0.16) + 1.2 * Math.sin(angle * 7 - down * 0.35)) * (1 - t * 0.5);
        }

        /** Below 0 inside of the hall, above 0 in its wall, above 1 outside of the hill. */
        private double shell(double r, double angle, double y) {
            double groove = 0.045 * Math.sin(angle * 5 + y * 0.42 + this.turn);  // the wind carved a spiral in it
            double in = Math.hypot(r / 21.5, y / HALL), out = Math.hypot(r / 26.0, y / HILL) + groove;
            return in < 1 ? in - 1 : out > 1 ? 1 + out - 1 : (in - 1) / (in - out + 1e-6);
        }

        /** The four arches, and the eye of the roof. */
        private boolean open(double x, double y, double z, double r) {
            if (r < 6.5 && y > 10) return true;
            for (int i = 0; i < 4; i++) {
                double a = this.turn + i * Math.PI / 2, along = x * Math.cos(a) + z * Math.sin(a), side = -x * Math.sin(a) + z * Math.cos(a);
                if (along > 6 && Math.hypot(side / 6.6, y / 12.0) < 1) return true;
            }
            return false;
        }

        /** A hill of straw and feathers in the middle of the hall. */
        private int ground(double r, int x, int z) {
            return Mth.floor((r < 9 ? (9 - r) * 0.3 : 0) + (r < 22 ? Math.sin(x * 0.4 + this.turn) * 0.4 + Math.cos(z * 0.35) * 0.4 : 0) + 0.2);
        }

        /**
         * The steps that go up around the island.
         *
         * @return the height of its top over the place, or an impossible one; {@code out[0]}: how close to its centre, from 0 to 1
         */
        private int step(double x, double z, double y, double[] out) {
            int best = Integer.MIN_VALUE, down = this.center.getY() - this.boundingBox.minY();
            out[0] = 0;
            for (int i = 0; i <= down; i++) {
                double a = this.turn + 0.55 - i * TURN, r = i < 6 ? 33 + i * (PATH - 33) / 6 : PATH, size = i % 9 == 8 ? 3.4 : 2.5;
                double near = 1 - Math.hypot(x - Math.cos(a) * r, z - Math.sin(a) * r) / size;
                if (near <= 0 || Math.abs(y + i) > 9) continue;
                if (best == Integer.MIN_VALUE || Math.abs(y + i) < Math.abs(y - best)) {
                    best = -i;
                    out[0] = near;
                }
            }
            return best;
        }

        // ---- building

        @Override
        protected void column(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z) {
            double r = Math.hypot(x, z), angle = Math.atan2(z, x);
            if (r > RADIUS) return;
            int bottom = this.boundingBox.minY() - this.center.getY(), ground = this.ground(r, x, z), base = this.center.getY();
            double[] near = new double[1];
            for (int y = -ROOT; y < HILL + 6; y++) {
                BlockState state = this.block(x, y, z, r, angle, ground);
                if (state != null) put(level, pos.set(px, base + y, pz), state);
            }
            if (r > 28) for (int y = bottom; y <= 1; y++) {
                int top = this.step(x, z, y, near);
                if (top == Integer.MIN_VALUE || r < this.island(angle, 0) && y > -3) continue;
                boolean free = level.getBlockState(pos.set(px, base + y, pz)).canBeReplaced() || level.getBlockState(pos).is(BlockTags.LEAVES) || y > bottom + 3 && this.cloud(x, y, z) > 0;
                if (y <= top && y > top - 1 - near[0] * 4.5 && free) put(level, pos, y == top ? this.covered(Blocks.GRASS_BLOCK) : this.rock(this.at(x, y, z), x, y, z));
                else if (y > top && y < top + 5 && this.cloud(x, y, z) > 0) put(level, pos, Blocks.AIR);  // the way goes through the clouds
            }
            if (this.shell(r, angle, 1) < 0) this.furnish(level, pos, px, pz, x, z, r, ground);
            else if (r < this.island(angle, 0) - 1) this.garden(level, pos, px, pz, r);
        }

        private double cloud(double x, double y, double z) {
            double best = -1;
            for (double[] c : this.clouds) best = Math.max(best, 1 - Math.sqrt(Math.pow((x - c[0]) / c[3], 2) + Math.pow((y - c[1]) / c[4], 2) + Math.pow((z - c[2]) / c[3], 2)));
            return best;
        }

        private BlockState rock(RandomSource dice, int x, int y, int z) {
            double band = Math.sin(y * 0.75 + Math.sin(x * 0.17) + Math.cos(z * 0.15) + this.turn);
            if (dice.nextInt(12) == 0) return this.covered(Blocks.COBBLESTONE);
            return band > 0.55 ? Blocks.CALCITE.defaultBlockState() : band < -0.6 ? Blocks.POLISHED_DIORITE.defaultBlockState() : this.covered(Blocks.STONE);
        }

        private BlockState block(int x, int y, int z, double r, double angle, int ground) {
            RandomSource dice = this.at(x, y, z);
            if (y <= 0) {
                double edge = this.island(angle, -y) - r;
                if (edge > 0) {
                    if (y == 0 && ground > 0 && r < 21) return this.floor(r, false, dice);
                    if (y == 0) return this.shell(r, angle, 0) < 0 ? this.floor(r, true, dice) : Blocks.GRASS_BLOCK.defaultBlockState();
                    if (y > -3 && r > 21) return Blocks.DIRT.defaultBlockState();
                    BlockState ore = edge > 1.5 ? this.ore(dice) : null;
                    return ore != null ? ore : this.rock(dice, x, y, z);
                }
                return this.sky(x, y, z);
            }
            double shell = this.shell(r, angle, y);
            if (shell < 0) return y <= ground ? this.floor(r, y == ground, dice) : Blocks.AIR.defaultBlockState();
            if (shell < 1) {
                if (this.open(x, y, z, r)) return Blocks.AIR.defaultBlockState();
                // spirals of quartz in the wall, and lights inside
                double line = Math.sin(angle * 5 + y * 0.42 + this.turn);
                if (shell < 0.25 && line > 0.94 && dice.nextInt(5) == 0) return Blocks.SEA_LANTERN.defaultBlockState();
                if (line > 0.62) return Blocks.SMOOTH_QUARTZ.defaultBlockState();
                BlockState ore = shell > 0.2 && shell < 0.8 ? this.ore(dice) : null;
                return ore != null ? ore : this.rock(dice, x, y, z);
            }
            for (double[] tree : this.trees) {
                double d = Math.hypot(x - tree[0], z - tree[1]);
                if (d < 0.75 && y <= tree[2]) return Blocks.CHERRY_LOG.defaultBlockState();
                double crown = Math.hypot(d / 4.0, (y - tree[2] - 0.6) / 2.4);
                if (crown < 1 - dice.nextInt(3) * 0.08) return Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            }
            return this.sky(x, y, z);
        }

        private BlockState sky(int x, int y, int z) {
            double cloud = this.cloud(x, y, z);
            return cloud <= 0 ? null : (cloud > 0.24 ? Blocks.WOOL.white() : Blocks.STAINED_GLASS.white()).defaultBlockState();
        }

        private BlockState floor(double r, boolean top, RandomSource dice) {
            if (!top) return r < 9 ? Blocks.HAY_BLOCK.defaultBlockState() : this.covered(Blocks.STONE);
            if (r < 9.5) return switch (dice.nextInt(9)) {
                case 0 -> Blocks.RAW_GOLD_BLOCK.defaultBlockState();
                case 1 -> Blocks.BONE_BLOCK.defaultBlockState();
                case 2, 3, 4 -> Blocks.HAY_BLOCK.defaultBlockState();
                case 5 -> Blocks.WOOL.lightBlue().defaultBlockState();
                default -> Blocks.WOOL.white().defaultBlockState();
            };
            return switch (dice.nextInt(9)) {
                case 0, 1 -> this.covered(Blocks.GRAVEL);
                case 2 -> this.covered(Blocks.COBBLESTONE);
                case 3 -> Blocks.CALCITE.defaultBlockState();
                case 4, 5, 6 -> this.covered(Blocks.GRASS_BLOCK);
                default -> this.covered(Blocks.STONE);
            };
        }

        /** Treasure and chests. */
        private void furnish(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z, double r, int ground) {
            RandomSource dice = this.at(px, 777, pz);
            int roll = dice.nextInt(100);
            pos.set(px, this.center.getY() + ground + 1, pz);
            if (!level.getBlockState(pos).isAir()) return;
            if (roll == 0 || r > 4 && r < 9 && roll < 4) this.chest(level, pos, dice, "female_cave");
            else if (dice.nextDouble() < (r < 9.5 ? 0.75 : 0.12)) level.setBlock(pos, pile(dice, r < 9.5 ? 8 : 4), Block.UPDATE_CLIENTS);
        }

        /** Grass and flowers around the hill, and over it. */
        private void garden(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, double r) {
            RandomSource dice = this.at(px, 555, pz);
            int y = HILL + 2;
            while (y > 0 && level.getBlockState(pos.set(px, this.center.getY() + y, pz)).isAir()) y--;
            BlockState soil = level.getBlockState(pos);
            if (soil.is(BlockTags.LEAVES) || soil.is(BlockTags.LOGS) || soil.is(BlockTags.WOOL) || soil.is(Blocks.STAINED_GLASS.white())) return;
            if (y > 0 && (y < 9 || dice.nextInt(4) == 0)) return;
            put(level, pos, dice.nextInt(5) < 2 ? this.covered(Blocks.GRASS_BLOCK) : Blocks.GRASS_BLOCK.defaultBlockState());
            int roll = dice.nextInt(20);
            Block plant = roll < 6 ? Blocks.SHORT_GRASS : roll == 6 ? Blocks.OXEYE_DAISY : roll == 7 ? Blocks.CORNFLOWER : roll == 8 ? Blocks.AZURE_BLUET : roll == 9 ? Blocks.WHITE_TULIP : roll == 10 ? WindElement.SET.lily.get() : null;
            pos.move(0, 1, 0);
            if (plant != null && level.getBlockState(pos).isAir() && plant.defaultBlockState().canSurvive(level, pos)) level.setBlock(pos, plant.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
