package dragonvoid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Where it is: a floor of black stone in the middle of nothing, three broken doors on it with a lamp before each, and all around what is left of the worlds that it has eaten. It is built once, the
 * same in every world, and what breaks in a fight is whole again before the next one.
 */
public final class Place {
    public static final int Y = 64, WIDE = 36, NARROW = 25, DOORS = 27;
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    public static final Vec3 MIDDLE = new Vec3(0.5, Y + 1, 0.5);

    private Place() {
    }

    // ---- the floor

    private static double noise(double x, double z, int seed) {
        return Math.sin(x * 0.31 + seed) * Math.cos(z * 0.27 - seed * 1.7) + 0.5 * Math.sin(x * 0.73 - z * 0.61 + seed * 2.3) + 0.3 * Math.sin(x * 1.7 + z * 1.3 + seed);
    }

    /** how far the floor goes in a direction */
    private static double edge(double angle) {
        return WIDE - 1.6 + 1.3 * Math.sin(angle * 5 + 1) + 0.9 * Math.sin(angle * 11 + 2) + 0.7 * Math.sin(angle * 23);
    }

    /** where the cracks are out of which it looks */
    private static boolean crack(int x, int z) {
        double r = Math.sqrt(x * x + z * z), a = Math.atan2(z, x), bend = a + 0.16 * Math.sin(r * 0.35) + 0.05 * noise(x, z, 3);
        double ray = Math.abs(((bend / (Math.PI * 2) * 9) % 1 + 1) % 1 - 0.5);
        return r > 5 && ray < 0.62 / r && noise(x, z, 7) > -0.55 || Math.abs(r - 15 - 1.2 * noise(x, z, 5)) < 0.42 && noise(z, x, 9) > 0.1;
    }

    private static BlockState floor(int x, int z) {
        return (crack(x, z) ? Content.VEIN : Content.FLOOR).get().defaultBlockState();
    }

