package olympus.world;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import olympus.mob.Guardian;

/** Where the gods of the North live. The door looks to the south, as in {@link Lair}; everybody who comes in can walk out again. */
final class NorthHalls {
    private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;
    private static final String RUNE = "runestone";
    /** how deep the cave of Loki lies under the mouth of its way, and how far from its middle that is */
    static final int DEPTH = 34, MOUTH = 31;

    private NorthHalls() {
    }

    /** a block of the Aether, or something like it where that world is not installed */
    static BlockState aether(String name, Block instead) {
        return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("dragon_aether", name)).orElse(instead).defaultBlockState();
    }

    private static BlockState beam(Direction.Axis axis) {
        return Plan.of("carved_beam").setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static BlockState hanging(Block lantern) {
        return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    private static BlockState tiles(Direction up) {
        return Plan.stairs("pine_shingle", up);
    }

    /** a standing stone that somebody carved: thicker below, never quite straight */
    private static void stone(Plan p, int x, int y, int z, int h) {
        for (int i = 0; i < h; i++) p.set(x, y + i, z, Plan.of(i == h - 1 ? "polished_runestone" : i == h / 2 ? "runestone_frieze" : "runestone"));
        p.set(x, y + h, z, Plan.half("polished_runestone", false));
    }

    /** a fire in a ring of stones; it is cold ash of souls in the halls of the dead */
    private static void hearth(Plan p, int x, int y, int z, boolean souls) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (i != 0 || j != 0) p.set(x + i, y, z + j, Plan.half("runestone_brick", false));
        p.set(x, y, z, (souls ? Blocks.SOUL_CAMPFIRE : Blocks.CAMPFIRE).defaultBlockState().setValue(CampfireBlock.LIT, true));
    }

    /** a post with the head of a dragon that looks along {@code d} */
    private static void dragonPost(Plan p, int x, int y, int z, int h, Direction d) {
        for (int i = 0; i < h; i++) p.set(x, y + i, z, beam(Direction.Axis.Y));
        p.set(x, y + h, z, beam(d.getAxis()));
        p.set(x + d.getStepX(), y + h, z + d.getStepZ(), beam(d.getAxis()));
        p.set(x + d.getStepX(), y + h + 1, z + d.getStepZ(), Plan.stairs("pine_shingle", d.getOpposite()));
        p.set(x + 2 * d.getStepX(), y + h + 1, z + 2 * d.getStepZ(), Plan.half("pine_shingle", false));
        p.set(x, y + h + 1, z, Plan.of("pine_shingles"));
    }

    /** A steep roof of shingles over a house whose ridge runs from north to south, with crossed beams at both ends. @return the height of its ridge */
    private static int gable(Plan p, int x0, int z0, int x1, int z1, int y) {
        int half = (x1 - x0) / 2;
        for (int i = 0; i <= half; i++) {
            int h = y + i;
            for (int z = z0; z <= z1; z++) {
                p.set(x0 + i, h, z, i == half ? Plan.of("pine_shingles") : tiles(E));
                p.set(x1 - i, h, z, i == half ? Plan.of("pine_shingles") : tiles(W));
                if (i > 0) {
                    p.set(x0 + i, h - 1, z, Plan.of("pine_shingles"));
                    p.set(x1 - i, h - 1, z, Plan.of("pine_shingles"));
                }
            }
            for (int z : new int[]{z0 + 1, z1 - 1}) for (int x = x0 + i + 1; x < x1 - i; x++) p.set(x, h, z, i % 4 == 3 ? beam(Direction.Axis.X) : Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        int top = y + half, mid = (x0 + x1) / 2;
        for (int z : new int[]{z0, z1}) for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 3; i++) p.set(mid + side * (i + 1), top + i, z, i == 2 ? Plan.stairs("pine_shingle", side > 0 ? W : E) : beam(Direction.Axis.Y));
        return top;
    }

    private static BlockState candles(int n) {
        return Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true).setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, n);
    }

    /** A little light in the air, where one has to see the marks on the floor: what lamps and fires throw back from the walls, which the game does not know. */
    static void glimmer(Plan p, double cx, double cz, double radius, int y, int light) {
        BlockState s = Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, light);
        for (int x = -p.radius; x <= p.radius; x++) for (int z = -p.radius; z <= p.radius; z++) {
            if (Math.floorMod(x, 7) != 0 || Math.floorMod(z + (Math.floorDiv(x, 7) & 1) * 3, 7) != 0 || Math.hypot(x - cx, z - cz) > radius) continue;
            BlockState there = p.get(x, y, z);
            if (there != null && there.isAir()) p.set(x, y, z, s);
        }
    }

    /** snow over what looks to the sky, thin and in patches */
    private static void snow(Plan p, double share) {
        for (int x = -p.radius; x <= p.radius; x++) for (int z = -p.radius; z <= p.radius; z++) {
            if (p.rough(x * 0.2, 3, z * 0.2) > share) continue;
            for (int y = p.up - 1; y > 0; y--) {
                BlockState s = p.get(x, y, z);
                if (s == null || s.isAir()) continue;
                if (s.isSolidRender() || s.getBlock() instanceof LeavesBlock) p.set(x, y + 1, z, Blocks.SNOW.defaultBlockState());
                break;
            }
        }
    }

    // ---- small

    static void shrine(Plan p) {
        int kind = p.dice.nextInt(3);
        p.clear(9, 1, 9);
        if (kind == 0) {            // a ship of stones: somebody sailed from here to where one does not come back from
            p.drum(0, 0, 0, 9, 0, 0, p.mix(Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.PODZOL));
            for (int i = -7; i <= 7; i++) {
                int w = (int) Math.round(4.4 * Math.sqrt(1 - Plan.sq(i / 8.0)));
                int h = 1 + Math.abs(i) / 3;
                if (Math.floorMod(i, 2) == 0) for (int side = -1; side <= 1; side += 2) stone(p, side * w, 1, i, h);
            }
            stone(p, 0, 1, -8, 5);
            stone(p, 0, 1, 8, 4);
            p.box(-1, 0, -2, 1, 0, 2, Plan.plain("runestone_tiles"));
            p.box(-1, 1, -2, 1, 1, -1, Plan.plain("runestone_bricks"));
            p.chest(0, 2, -2, S);
            p.urns(0, 1, 2, 4);
            p.guard(Guardian.Kind.HEL_DRAUGR, 2, 1, 4);
            p.guard(Guardian.Kind.HEL_DRAUGR, -2, 1, 5);
        } else if (kind == 1) {     // a ring where they met to speak justice
            p.drum(0, 0, 0, 9, 0, 0, p.mix(Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK));
            p.drum(0, 0, 0, 3, 0, 0, Plan.plain("runestone_tiles"));
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI * 2 / 9;
                stone(p, (int) Math.round(Math.cos(a) * 7), 1, (int) Math.round(Math.sin(a) * 7), 2 + p.dice.nextInt(3));
            }
            p.box(-1, 1, -1, 1, 1, 1, Plan.plain("polished_runestone"));
            p.set(0, 2, 0, Blocks.SOUL_CAMPFIRE.defaultBlockState());
            p.chest(0, 1, -4, S);
            p.urns(-4, 1, -2, 3);
            p.guard(Guardian.Kind.EINHERI, 3, 1, 3);
            p.guard(Guardian.Kind.EINHERI, -3, 1, 3);
        } else {                    // a small house of beams for some god of the road
            p.drum(0, 0, 0, 9, 0, 0, p.mix(Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.COARSE_DIRT));
            p.box(-4, 0, -5, 4, 0, 5, Plan.plain("runestone_bricks"));
            p.box(-1, 0, 6, 1, 0, 8, Plan.plain("runestone_tiles"));
            for (int y = 1; y <= 4; y++) p.walls(-3, y, -4, 3, y, 4, Plan.plain(Blocks.STRIPPED_SPRUCE_WOOD));
            for (int x : new int[]{-3, 3}) for (int z : new int[]{-4, 0, 4}) p.box(x, 1, z, x, 4, z, (_, _, _) -> beam(Direction.Axis.Y));
            p.box(-2, 0, -3, 2, 0, 3, Plan.plain(Blocks.SPRUCE_PLANKS));
            p.box(-2, 1, -3, 2, 4, 3, (_, _, _) -> Plan.AIR);
            p.box(-1, 1, 4, 1, 3, 4, (_, _, _) -> Plan.AIR);
            gable(p, -5, -6, 5, 6, 4);
            p.box(-2, 5, -3, 2, 5, 3, (x, y, z) -> Math.abs(x) < 2 ? Plan.AIR : p.get(x, y, z));
            stone(p, 0, 1, -3, 2);
            p.set(0, 5, 0, beam(Direction.Axis.X));
            p.set(0, 4, 0, hanging(Blocks.LANTERN));
            p.chest(-2, 1, -3, S);
            p.urns(1, 1, -2, 3);
            for (int side = -1; side <= 1; side += 2) dragonPost(p, side * 4, 1, 7, 3, S);
            p.guard(Guardian.Kind.EINHERI, 0, 1, 7);
        }
        snow(p, 0.34);
    }

    // ---- Garm

    /** The cave before which he is chained: the road that all who died in bed walk down, the gate, and behind it the dark. */
    static void gnipahellir(Plan p) {
        BlockState sand = aether("anima_sand", Blocks.SNOW_BLOCK), soil = aether("anima_soil", Blocks.SNOW_BLOCK), rime = Blocks.BLUE_ICE.defaultBlockState(), white = aether("whitestone", Blocks.CALCITE);
        for (int x = -p.radius; x <= p.radius; x++) for (int z = -p.radius; z <= p.radius; z++) {
            double d = Math.hypot(x, z) + (p.rough(x * 0.15, 1, z * 0.15) - 0.5) * 5;
            if (d > 27) continue;
            double top = 22 * Math.sqrt(Math.max(0, 1 - Plan.sq(d / 27.5))) - p.rough(x * 0.35, 9, z * 0.35) * 4;
            for (int y = 1; y <= top; y++) p.set(x, y, z, Plan.AIR);
        }
        p.drum(0, 0, 0, 26, 0, 0, (x, _, z) -> p.rough(x * 0.18, 2, z * 0.18) > 0.56 ? soil : p.rough(x * 0.3, 5, z * 0.3) < 0.34 ? white : sand);
        // where he can reach nothing holds the feet of anybody
        p.drum(0, 0, 0, 14, 0, 0, (x, _, z) -> p.rough(x * 0.24, 2, z * 0.24) > 0.52 ? Plan.of("cracked_runestone_bricks") : p.rough(x * 0.3, 5, z * 0.3) < 0.4 ? white : soil);
        // the road from the south, worn hollow, and the round place that his chain has swept clean
        p.box(-2, 0, 8, 2, 0, 26, (x, _, z) -> p.rough(x * 0.4, 1, z * 0.4) > 0.7 ? white : Plan.of("runestone_tiles"));
        p.drum(0, 0, 13, 14.4, 0, 0, (x, _, z) -> p.rough(x * 0.4, 1, z * 0.4) > 0.72 ? white : Plan.of("runestone_bricks"));
        p.drum(0, 0, 0, 2.4, 0, 0, Plan.plain("polished_runestone"));
        p.set(0, 0, 0, Blocks.IRON_BLOCK);
        // the rock of the cave: a brow of runestone over a mouth that takes all light
        for (int x = -14; x <= 14; x++) for (int z = -26; z <= -14; z++) {
            double top = 17 - Math.abs(x) * 0.62 - Math.max(0, z + 18) * 2.4 + (p.rough(x * 0.24, 4, z * 0.24) - 0.5) * 7;
            for (int y = 1; y <= top; y++) p.set(x, y, z, p.rough(x * 0.2, y * 0.26, z * 0.2) > 0.6 ? white : Plan.of(p.rough(x * 0.3, y * 0.3 + 7, z * 0.3) > 0.6 ? "polished_runestone" : "runestone"));
        }
        for (int x = -5; x <= 5; x++) for (int y = 1; y <= 10; y++) {
            double wide = 5.4 - 0.05 * Plan.sq(y - 3) + (p.rough(x * 0.5, y * 0.5, 3) - 0.5);
            if (Math.abs(x) > wide) continue;
            for (int z = -22; z <= -13; z++) p.set(x, y, z, z < -20 ? Blocks.CONCRETE.pick(DyeColor.BLACK).defaultBlockState() : Plan.AIR);
            p.set(x, y, -20, y == 1 && Math.abs(x) < 4 ? Blocks.SCULK.defaultBlockState() : Plan.AIR);
        }
        for (int i = 0; i < 16; i++) {     // teeth of ice in its upper jaw
            int x = p.dice.nextInt(9) - 4;
            for (int y = 11; y > 10 - p.dice.nextInt(4); y--) if (!p.solid(x, y, -15)) p.set(x, y, -15, rime);
        }
        // the gate of Hel stands open
        for (int side = -1; side <= 1; side += 2) {
            p.pillar(side * 8, 1, -12, 12, RUNE);
            p.line(side * 8, 10, -10, side * 8, 6, -10, 0, Plan.plain(Blocks.IRON_CHAIN));
            p.set(side * 8, 5, -10, hanging(Blocks.SOUL_LANTERN));
            p.set(side * 8, 11, -10, Plan.of("polished_runestone"));
            hearth(p, side * 11, 1, -7, true);
            for (int i = 0; i < 4; i++) stone(p, side * (4 + (i & 1)), 1, 11 + i * 4, 3 + p.dice.nextInt(3));
        }
        p.box(-9, 13, -13, 9, 14, -11, (_, y, _) -> Plan.of(y == 13 ? "polished_runestone" : "runestone_frieze"));
        // those who were kings brought their ships; nothing else is left of them
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 5; i++) {
            double z = -3 + i * 2.6;
            p.line(side * 17, 1, z, side * 20, 2, z, 0, Plan.plain(Blocks.BONE_BLOCK));
            p.line(side * 20, 2, z, side * 21, 5 - i * 0.4, z, 0, Plan.plain(Blocks.BONE_BLOCK));
        }
        for (int i = 0; i < 11; i++) {
            double a = p.dice.nextDouble() * Math.PI * 2, r = 15 + p.dice.nextInt(8);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (p.solid(x, 0, z) && !p.solid(x, 1, z)) p.set(x, 1, z, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, p.dice.nextInt(16)));
        }
        p.chest(-3, 1, -18, S);
        p.chest(3, 1, -18, S);
        p.urns(-10, 1, -4, 4);
        p.urns(9, 1, -4, 4);
        for (int i = 0; i < 5; i++) p.guard(Guardian.Kind.HEL_DRAUGR, i * 3 - 6, 1, 17 + i % 2 * 3);
        // the Aether is bright by itself, but not for everybody: a shader does not know its glow
        glimmer(p, 0, 0, 21, 5, 10);
    }

    // ---- Loki

    /** Deep under the woods: three stones that stand on edge, the bonds, and over them the one who drips. */
    static void bonds(Plan p) {
        Plan.Paint wall = p.blend(p.mix(Blocks.DEEPSLATE, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE), Plan.plain(RUNE), 0.16, 0.45);
        // a shell keeps water and other caves out
        for (int x = -29; x <= 29; x++) for (int z = -29; z <= 29; z++) {
            double r = Math.hypot(x, z) + (p.rough(x * 0.14, 0, z * 0.14) - 0.5) * 4;
            if (r > 28) continue;
            double top = 19 * Math.sqrt(Math.max(0, 1 - Plan.sq(r / 28.5))) + 1.6, roof = r > 25 ? 0 : 18 * Math.sqrt(1 - Plan.sq(r / 25.5)) - p.rough(x * 0.3, 8, z * 0.3) * 2.6;
            for (int y = -2; y <= top + 2; y++) p.set(x, y, z, y > 0 && y <= roof ? Plan.AIR : wall.at(x, y, z));
        }
        // the floor: flags that the earthquakes have broken, and pools of what fell beside the bowl
        p.drum(0, 0, 0, 24, 0, 0, (x, _, z) -> p.rough(x * 0.22, 4, z * 0.22) > 0.58 ? Blocks.TUFF.defaultBlockState() : p.rough(x * 0.3, 6, z * 0.3) < 0.36 ? Blocks.MOSS_BLOCK.defaultBlockState() : Plan.of(p.rough(x * 0.5, 2, z * 0.5) > 0.55 ? "cracked_runestone_bricks" : "runestone_tiles"));
        p.drum(0, 0, 0, 4, 0, 0, Plan.plain("polished_runestone"));
        for (int i = 0; i < 6; i++) {
            double a = i * 1.05 + 0.5, r = 9 + i % 3 * 5, cx = Math.cos(a) * r, cz = Math.sin(a) * r, wide = 1.7 + i % 2 * 0.8;
            for (int x = (int) cx - 4; x <= cx + 4; x++) for (int z = (int) cz - 4; z <= cz + 4; z++) {
                double d = Math.hypot(x - cx, z - cz) + (p.rough(x * 0.6, i, z * 0.6) - 0.5) * 1.8;
                if (d > wide + 0.9) continue;
                // it gleams from below through a green skin
                p.set(x, 0, z, d > wide ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.STAINED_GLASS.pick(DyeColor.GREEN).defaultBlockState());
                if (d <= wide - 0.7) p.set(x, -1, z, Blocks.VERDANT_FROGLIGHT);
            }
        }
        // the rock from which she hangs, and other teeth of the cave
        p.drum(0, 0, 0, 3.4, 16, 19, wall);
        p.drum(0, 0, 0, 2.2, 14, 15, wall);
        for (int i = 0; i < 22; i++) {
            double a = i * 2.4, r = 9 + i % 6 * 2.4;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r), h = 2 + p.dice.nextInt(4);
            for (int y = 18; y > 8; y--) if (p.solid(x, y, z) && !p.solid(x, y - 1, z)) {
                for (int q = 1; q <= h; q++) p.set(x, y - q, z, Plan.of(q <= h / 2 ? "runestone" : "runestone_brick_wall"));
                break;
            }
        }
        // three stones on edge, of pale limestone: whoever stands before them can be seen, however dark the cave
        p.drum(0, 0, 0, 2.6, 0, 0, Plan.plain(Blocks.POLISHED_TUFF));
        for (int i = 0; i < 3; i++) {
            double a = Math.PI / 2 + Math.PI + (i - 1) * 0.85;
            int x = (int) Math.round(Math.cos(a) * 5), z = (int) Math.round(Math.sin(a) * 5);
            p.box(x - 1, 1, z, x + 1, 4, z, Plan.plain(Blocks.CALCITE));
            p.box(x, 5, z, x, 5, z, Plan.plain(Blocks.CALCITE));
            p.set(x, 3, z, Plan.of("runestone_frieze"));
            for (int side = -1; side <= 1; side += 2) p.set(x + side, 1, z + 1, candles(2 + (i + side & 1)));
        }
        // the bowl of Sigyn, and the place where she sits
        p.set(3, 1, 2, Blocks.CAULDRON);
        p.set(5, 1, 2, Plan.stairs("polished_runestone", E));
        p.set(5, 1, 3, candles(3));
        // what he has taken in his time and never given back
        p.box(-7, 0, -24, 7, 1, -18, (x, y, z) -> Math.abs(x) + (z + 24) * 0.4 > 8 ? p.get(x, y, z) : Plan.of("runestone_bricks"));
        p.chest(-4, 2, -21, S);
        p.chest(4, 2, -21, S);
        p.chest(0, 2, -22, S);
        for (int i = 0; i < 6; i++) p.set(p.dice.nextInt(9) - 4, 2, -20 + p.dice.nextInt(2), i % 2 == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Plan.half("polished_runestone", false));
        p.urns(-8, 1, -17, 5);
        p.urns(7, 1, -17, 5);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.39;
            int x = (int) Math.round(Math.cos(a) * 21), z = (int) Math.round(Math.sin(a) * 21);
            if (z > 17 && Math.abs(x) < 6) continue;
            p.box(x, 1, z, x, 2, z, Plan.plain("runestone_bricks"));
            p.set(x, 3, z, Blocks.SHROOMLIGHT);
        }
        // lamps that grow by themselves, and one that somebody hung up for her
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5 + 0.9;
            int x = (int) Math.round(Math.cos(a) * 13), z = (int) Math.round(Math.sin(a) * 13);
            for (int y = 18; y > 8; y--) if (p.solid(x, y, z) && !p.solid(x, y - 1, z)) {
                int low = 7 + i % 3;
                for (int q = y - 1; q > low; q--) p.set(x, q, z, Blocks.IRON_CHAIN);
                p.set(x, low, z, Blocks.SHROOMLIGHT);
                break;
            }
        }
        glimmer(p, 0, 0, 23, 5, 9);
        p.set(0, 7, 1, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 14));
        // the way up: a stair that turns in its shaft, wide enough for two, and a mouth with three stones
        for (int y = -1; y <= DEPTH + 4; y++) for (int x = -7; x <= 7; x++) for (int z = MOUTH - 7; z <= MOUTH + 7; z++) {
            double r = Math.hypot(x, z - MOUTH);
            if (r > 6.4) continue;
            if (y > DEPTH && r > 5.2) {
                if (y == DEPTH + 1 && z < MOUTH + 4) p.set(x, y, z, Plan.of("mossy_runestone_bricks"));
                continue;
            }
            p.set(x, y, z, y > 0 && r <= 5.2 ? Plan.AIR : p.bricks(RUNE, 0.8).at(x, y, z));
        }
        p.drum(0, MOUTH, 0, 1, 0, DEPTH - 1, Plan.plain("runestone_bricks"));
        int turns = 4 * DEPTH;
        for (int i = 0; i <= turns; i++) {
            double a = Math.PI * 2 * i / 54.4 - Math.PI / 2, y = i / 4.0;
            for (double r = 1.6; r <= 5.2; r += 0.5) {
                int x = (int) Math.round(Math.cos(a) * r), z = MOUTH + (int) Math.round(Math.sin(a) * r), h = (int) Math.floor(y);
                if (Math.hypot(x, z - MOUTH) > 5.3) continue;
                p.set(x, h, z, i % 4 < 2 ? Plan.half("runestone_brick", false) : Plan.of("runestone_bricks"));
                for (int q = 1; q <= 3; q++) if (h + q <= DEPTH) p.set(x, h + q, z, Plan.AIR);
            }
            if (i % 17 == 8) p.set((int) Math.round(Math.cos(a) * 5.4), (int) y + 3, MOUTH + (int) Math.round(Math.sin(a) * 5.4), Blocks.SHROOMLIGHT);
        }
        // a step before the opening, at the height of the ground outside
        p.box(-2, DEPTH + 1, MOUTH + 4, 2, DEPTH + 4, MOUTH + 7, (_, _, _) -> Plan.AIR);
        p.box(-2, DEPTH, MOUTH + 5, 2, DEPTH, MOUTH + 7, Plan.plain("runestone_tiles"));
        p.box(-2, 1, 22, 2, 4, MOUTH - 3, (_, _, _) -> Plan.AIR);
        p.box(-3, 5, 23, 3, 5, MOUTH - 6, wall);
        p.box(-2, 0, 22, 2, 0, MOUTH - 4, Plan.plain("runestone_tiles"));
        for (int i = 0; i < 3; i++) stone(p, (i - 1) * 6, DEPTH + 1, MOUTH - 6 + Math.abs(i - 1) * 2, 5 - Math.abs(i - 1));
        for (int i = 0; i < 4; i++) p.guard(Guardian.Kind.HEL_DRAUGR, i * 3 - 5, 1, 17 + i % 2 * 2);
    }

    // ---- Thor

    /** The hall with more doors than anybody has counted, its yard, where he likes to be challenged, the forge and the pen of the two goats. */
    static void bilskirnir(Plan p) {
        p.clear(31, 1, 28);
        p.drum(0, 0, 0, 32, 0, 0, p.mix(Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT));
        // within the palisade the ground is trodden so hard that no tree takes root
        Plan.Paint trodden = (x, _, z) -> p.rough(x * 0.3, 7, z * 0.3) > 0.58 ? Blocks.GRAVEL.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState();
        p.drum(0, 0, 0, 29.4, 0, 0, trodden);
        p.drum(0, 4, 0, 25, 0, 0, (x, y, z) -> p.rough(x * 0.24, 1, z * 0.24) > 0.5 ? Plan.of("runestone_tiles") : trodden.at(x, y, z));
        p.drum(0, 4, 0, 4, 0, 0, Plan.plain("polished_runestone"));
        p.drum(0, 4, 23.4, 24.6, 0, 0, Plan.plain("runestone_frieze"));
        // the palisade, with a gate to the south
        for (int i = 0; i < 180; i++) {
            double a = i * Math.PI / 90;
            int x = (int) Math.round(Math.cos(a) * 30), z = (int) Math.round(Math.sin(a) * 30);
            if (z > 26 && Math.abs(x) < 6 || z < -12 && Math.abs(x) < 25) continue;
            int h = 3 + Math.floorMod(x * 7 + z * 3, 2);
            p.box(x, 0, z, x, h, z, (_, _, _) -> log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y));
        }
        for (int side = -1; side <= 1; side += 2) {
            p.box(side * 5, 0, 28, side * 6, 8, 29, (_, _, _) -> beam(Direction.Axis.Y));
            dragonPost(p, side * 7, 1, 30, 5, S);
            p.set(side * 4, 7, 29, hanging(Blocks.LANTERN));
        }
        p.box(-7, 8, 28, 7, 9, 29, (_, _, _) -> beam(Direction.Axis.X));
        p.box(-5, 10, 28, 5, 10, 29, Plan.plain("pine_shingles"));
        // rods that call the lightning, on eight masts around the yard
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 26.4), z = 4 + (int) Math.round(Math.sin(a) * 23);
            if (z < -14 || z > 25 && Math.abs(x) < 6) continue;
            p.box(x - 1, 0, z - 1, x + 1, 1, z + 1, Plan.plain("runestone_bricks"));
            for (int y = 2; y < 11; y++) p.set(x, y, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y));
            p.set(x, 11, z, Blocks.COPPER_BLOCK.asList().getFirst());
            p.set(x, 12, z, Blocks.LIGHTNING_ROD.asList().getFirst());
        }
        // the hall lies across the north side: walls of beams, a row of doors, a roof like a turned ship
        int x0 = -22, x1 = 22, z0 = -36, z1 = -20, wall = 8;
        p.box(x0 - 3, 0, z0 - 3, x1 + 3, 0, z1 + 1, Plan.plain("runestone_bricks"));
        p.box(x0, 1, z0, x1, wall + 14, z1, (_, _, _) -> Plan.AIR);
        p.box(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, Plan.plain(Blocks.SPRUCE_PLANKS));
        for (int y = 1; y <= wall; y++) p.walls(x0, y, z0, x1, y, z1, Plan.plain(y == 1 ? Plan.of("runestone_bricks").getBlock() : Blocks.STRIPPED_SPRUCE_WOOD));
        for (int x = x0; x <= x1; x += 4) for (int z : new int[]{z0, z1}) p.box(x, 1, z, x, wall, z, (_, _, _) -> beam(Direction.Axis.Y));
        for (int x = x0 + 2; x < x1; x += 4) {
            boolean main = Math.abs(x) <= 4;
            p.box(x, 1, z1, x, main ? 5 : 3, z1, (_, _, _) -> Plan.AIR);
            p.set(x, main ? 6 : 4, z1, beam(Direction.Axis.X));
            if (!main) for (int y = 1; y <= 3; y++) p.set(x, y, z1, y == 1 ? Plan.AIR : Plan.AIR);
        }
        p.box(-3, 1, z1, 3, 5, z1, (_, _, _) -> Plan.AIR);
        p.box(-4, 6, z1, 4, 6, z1, (_, _, _) -> beam(Direction.Axis.X));
        for (int i = 0; i <= 9; i++) for (int x = x0 - 2; x <= x1 + 2; x++) {
            int y = wall + 1 + i;
            if (i == 9) p.box(x, y, z0 - 1 + i, x, y, z1 + 1 - i, Plan.plain("pine_shingles"));
            else {
                p.set(x, y, z0 - 1 + i, tiles(S));
                p.set(x, y, z1 + 1 - i, tiles(N));
                if (i > 0) {
                    p.set(x, y - 1, z0 - 1 + i, Plan.of("pine_shingles"));
                    p.set(x, y - 1, z1 + 1 - i, Plan.of("pine_shingles"));
                }
            }
            if ((x == x0 || x == x1) && i < 9) p.box(x, y, z0 + i, x, y, z1 - i, (_, h, _) -> h % 4 == 0 ? beam(Direction.Axis.Z) : Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 4; i++) for (int q = -1; q <= 1; q += 2) p.set(side * (x1 + 2), wall + 10 + i, -28 + q * (i + 1), i == 3 ? Plan.stairs("pine_shingle", q > 0 ? N : S) : beam(Direction.Axis.Y));
        // inside: two rows of posts, the long fire, benches, and his seat at the end
        for (int x = x0 + 4; x <= x1 - 4; x += 6) for (int z : new int[]{-32, -24}) {
            p.box(x, 1, z, x, wall + 3, z, (_, _, _) -> beam(Direction.Axis.Y));
            p.set(x, 4, z + (z == -32 ? 1 : -1), hanging(Blocks.LANTERN));
            p.set(x, 5, z + (z == -32 ? 1 : -1), Plan.half("runestone_brick", true));
        }
        for (int z = z0 + 4; z <= z1 - 4; z++) for (int x = x0 + 4; x <= x1 - 4; x += 6) p.set(x, wall + 3, z, beam(Direction.Axis.Z));
        for (int x = -10; x <= 10; x += 5) hearth(p, x, 1, -28, false);
        for (int x = x0 + 3; x <= x1 - 3; x++) {
            if (Math.abs(x) > 1) p.set(x, 1, z0 + 1, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, N));
            if (x % 4 != 0 && Math.abs(x) > 5) p.set(x, 1, -31 + (x & 1), Blocks.SPRUCE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
        }
        p.box(-2, 1, z0 + 1, 2, 1, z0 + 2, Plan.plain("polished_runestone"));
        p.box(-1, 2, z0 + 1, 1, 5, z0 + 1, (_, _, _) -> beam(Direction.Axis.Y));
        p.set(0, 2, z0 + 2, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, N));
        p.chest(-4, 1, z0 + 2, S);
        p.chest(4, 1, z0 + 2, S);
        p.chest(x1 - 2, 1, -28, W);
        p.urns(x0 + 2, 1, -30, 5);
        p.urns(x1 - 4, 1, -33, 5);
        // the forge to the east, where that handle came out too short
        p.box(19, 0, -4, 27, 0, 6, Plan.plain("runestone_bricks"));
        for (int x : new int[]{19, 27}) for (int z : new int[]{-4, 6}) p.box(x, 1, z, x, 5, z, (_, _, _) -> beam(Direction.Axis.Y));
        for (int i = 0; i < 6; i++) for (int z = -5; z <= 7; z++) {
            p.set(18 + i, 6 + i / 2, z, Plan.half("pine_shingle", i % 2 == 1));
            p.set(28 - i, 6 + i / 2, z, Plan.half("pine_shingle", i % 2 == 1));
        }
        p.box(24, 1, -1, 26, 2, 3, Plan.plain("runestone_bricks"));
        p.box(25, 2, 0, 25, 2, 2, Plan.plain(Blocks.LAVA));
        p.box(25, 1, 0, 25, 1, 2, Plan.plain(Blocks.MAGMA_BLOCK));
        p.set(21, 1, 1, Blocks.ANVIL);
        p.set(21, 1, 4, Blocks.SMITHING_TABLE);
        p.set(22, 1, -3, Blocks.BLAST_FURNACE);
        // the pen to the west: hay, a trough, and two names over the door
        p.box(-28, 0, -3, -20, 0, 6, trodden);
        for (int x = -28; x <= -20; x++) for (int z : new int[]{-3, 6}) p.set(x, 1, z, Blocks.SPRUCE_FENCE);
        for (int z = -3; z <= 6; z++) for (int x : new int[]{-28, -20}) p.set(x, 1, z, z == 1 && x == -20 ? Plan.AIR : Blocks.SPRUCE_FENCE.defaultBlockState());
        p.box(-27, 1, -2, -25, 2, -1, Plan.plain(Blocks.HAY_BLOCK));
        p.set(-27, 3, -2, Blocks.HAY_BLOCK);
        p.set(-23, 1, 5, Blocks.CAULDRON);
        p.guard(Guardian.Kind.EINHERI, -3, 1, 27);
        p.guard(Guardian.Kind.EINHERI, 3, 1, 27);
        p.guard(Guardian.Kind.EINHERI, -10, 1, -22);
        p.guard(Guardian.Kind.EINHERI, 10, 1, -22);
        p.guard(Guardian.Kind.EINHERI, 0, 1, -30);
        glimmer(p, 0, -28, 21, 6, 10);
        p.boss = new net.minecraft.core.BlockPos(0, 1, 4);
        snow(p, 0.2);
    }

    // ---- Odin

    /** A round hall without a roof in its middle, under an ash that one sees from three days away: the tree is roof enough. */
    static void valhalla(Plan p) {
        p.clear(36, 1, 18);
        p.drum(0, 0, 0, 37, 0, 0, p.mix(Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.COARSE_DIRT));
        // so broad that a lake of lava, which has to leave it alone, never comes near enough to the wood
        p.drum(0, 0, 0, 34.6, 0, 0, Plan.plain("runestone_bricks"));
        p.drum(0, 0, 0, 23, 0, 0, Plan.plain("runestone_tiles"));
        p.drum(0, 0, 21.4, 22.4, 0, 0, Plan.plain("runestone_frieze"));
        p.drum(0, 0, 11.4, 12.2, 0, 0, Plan.plain("polished_runestone"));
        p.drum(0, 0, 0, 3.4, 0, 0, Plan.plain("polished_runestone"));
        // the ring: an outer wall of beams with doors, an inner circle of pillars, shingles between them
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) {
            double r = Math.hypot(x, z), a = Math.atan2(z, x);
            if (r > 34 || r < 22.5) continue;
            boolean door = Math.abs(Math.sin(a * 6)) < 0.13 && z > -24 || z > 0 && Math.abs(x) < 4;
            if (r > 30.4 && r <= 31.6) for (int y = 1; y <= 9; y++) {
                if (door && y <= (Math.abs(x) < 4 && z > 0 ? 7 : 4)) p.set(x, y, z, Plan.AIR);
                else p.set(x, y, z, y == 1 ? Plan.of("runestone_bricks") : Math.abs(Math.sin(a * 24)) < 0.35 ? beam(Direction.Axis.Y) : Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
            }
            // the roof climbs inwards
            double h = 9 + (33.4 - r) * 0.62;
            int y = (int) Math.floor(h);
            if (r < 33.4 && !(z > 0 && Math.abs(x) < 4 && r > 33)) {
                p.set(x, y, z, h - y < 0.5 ? Plan.half("pine_shingle", false) : Plan.of("pine_shingles"));
                p.set(x, y - 1, z, Plan.of("pine_shingles"));
            }
            if (r <= 24.2 && r > 22.8) p.box(x, y - 2, z, x, y - 2, z, Plan.plain("runestone_frieze"));
        }
        for (int i = 0; i < 20; i++) {
            double a = (i + 0.5) * Math.PI / 10;
            int x = (int) Math.round(Math.cos(a) * 23.6), z = (int) Math.round(Math.sin(a) * 23.6);
            p.set(x, 0, z, Plan.of("polished_runestone"));
            p.column(x, 1, z, 13, RUNE);
            // where shields hang, as on the side of a ship
            Direction in = Math.abs(x) > Math.abs(z) ? x > 0 ? W : E : z > 0 ? N : S;
            p.set(x + in.getStepX(), 5, z + in.getStepZ(), hanging(Blocks.LANTERN));
            p.set(x + in.getStepX(), 6, z + in.getStepZ(), Plan.half("runestone_brick", true));
            // a table and its benches for the ones who are chosen
            double b = (i + 1) * Math.PI / 10;
            int tx = (int) Math.round(Math.cos(b) * 27.4), tz = (int) Math.round(Math.sin(b) * 27.4);
            if (tz > 18 && Math.abs(tx) < 7 || tz < -20) continue;
            for (int q = -1; q <= 1; q++) {
                boolean along = Math.abs(tx) > Math.abs(tz);
                int px = tx + (along ? 0 : q), pz = tz + (along ? q : 0);
                p.set(px, 1, pz, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
            }
            if (i % 3 == 0) p.set(tx, 2, tz, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 2).setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
        }
        for (int side = -1; side <= 1; side += 2) {
            hearth(p, side * 17, 1, 8, false);
            hearth(p, side * 17, 1, -8, false);
            dragonPost(p, side * 5, 1, 34, 7, S);
            for (int y = 3; y <= 11; y++) p.set(side * 12, y, -26, Blocks.WOOL.pick(y % 4 == 0 ? DyeColor.WHITE : DyeColor.BLUE));
        }
        // the ash behind the seat: roots that lift the floor, a trunk like a tower, and a crown over the whole hall
        Plan.Paint bark = p.blend(Plan.plain(Blocks.OAK_WOOD), Plan.plain(Blocks.SPRUCE_WOOD), 0.12, 0.3);
        int tz = -35;
        for (int y = -4; y <= 50; y++) {
            double w = 6.2 - 2.6 * Math.min(1, y / 40.0) + 4 * Math.exp(-Math.max(0, y) / 5.0), lean = y * 0.24;
            for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
                double r = Math.hypot(x, z), a = Math.atan2(z, x), edge = w * (1 + 0.13 * Math.sin(a * 5 + y * 0.07)) + (p.rough(x * 0.3, y * 0.12, z * 0.3) - 0.5) * 1.6;
                if (r <= edge && tz + z + lean > -p.radius) p.set(x, y, (int) Math.round(tz + z + lean), bark.at(x, y, z));
            }
        }
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * (0.1 + i * 0.135);
            double x = Math.cos(a), z = Math.sin(a);
            if (z > 0.5 && Math.abs(x) < 0.55) continue;
            p.line(x * 5, 4, tz + z * 5, x * 13, 2.4, tz + z * 10, 1.4, bark);
            p.line(x * 13, 2.4, tz + z * 10, x * 20, -2, tz + z * 13, 1, bark);
        }
        // branches, and leaves in broad clouds with light between them
        Block leaf = Blocks.OAK_LEAVES;
        for (int i = 0; i < 24; i++) {
            double a = i * 2.4, up = i < 15 ? 32 + i % 5 * 4.4 : 47 + i % 3 * 2, far = i < 15 ? 15 + i % 4 * 5.5 : 5 + i % 4 * 4.5, z0 = tz + up * 0.24, x = Math.cos(a) * far, z = z0 + 12 + Math.sin(a) * far;
            z = Math.max(-p.radius + 8, Math.min(p.radius - 10, z));
            double top = up + 7 + i % 3 * 2;
            p.line(0, up - 5, z0 - 5 * 0.24, x * 0.55, up + 2, z0 + (z - z0) * 0.55, 1.5, bark);
            p.line(x * 0.55, up + 2, z0 + (z - z0) * 0.55, x, top, z, 0.8, bark);
            double r = 8.4 + i % 3;
            for (int px = (int) (x - r); px <= x + r; px++) for (int pz = (int) (z - r); pz <= z + r; pz++) for (int y = (int) top - 3; y <= top + 5; y++) {
                double d = Plan.sq((px - x) / r) + Plan.sq((pz - z) / r) + Plan.sq((y - top) / (y < top ? 2.6 : 4.8)) + (p.rough(px * 0.3, y * 0.4, pz * 0.3) - 0.5) * 0.7;
                if (d < 0.86 && !p.solid(px, y, pz)) p.set(px, y, pz, leaves(leaf));
            }
            // lights hang from it, one for every world
            if (i < 9) {
                int lx = (int) x, lz = (int) z, ly = (int) top - 3;
                while (ly > top - 9 && p.solid(lx, ly, lz)) ly--;
                for (int q = 0; q < 3; q++) p.set(lx, ly - q, lz, Blocks.IRON_CHAIN);
                p.set(lx, ly - 3, lz, Blocks.PEARLESCENT_FROGLIGHT);
            }
        }
        // behind the pillars of the north the treasure lies among the roots
        p.box(-6, 1, -24, 6, 1, -20, Plan.plain("polished_runestone"));
        p.steps(-6, -24, 6, -20, 1, "polished_runestone");
        p.box(-6, 2, -24, 6, 5, -20, (x, y, z) -> z < -22 && p.solid(x, y, z) ? p.get(x, y, z) : Plan.AIR);
        p.chest(-4, 2, -22, S);
        p.chest(4, 2, -22, S);
        p.chest(0, 2, -22, S);
        p.urns(-12, 1, -22, 5);
        p.urns(11, 1, -22, 5);
        // the crown of the ash takes the sky away
        glimmer(p, 0, 0, 30, 5, 13);
        // the way to the door
        p.box(-3, 0, 30, 3, 0, 40, Plan.plain("runestone_tiles"));
        for (int i = 0; i < 3; i++) for (int side = -1; side <= 1; side += 2) stone(p, side * 5, 1, 36 + i * 3, 4);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.4;
            p.guard(Guardian.Kind.EINHERI, (int) (Math.cos(a) * 28), 1, (int) (Math.sin(a) * 25));
        }
        p.guard(Guardian.Kind.EINHERI, -2, 1, 34);
        p.guard(Guardian.Kind.EINHERI, 2, 1, 34);
        snow(p, 0.42);
    }
}
