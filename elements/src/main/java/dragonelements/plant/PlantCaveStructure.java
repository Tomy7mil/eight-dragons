package dragonelements.plant;

import com.iafenvoy.iceandfire.item.block.PileBlock;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.world.DangerousGeneration;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonelements.ElementSet;
import dragonelements.den.DenPiece;
import dragonelements.den.Territory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.Optional;

/**
 * A colossal hollow tree in the jungle: roots like hills, a trunk with two mouths, a hall inside full of hanging
 * vines where a mother plant dragon sleeps on her treasure, and a crown of leaves that hides the sky.
 * It is one piece, built chunk by chunk from the same seed.
 */
public class PlantCaveStructure extends Structure implements DangerousGeneration, Territory.Lair {
    public static final MapCodec<PlantCaveStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i)).apply(i, PlantCaveStructure::new));
    /** half the width of everything, depth of the roots, height of the hall and of the whole tree */
    private static final int RADIUS = 36, DEPTH = 12, HALL = 32, HEIGHT = 64;
    private static final int LOBES = 7;

    protected PlantCaveStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public double chance() {
        return 0.5;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!Territory.free(context, this, true)) return Optional.empty();
        int x = context.chunkPos().getBlockX(8), z = context.chunkPos().getBlockZ(8);
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE, sum = 0;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int y = context.chunkGenerator().getFirstOccupiedHeight(x + dx * 20, z + dz * 20, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
                sum += y;
            }
        BlockPos floor = new BlockPos(x, (sum / 9 + highest) / 2, z);
        // Dry ground that is not too steep, with room for the crown
        if (lowest < context.chunkGenerator().getSeaLevel() - 2 || highest - lowest > 20 || floor.getY() + HEIGHT > context.heightAccessor().getMaxY() - 4 || !this.isFarEnoughFromSpawn(floor))
            return Optional.empty();
        return Optional.of(new GenerationStub(floor, pieces -> pieces.addPiece(new CavePiece(floor, context.random().nextLong()))));
    }

    @Override
    public StructureType<?> type() {
        return PlantElement.CAVE.get();
    }

    public static class CavePiece extends DenPiece {
        /** turn of the roots, so that every tree looks somewhere else */
        private final double turn;

        CavePiece(BlockPos center, long seed) {
            super(PlantElement.CAVE_PIECE.get(), new BoundingBox(center.getX() - RADIUS, center.getY() - DEPTH, center.getZ() - RADIUS,
                    center.getX() + RADIUS, center.getY() + HEIGHT, center.getZ() + RADIUS), center, seed);
            this.turn = turn(seed);
        }

        public CavePiece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(PlantElement.CAVE_PIECE.get(), tag);
            this.turn = turn(this.seed);
        }

        // ---- shapes

        /** Radius of the trunk: it opens into roots below and into branches above. */
        private double trunk(double angle, double y) {
            double lobe = 0.5 + 0.5 * Math.cos((angle + this.turn + y * 0.02) * LOBES);
            double waist = 20.5 - 3.5 * Math.clamp(y / 22, 0, 1);
            double roots = 13.5 * Math.exp(-Math.max(y + 1, 0) / 5.5) * Math.pow(lobe, 2.2);
            double crown = y > HALL + 4 ? -Math.pow((y - HALL - 4) / 14.0, 2) * 14 : 0;
            return waist + 1.6 * lobe + roots + crown;
        }

        private double hall(double angle, double y) {
            double dome = y > HALL - 12 ? Math.sqrt(Math.max(0, 1 - Math.pow((y - HALL + 12) / 12.0, 2))) : 1;
            return (17.2 - 2.6 * Math.clamp(y / 22, 0, 1) + 0.7 * Math.sin(angle * 5 + y * 0.35)) * dome;
        }

        /** The two mouths of the tree, between roots that face each other. */
        private boolean door(int x, int z, double r, double y) {
            if (r < 12 || r > RADIUS || y < 0) return false;
            for (int i = 0; i < 2; i++) {
                double a = Math.PI * (i == 0 ? 1 : 1 + 2 * ((LOBES + 1) / 2)) / LOBES - this.turn;
                double along = x * Math.cos(a) + z * Math.sin(a), side = -x * Math.sin(a) + z * Math.cos(a);
                if (along > 0 && Math.pow(side / 5.5, 2) + Math.pow((y - 1) / 11.0, 2) < 1) return true;
            }
            return false;
        }

        /** Height of the floor of the hall: a soft mound for the nest. */
        private int ground(double r, int x, int z) {
            return Mth.floor((r < 10 ? (10 - r) * 0.3 : 0) + Math.sin(x * 0.4 + this.turn) * 0.45 + Math.cos(z * 0.37) * 0.45 + 0.2);
        }

        /** Distance to the closest of the great branches minus its thickness. */
        private double branch(double x, double y, double z) {
            double best = 9;
            for (int i = 0; i < LOBES; i++) {
                double a = Math.PI * 2 * i / LOBES - this.turn, base = HALL + 1 + i * 5 % 7;
                double along = x * Math.cos(a) + z * Math.sin(a), side = -x * Math.sin(a) + z * Math.cos(a);
                if (along < 6 || along > 29) continue;
                double rise = base + (along - 8) * 0.42 + Math.sin(along * 0.4 + i) * 0.9, wave = Math.sin(along * 0.3 + i * 2) * 1.4;
                best = Math.min(best, Math.hypot(side - wave, y - rise) - (3.6 - along * 0.085));
            }
            return best;
        }

        /** Below 1 inside the crown: a dome with a cloud of leaves at the end of every branch. */
        private double crown(double x, double y, double z) {
            double best = Math.pow(Math.hypot(x, z) / 23, 2) + Math.pow((y - HALL - 16) / 13.0, 2);
            for (int i = 0; i < LOBES; i++) {
                double a = Math.PI * 2 * i / LOBES - this.turn, base = HALL + 1 + i * 5 % 7 + 9;
                double dx = x - Math.cos(a) * 24, dz = z - Math.sin(a) * 24;
                best = Math.min(best, (dx * dx + dz * dz) / 110 + Math.pow((y - base) / 7.0, 2));
            }
            return best + 0.16 * Math.sin(x * 0.55 + z * 0.31) * Math.cos(y * 0.6 + z * 0.42);
        }

        // ---- building

        @Override
        protected ElementSet element() {
            return PlantElement.SET;
        }

        @Override
        protected void addDragon(WorldGenLevel level) {
            this.addMother(level, this.center.above(this.ground(0, 0, 0) + 2));
        }

        @Override
        protected void column(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z) {
            double r = Math.hypot(x, z), angle = Math.atan2(z, x);
            int ground = this.ground(r, x, z);
            for (int y = -DEPTH; y < HEIGHT; y++) {
                BlockState state = this.block(level, pos.set(px, this.center.getY() + y, pz), x, y, z, r, angle, ground);
                if (state != null && !level.getBlockState(pos).is(Blocks.BEDROCK)) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }
            if (r < this.hall(angle, 1) - 0.5) this.furnish(level, pos, px, pz, x, z, r, angle, ground);
            else this.overgrow(level, pos, px, pz, x, z, r);
        }

        private BlockState block(WorldGenLevel level, BlockPos pos, int x, int y, int z, double r, double angle, int ground) {
            RandomSource dice = this.at(pos.getX(), pos.getY(), pos.getZ());
            double trunk = this.trunk(angle, y), hall = y >= HALL ? -1 : this.hall(angle, Math.max(y, 0));
            boolean door = this.door(x, z, r, y);
            if (y < 0 && r < trunk) {
                if (y < -4 && r > trunk - 4 && !level.getBlockState(pos).isAir() && dice.nextInt(3) > 0) return null;  // the roots get thinner in the ground
                return r < 18 ? this.soil(y, dice) : root(dice);
            }
            if (y >= 0 && y < HALL && r < hall) return y <= ground ? this.floor(r, y == ground, dice) : Blocks.AIR.defaultBlockState();
            if (door) return Blocks.AIR.defaultBlockState();
            if (y >= 0 && r < trunk && y < HALL + 18) return this.wood(x, y, z, r, angle, trunk, hall, dice);
            if (y > HALL - 4 && this.branch(x, y, z) < 0) return Blocks.JUNGLE_WOOD.defaultBlockState();
            if (y > HALL - 8) {
                double crown = this.crown(x, y, z);
                // only the outer layer has leaves: inside it is dark and hollow like in every great tree
                if (crown < 1 && (crown > 0.52 || dice.nextInt(5) == 0) && level.getBlockState(pos).canBeReplaced()) return leaves(dice);
            }
            return null;
        }

        private BlockState soil(int y, RandomSource dice) {
            if (y > -3) return dice.nextInt(3) == 0 ? Blocks.ROOTED_DIRT.defaultBlockState() : grown(Blocks.DIRT);
            BlockState ore = this.ore(dice);
            return ore != null ? ore : grown(dice.nextInt(3) == 0 ? Blocks.COBBLESTONE : Blocks.STONE);
        }

        private BlockState floor(double r, boolean top, RandomSource dice) {
            if (!top) return Blocks.ROOTED_DIRT.defaultBlockState();
            if (r < 9) return (dice.nextInt(4) == 0 ? Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true) : dice.nextInt(6) == 0 ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState());
            return switch (dice.nextInt(8)) {
                case 0 -> Blocks.PODZOL.defaultBlockState();
                case 1 -> Blocks.ROOTED_DIRT.defaultBlockState();
                case 2, 3 -> grown(Blocks.GRASS_BLOCK);
                default -> Blocks.MOSS_BLOCK.defaultBlockState();
            };
        }

        /** Bark outside with moss and mushrooms, living wood with ores and lights inside. */
        private BlockState wood(int x, int y, int z, double r, double angle, double trunk, double hall, RandomSource dice) {
            boolean outer = r > trunk - 1.3, inner = r < hall + 1.3;
            double groove = Math.cos((angle + this.turn + y * 0.02) * LOBES * 3);
            if (outer) {
                if (y < 9 + dice.nextInt(8) && dice.nextInt(3) == 0) return Blocks.MOSS_BLOCK.defaultBlockState();
                if (groove < -0.75) return Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false);
                return (groove > 0.6 && dice.nextInt(3) > 0 ? Blocks.STRIPPED_JUNGLE_WOOD : Blocks.JUNGLE_WOOD).defaultBlockState();
            }
            if (inner) {
                // veins of light that climb the walls in a spiral
                double vein = Math.floorMod((int) Math.round((angle * 6 + y * 0.55) * 10), 126) / 10.0;
                if (vein < 1.1 && y > 2) return (dice.nextInt(3) == 0 ? Blocks.OCHRE_FROGLIGHT : dice.nextInt(3) == 0 ? Blocks.SHROOMLIGHT : Blocks.STRIPPED_JUNGLE_WOOD).defaultBlockState();
                if (dice.nextInt(6) == 0) return Blocks.MOSS_BLOCK.defaultBlockState();
                return (dice.nextInt(4) == 0 ? Blocks.JUNGLE_WOOD : Blocks.STRIPPED_JUNGLE_WOOD).defaultBlockState();
            }
            BlockState ore = y < HALL - 6 ? this.ore(dice) : null;
            return ore != null ? ore : Blocks.JUNGLE_WOOD.defaultBlockState();
        }

        /** Treasure, plants, mushroom shelves up the wall and everything that hangs from the roof. */
        private void furnish(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z, double r, double angle, int ground) {
            RandomSource dice = this.at(px, 777, pz);
            int base = this.center.getY();
            pos.set(px, base + ground + 1, pz);
            int roll = dice.nextInt(100);
            if (r > 9.5 && r < 11.2 && !this.door(x, z, 13, 1)) {  // the rim of the nest
                level.setBlock(pos, Blocks.MANGROVE_ROOTS.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (dice.nextInt(3) > 0) level.setBlock(pos.above(), leaves(dice), Block.UPDATE_CLIENTS);
            } else if (roll == 0 || r > 4 && r < 9 && roll < 4) this.chest(level, pos, dice, "female_cave");
            else if (dice.nextDouble() < (r < 9.5 ? 0.75 : 0.12))
                level.setBlock(pos, (dice.nextInt(3) == 0 ? IafBlocks.SILVER_PILE : IafBlocks.GOLD_PILE).get().defaultBlockState().setValue(PileBlock.LAYERS, 1 + dice.nextInt(r < 9.5 ? 8 : 4)), Block.UPDATE_CLIENTS);
            else if (r > 11) {
                Block plant = switch (roll % 12) {
                    case 0, 1 -> Blocks.FERN;
                    case 2 -> Blocks.FLOWERING_AZALEA;
                    case 3 -> Blocks.AZALEA;
                    case 4 -> PlantElement.SET.lily.get();
                    case 5, 6 -> Blocks.SHORT_GRASS;
                    case 7 -> Blocks.MOSS_CARPET;
                    case 8 -> Blocks.RED_MUSHROOM;
                    default -> Blocks.AIR;
                };
                if (plant != Blocks.AIR && plant.defaultBlockState().canSurvive(level, pos)) level.setBlock(pos, plant.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            // shelves: half discs of mushroom, one over the other around the hall
            for (int i = 0; i < 6; i++) {
                int y = 5 + i * 4;
                double a = i * 1.15 + this.turn * 2, wall = this.hall(a, y);
                double d = Math.hypot(x - Math.cos(a) * wall, z - Math.sin(a) * wall);
                if (d < 4.6) {
                    level.setBlock(pos.set(px, base + y, pz), (d > 3.6 ? Blocks.SHROOMLIGHT : i % 2 == 0 ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK).defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (i % 2 == 1 && dice.nextInt(16) == 0) this.chest(level, pos.above(), dice, "female_cave");
                }
            }
            int top = ground + 2;
            while (top < HALL && r < this.hall(angle, top + 1)) top++;
            if (top < 12 || r < 3) return;
            int length = 3 + dice.nextInt(Math.max(1, top - 10));
            int hang = dice.nextInt(60);
            if (hang < 5) {  // glow berries
                for (int i = 0; i < length; i++)
                    if (!this.free(level, pos.set(px, base + top - i, pz))) break;
                    else {
                        boolean last = i == length - 1 || !level.getBlockState(pos.below()).isAir();
                        level.setBlock(pos, (last ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState().setValue(CaveVines.BERRIES, dice.nextInt(3) == 0 || last), Block.UPDATE_CLIENTS);
                        if (last) break;
                    }
            } else if (hang == 5) {  // a root with a cocoon of light
                for (int i = 0; i < length; i++)
                    if (this.free(level, pos.set(px, base + top - i, pz)))
                        level.setBlock(pos, (i == length - 1 ? Blocks.VERDANT_FROGLIGHT : Blocks.MANGROVE_ROOTS).defaultBlockState(), Block.UPDATE_CLIENTS);
            } else if (hang < 9 && this.free(level, pos.set(px, base + top, pz)) && level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN))
                level.setBlock(pos, Blocks.SPORE_BLOSSOM.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        private boolean free(WorldGenLevel level, BlockPos pos) {
            return level.getBlockState(pos).isAir();
        }

        /** Vines that hang from the crown, and moss with plants on the roots. */
        private void overgrow(WorldGenLevel level, BlockPos.MutableBlockPos pos, int px, int pz, int x, int z, double r) {
            RandomSource dice = this.at(px, 555, pz);
            int base = this.center.getY();
            if (dice.nextInt(16) == 0) {
                int y = HALL - 8;
                while (y < HEIGHT && !level.getBlockState(pos.set(px, base + y, pz)).is(BlockTags.LEAVES)) y++;
                int length = 4 + dice.nextInt(14);
                if (y < HEIGHT) {
                    Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(dice);
                    BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side), true);
                    if (dice.nextInt(6) == 0) vine = null;
                    for (int i = 1; i <= length; i++) {
                        if (!this.free(level, pos.set(px, base + y - i, pz))) break;
                        level.setBlock(pos, vine != null ? vine : i == length ? Blocks.VERDANT_FROGLIGHT.defaultBlockState() : Blocks.MANGROVE_ROOTS.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            if (dice.nextInt(4) == 0)
                for (int y = 13; y > 0; y--) {
                    BlockState state = level.getBlockState(pos.set(px, base + y, pz));
                    if (state.isAir()) continue;
                    if (state.is(BlockTags.LOGS) || state.is(Blocks.MANGROVE_ROOTS)) {
                        pos.move(0, 1, 0);
                        level.setBlock(pos, dice.nextInt(5) == 0 ? leaves(dice) : Blocks.MOSS_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    break;
                }
        }

        static BlockState leaves(RandomSource dice) {
            Block block = switch (dice.nextInt(14)) {
                case 0, 1 -> Blocks.FLOWERING_AZALEA_LEAVES;
                case 2, 3, 4 -> Blocks.AZALEA_LEAVES;
                default -> Blocks.JUNGLE_LEAVES;
            };
            return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        }

        private static BlockState root(RandomSource dice) {
            return (dice.nextInt(4) == 0 ? Blocks.ROOTED_DIRT : Blocks.JUNGLE_WOOD).defaultBlockState();
        }

        private static BlockState grown(Block block) {
            return PlantElement.SET.covered.get(block).get().defaultBlockState();
        }

    }
}