    /** Sets the floor right, from one distance to another. */
    static void floor(ServerLevel level, double from, double to) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -WIDE - 1; x <= WIDE + 1; x++) for (int z = -WIDE - 1; z <= WIDE + 1; z++) {
            double r = Math.sqrt(x * x + z * z);
            if (r < from || r > to || r > edge(Math.atan2(z, x))) continue;
            int deep = 1 + (int) (3.4 * (1 - r / WIDE) + 1.6 * Math.max(0, noise(x, z, 11)));
            for (int d = 0; d <= deep; d++) level.setBlock(pos.set(x, Y - d, z), d == 0 ? floor(x, z) : Content.FLOOR.get().defaultBlockState(), SILENT);
        }
    }

    /** Whether a column of the floor belongs to the ring that gives way. */
    static boolean loose(int x, int z) {
        double r = Math.sqrt(x * x + z * z);
        if (r <= NARROW + 1.1 * Math.sin(Math.atan2(z, x) * 7)) return false;
        // the doors stand
        for (int k = 0; k < 3; k++) if (door(k).distanceToSqr(x + 0.5, Y + 1, z + 0.5) < 46) return false;
        return true;
    }

    /** The outer ring falls: first it glows, then it is gone. @param t from 0 on, one step every few ticks */
    public static boolean crumble(ServerLevel level, int t) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int from = WIDE + 1 - t;
        for (int x = -WIDE - 1; x <= WIDE + 1; x++) for (int z = -WIDE - 1; z <= WIDE + 1; z++) {
            double r = Math.sqrt(x * x + z * z);
            if (r < NARROW - 2 || !loose(x, z)) continue;
            if (r >= from && r < from + 1 && !level.getBlockState(pos.set(x, Y, z)).isAir()) level.setBlock(pos, Content.VEIN.get().defaultBlockState(), SILENT);
            if (r >= from + 5) for (int d = 0; d < 7; d++) if (!level.getBlockState(pos.set(x, Y - d, z)).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
        }
        return from + 5 < NARROW - 2;
    }

    // ---- the doors

    /** 0 that of the sky, 1 that of the tree, 2 that of the deep */
    public static Vec3 door(int k) {
        double a = Math.toRadians(-90 + 60 + k * 120);
        return new Vec3(Math.round(Math.cos(a) * DOORS) + 0.5, Y + 1, Math.round(Math.sin(a) * DOORS) + 0.5);
    }

    public static BlockPos lamp(int k) {
        Vec3 to = door(k).subtract(MIDDLE).normalize();
        return BlockPos.containing(door(k).subtract(to.scale(5)));
    }

    public static void light(ServerLevel level, int k, boolean on) {
        BlockPos pos = lamp(k);
        if (level.getBlockState(pos).is(Content.LAMP)) level.setBlock(pos, Content.LAMP.get().defaultBlockState().setValue(LastLamp.LIT, on), Block.UPDATE_ALL);
    }

    /** Two pillars and what is left of the lintel, in the stuff of whoever held it shut; the bolt lies broken before it. */
    private static void door(ServerLevel level, int k) {
        Vec3 at = door(k), out = at.subtract(MIDDLE).normalize(), side = new Vec3(-out.z, 0, out.x);
        BlockState[] stuff = switch (k) {
            case 0 -> new BlockState[]{Blocks.QUARTZ_PILLAR.defaultBlockState(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(), Blocks.GOLD_BLOCK.defaultBlockState()};
            case 1 -> new BlockState[]{Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), Blocks.PALE_OAK_WOOD.defaultBlockState(), Blocks.IRON_BLOCK.defaultBlockState()};
            default -> new BlockState[]{Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.CHISELED_DEEPSLATE.defaultBlockState(), Blocks.SCULK.defaultBlockState()};
        };
        for (int s : new int[]{-1, 1}) {
            int high = s < 0 ? 11 : 7;
            for (int w = 0; w < 2; w++) for (int d = 0; d < 2; d++) for (int y = 0; y < high - (w + d == 2 ? 2 : w); y++) {
                BlockPos pos = BlockPos.containing(at.add(side.scale(s * (3.2 + w))).add(out.scale(d))).above(y);
                level.setBlock(pos, y == 0 || y % 5 == 4 ? stuff[1] : y == 6 ? stuff[2] : stuff[0], SILENT);
            }
        }
        // a stump of the lintel, on the side of the taller one, and pieces of it on the floor
        for (int i = 0; i < 4; i++) for (int d = 0; d < 2; d++) if (i < 3 || d == 0) level.setBlock(BlockPos.containing(at.add(side.scale(-3.2 + i * 0.9)).add(out.scale(d))).above(10), i == 1 ? stuff[2] : stuff[1], SILENT);
        RandomSource dice = RandomSource.create(40 + k);
        for (int i = 0; i < 7; i++) {
            BlockPos pos = BlockPos.containing(at.add(side.scale(dice.nextDouble() * 9 - 4.5)).add(out.scale(1.5 + dice.nextDouble() * 3)));
            if (!level.getBlockState(pos.below()).isAir()) level.setBlock(pos, stuff[dice.nextInt(3)], SILENT);
        }
        level.setBlock(lamp(k), Content.LAMP.get().defaultBlockState(), SILENT);
    }

    // ---- what it has eaten

    private record Bit(int x, int y, int z, BlockState state) {
    }

    /** a lump of ground, flat above and hanging down in the middle */
    private static List<Bit> ground(RandomSource dice, int wide, BlockState top, BlockState under, BlockState deep) {
        List<Bit> all = new ArrayList<>();
        int seed = dice.nextInt(100);
        for (int x = -wide; x <= wide; x++) for (int z = -wide; z <= wide; z++) {
            double r = Math.sqrt(x * x + z * z) + noise(x * 1.4, z * 1.4, seed) * 0.8;
            if (r > wide) continue;
            int down = 1 + (int) ((wide - r) * 1.1 + dice.nextInt(2));
            for (int d = 0; d <= down; d++) all.add(new Bit(x, -d, z, d == 0 ? top : d < 3 ? under : deep));
        }
        return all;
    }

    private static List<Bit> island(int kind, RandomSource dice) {
        BlockState air = Blocks.AIR.defaultBlockState(), planks = Blocks.OAK_PLANKS.defaultBlockState(), log = Blocks.OAK_LOG.defaultBlockState(), glass = Blocks.GLASS_PANE.defaultBlockState();
        List<Bit> all = switch (kind) {
            case 3, 9 -> ground(dice, 6, Blocks.SAND.defaultBlockState(), Blocks.SANDSTONE.defaultBlockState(), Blocks.SANDSTONE.defaultBlockState());
            case 4 -> ground(dice, 5, Blocks.NETHERRACK.defaultBlockState(), Blocks.NETHERRACK.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState());
            case 5 -> ground(dice, 5, Blocks.END_STONE.defaultBlockState(), Blocks.END_STONE.defaultBlockState(), Blocks.END_STONE.defaultBlockState());
            case 6 -> ground(dice, 6, Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(), Blocks.STONE.defaultBlockState());
            default -> ground(dice, 5 + dice.nextInt(3), Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(), Blocks.STONE.defaultBlockState());
        };
        switch (kind) {
            // a house with a light on, a bed and nobody in it
            case 0, 7, 10 -> {
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 1; y <= 4; y++) {
                    boolean wall = Math.abs(x) == 3 || Math.abs(z) == 3, corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                    if (y == 4 ? dice.nextInt(5) > 0 : wall && dice.nextInt(9) > 0) all.add(new Bit(x, y, z, corner ? log : y == 2 && (x == 0 || z == 0) ? glass : y == 4 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : planks));
                }
                for (int y = 1; y < 3; y++) all.add(new Bit(0, y, 3, air));
                all.add(new Bit(2, 1, -2, Blocks.CRAFTING_TABLE.defaultBlockState()));
                all.add(new Bit(-2, 1, -2, Blocks.CHEST.defaultBlockState()));
                all.add(new Bit(0, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)));
            }
            // trees
            case 1, 8 -> {
                for (int y = 1; y < 7; y++) all.add(new Bit(0, y, 0, log));
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 4; y < 9; y++) if (x * x + z * z + (y - 6) * (y - 6) * 1.6 < 9.4 && (x != 0 || z != 0 || y > 6) && dice.nextInt(6) > 0) all.add(new Bit(x, y, z, Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)));
                all.add(new Bit(3, 1, 1, Blocks.POPPY.defaultBlockState()));
            }
            // a tower whose bell nobody rings
            case 2, 11 -> {
                for (int y = 1; y < 12; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if ((Math.abs(x) == 2 || Math.abs(z) == 2) && Math.abs(x) + Math.abs(z) < 4 && dice.nextInt(5 + 12 - y) > 1) all.add(new Bit(x, y, z, dice.nextInt(3) == 0 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState()));
                all.add(new Bit(0, 8, 0, Blocks.BELL.defaultBlockState()));
                all.add(new Bit(0, 7, 0, Blocks.STONE_BRICKS.defaultBlockState()));
            }
            case 3, 9 -> {
                for (int y = 1; y < 5; y++) all.add(new Bit(1, y, 1, Blocks.CACTUS.defaultBlockState()));
                for (int i = 0; i < 4; i++) for (int x = -4 + i; x <= 1 - i; x++) for (int z = -4 + i; z <= 1 - i; z++) if (dice.nextInt(7) > 0 && !(x == 0 && z == 0)) all.add(new Bit(x, 1 + i, z, Blocks.SMOOTH_SANDSTONE.defaultBlockState()));
            }
            // a door that leads nowhere
            case 4 -> {
                for (int x = -2; x <= 2; x++) for (int y = 1; y < 7; y++) if ((x == -2 || x == 2 || y == 1 || y == 6) && dice.nextInt(6) > 0) all.add(new Bit(x, y, 0, dice.nextInt(5) == 0 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState()));
            }
            case 5 -> {
                for (int y = 1; y < 14; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (y < 11 || dice.nextInt(3) > 0) all.add(new Bit(x, y, z, Blocks.OBSIDIAN.defaultBlockState()));
                all.add(new Bit(3, 1, 2, Blocks.CHORUS_FLOWER.defaultBlockState()));
            }
            default -> {
                for (int y = 1; y < 4; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (x * x + z * z + y * y < 11 && x * x + z * z + y * y > 5) all.add(new Bit(x, y, z, Blocks.SNOW_BLOCK.defaultBlockState()));
                all.add(new Bit(0, 1, 0, Blocks.SOUL_LANTERN.defaultBlockState()));
            }
        }
        return all;
    }

    /** One of the islands, turned and tilted in pieces, as if it had been pulled apart. */
    private static void island(ServerLevel level, int n) {
        RandomSource dice = RandomSource.create(900 + n * 31);
        double a = Math.PI * 2 * n / 18 + dice.nextDouble() * 0.3, r = 56 + dice.nextInt(28);
        BlockPos at = BlockPos.containing(Math.cos(a) * r, Y + dice.nextInt(34) - 13, Math.sin(a) * r);
        boolean over = n % 5 == 3;
        for (Bit b : island(n % 12, dice)) {
            // a third of it has already come loose
            int far = b.x > 2 && n % 3 == 0 ? 3 : 0;
            BlockState state = over && (b.state.getBlock() instanceof LanternBlock || b.state.is(Blocks.BELL) || b.state.is(Blocks.POPPY) || b.state.is(Blocks.CACTUS)) ? Blocks.AIR.defaultBlockState() : b.state;
            level.setBlock(at.offset(b.x + far, over ? -b.y : b.y + far, b.z), state, SILENT);
        }
    }

    // ---- building it

    private static final int STEPS = 1 + 18;

    /** Does a part of the work. @return whether everything stands */
    static boolean build(ServerLevel level, int step) {
        if (step == 0) {
            floor(level, 0, WIDE + 2);
            for (int k = 0; k < 3; k++) door(level, k);
        } else if (step < STEPS) island(level, step - 1);
        return step >= STEPS - 1;
    }

    /** whether the floor lies there at all */
    static boolean stands(ServerLevel level) {
        return level.getBlockState(new BlockPos(0, Y, 0)).is(Content.FLOOR) && level.getBlockState(lamp(2)).is(Content.LAMP);
    }

    static void mend(ServerLevel level) {
        floor(level, NARROW - 4, WIDE + 2);
        for (int k = 0; k < 3; k++) {
            door(level, k);
            light(level, k, false);
        }
    }

    /** A place on the floor for somebody who comes. */
    static Vec3 arrival(int n) {
        double x = (n % 2 == 0 ? 1 : -1) * ((n + 1) / 2) * 2.2;
        return new Vec3(0.5 + x, Y + 1, 21.5 + Mth.abs((float) x) * 0.2);
    }
}
