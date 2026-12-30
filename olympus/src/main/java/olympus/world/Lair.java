package olympus.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import olympus.boss.BossKind;
import olympus.mob.Guardian;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.function.Consumer;

/** What stands in the world: one home for every boss, and the small shrines. Each draws itself on a plan. */
public enum Lair implements StringRepresentable {
    GREEK_SHRINE(null, Place.LAND, 9, 3, 13, "shrine", Lair::shrine),
    LABYRINTH(BossKind.MINOTAUR, Place.LAND, 34, 3, 24, "heroes", Lair::labyrinth),
    NEMEAN_CAVE(BossKind.NEMEAN_LION, Place.HILLS, 27, 3, 24, "heroes", Lair::cave),
    CHIMERA_CRAG(BossKind.CHIMERA, Place.HILLS, 27, 3, 24, "heroes", Lair::crag),
    GORGON_TEMPLE(BossKind.MEDUSA, Place.LAND, 36, 3, 26, "heroes", Lair::gorgon),
    WEAVERS_HALL(BossKind.ARACHNE, Place.HILLS, 25, 3, 26, "heroes", Lair::weaver),
    BRONZE_FOUNDRY(BossKind.TALOS, Place.HILLS, 26, 4, 24, "heroes", Lair::foundry),
    UNDERWORLD_GATE(BossKind.CERBERUS, Place.NETHER, 26, 3, 24, "heroes", Lair::gate),
    LERNAEAN_SWAMP(BossKind.HYDRA, Place.SWAMP, 29, 4, 18, "monsters", Lair::swamp),
    STRAIT_OF_MESSINA(BossKind.SCYLLA, Place.SEA, 34, 8, 32, "monsters", Lair::strait),
    WALLS_OF_TROY(BossKind.ACHILLES, Place.LAND, 32, 3, 26, "monsters", Lair::troy),
    AMPHITHEATRE_OF_ARES(BossKind.ARES, Place.HILLS, 38, 3, 24, "gods", Lair::amphitheatre),
    SUNKEN_TEMPLE(BossKind.POSEIDON, Place.DEEP, 35, 3, 22, "gods", Lair::sunken),
    PALACE_OF_HADES(BossKind.HADES, Place.NETHER, 32, 3, 27, "gods", Lair::palace),
    MOUNT_OLYMPUS(BossKind.ZEUS, Place.SKY, 42, 84, 26, "gods", Lair::olympus),
    TARTARUS(BossKind.KRONOS, Place.END, 32, 14, 24, "gods", Lair::tartarus),
    MOUNT_ETNA(BossKind.TYPHON, Place.HILLS, 44, 4, 36, "gods", Lair::etna),
    // of the North. Only ever added at the end: what stands in a world is remembered by its number
    NORTH_SHRINE(null, Place.LAND, 10, 3, 12, "north_shrine", NorthHalls::shrine),
    GNIPAHELLIR(BossKind.GARM, Place.AETHER, 27, 3, 24, "north_heroes", NorthHalls::gnipahellir),
    CAVE_OF_BONDS(BossKind.LOKI, Place.BELOW, 38, 3, 46, "north_gods", NorthHalls::bonds),
    BILSKIRNIR(BossKind.THOR, Place.HILLS, 40, 4, 30, "north_gods", NorthHalls::bilskirnir),
    VALHALLA(BossKind.ODIN, Place.HILLS, 43, 5, 66, "north_gods", NorthHalls::valhalla);

    /** where a building looks for its ground */
    public enum Place {
        LAND, HILLS, SWAMP, SEA, DEEP, NETHER, SKY, END,
        /** a hall in the rock, like those of the Nether */
        AETHER,
        /** deep under the ground, with a way down from the surface */
        BELOW;

        /** whether it has a roof over the whole world */
        boolean vaulted() {
            return this == NETHER || this == AETHER;
        }
    }

    public static final Codec<Lair> CODEC = StringRepresentable.fromEnum(Lair::values);
    /** how high Olympus floats */
    static final int SKY_HEIGHT = 64;

    @Nullable
    public final BossKind boss;
    final Place place;
    final int radius, down, up;
    final String chests;
    private final Consumer<Plan> drawing;

    Lair(@Nullable BossKind boss, Place place, int radius, int down, int up, String chests, Consumer<Plan> drawing) {
        this.boss = boss;
        this.place = place;
        this.radius = radius;
        this.down = down;
        this.up = up;
        this.chests = chests;
        this.drawing = drawing;
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    Plan draw(long seed) {
        Plan p = new Plan(this.radius, this.down, this.up, seed);
        this.drawing.accept(p);
        return p;
    }

    private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;
    private static final String MARBLE = "marble", STYGIAN = "stygian_marble";

    private static BlockState wool(DyeColor color) {
        return Blocks.WOOL.pick(color).defaultBlockState();
    }

    private static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    // ---- small

    private static void shrine(Plan p) {
        int kind = p.dice.nextInt(4);
        Plan.Paint bricks = p.bricks(MARBLE, 0.8);
        if (kind == 0) {          // a round temple
            p.clear(8, 1, 12);
            p.drum(0, 0, 0, 8, 0, 0, bricks);
            p.drum(0, 0, 0, 7, 1, 1, Plan.plain("polished_marble"));
            p.drum(0, 0, 0, 6, 1, 1, Plan.plain("marble_tiles"));
            p.drum(0, 0, 0, 1.5, 1, 1, Plan.plain("marble_mosaic"));
            for (int i = 0; i < 8; i++) {
                double a = (i + 0.5) * Math.PI / 4;
                p.column((int) Math.round(Math.cos(a) * 5.4), 2, (int) Math.round(Math.sin(a) * 5.4), 5, MARBLE);
            }
            p.drum(0, 0, 4, 6, 7, 7, Plan.plain("painted_frieze"));
            p.ball(0, 8, 0, 6.2, 4.4, 1.2, 8, Plan.plain("roof_tiles"));
            p.set(0, 12, 0, Plan.of("celestial_bronze_block"));
            p.brazier(0, 2, 0, false);
            for (int x = -2; x <= 2; x++) p.set(x, 1, 8, Plan.stairs("polished_marble", N));
            p.chest(0, 2, -4, S);
            p.store(-3, 2, -3, 3);
            p.guard(Guardian.Kind.HOPLITE, 2, 2, 2);
            p.guard(Guardian.Kind.HOPLITE, -2, 2, 2);
            p.ruin(6, 0.3);
        } else if (kind == 1) {   // what is left of a temple
            p.temple(-4, -6, 4, 6, 0, 5, 2, MARBLE, true);
            p.box(-2, 3, -4, 2, 6, -4, bricks);
            p.box(-2, 3, -4, -2, 5, 0, bricks);
            p.box(2, 3, -4, 2, 5, 0, bricks);
            p.ruin(4, 0.52);
            p.chest(0, 3, -3, S);
            p.store(0, 3, 3, 3);
            p.guard(Guardian.Kind.SATYR, 0, 3, 2);
            p.guard(Guardian.Kind.SATYR, 1, 3, 4);
        } else if (kind == 2) {   // columns where harpies nest
            p.drum(0, 0, 0, 7, 0, 0, p.blend(bricks, (_, _, _) -> null, 0.3, 0.4));
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2 / 7;
                int x = (int) Math.round(Math.cos(a) * 6), z = (int) Math.round(Math.sin(a) * 6), h = 3 + p.dice.nextInt(6);
                p.set(x, 0, z, Plan.of("polished_marble"));
                p.broken(x, 1, z, h, MARBLE);
                if (h > 5) p.set(x, h + 1, z, Blocks.HAY_BLOCK);
            }
            p.line(-4, 1, 2, 1, 1, 4, 0, (_, _, _) -> log(Blocks.QUARTZ_PILLAR, Direction.Axis.X));
            p.box(-1, 1, -1, 1, 1, 1, Plan.plain("marble_bricks"));
            p.steps(-1, -1, 1, 1, 1, "marble_brick");
            p.chest(0, 2, 0, S);
            p.store(2, 1, 2, 2);
            for (int i = 0; i < 3; i++) p.guard(Guardian.Kind.HARPY, i * 3 - 3, 5, 3);
        } else {                  // a garden with a pool and statues
            p.clear(8, 1, 6);
            p.box(-7, 0, -7, 7, 0, 7, Plan.plain("marble_tiles"));
            p.walls(-7, 1, -7, 7, 1, 7, Plan.plain("marble_bricks"));
            p.box(-2, 1, 7, 2, 1, 7, (_, _, _) -> Plan.AIR);
            p.walls(-3, 1, -3, 3, 1, 3, Plan.plain("polished_marble"));
            p.box(-2, 1, -2, 2, 1, 2, Plan.plain(Blocks.WATER));
            p.column(0, 1, 0, 3, MARBLE);
            p.brazier(0, 4, 0, false);
            for (int x : new int[]{-7, 7}) for (int z : new int[]{-7, 0, 7}) {
                p.column(x, 1, z, 5, MARBLE);
                p.box(x - 1, 6, z, x + 1, 6, z, Plan.plain("painted_frieze"));
            }
            for (int x : new int[]{-5, 5}) for (int z : new int[]{-5, 5}) p.set(x, 1, z, leaves(Blocks.FLOWERING_AZALEA_LEAVES));
            p.statue(-5, 1, 0, Guardian.Kind.HOPLITE, 12);
            p.statue(5, 1, 0, Guardian.Kind.SATYR, 4);
            p.chest(0, 1, -6, S);
            p.store(-4, 1, -5, 3);
            p.guard(Guardian.Kind.SATYR, 2, 1, 5);
            p.guard(Guardian.Kind.EMPUSA, -2, 1, 5);
            p.ruin(4, 0.35);
        }
    }

    // ---- trials of the heroes

    private static void labyrinth(Plan p) {
        int n = 13, edge = 26;
        Plan.Paint bricks = p.bricks(MARBLE, 0.7);
        p.box(-edge - 1, 0, -edge - 1, edge + 1, 0, edge + 1, p.mix(Plan.of("marble_tiles"), Plan.of("marble_tiles"), Plan.of("marble_tiles"), Plan.of("cracked_marble_bricks")));
        p.steps(-edge - 1, -edge - 1, edge + 1, edge + 1, 0, "marble_brick");
        p.box(-edge, 1, -edge, edge, 6, edge, bricks);
        // the way through: a tree over all rooms, and some more doors so that it is not only one
        boolean[][] seen = new boolean[n][n];
        java.util.ArrayDeque<int[]> way = new java.util.ArrayDeque<>();
        int[][] doors = new int[n][n];
        for (int a = 4; a <= 8; a++) for (int b = 4; b <= 8; b++) seen[a][b] = true;
        way.push(new int[]{6, 12});
        seen[6][12] = true;
        while (!way.isEmpty()) {
            int[] c = way.peek();
            java.util.List<Direction> open = new java.util.ArrayList<>();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int a = c[0] + d.getStepX(), b = c[1] + d.getStepZ();
                if (a >= 0 && b >= 0 && a < n && b < n && !seen[a][b]) open.add(d);
            }
            if (open.isEmpty()) {
                way.pop();
                continue;
            }
            Direction d = open.get(p.dice.nextInt(open.size()));
            int a = c[0] + d.getStepX(), b = c[1] + d.getStepZ();
            doors[c[0]][c[1]] |= 1 << d.get2DDataValue();
            doors[a][b] |= 1 << d.getOpposite().get2DDataValue();
            seen[a][b] = true;
            way.push(new int[]{a, b});
        }
        for (int i = 0; i < 14; i++) {
            int a = 1 + p.dice.nextInt(n - 2), b = 1 + p.dice.nextInt(n - 2);
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(p.dice);
            int c = a + d.getStepX(), e = b + d.getStepZ();
            if (inner(a, b) || inner(c, e)) continue;
            doors[a][b] |= 1 << d.get2DDataValue();
            doors[c][e] |= 1 << d.getOpposite().get2DDataValue();
        }
        int chests = 0;
        for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) {
            if (inner(a, b)) continue;
            int x = a * 4 - 24, z = b * 4 - 24, ways = Integer.bitCount(doors[a][b]);
            p.box(x - 1, 1, z - 1, x + 1, 5, z + 1, (_, _, _) -> Plan.AIR);
            for (Direction d : Direction.Plane.HORIZONTAL)
                if ((doors[a][b] >> d.get2DDataValue() & 1) != 0)
                    p.box(x + d.getStepX() * 2 - Math.abs(d.getStepZ()), 1, z + d.getStepZ() * 2 - Math.abs(d.getStepX()), x + d.getStepX() * 2 + Math.abs(d.getStepZ()), 5, z + d.getStepZ() * 2 + Math.abs(d.getStepX()), (_, _, _) -> Plan.AIR);
            if (ways == 1 && b < 12) {
                Direction out = Direction.from2DDataValue(Integer.numberOfTrailingZeros(doors[a][b]));
                if (chests < 5 && p.dice.nextInt(3) > 0) {
                    p.chest(x - out.getStepX(), 1, z - out.getStepZ(), out);
                    chests++;
                } else p.store(x, 1, z, 3);
                p.brazier(x - 1, 1, z - 1, false);
            } else if (p.dice.nextInt(9) == 0) p.guard(p.dice.nextInt(3) == 0 ? Guardian.Kind.HOPLITE : Guardian.Kind.SATYR, x, 1, z);
            else if (p.dice.nextInt(5) == 0) p.set(x + (p.dice.nextBoolean() ? 1 : -1), 4, z + (p.dice.nextBoolean() ? 1 : -1), Blocks.COBWEB);
            if ((a * 3 + b) % 4 == 0) p.set(x, 5, z, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
        p.box(-edge, 6, -edge, edge, 6, edge, Plan.plain("polished_marble"));
        p.walls(-edge, 6, -edge, edge, 6, edge, Plan.plain("painted_frieze"));
        p.walls(-edge - 1, 7, -edge - 1, edge + 1, 7, edge + 1, Plan.plain("polished_marble"));
        p.box(-edge, 7, -edge, edge, 7, edge, (x, _, z) -> Math.floorMod(x + 26, 4) == 0 && Math.floorMod(z + 26, 4) == 0 ? Plan.of("marble_mosaic") : Plan.of("marble_tiles"));
        for (int i = -edge; i <= edge; i += 4) for (int side = -1; side <= 1; side += 2) {   // half columns on the walls and horns on the roof
            p.column(i, 1, side * (edge + 1), 6, MARBLE);
            p.column(side * (edge + 1), 1, i, 6, MARBLE);
            horns(p, i, 8, side * edge, true);
            horns(p, side * edge, 8, i, false);
        }
        // the place of the prisoner: higher than the rest, with a hole in its roof
        p.box(-11, 1, -11, 11, 14, 11, bricks);
        p.box(-9, 1, -9, 9, 13, 9, (_, _, _) -> Plan.AIR);
        p.box(-9, 0, -9, 9, 0, 9, p.blend(Plan.plain("marble_tiles"), Plan.plain("cracked_marble_bricks"), 0.2, 0.42));
        p.drum(0, 0, 0, 3, 0, 0, Plan.plain("marble_mosaic"));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = d.getStepX() * 10, z = d.getStepZ() * 10, a = Math.abs(d.getStepZ()), b = Math.abs(d.getStepX());
            p.box(x - a * 2 - b, 1, z - b * 2 - a, x + a * 2 + b, 5, z + b * 2 + a, (_, _, _) -> Plan.AIR);
            p.box(d.getStepX() * 12 - a, 1, d.getStepZ() * 12 - b, d.getStepX() * 12 + a, 5, d.getStepZ() * 12 + b, (_, _, _) -> Plan.AIR);
        }
        p.walls(-9, 11, -9, 9, 11, 9, Plan.plain("painted_frieze"));
        p.walls(-11, 14, -11, 11, 14, 11, Plan.plain("marble_frieze"));
        p.box(-10, 14, -10, 10, 14, 10, (x, _, z) -> Math.hypot(x, z) < 5.5 ? Plan.AIR : Math.hypot(x, z) < 6.6 ? Plan.of("bronze_frieze") : Plan.of("marble_tiles"));
        for (int x : new int[]{-6, 6}) for (int z : new int[]{-6, 6}) {
            p.pillar(x, 1, z, 13, MARBLE);
            p.brazier(x > 0 ? 9 : -9, 1, z > 0 ? 9 : -9, false);
        }
        for (int i = -9; i <= 9; i += 6) for (int side = -1; side <= 1; side += 2) {
            horns(p, i, 15, side * 11, true);
            horns(p, side * 11, 15, i, false);
        }
        p.chest(8, 1, -5, W);
        p.chest(-8, 1, -5, E);
        p.store(7, 1, 0, 4);
        p.store(-8, 1, 0, 4);
        // the door
        p.box(-7, 0, edge + 1, 7, 0, edge + 5, Plan.plain("polished_marble"));
        p.box(-6, 1, edge, 6, 8, edge + 5, (_, y, z) -> z == edge ? y > 5 ? Plan.of("marble_frieze") : bricks.at(0, y, z) : Plan.AIR);
        p.box(-1, 1, edge - 1, 1, 5, edge + 1, (_, _, _) -> Plan.AIR);
        for (int x : new int[]{-6, -2, 2, 6}) p.column(x, 1, edge + 5, 7, MARBLE);
        p.box(-7, 8, edge + 1, 7, 8, edge + 6, Plan.plain("polished_marble"));
        p.roof(-8, edge - 1, 8, edge + 7, 9, MARBLE);
        for (int x = -7; x <= 7; x++) p.set(x, 0, edge + 6, Plan.stairs("polished_marble", N));
        p.brazier(-4, 1, edge + 3, false);
        p.brazier(4, 1, edge + 3, false);
        p.guard(Guardian.Kind.HOPLITE, -3, 1, edge + 4);
        p.guard(Guardian.Kind.HOPLITE, 3, 1, edge + 4);
    }

    private static boolean inner(int a, int b) {
        return a >= 4 && a <= 8 && b >= 4 && b <= 8;
    }

    /** the stone horns that the Minoans put on their roofs */
    private static void horns(Plan p, int x, int y, int z, boolean along) {
        int a = along ? 1 : 0, b = along ? 0 : 1;
        p.set(x, y, z, Plan.half("polished_marble", false));
        p.set(x - a, y, z - b, Plan.stairs("polished_marble", along ? W : N));
        p.set(x + a, y, z + b, Plan.stairs("polished_marble", along ? E : S));
    }

    /** grass, earth and stone of a hill whose skin is at that height */
    private static BlockState hill(Plan p, int x, int y, int z, double top) {
        boolean bare = p.rough(x * 0.15, y * 0.1 + 11, z * 0.15) > 0.54;
        if (top - y < 1 && !bare) return (p.noise(x * 0.3, 7, z * 0.3) > 0.72 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
        if (top - y < 3 && !bare) return Blocks.DIRT.defaultBlockState();
        double n = p.rough(x * 0.18, y * 0.3, z * 0.18);
        return (n > 0.62 ? Blocks.ANDESITE : n < 0.36 ? Blocks.GRANITE : n < 0.42 ? Blocks.COBBLESTONE : Blocks.STONE).defaultBlockState();
    }

    private static void cave(Plan p) {
        for (int x = -27; x <= 27; x++) for (int z = -27; z <= 27; z++) {
            double r = Math.hypot(x, z) + (p.rough(x * 0.13, 0, z * 0.13) - 0.5) * 9, top = 21 * (1 - Math.pow(r / 26, 2.4)) + (p.rough(x * 0.2, 3, z * 0.2) - 0.5) * 7;
            double wide = 3.4 + p.noise(z * 0.3, 4, 0) * 1.4, bend = Math.sin(z * 0.16) * 3;
            for (int y = 0; y <= Math.min(24, top); y++) {
                double hollow = Plan.sq(x / 16.5) + Plan.sq((y - 0.5) / 12.5) + Plan.sq(z / 16.5) + (p.rough(x * 0.2, y * 0.2, z * 0.2) - 0.5) * 0.4;
                boolean inside = y > 0 && (hollow < 0.94 || z > 10 && Math.abs(x - bend) < wide && y < 6.5 + p.noise(x * 0.3, z * 0.3, 2) * 2 - Math.abs(x - bend) * 0.5 || Math.hypot(x + 3, z + 4) < 3 && y > 7);
                p.set(x, y, z, inside ? Plan.AIR : y == 0 && hollow < 1.3 ? (p.rough(x * 0.2, 1, z * 0.2) > 0.55 ? Blocks.COARSE_DIRT : p.rough(x * 0.2, 1, z * 0.2) < 0.4 ? Blocks.GRAVEL : Blocks.PACKED_MUD).defaultBlockState() : hill(p, x, y, z, top));
            }
        }
        Plan.Paint bone = Plan.plain(Blocks.BONE_BLOCK);
        for (int i = 0; i < 5; i++) for (int side = -1; side <= 1; side += 2) {   // ribs of something that was bigger than the lion
            double z = -9 + i * 1.9;
            p.line(-9, 1, z, -9 + side * 2.6, 2.6, z, 0, bone);
            p.line(-9 + side * 2.6, 2.6, z, -9 + side * 1.6, 4.6 - i * 0.3, z, 0, bone);
        }
        p.line(-9, 1, -11, -9, 1, 0, 0.3, bone);
        p.box(-10, 1, -13, -8, 2, -12, bone);
        p.set(-10, 3, -12, Blocks.BONE_BLOCK);
        p.set(-8, 3, -12, Blocks.BONE_BLOCK);
        for (int i = 0; i < 6; i++) {
            double a = 0.6 + i;
            int x = (int) (Math.cos(a) * 11), z = (int) (Math.sin(a) * 11);
            if (i % 2 == 0) p.broken(x, 1, z, 2 + i % 3, MARBLE);
            else p.store(x, 1, z, 2);
        }
        p.drum(0, -3, 0, 3, 0, 0, Plan.plain(Blocks.HAY_BLOCK));
        p.brazier(5, 1, 22, false);
        p.chest(3, 1, -13, S);
        p.chest(11, 1, -4, W);
        p.statue(9, 1, 6, Guardian.Kind.HOPLITE, 6);
        for (int i = 0; i < 3; i++) p.guard(Guardian.Kind.SATYR, i * 3 - 3, 1, 21);
        for (int x : new int[]{-6, 6}) {
            p.set(x, 0, 25, Plan.of("polished_marble"));
            p.column(x, 1, 25, 6, MARBLE);
            p.brazier(x, 7, 25, false);
        }
    }

    private static BlockState burnt(Plan p, int x, int y, int z) {
        double n = p.rough(x * 0.2, y * 0.2, z * 0.2);
        return (n > 0.66 ? Blocks.TUFF : n > 0.52 ? Blocks.BLACKSTONE : n > 0.4 ? Blocks.SMOOTH_BASALT : n > 0.33 ? Blocks.COBBLED_DEEPSLATE : Blocks.BASALT).defaultBlockState();
    }

    /** the floor of a place that burns: cracks of magma in dark rock */
    private static BlockState cracked(Plan p, int x, int z, double wide) {
        double n = Math.abs(p.rough(x * 0.14, 5, z * 0.14) - 0.5);
        return n < 0.02 * wide ? Blocks.MAGMA_BLOCK.defaultBlockState() : n < 0.045 * wide ? Blocks.BLACKSTONE.defaultBlockState() : burnt(p, x, 0, z);
    }

    private static void crag(Plan p) {
        for (int x = -27; x <= 27; x++) for (int z = -27; z <= 27; z++) {
            double r = Math.hypot(x, z), a = Math.atan2(z, x);
            if (r > 27) continue;
            if (r < 23) for (int y = 1; y <= 26; y++) p.set(x, y, z, Plan.AIR);
            p.set(x, 0, z, r > 24 && p.noise(x * 0.4, 1, z * 0.4) < 0.5 ? null : cracked(p, x, z, 1));
            double spikes = 0;
            for (int i = 0; i < 11; i++) {   // teeth of rock that lean inwards
                double b = i * Math.PI * 2 / 11 + 0.25, tall = 9 + p.noise(i * 3.1, 2, 5) * 13, away = 20.5 + p.noise(i * 1.7, 5, 5) * 3;
                if (Math.abs(Math.atan2(Math.sin(b - Math.PI / 2), Math.cos(b - Math.PI / 2))) < 0.3) continue;   // the way in
                for (int y = 0; y <= tall; y++) {
                    double t = y / tall, lean = away - t * t * 4.5, size = 3.7 * Math.pow(1 - t, 0.8) + 0.4;
                    if (Math.hypot(x - Math.cos(b) * lean, z - Math.sin(b) * lean) < size + (p.noise(x * 0.5, y * 0.5, z * 0.5) - 0.5)) p.set(x, y, z, p.noise(x * 0.33, y * 0.2, z * 0.33) < 0.2 ? Blocks.MAGMA_BLOCK.defaultBlockState() : burnt(p, x, y, z));
                }
            }
            double rim = 3.5 * Math.exp(-Plan.sq((r - 20.5) / 2.6)) + (p.rough(x * 0.25, 2, z * 0.25) - 0.5) * 5;
            if (r > 17 && r < 24.5 && Math.abs(Math.atan2(Math.sin(a - Math.PI / 2), Math.cos(a - Math.PI / 2))) > 0.24) for (int y = 1; y <= rim; y++) if (!p.solid(x, y, z)) p.set(x, y, z, burnt(p, x, y, z));
        }
        for (int i = 0; i < 4; i++) {   // small lakes of fire between the rocks
            double a = i * 1.45 + 2.5;
            int x = (int) (Math.cos(a) * 17), z = (int) (Math.sin(a) * 17);
            p.drum(x, z, 0, 2.2, 0, 0, Plan.plain("cracked_stygian_marble_bricks"));
            p.drum(x, z, 0, 1.4, 0, 0, Plan.plain(Blocks.LAVA));
            p.drum(x, z, 0, 2.2, -1, -1, Plan.plain(Blocks.BLACKSTONE));
        }
        int[][] columns = {{-8, -9, 6}, {-3, -11, 3}, {3, -11, 7}, {8, -9, 2}, {11, -3, 4}, {-11, -3, 5}};
        for (int[] c : columns) {
            p.set(c[0], 0, c[1], Plan.of("cracked_marble_bricks"));
            p.broken(c[0], 1, c[1], c[2], MARBLE);
        }
        p.line(-9, 1, 5, -5, 1, 7, 0, (_, _, _) -> log(Blocks.QUARTZ_PILLAR, Direction.Axis.X));
        p.box(-2, 0, -15, 2, 1, -13, p.bricks(MARBLE, 1.2));
        p.chest(0, 2, -14, S);
        p.chest(13, 1, 4, W);
        p.store(9, 1, 8, 3);
        p.store(-13, 1, 2, 3);
        p.brazier(-3, 2, -14, false);
        p.brazier(3, 2, -14, false);
        for (int i = 0; i < 3; i++) p.guard(Guardian.Kind.EMPUSA, i * 4 - 4, 1, 19);
        p.statue(6, 1, 12, Guardian.Kind.HOPLITE, 9);
    }

    private static void gorgon(Plan p) {
        // the garden, where everybody who came is still standing
        p.box(-15, 0, 19, 15, 0, 34, p.blend(Plan.plain(Blocks.GRASS_BLOCK), Plan.plain(Blocks.MOSS_BLOCK), 0.2, 0.4));
        p.box(-15, 1, 19, 15, 8, 34, (_, _, _) -> Plan.AIR);
        p.box(-2, 0, 19, 2, 0, 35, Plan.plain("marble_tiles"));
        p.box(-1, 0, 19, 1, 0, 35, Plan.plain("marble_mosaic"));
        for (int side = -1; side <= 1; side += 2) {
            p.box(side * 15, 1, 19, side * 15, 2, 34, p.bricks(MARBLE, 1));
            p.box(side * 14, 1, 20, side * 14, 1, 33, p.mix(leaves(Blocks.AZALEA_LEAVES), leaves(Blocks.FLOWERING_AZALEA_LEAVES), leaves(Blocks.OAK_LEAVES)));
            p.box(side * 4, 1, 34, side * 15, 2, 34, p.bricks(MARBLE, 1));
            p.column(side * 4, 1, 34, 5, MARBLE);
            p.brazier(side * 4, 6, 34, false);
            for (int z = 21; z < 33; z += 4) p.brazier(side * 3, 1, z, false);
        }
        Guardian.Kind[] kinds = {Guardian.Kind.HOPLITE, Guardian.Kind.HOPLITE, Guardian.Kind.SATYR, Guardian.Kind.HARPY, Guardian.Kind.HOPLITE, Guardian.Kind.EMPUSA};
        for (int i = 0; i < 12; i++) {
            int side = i % 2 * 2 - 1, x = side * (5 + p.dice.nextInt(8)), z = 20 + i / 2 * 2 + p.dice.nextInt(2);
            if (!p.solid(x, 1, z)) p.statue(x, 1, z, kinds[p.dice.nextInt(kinds.length)], 8 + p.dice.nextInt(7) - 3);
        }
        p.temple(-13, -20, 13, 16, 0, 9, 4, MARBLE, true);
        p.steps(-15, -22, 15, 18, 0, "polished_marble");
        // the hall inside
        Plan.Paint bricks = p.bricks(MARBLE, 1);
        p.walls(-10, 3, -17, 10, 11, 12, bricks);
        p.walls(-10, 10, -17, 10, 10, 12, Plan.plain("marble_frieze"));
        p.box(-2, 3, 12, 2, 8, 12, (_, _, _) -> Plan.AIR);
        p.box(-9, 2, -16, 9, 2, 11, p.blend(Plan.plain("marble_tiles"), Plan.plain("mossy_marble_bricks"), 0.16, 0.36));
        p.box(-1, 2, -12, 1, 2, 11, Plan.plain("marble_mosaic"));
        for (int z = -12; z <= 8; z += 5) for (int side = -1; side <= 1; side += 2) p.column(side * 6, 3, z, 9, MARBLE);
        p.box(-9, 12, -16, 9, 12, 11, (x, _, z) -> Math.abs(x) == 6 || Math.floorMod(z + 12, 5) == 0 ? Plan.of("polished_marble") : null);
        p.box(-3, 3, -16, 3, 3, -14, Plan.plain("polished_marble"));
        p.steps(-3, -16, 3, -14, 3, "polished_marble");
        p.column(-3, 4, -15, 4, MARBLE);
        p.column(3, 4, -15, 4, MARBLE);
        p.chest(-1, 4, -15, S);
        p.chest(1, 4, -15, S);
        p.brazier(-9, 3, -16, false);
        p.brazier(9, 3, -16, false);
        p.brazier(-9, 3, 11, false);
        p.brazier(9, 3, 11, false);
        p.statue(-8, 3, -4, Guardian.Kind.HOPLITE, 12);
        p.statue(8, 3, 3, Guardian.Kind.SATYR, 4);
        p.statue(-4, 3, 9, Guardian.Kind.HOPLITE, 9);
        p.statue(8, 3, -9, Guardian.Kind.HOPLITE, 3);
        p.store(-8, 3, 4, 4);
        p.store(7, 3, -13, 4);
        p.ruin(9, 0.36);
        for (int i = 0; i < 4; i++) p.line(-9 + i * 5, 12 - i % 2, -10 + i * 6, -9 + i * 5, 7 + i % 3, -10 + i * 6, 0, Plan.plain(Blocks.MOSS_BLOCK));
        p.boss = new net.minecraft.core.BlockPos(0, 3, -6);
        for (int side = -1; side <= 1; side += 2) p.guard(Guardian.Kind.HOPLITE, side * 4, 3, 14);
        p.guard(Guardian.Kind.HARPY, 0, 6, 27);
        p.guard(Guardian.Kind.HARPY, 5, 6, 24);
    }

    private static void weaver(Plan p) {
        Plan.Paint bricks = p.bricks(MARBLE, 1.35), web = Plan.plain(Blocks.COBWEB);
        p.clear(21, 1, 22);
        p.drum(0, 0, 0, 22, 0, 0, bricks);
        p.drum(0, 0, 0, 17, 0, 0, p.blend(Plan.plain("marble_tiles"), Plan.plain("mossy_marble_bricks"), 0.2, 0.42));
        for (int i = 0; i < 8; i++) {   // her own web is drawn on the floor
            double a = i * Math.PI / 4;
            p.line(0, 0, 0, Math.cos(a) * 16, 0, Math.sin(a) * 16, 0, Plan.plain("stygian_marble_tiles"));
        }
        for (int r = 5; r <= 15; r += 5) p.drum(0, 0, r - 0.9, r, 0, 0, Plan.plain("stygian_marble_tiles"));
        p.drum(0, 0, 18.4, 20.4, 1, 11, bricks);
        p.drum(0, 0, 18.4, 20.4, 5, 5, Plan.plain("stygian_marble_frieze"));
        p.drum(0, 0, 18, 21, 12, 12, Plan.plain("polished_marble"));
        p.ball(0, 12, 0, 20, 10, 1.2, 13, Plan.plain("roof_tiles"));
        for (int i = 0; i < 16; i++) {
            double a = (i + 0.5) * Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * 17), z = (int) Math.round(Math.sin(a) * 17);
            p.column(x, 1, z, 11, MARBLE);
            p.drum(Math.cos(a) * 21.4, Math.sin(a) * 21.4, 0, 1, 1, 9, bricks);
        }
        p.box(-2, 1, 16, 2, 7, 24, (_, _, _) -> Plan.AIR);
        p.box(-3, 0, 21, 3, 0, 24, Plan.plain("polished_marble"));
        p.column(-3, 1, 22, 8, MARBLE);
        p.column(3, 1, 22, 8, MARBLE);
        p.box(-3, 9, 21, 3, 9, 22, Plan.plain("marble_frieze"));
        p.ruin(9, 0.42);
        for (int i = 0; i < 16; i++) {   // ropes from the walls to the middle, high enough to walk below
            double a = i * Math.PI / 8 + 0.1, b = a + 1.1, h = 8 + p.dice.nextInt(4);
            p.line(Math.cos(a) * 17, h, Math.sin(a) * 17, 0, 14, 0, 0, web);
            p.line(Math.cos(a) * 12, h + 1.6, Math.sin(a) * 12, Math.cos(b) * 12, h + 1.6, Math.sin(b) * 12, 0, web);
        }
        p.ball(0, 14, 0, 3, 2, 0, 0, p.mix(Blocks.COBWEB, Blocks.WOOL.pick(DyeColor.WHITE)));
        for (int i = 0; i < 7; i++) {   // her pantry
            double a = i * 0.9 + 0.3, r = 7 + i % 3 * 3;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r), h = 7 + i % 3;
            p.line(x, h, z, x, 13, z, 0, web);
            p.ball(x, h - 1, z, 1.3, 2.1, 0, 0, p.mix(wool(DyeColor.WHITE), wool(DyeColor.LIGHT_GRAY), Blocks.BONE_BLOCK.defaultBlockState()));
        }
        for (int side = -1; side <= 1; side += 2) {   // the looms
            int x = side * 12;
            p.box(x, 1, -7, x, 5, -7, (_, _, _) -> Blocks.DARK_OAK_LOG.defaultBlockState());
            p.box(x, 1, -3, x, 5, -3, (_, _, _) -> Blocks.DARK_OAK_LOG.defaultBlockState());
            p.box(x, 5, -7, x, 5, -3, (_, _, _) -> log(Blocks.DARK_OAK_LOG, Direction.Axis.Z));
            p.box(x, 1, -6, x, 4, -4, (_, y, z) -> wool(y == 2 ? DyeColor.YELLOW : (y + z & 1) == 0 ? DyeColor.PURPLE : DyeColor.MAGENTA));
        }
        for (int i = 0; i < 26; i++) {
            double a = p.dice.nextDouble() * 6.28, r = 13 + p.dice.nextDouble() * 4;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (z < 14 && !p.solid(x, 1, z)) p.set(x, 1, z, Blocks.COBWEB);
        }
        p.chest(0, 1, -15, S);
        p.chest(-14, 1, 3, E);
        p.store(6, 1, -13, 4);
        p.store(12, 1, 6, 3);
        for (int[] b : new int[][]{{-9, -13}, {9, -13}, {-8, 13}, {8, 13}}) p.brazier(b[0], 1, b[1], true);
        for (int i = 0; i < 6; i++) p.guard(Guardian.Kind.SPIDERLING, i * 2 - 5, 1, 10 + i % 2);
        p.statue(-5, 1, -12, Guardian.Kind.HOPLITE, 14);
    }

    private static void foundry(Plan p) {
        Plan.Paint bricks = p.bricks(MARBLE, 0.6), plates = Plan.plain("bronze_plates");
        p.clear(26, 1, 22);
        p.box(-22, 0, -22, 22, 0, 22, bricks);
        p.box(-18, 0, -18, 18, 0, 18, (x, _, z) -> x % 6 == 0 || z % 6 == 0 ? Plan.of("bronze_plates") : Plan.of("marble_tiles"));
        p.walls(-21, 1, -21, 21, 6, 21, bricks);
        p.walls(-21, 7, -21, 21, 7, 21, Plan.plain("bronze_frieze"));
        p.walls(-21, 1, -21, 21, 1, 21, plates);
        for (int i = -21; i <= 21; i += 6) for (int side = -1; side <= 1; side += 2) {
            p.box(i, 1, side * 21, i, 9, side * 21, plates);
            p.box(side * 21, 1, i, side * 21, 9, i, plates);
            p.brazier(i, 10, side * 21, false);
        }
        for (int side = -1; side <= 1; side += 2) {   // channels of molten bronze under grates
            p.box(side * 13, -1, -16, side * 15, -1, 14, plates);
            p.box(side * 14, 0, -16, side * 14, 0, 14, Plan.plain(Blocks.LAVA));
            for (int z = -13; z <= 14; z += 9) p.box(side * 14, 0, z, side * 14, 0, z + 5, Plan.plain("bronze_grate"));
            for (int z = -15; z <= 15; z += 10) {   // and chimneys
                if (z == 15) continue;
                p.drum(side * 18.5, z, 0, 2.4, 1, 13, bricks);
                p.drum(side * 18.5, z, 0, 2.4, 9, 9, Plan.plain("bronze_frieze"));
                p.drum(side * 18.5, z, 0, 1.2, 1, 14, plates);
                p.set((int) (side * 18.5), 15, z, Blocks.CAMPFIRE);
                p.box(side * 16, 1, z, side * 17, 2, z, Plan.plain("bronze_grate"));
            }
        }
        // the great furnace: the face of a bull that spits fire
        p.box(-9, 1, -21, 9, 13, -17, bricks);
        p.box(-7, 2, -17, 7, 11, -17, plates);
        p.box(-3, 1, -20, 3, 5, -17, (_, _, _) -> Plan.AIR);
        p.box(-3, 0, -20, 3, 0, -17, Plan.plain(Blocks.LAVA));
        p.box(-3, -1, -20, 3, -1, -17, plates);
        p.box(-3, 5, -20, 3, 5, -20, Plan.plain(Blocks.LAVA));
        for (int side = -1; side <= 1; side += 2) {
            p.box(side * 5, 8, -16, side * 4, 9, -16, Plan.plain(Blocks.SHROOMLIGHT));
            p.line(side * 7, 10, -16, side * 11, 13, -14, 0.8, Plan.plain("celestial_bronze_block"));
            p.line(side * 11, 13, -14, side * 11, 17, -12, 0.3, Plan.plain("celestial_bronze_block"));
            p.drum(side * 6, -19, 0, 1.6, 14, 18, bricks);
            p.set(side * 6, 19, -19, Blocks.CAMPFIRE);
        }
        p.box(-9, 14, -21, 9, 14, -17, Plan.plain("bronze_frieze"));
        p.box(-1, 6, -16, 1, 7, -16, Plan.plain("bronze_grate"));
        // the anvil, as big as a cart
        p.box(-10, 1, 6, -6, 1, 8, plates);
        p.box(-9, 2, 7, -7, 2, 7, plates);
        p.box(-11, 3, 6, -5, 3, 8, Plan.plain("celestial_bronze_block"));
        p.set(-4, 3, 7, Plan.stairs("bronze_plate", W));
        // the hand of a brother of his that was never finished
        p.box(8, 1, 6, 11, 3, 9, plates);
        for (int i = 0; i < 4; i++) p.box(8 + i, 4, 6, 8 + i, 6 - (i == 0 || i == 3 ? 1 : 0), 6, plates);
        p.box(7, 3, 8, 7, 4, 8, plates);
        p.box(-3, 1, 21, 3, 7, 21, (_, y, _) -> y == 7 ? Plan.of("bronze_frieze") : Plan.AIR);
        p.box(-4, 1, 20, -4, 9, 22, plates);
        p.box(4, 1, 20, 4, 9, 22, plates);
        p.box(-4, 8, 20, 4, 9, 22, Plan.plain("bronze_frieze"));
        p.steps(-22, -22, 22, 22, 0, "marble_brick");
        p.chest(-6, 1, -15, S);
        p.chest(6, 1, -15, S);
        p.store(-10, 1, -12, 4);
        p.store(9, 1, 14, 4);
        p.guard(Guardian.Kind.AUTOMATON, -8, 1, 17);
        p.guard(Guardian.Kind.AUTOMATON, 8, 1, 17);
        p.guard(Guardian.Kind.AUTOMATON, 0, 1, 24);
    }

    /** the room that a building of the Nether has to make for itself: a vault in the rock, with teeth hanging from it */
    private static void vault(Plan p, double r, int high) {
        for (int x = -p.radius; x <= p.radius; x++) for (int z = -p.radius; z <= p.radius; z++) {
            double d = Math.hypot(x, z) + (p.rough(x * 0.15, 1, z * 0.15) - 0.5) * 5;
            if (d > r) continue;
            double top = high * Math.sqrt(1 - Plan.sq(d / (r + 0.5))) - p.rough(x * 0.35, 9, z * 0.35) * 4;
            for (int y = 1; y <= top; y++) p.set(x, y, z, Plan.AIR);
        }
    }

    private static void gate(Plan p) {
        vault(p, 26, 22);
        Plan.Paint tiles = p.blend(Plan.plain("stygian_marble_tiles"), Plan.plain("cracked_stygian_marble_bricks"), 0.2, 0.42);
        p.drum(0, 0, 0, 25, 0, 0, p.mix(Blocks.SOUL_SOIL, Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.BLACKSTONE));
        p.drum(0, 0, 0, 16, 0, 0, tiles);
        p.drum(0, 0, 11, 12, 0, 0, Plan.plain("stygian_marble_frieze"));
        p.drum(0, 0, 0, 3, 0, 0, Plan.plain("polished_stygian_marble"));
        // the Styx: it does not carry water but the ones who had no coin
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) {
            double r = Math.hypot(x, z) + Math.sin(Math.atan2(z, x) * 5) * 0.6;
            if (r < 17 || r > 20.5) continue;
            p.set(x, 0, z, Plan.AIR);
            p.set(x, -1, z, Blocks.SOUL_SOIL);
            if (r > 17.6 && r < 20 && p.noise(x * 0.4, 0, z * 0.4) > 0.3) p.set(x, 0, z, Blocks.SOUL_FIRE);
        }
        p.box(-2, 0, 15, 2, 0, 23, Plan.plain("polished_stygian_marble"));
        for (int side = -1; side <= 1; side += 2) {
            p.box(side * 3, 0, 15, side * 3, 1, 23, Plan.plain("stygian_marble_bricks"));
            p.brazier(side * 3, 2, 16, true);
            p.brazier(side * 3, 2, 22, true);
        }
        // the gate
        p.box(-12, 0, -22, 12, 1, -14, Plan.plain("polished_stygian_marble"));
        for (int x = -12; x <= 12; x++) p.set(x, 1, -13, Plan.stairs("polished_stygian_marble", N));
        for (int side = -1; side <= 1; side += 2) {
            p.box(side * 7, 2, -21, side * 11, 14, -17, p.bricks(STYGIAN, 0.5));
            for (int x : new int[]{7, 11}) for (int z : new int[]{-21, -17}) p.column(side * x, 2, z, 13, STYGIAN);
            p.box(side * 6, 2, -20, side * 6, 14, -18, Plan.plain("polished_stygian_marble"));
            p.line(side * 9, 11, -16, side * 9, 7, -16, 0, Plan.plain(Blocks.IRON_CHAIN));
            p.set(side * 9, 6, -16, Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            p.set(side * 9, 12, -16, Plan.of("polished_stygian_marble"));
            p.brazier(side * 5, 2, -15, true);
            for (int z = -8; z <= 8; z += 8) p.pillar(side * 13, 1, z, 9 + (z == 0 ? 2 : 0), STYGIAN);
        }
        p.box(-12, 15, -22, 12, 16, -16, (_, y, _) -> Plan.of(y == 15 ? "polished_stygian_marble" : "stygian_marble_frieze"));
        for (int i = 0; i <= 6; i++) p.box(-12 + i * 2, 17 + i, -20, 12 - i * 2, 17 + i, -18, i < 6 && i > 0 ? p.bricks(STYGIAN, 0.4) : Plan.plain("polished_stygian_marble"));
        p.box(-1, 18, -17, 1, 19, -17, Plan.plain("celestial_bronze_block"));
        p.box(-5, 2, -20, 5, 14, -20, p.mix(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN, Blocks.SCULK, Blocks.SCULK));
        p.box(-5, 2, -19, 5, 14, -19, Plan.plain(Blocks.STAINED_GLASS.pick(DyeColor.CYAN)));
        p.set(0, 8, -20, Blocks.SEA_LANTERN);
        for (int i = 0; i < 9; i++) p.set(p.dice.nextInt(9) - 4, 3 + p.dice.nextInt(11), -20, Blocks.SEA_LANTERN);
        p.chest(-4, 2, -17, S);
        p.chest(4, 2, -17, S);
        p.store(-9, 1, -10, 4);
        p.store(9, 1, -10, 3);
        for (int i = 0; i < 5; i++) p.guard(Guardian.Kind.SHADE, i * 3 - 6, 2, 14 + i % 2 * 2);
        for (int i = 0; i < 12; i++) p.set(p.dice.nextInt(24) - 12, 1, p.dice.nextInt(20) - 9, Blocks.SKELETON_SKULL.defaultBlockState().setValue(net.minecraft.world.level.block.SkullBlock.ROTATION, p.dice.nextInt(16)));
        // embers between the pillars
        for (int side = -1; side <= 1; side += 2) for (int z = -4; z <= 4; z += 8) p.set(side * 13, 1, z, Blocks.CAMPFIRE);
        NorthHalls.glimmer(p, 0, 0, 16, 5, 9);
    }

    // ---- monsters and demigods

    private static void swamp(Plan p) {
        Plan.Paint mossy = p.bricks(MARBLE, 1.45), mud = p.mix(Blocks.MUD, Blocks.MUD, Blocks.PACKED_MUD, Blocks.MOSS_BLOCK), dry = p.mix(Blocks.PACKED_MUD, Blocks.PACKED_MUD, Blocks.MUD_BRICKS, Blocks.MOSSY_COBBLESTONE);   // no tree takes root in the arena
        p.clear(28, 1, 16);
        for (int x = -29; x <= 29; x++) for (int z = -29; z <= 29; z++) {
            double r = Math.hypot(x, z), n = (p.rough(x * 0.13, 0, z * 0.13) - 0.5) * 8;
            if (r > 29) continue;
            boolean land = r + n * 0.5 < 16.5 || r + n > 27 || Math.abs(x + Math.sin(z * 0.3) * 1.5) < 2.4 && z > 12 || p.noise(x * 0.23, 4, z * 0.23) > 0.8;
            for (int y = -3; y < 0; y++) p.set(x, y, z, mud.at(x, y, z));
            if (land) p.set(x, 0, z, r < 17 && p.rough(x * 0.18, 2, z * 0.18) > 0.52 ? mossy.at(x, 0, z) : r > 24 && p.noise(x * 0.3, 1, z * 0.3) > 0.4 ? Blocks.GRASS_BLOCK.defaultBlockState() : (r < 20 ? dry : mud).at(x, 0, z));
            else {
                p.set(x, 0, z, Blocks.WATER);
                if (r + n > 18 && r + n < 26) p.set(x, -1, z, Blocks.WATER);
                if (p.dice.nextInt(16) == 0) p.set(x, 1, z, Blocks.LILY_PAD);
            }
        }
        for (int i = 0; i < 9; i++) {   // what the water left of a temple
            double a = i * 0.7;
            int x = (int) Math.round(Math.cos(a) * 15), z = (int) Math.round(Math.sin(a) * 15), h = 2 + p.dice.nextInt(6);
            if (z > 12) continue;
            p.box(x, -2, z, x, 0, z, Plan.plain("mossy_marble_bricks"));
            p.broken(x, 1, z, h, MARBLE);
            if (h > 4) p.set(x, h, z, Plan.of("mossy_marble_bricks"));
        }
        for (int i = 0; i < 7; i++) {   // drowned trees
            double a = 0.35 + i * 0.88, r = 21 + p.dice.nextInt(4);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r), h = 6 + p.dice.nextInt(5);
            if (Math.abs(x) < 5 && z > 0) continue;
            Plan.Paint bark = Plan.plain(Blocks.MANGROVE_WOOD);
            p.line(x, -2, z, x + p.dice.nextInt(3) - 1, h, z + p.dice.nextInt(3) - 1, 0.4, bark);
            for (int b = 0; b < 4; b++) {
                double c = b * 1.6 + i, ex = x + Math.cos(c) * 4, ez = z + Math.sin(c) * 4;
                p.line(x, h - 1 - b, z, ex, h + 1 - b * 0.6, ez, 0, bark);
                if (b < 2) p.ball(ex, h + 1, ez, 2.2, 1.2, 0, 1, p.mix(leaves(Blocks.MANGROVE_LEAVES), leaves(Blocks.MANGROVE_LEAVES), Plan.AIR));
                p.line(x, 1, z, x + Math.cos(c) * 2.6, -2, z + Math.sin(c) * 2.6, 0, Plan.plain(Blocks.MANGROVE_ROOTS));
            }
        }
        // the spring of Amymone, where she sleeps
        p.box(-7, 0, -23, 7, 2, -17, mossy);
        p.box(-4, 3, -23, 4, 9, -19, mossy);
        p.box(-2, 1, -21, 2, 6, -16, (_, _, _) -> Plan.AIR);
        p.box(-2, 0, -21, 2, 0, -16, Plan.plain(Blocks.WATER));
        p.box(-1, 7, -21, 1, 7, -18, (_, _, _) -> Plan.AIR);
        p.box(-5, 10, -23, 5, 10, -18, Plan.plain("marble_frieze"));
        p.column(-4, 3, -18, 7, MARBLE);
        p.column(4, 3, -18, 7, MARBLE);
        p.brazier(-6, 3, -18, false);
        p.brazier(6, 3, -18, false);
        p.ruin(8, 0.4);
        p.chest(-3, 1, -16, S);
        p.set(-3, 0, -16, Plan.of("marble_bricks"));
        p.chest(3, 1, -16, S);
        p.set(3, 0, -16, Plan.of("marble_bricks"));
        p.store(9, 1, -6, 4);
        p.store(-10, 1, 3, 4);
        p.statue(11, 1, 5, Guardian.Kind.HOPLITE, 6);
        p.set(11, 0, 5, Plan.of("mossy_marble_bricks"));
        p.guard(Guardian.Kind.SATYR, 0, 1, 20);
        p.guard(Guardian.Kind.SATYR, 2, 1, 22);
        p.guard(Guardian.Kind.HARPY, -3, 5, 18);
        p.guard(Guardian.Kind.HARPY, 3, 5, 16);
    }

    /** a ship with one sail; its keel runs from north to south */
    private static void ship(Plan p, int cx, int y, int cz, int half, DyeColor stripe, boolean wreck) {
        Plan.Paint oak = Plan.plain(Blocks.DARK_OAK_PLANKS);
        for (int i = -half; i <= half; i++) {
            double t = i / (double) half, wide = 3.2 * Math.sqrt(Math.max(0, 1 - t * t * 0.92));
            int rise = Math.abs(t) > 0.72 ? (int) ((Math.abs(t) - 0.72) * 12) : 0;
            for (int x = -4; x <= 4; x++) {
                if (Math.abs(x) > wide + 0.3) continue;
                boolean edge = Math.abs(x) > wide - 0.8;
                p.set(cx + x, y + rise, cz + i, Blocks.DARK_OAK_PLANKS);
                if (edge) p.box(cx + x, y + rise, cz + i, cx + x, y + rise + 2, cz + i, i % 3 == 0 ? Plan.plain("celestial_bronze_block") : oak);
                else p.box(cx + x, y + rise + 1, cz + i, cx + x, y + rise + 2, cz + i, (_, _, _) -> Plan.AIR);
            }
            if (i % 3 == 0 && Math.abs(t) < 0.7) for (int side = -1; side <= 1; side += 2) p.line(cx + side * 4, y + 1, cz + i, cx + side * 7, y - 1, cz + i, 0, Plan.plain(Blocks.DARK_OAK_FENCE));
        }
        p.line(cx, y + 3, cz - half, cx, y + 7, cz - half - 2, 0.3, oak);
        p.line(cx, y + 3, cz + half, cx, y + 5, cz + half + 2, 0, Plan.plain("celestial_bronze_block"));
        p.box(cx, y + 1, cz, cx, y + (wreck ? 6 : 12), cz, Plan.plain(Blocks.DARK_OAK_LOG));
        if (!wreck) {
            p.box(cx - 5, y + 11, cz, cx + 5, y + 11, cz, (_, _, _) -> log(Blocks.DARK_OAK_LOG, Direction.Axis.X));
            p.box(cx - 4, y + 5, cz + 1, cx + 4, y + 10, cz + 1, (_, h, _) -> wool(h % 3 == 0 ? stripe : DyeColor.WHITE));
        }
    }

    private static void strait(Plan p) {
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) {
            double r = Math.hypot(x, z), n = (p.rough(x * 0.15, 0, z * 0.15) - 0.5);
            double shelf = 17.5 + n * 7 - r;
            for (int y = -8; y <= 0; y++) if (shelf + -y * 0.7 > 0) p.set(x, y, z, y == 0 && r < 15 && p.rough(x * 0.2, 1, z * 0.2) < 0.6 ? p.bricks(MARBLE, 1.3).at(x, y, z) : (p.noise(x * 0.3, y * 0.3, z * 0.3) > 0.6 ? Blocks.ANDESITE : y == 0 && n > 0.1 ? Blocks.PRISMARINE : Blocks.STONE).defaultBlockState());
            for (int side = -1; side <= 1; side += 2) {   // the two rocks of the strait
                double cx = side * 22, cz = side * -4, tall = side < 0 ? 30 : 19, d = Math.hypot(x - cx, z - cz) + (p.rough(x * 0.2, side, z * 0.2) - 0.5) * 4;
                for (int y = -8; y <= tall; y++) {
                    double size = 9.5 * Math.pow(1 - Math.max(0, y) / (tall + 3), 0.75) + (y < 0 ? 1 : 0) + (p.rough(x * 0.24, y * 0.2, z * 0.24) - 0.5) * 3;
                    if (d < size) p.set(x, y, z, (p.rough(x * 0.2, y * 0.35, z * 0.2) > 0.56 ? Blocks.ANDESITE : p.rough(x * 0.2, y * 0.35, z * 0.2) < 0.38 ? Blocks.TUFF : Blocks.STONE).defaultBlockState());
                }
            }
        }
        // the cave of Scylla in the high rock, with what is left of her guests
        p.ball(-18, 4, 4, 5, 4, 0, 1, (_, _, _) -> Plan.AIR);
        p.box(-20, 0, 1, -15, 0, 7, Plan.plain(Blocks.BONE_BLOCK));
        // its mouth is always open, towards the island
        p.box(-16, 1, 2, -10, 3, 5, (_, _, _) -> Plan.AIR);
        p.box(-14, 0, 2, -10, 0, 5, p.mix(Blocks.TUFF, Blocks.ANDESITE, Blocks.STONE));
        p.chest(-20, 1, 4, E);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.4;
            int x = (int) Math.round(Math.cos(a) * 13), z = (int) Math.round(Math.sin(a) * 13);
            p.set(x, 0, z, Plan.of("polished_marble"));
            if (i % 2 == 0) p.column(x, 1, z, 7, MARBLE);
            else p.broken(x, 1, z, 2 + p.dice.nextInt(4), MARBLE);
            if (i % 2 == 0) p.brazier(x, 8, z, false);
        }
        p.drum(0, 0, 0, 4, 0, 0, Plan.plain("marble_mosaic"));
        // a lamp on the low rock and a wreck between both
        p.box(20, 16, 2, 24, 19, 6, p.bricks(MARBLE, 1));
        p.column(20, 20, 2, 4, MARBLE);
        p.column(24, 20, 2, 4, MARBLE);
        p.column(20, 20, 6, 4, MARBLE);
        p.column(24, 20, 6, 4, MARBLE);
        p.box(20, 24, 2, 24, 24, 6, Plan.plain("bronze_plates"));
        p.brazier(22, 20, 4, false);
        ship(p, 6, 0, 22, 8, DyeColor.RED, true);
        // it broke open on the island, and a plank leads in
        p.line(1, 0, 12, 3, 0, 21, 0.6, Plan.plain(Blocks.DARK_OAK_PLANKS));
        p.box(1, 1, 19, 4, 3, 21, (_, _, _) -> Plan.AIR);
        p.chest(6, 1, 24, N);
        p.chest(0, 1, -12, S);
        p.store(-6, 1, -10, 4);
        p.store(7, 1, 7, 4);
        p.set(5, 0, 7, Plan.of("mossy_marble_bricks"));
        for (int i = 0; i < 4; i++) p.guard(Guardian.Kind.HARPY, i * 5 - 7, 6, 10);
        p.statue(-9, 1, 6, Guardian.Kind.HOPLITE, 8);
    }

    private static void troy(Plan p) {
        Plan.Paint wall = p.mix(Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.SANDSTONE, Plan.of("marble_bricks").getBlock());
        p.clear(31, 1, 6);
        p.drum(0, 4, 0, 23, 0, 0, (x, _, z) -> {
            double n = p.rough(x * 0.17, 0, z * 0.17);
            return n > 0.58 ? Blocks.GRAVEL.defaultBlockState() : n < 0.42 ? Blocks.PACKED_MUD.defaultBlockState() : n < 0.47 ? Blocks.GRAVEL.defaultBlockState() : Math.hypot(x, z - 4) > 18 ? null : Blocks.DIRT_PATH.defaultBlockState();
        });
        // the wall, a little curved, thicker below
        for (int x = -31; x <= 31; x++) {
            int back = -20 - (int) (x * x / 130.0);
            p.box(x, 0, back - 3, x, 10, back, wall);
            p.box(x, 0, back + 1, x, 3, back + 1, wall);
            p.set(x, 4, back + 1, Blocks.SANDSTONE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, N));
            p.set(x, 8, back, Plan.of("painted_frieze"));
            if (Math.floorMod(x, 3) != 0) p.box(x, 11, back, x, 12, back, wall);
        }
        for (int side = -1; side <= 1; side += 2) {
            p.drum(side * 11, -21, 0, 4.6, 0, 16, wall);
            p.drum(side * 11, -21, 0, 5.4, 17, 17, Plan.plain("painted_frieze"));
            p.drum(side * 11, -21, 4, 5.4, 18, 19, (x, _, z) -> (x + z & 2) == 0 ? wall.at(x, 0, z) : Plan.AIR);
            p.brazier(side * 11, 18, -21, false);
            p.box(side * 11 - 1, 7, -16, side * 11 + 1, 14, -16, (x, y, _) -> wool(y == 7 || Math.abs(x) == 11 ? DyeColor.ORANGE : DyeColor.RED));
            p.drum(side * 27, -25, 0, 4, 0, 14, wall);
            p.drum(side * 27, -25, 3, 4.6, 15, 16, (x, _, z) -> (x + z & 2) == 0 ? wall.at(x, 0, z) : Plan.AIR);
        }
        // the Scaean gate
        p.box(-7, 0, -24, 7, 14, -18, wall);
        p.box(-3, 1, -24, 3, 8, -18, (_, _, _) -> Plan.AIR);
        p.box(-3, 1, -22, 3, 8, -22, (x, y, _) -> x == 0 || y == 4 ? Plan.of("celestial_bronze_block") : Blocks.DARK_OAK_PLANKS.defaultBlockState());
        p.box(-7, 11, -17, 7, 11, -17, Plan.plain("bronze_frieze"));
        p.box(-7, 14, -24, 7, 14, -18, Plan.plain("marble_frieze"));
        for (int x = -7; x <= 7; x += 2) p.box(x, 15, -18, x, 16, -18, wall);
        p.column(-5, 1, -17, 10, MARBLE);
        p.column(5, 1, -17, 10, MARBLE);
        p.box(-5, 0, -17, 5, 0, -17, Plan.plain("polished_marble"));
        horse(p, 17, 1, 8);
        for (int i = 0; i < 3; i++) {   // the camp of the Achaeans
            int x = -20 + i * 3, z = 6 + i * 7;
            for (int q = 0; q < 4; q++) for (int side = -1; side <= 1; side += 2) p.box(x + side * (4 - q), 1 + q, z - 3, x + side * (4 - q), 1 + q, z + 3, Plan.plain(Blocks.WOOL.pick(i == 1 ? DyeColor.RED : DyeColor.WHITE)));
            p.box(x, 5, z - 3, x, 5, z + 3, (_, _, _) -> log(Blocks.OAK_LOG, Direction.Axis.Z));
            p.box(x - 3, 1, z - 3, x + 3, 3, z - 3, (a, y, _) -> Math.abs(a - x) <= 4 - y ? wool(DyeColor.BROWN) : p.get(a, y, z - 3));
            p.brazier(x + 6, 1, z, false);
            if (i < 2) p.chest(x, 1, z - 1, S);
            p.store(x, 1, z + 1, 2);
        }
        for (int i = 0; i < 6; i++) p.guard(Guardian.Kind.HOPLITE, i * 4 - 10, 1, 20 + i % 2 * 2);
        for (int i = 0; i < 9; i++) {   // spears that nobody has taken back
            int x = p.dice.nextInt(30) - 15, z = p.dice.nextInt(26) - 11;
            if (!p.solid(x, 1, z)) p.box(x, 1, z, x, 2, z, Plan.plain(Blocks.OAK_FENCE));
        }
        p.chest(17, 8, 9, S);
    }

    /** the gift of the Greeks, with a place inside */
    private static void horse(Plan p, int x, int y, int z) {
        Plan.Paint wood = p.mix(Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS), beam = Plan.plain(Blocks.STRIPPED_DARK_OAK_WOOD);
        p.box(x - 4, y, z - 6, x + 4, y, z + 7, beam);
        for (int a = -1; a <= 1; a += 2) for (int b : new int[]{-5, 6}) {
            p.box(x + a * 5, y - 1, z + b - 1, x + a * 5, y + 1, z + b + 1, beam);
            p.set(x + a * 5, y, z + b, Plan.of("celestial_bronze_block"));
            p.box(x + a * 2, y + 1, z + b - (b > 0 ? 1 : 0), x + a * 3, y + 5, z + b, wood);
        }
        p.ball(x, y + 8, z + 0.5, 4, 3.6, 0, y, wood);
        p.box(x - 3, y + 6, z - 5, x + 3, y + 10, z + 6, wood);
        p.box(x - 2, y + 7, z - 4, x + 2, y + 9, z + 5, (_, _, _) -> Plan.AIR);
        p.box(x - 1, y + 6, z + 3, x + 1, y + 6, z + 4, (_, _, _) -> Plan.AIR);   // the hatch
        for (int i = 0; i < 6; i++) p.set(x + 1, y + 1 + i, z + 3, Blocks.LADDER.defaultBlockState());
        p.box(x + 1, y + 1, z + 2, x + 1, y + 6, z + 2, beam);
        for (int i = 0; i < 6; i++) p.box(x - 2 + i / 3, y + 9 + i, z - 5 - i / 2, x + 2 - i / 3, y + 10 + i, z - 3 - i / 2, wood);
        p.box(x - 1, y + 14, z - 11, x + 1, y + 16, z - 6, wood);
        p.box(x - 1, y + 13, z - 11, x + 1, y + 13, z - 9, beam);
        p.set(x - 1, y + 17, z - 6, Blocks.DARK_OAK_FENCE);
        p.set(x + 1, y + 17, z - 6, Blocks.DARK_OAK_FENCE);
        p.set(x - 1, y + 15, z - 9, Plan.of("celestial_bronze_block"));
        p.set(x + 1, y + 15, z - 9, Plan.of("celestial_bronze_block"));
        for (int i = 0; i < 8; i++) p.box(x, y + 10 + i, z - 1 - i / 2, x, y + 11 + i, z - 1 - i / 2, Plan.plain(Blocks.HAY_BLOCK));
        p.line(x, y + 10, z + 7, x, y + 3, z + 9, 0.3, Plan.plain(Blocks.HAY_BLOCK));
    }

    // ---- gods and titans

    private static void amphitheatre(Plan p) {
        Plan.Paint bricks = p.bricks(MARBLE, 0.8);
        p.clear(37, 1, 22);
        for (int x = -38; x <= 38; x++) for (int z = -38; z <= 38; z++) {
            double r = Math.hypot(x, z);
            if (r > 36.4) continue;
            if (r < 19.4) p.set(x, 0, z, p.rough(x * 0.2, 0, z * 0.2) > 0.62 ? Blocks.RED_SAND : p.rough(x * 0.2, 0, z * 0.2) < 0.3 ? Blocks.PACKED_MUD : Blocks.SAND);
            else {
                int row = (int) ((r - 19.4) / 1.5), top = r < 21 ? 4 : r < 33 ? 4 + (int) ((r - 21) / 1.5) : 12;
                boolean aisle = Math.abs(Math.sin(Math.atan2(z, x) * 4)) < 0.09;
                for (int y = 0; y <= top; y++) p.set(x, y, z, y == top && r >= 21 && r < 33 ? Plan.of(aisle ? "polished_marble" : row % 4 == 3 ? "marble_mosaic" : "polished_marble") : bricks.at(x, y, z));
                if (r >= 21 && r < 33 && !aisle && (r - 21) % 1.5 > 0.75) p.set(x, top + 1, z, Plan.half("marble_brick", false));
                if (r < 20.4) p.set(x, 3, z, Plan.of("painted_frieze"));
                if (r >= 19.4 && r < 20.4) p.set(x, 5, z, Plan.of("marble_brick_wall"));
            }
        }
        for (int i = 0; i < 40; i++) {   // arches around the top and at the feet of the wall
            double a = i * Math.PI / 20;
            int x = (int) Math.round(Math.cos(a) * 34.4), z = (int) Math.round(Math.sin(a) * 34.4);
            p.column(x, 13, z, 6, MARBLE);
            int fx = (int) Math.round(Math.cos(a) * 36.4), fz = (int) Math.round(Math.sin(a) * 36.4);
            p.box(fx, 0, fz, fx, 12, fz, Plan.plain("polished_marble"));
            if (i % 5 == 2) p.brazier(x, 21, z, false);
        }
        p.drum(0, 0, 33.4, 35.4, 19, 19, Plan.plain("polished_marble"));
        p.drum(0, 0, 33.4, 35.4, 20, 20, Plan.plain("marble_frieze"));
        p.ruin(14, 0.38);
        for (int side = -1; side <= 1; side += 2) {   // the two gates
            p.box(-3, 1, side * 19, 3, 6, side * 38, (_, _, _) -> Plan.AIR);
            p.box(-3, 0, side * 19, 3, 0, side * 37, Plan.plain("polished_marble"));
            for (int z = 20; z <= 36; z++) p.box(-4, 1, side * z, 4, 7, side * z, (x, y, q) -> Math.abs(x) == 4 || y == 7 ? bricks.at(x, y, q) : Plan.AIR);
            p.box(-3, 5, side * 19, 3, 6, side * 19, Plan.plain("bronze_grate"));
            for (int x : new int[]{-5, 5}) {
                p.box(x, 1, side * 19, x, 9, side * 19, Plan.plain("stygian_marble_bricks"));
                p.brazier(x, 10, side * 19, false);
                p.box(x > 0 ? 7 : -8, 5, side * 18, x > 0 ? 8 : -7, 10, side * 18, (_, y, _) -> y == 5 ? wool(DyeColor.YELLOW) : wool(DyeColor.RED));
            }
        }
        // the seat of the god of war
        p.box(18, 4, -5, 26, 9, 5, bricks);
        p.box(18, 10, -5, 26, 10, 5, Plan.plain("stygian_marble_tiles"));
        for (int z : new int[]{-5, 5}) for (int x : new int[]{18, 26}) p.column(x, 11, z, 6, STYGIAN);
        p.box(17, 17, -6, 27, 17, 6, Plan.plain("polished_stygian_marble"));
        p.box(17, 18, -6, 27, 18, 6, Plan.plain("bronze_frieze"));
        p.box(24, 11, -1, 25, 11, 1, Plan.plain(Blocks.WOOL.pick(DyeColor.RED)));
        p.box(26, 11, -1, 26, 14, 1, Plan.plain("celestial_bronze_block"));
        p.box(18, 5, -3, 18, 9, 3, (_, y, z) -> wool(z == 0 || y == 5 ? DyeColor.YELLOW : DyeColor.RED));
        p.chest(24, 11, -4, W);
        p.chest(24, 11, 4, W);
        // stairs from the sand to the rows, and from the rows behind it to the throne
        for (int i = 0; i < 4; i++) {
            p.box(-16 - i, 1, -1, -16 - i, 1 + i, 1, bricks);
            for (int z = -1; z <= 1; z++) p.set(-16 - i, 1 + i, z, Plan.stairs("marble_brick", W));
            p.box(-16 - i, 2 + i, -1, -16 - i, 5 + i, 1, (_, _, _) -> Plan.AIR);
        }
        p.box(-21, 5, -1, -20, 8, 1, (_, _, _) -> Plan.AIR);
        p.box(-21, 4, -1, -20, 4, 1, Plan.plain("polished_marble"));
        for (int side = -1; side <= 1; side += 2) p.box(27, 9, side * 2, 27, 9, side * 4, Plan.plain("polished_marble"));
        p.store(20, 11, 2, 4);
        for (int i = 0; i < 7; i++) {   // the ones who lost
            double a = i * 0.93 + 0.4;
            int x = (int) (Math.cos(a) * 15), z = (int) (Math.sin(a) * 15);
            if (i % 2 == 0) p.box(x, 1, z, x, 2, z, Plan.plain(Blocks.OAK_FENCE));
            else p.set(x, 1, z, Blocks.SKELETON_SKULL.defaultBlockState().setValue(net.minecraft.world.level.block.SkullBlock.ROTATION, i * 2));
        }
        p.chest(-15, 1, 0, E);
        for (int i = 0; i < 6; i++) p.guard(Guardian.Kind.HOPLITE, i % 2 * 4 - 2, 1, 23 + i * 2);
        p.guard(Guardian.Kind.SATYR, 0, 1, -26);
        p.guard(Guardian.Kind.SATYR, 1, 1, -29);
        p.guard(Guardian.Kind.HOPLITE, 21, 11, 0);
    }

    private static void sunken(Plan p) {
        Plan.Paint glass = Plan.plain(Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE)), rib = Plan.plain(Blocks.DARK_PRISMARINE);
        p.ball(0, 0, 0, 27, 20, 0, 1, (_, _, _) -> Plan.AIR);
        p.ball(0, 0, 0, 27, 20, 1.3, 0, (x, y, z) -> {
            double a = Math.atan2(z, x) / Math.PI * 8;
            return y < 3 || Math.abs(a - Math.round(a)) < 0.09 || y % 7 == 0 || Math.hypot(x, z) < 5 ? rib.at(x, y, z) : glass.at(x, y, z);
        });
        p.drum(0, 0, 0, 27.4, 0, 0, p.mix(Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS));
        p.drum(0, 0, 0, 27.4, -1, -1, rib);
        p.drum(0, 0, 0, 21, 0, 0, p.blend(Plan.plain("marble_tiles"), Plan.plain("mossy_marble_bricks"), 0.2, 0.34));
        p.drum(0, 0, 12, 13, 0, 0, Plan.plain("marble_frieze"));
        p.drum(0, 0, 0, 4, 0, 0, Plan.plain("marble_mosaic"));
        for (int i = 0; i < 12; i++) {
            double a = (i + 0.5) * Math.PI / 6;
            int x = (int) Math.round(Math.cos(a) * 19), z = (int) Math.round(Math.sin(a) * 19);
            p.pillar(x, 1, z, 10, MARBLE);
            p.set(x, 11, z, Blocks.SEA_LANTERN);
            double b = i * Math.PI / 6;   // basins between the pillars
            int bx = (int) Math.round(Math.cos(b) * 21), bz = (int) Math.round(Math.sin(b) * 21);
            if (i % 3 == 0) continue;
            p.drum(bx, bz, 0, 2, 0, 0, Plan.plain("polished_marble"));
            p.drum(bx, bz, 0, 1, 0, 0, Plan.plain(Blocks.WATER));
            p.set(bx, -1, bz, Blocks.SEA_LANTERN);
        }
        // the throne, on a shell
        p.box(-6, 1, -23, 6, 2, -17, Plan.plain("polished_marble"));
        p.steps(-6, -23, 6, -17, 1, "polished_marble");
        for (int i = -5; i <= 5; i++) p.line(i * 0.5, 3, -21, i * 1.7, 13 - Math.abs(i) * 0.9, -20 + Math.abs(i) * 0.4, 0.3, i % 2 == 0 ? Plan.plain("marble_bricks") : Plan.plain(Blocks.PRISMARINE_BRICKS));
        p.box(-1, 3, -20, 1, 3, -19, Plan.plain("celestial_bronze_block"));
        p.set(-2, 4, -19, Plan.of("celestial_bronze_block"));
        p.set(2, 4, -19, Plan.of("celestial_bronze_block"));
        p.box(-2, 3, -19, -2, 3, -20, Plan.plain("bronze_plates"));
        p.box(2, 3, -19, 2, 3, -20, Plan.plain("bronze_plates"));
        p.chest(-4, 3, -18, S);
        p.chest(4, 3, -18, S);
        p.store(-10, 1, -14, 4);
        p.store(10, 1, -14, 4);
        p.store(-15, 1, 8, 4);
        for (int side = -1; side <= 1; side += 2) {
            p.brazier(side * 5, 3, -21, true);
            for (int i = 0; i < 3; i++) p.box(side * (8 + i * 2), 1, 14 - i, side * (8 + i * 2), 1 + i, 14 - i, p.mix(Blocks.BRAIN_CORAL_BLOCK, Blocks.TUBE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK));
        }
        // the way in, with two doors that keep the sea out
        p.box(-3, 0, 23, 3, 6, 33, Plan.plain(Blocks.DARK_PRISMARINE));
        p.box(-2, 1, 24, 2, 5, 32, (_, _, _) -> Plan.AIR);
        p.box(-3, 1, 26, -3, 4, 30, glass);
        p.box(3, 1, 26, 3, 4, 30, glass);
        p.box(-1, 5, 27, 1, 5, 27, Plan.plain(Blocks.SEA_LANTERN));
        for (int z : new int[]{23, 33}) {
            p.box(-2, 1, z, 2, 5, z, Plan.plain(Blocks.PRISMARINE_BRICKS));
            for (int x = -1; x <= 0; x++) for (int y = 1; y <= 2; y++)
                p.set(x, y, z, Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, N).setValue(DoorBlock.HALF, y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER)
                        .setValue(DoorBlock.HINGE, x == -1 ? net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT : net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT));
        }
        p.box(-1, 1, 20, 1, 3, 22, (_, _, _) -> Plan.AIR);
        p.column(-3, 1, 34, 6, MARBLE);
        p.column(3, 1, 34, 6, MARBLE);
        p.set(-3, 7, 34, Blocks.SEA_LANTERN);
        p.set(3, 7, 34, Blocks.SEA_LANTERN);
        // no mud before the outer door
        p.box(-2, 1, 34, 2, 5, 35, Plan.plain(Blocks.WATER));
        p.box(-2, 0, 34, 2, 0, 35, Plan.plain(Blocks.DARK_PRISMARINE));
        p.statue(-14, 1, -3, Guardian.Kind.HOPLITE, 12);
        p.statue(14, 1, -3, Guardian.Kind.HOPLITE, 4);
        for (int i = 0; i < 5; i++) p.guard(i % 2 == 0 ? Guardian.Kind.HOPLITE : Guardian.Kind.AUTOMATON, i * 3 - 6, 1, 14 + i % 2);
        // the light of the sea comes up through the ring on the floor
        for (int i = 0; i < 8; i++) p.set((int) Math.round(Math.cos(i * Math.PI / 4) * 12.4), 0, (int) Math.round(Math.sin(i * Math.PI / 4) * 12.4), Blocks.SEA_LANTERN);
        NorthHalls.glimmer(p, 0, 0, 20, 6, 10);
    }

    private static void palace(Plan p) {
        vault(p, 32, 25);
        Plan.Paint bricks = p.bricks(STYGIAN, 0.45), tiles = Plan.plain("stygian_marble_tiles");
        p.box(-20, 1, -26, 20, 22, 26, (_, _, _) -> Plan.AIR);
        p.drum(0, 0, 0, 31, 0, 0, p.mix(Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.SOUL_SOIL));
        p.box(-20, 0, -26, 20, 0, 24, tiles);
        p.box(-3, 0, -18, 3, 0, 26, Plan.plain("polished_stygian_marble"));
        for (int z = -16; z <= 24; z += 4) p.set(0, 0, z, Plan.of("stygian_marble_frieze"));
        p.steps(-20, -26, 20, 24, 0, "polished_stygian_marble");
        p.walls(-20, 1, -26, 20, 17, 24, bricks);
        p.walls(-20, 8, -26, 20, 8, 24, Plan.plain("stygian_marble_frieze"));
        p.walls(-20, 17, -26, 20, 17, 24, Plan.plain("stygian_marble_frieze"));
        for (int z = -22; z <= 20; z += 6) for (int side = -1; side <= 1; side += 2) {
            p.pillar(side * 14, 1, z, 17, STYGIAN);
            p.box(side * 20, 10, z + 2, side * 20, 15, z + 3, Plan.plain(Blocks.STAINED_GLASS.pick(DyeColor.CYAN)));
            p.column(side * 21, 1, z + 5, 16, STYGIAN);
            p.set(side * 14 - side * 2, 6, z, Blocks.SOUL_LANTERN);
            p.set(side * 14 - side * 2, 5, z, Plan.half("polished_stygian_marble", true));
        }
        p.box(-20, 18, -26, 20, 18, 24, (x, _, z) -> Math.abs(x) < 6 && Math.abs(z) < 15 ? (Math.floorMod(x, 3) == 0 || Math.floorMod(z, 5) == 0 ? Plan.of("bronze_grate") : Plan.AIR) : Math.abs(x) == 14 || Math.floorMod(z + 22, 6) == 0 ? Plan.of("polished_stygian_marble") : Plan.of("stygian_marble_tiles"));
        // the front
        p.box(-9, 1, 24, 9, 14, 24, (x, _, _) -> Math.abs(x) % 6 == 3 ? null : Plan.AIR);
        for (int x : new int[]{-9, -3, 3, 9}) p.pillar(x, 1, 24, 15, STYGIAN);
        p.box(-20, 18, 23, 20, 19, 26, Plan.plain("polished_stygian_marble"));
        for (int i = 0; i <= 5; i++) p.box(-20 + i * 4, 20 + i, 23, 20 - i * 4, 20 + i, 25, i == 0 ? Plan.plain("stygian_marble_frieze") : bricks);
        p.ball(0, 21, 26, 1.6, 1.6, 0, 0, Plan.plain("celestial_bronze_block"));
        // the throne of who is never named
        p.box(-9, 1, -25, 9, 1, -17, Plan.plain("polished_stygian_marble"));
        p.steps(-9, -25, 9, -17, 1, "polished_stygian_marble");
        p.box(-6, 2, -25, 6, 2, -20, Plan.plain("polished_stygian_marble"));
        p.steps(-6, -25, 6, -20, 2, "polished_stygian_marble");
        p.box(-2, 3, -24, 2, 11, -24, (x, y, _) -> y > 9 - Math.abs(x) * 2 && y < 12 - Math.abs(x) ? Plan.of("celestial_bronze_block") : y >= 12 - Math.abs(x) ? Plan.AIR : Plan.of("stygian_marble_bricks"));
        p.box(-1, 3, -23, 1, 3, -22, Plan.plain(Blocks.WOOL.pick(DyeColor.PURPLE)));
        for (int side = -1; side <= 1; side += 2) {
            p.box(side * 2, 3, -23, side * 2, 4, -22, Plan.plain("bronze_plates"));
            p.set(side * 2, 5, -22, Blocks.SKELETON_SKULL.defaultBlockState());
            p.brazier(side * 5, 3, -21, true);
            p.brazier(side * 8, 2, -18, true);
            for (int z = -14; z <= 14; z += 14) p.brazier(side * 10, 1, z, true);
            p.box(side * 6, 3, -25, side * 7, 14, -25, (_, y, _) -> wool(y % 5 == 0 ? DyeColor.CYAN : DyeColor.PURPLE));
            p.box(side * 16, 1, 6, side * 18, 2, 12, bricks);   // where the ones who did well sleep
            p.box(side * 16, 3, 6, side * 18, 3, 12, (_, _, _) -> Plan.half("polished_stygian_marble", false));
        }
        p.chest(-4, 3, -23, S);
        p.chest(4, 3, -23, S);
        p.chest(17, 1, -10, W);
        p.store(-17, 1, -8, 5);
        p.store(16, 1, 0, 4);
        for (int i = 0; i < 6; i++) p.guard(Guardian.Kind.SHADE, i * 3 - 8, 2, 16 + i % 3);
        p.guard(Guardian.Kind.HOPLITE, -6, 1, 21);
        p.guard(Guardian.Kind.HOPLITE, 6, 1, 21);
        // four lamps of souls hang over the aisle
        for (int x = -3; x <= 3; x += 6) for (int z = -5; z <= 10; z += 15) {
            for (int y = 17; y > 9; y--) p.set(x, y, z, Blocks.IRON_CHAIN);
            p.set(x, 9, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
        NorthHalls.glimmer(p, 0, 0, 24, 6, 9);
    }

    private static void olympus(Plan p) {
        Plan.Paint cloud = Plan.plain(Blocks.STAINED_GLASS.pick(DyeColor.WHITE));
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) {   // the island
            double r = Math.hypot(x, z) + (p.rough(x * 0.12, 0, z * 0.12) - 0.5) * 7;
            if (r > 31) continue;
            double deep = 19 * Math.pow(1 - Math.pow(r / 31, 1.6), 0.8) + p.rough(x * 0.22, 3, z * 0.22) * 9 * (1 - r / 33);
            for (int y = 0; y >= -deep; y--) p.set(x, y, z, y == 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : y > -3 ? Blocks.DIRT.defaultBlockState() : (p.rough(x * 0.2, y * 0.3, z * 0.2) > 0.6 ? Plan.of("marble") : p.rough(x * 0.2, y * 0.3, z * 0.2) < 0.4 ? Blocks.CALCITE.defaultBlockState() : Blocks.STONE.defaultBlockState()));
        }
        p.drum(0, 0, 0, 21, 0, 0, Plan.plain("marble_tiles"));
        p.drum(0, 0, 17.4, 18.4, 0, 0, Plan.plain("marble_frieze"));
        for (int i = 0; i < 12; i++) {   // a sun as big as the square
            double a = i * Math.PI / 6;
            p.line(Math.cos(a) * 5, 0, Math.sin(a) * 5, Math.cos(a) * (i % 2 == 0 ? 15 : 11), 0, Math.sin(a) * (i % 2 == 0 ? 15 : 11), 0.4, Plan.plain("celestial_bronze_block"));
        }
        p.drum(0, 0, 0, 5, 0, 0, Plan.plain("marble_mosaic"));
        for (int i = 0; i < 16; i++) {
            double a = (i + 0.5) * Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * 20.4), z = (int) Math.round(Math.sin(a) * 20.4);
            if (z < -13 && Math.abs(x) < 13) continue;
            p.set(x, 0, z, Plan.of("polished_marble"));
            p.column(x, 1, z, 8, MARBLE);
            if (i % 2 == 0) p.brazier(x, 11, z, false);
        }
        for (int x = -23; x <= 23; x++) for (int z = -14; z <= 23; z++) {
            double r = Math.hypot(x, z), a = Math.atan2(z, x);
            if (r > 19.3 && r < 21.6 && Math.abs(Math.sin(a * 4)) > 0.25) {
                p.set(x, 9, z, Plan.of("polished_marble"));
                p.set(x, 10, z, Plan.of("painted_frieze"));
                if (r > 20 && r < 21) p.set(x, 0, z, Plan.of("polished_marble"));
            }
        }
        for (int i = 0; i < 16; i += 2) {
            double a = (i + 0.5) * Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * 20.4), z = (int) Math.round(Math.sin(a) * 20.4);
            if (!(z < -13 && Math.abs(x) < 13)) p.brazier(x, 11, z, false);
        }
        // the house of Zeus
        p.temple(-10, -29, 10, -17, 0, 10, 4, MARBLE, true);
        p.box(-7, 3, -27, 7, 12, -27, p.bricks(MARBLE, 0.2));
        p.box(-3, 3, -26, 3, 3, -23, Plan.plain("polished_marble"));
        p.steps(-3, -26, 3, -23, 3, "polished_marble");
        p.box(-2, 4, -26, 2, 9, -26, (x, y, _) -> y > 9 - Math.abs(x) ? Plan.AIR : Plan.of("celestial_bronze_block"));
        p.box(-1, 4, -25, 1, 4, -24, Plan.plain(Blocks.WOOL.pick(DyeColor.WHITE)));
        p.box(-2, 4, -25, -2, 5, -24, Plan.plain("celestial_bronze_block"));
        p.box(2, 4, -25, 2, 5, -24, Plan.plain("celestial_bronze_block"));
        p.chest(-5, 3, -25, S);
        p.chest(5, 3, -25, S);
        p.chest(0, 3, -21, S);
        p.store(-8, 3, -25, 4);
        p.store(7, 3, -23, 4);
        p.brazier(-6, 3, -19, false);
        p.brazier(6, 3, -19, false);
        for (int i = 0; i < 7; i++) {   // olive trees
            double a = i * 0.78 - 0.9 + (i > 2 ? 0.8 : 0);
            int x = (int) (Math.cos(a) * 26), z = (int) (Math.sin(a) * 26);
            if (!p.solid(x, 0, z)) continue;
            p.line(x, 1, z, x + 1, 4, z, 0.3, Plan.plain(Blocks.STRIPPED_OAK_WOOD));
            p.ball(x + 1, 6, z, 3, 2, 0, 4, p.mix(leaves(Blocks.AZALEA_LEAVES), leaves(Blocks.AZALEA_LEAVES), leaves(Blocks.FLOWERING_AZALEA_LEAVES), leaves(Blocks.BIRCH_LEAVES)));
        }
        for (int side = -1; side <= 1; side += 2) {   // springs that fall over the edge
            p.drum(side * 26, -6, 0, 3, 0, 1, Plan.plain("polished_marble"));
            p.drum(side * 26, -6, 0, 2, 1, 1, Plan.plain(Blocks.WATER));
            p.box(side * 29, 1, -6, side * 33, 1, -6, Plan.plain(Blocks.WATER));
            p.box(side * 29, 0, -7, side * 32, 0, -5, Plan.plain("polished_marble"));
            p.box(side * 29, 1, -7, side * 32, 1, -7, Plan.plain("marble_brick_wall"));
            p.box(side * 29, 1, -5, side * 32, 1, -5, Plan.plain("marble_brick_wall"));
            p.box(side * 33, -24, -6, side * 33, 1, -6, Plan.plain(Blocks.WATER));
        }
        for (int i = 0; i < 13; i++) {
            double a = i * 0.51, r = 27 + p.dice.nextInt(8), y = -5 - p.dice.nextInt(12);
            for (int q = 0; q < 4; q++) p.ball(Math.cos(a) * r + q * 2 - 3, y + q % 2, Math.sin(a) * r + (q & 1) * 2, 3 - q * 0.3, 1.7, 0, -84, (x, h, z) -> p.solid(x, h, z) ? p.get(x, h, z) : cloud.at(x, h, z));
        }
        // the stairs of the mortals: they turn around the mountain up to its door
        for (int i = 0; i < 84 * 4; i++) {
            double a = Math.PI / 2 + i * 0.0145, r = 37;
            int y = -i / 4;
            for (double w = -1.7; w <= 1.7; w += 0.5) {
                int x = (int) Math.round(Math.cos(a) * (r + w)), z = (int) Math.round(Math.sin(a) * (r + w));
                BlockState step = i % 4 < 2 ? Plan.of("marble_brick_slab").setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.DOUBLE) : Plan.half("marble_brick", false);
                boolean mist = p.get(x, y, z) == cloud.at(x, y, z) || p.get(x, y + 1, z) == cloud.at(x, y + 1, z);
                if (mist || !p.solid(x, y, z) && !p.solid(x, y + 1, z)) p.set(x, y, z, step);
                // the clouds make way for who climbs
                for (int q = 1; q <= 3; q++) if (p.get(x, y + q, z) == cloud.at(x, y + q, z)) p.set(x, y + q, z, Plan.AIR);
            }
            if (i % 28 == 0) for (int side = -1; side <= 1; side += 2) {
                int x = (int) Math.round(Math.cos(a) * (r + side * 2.8)), z = (int) Math.round(Math.sin(a) * (r + side * 2.8));
                p.set(x, y, z, Plan.of("polished_marble"));
                p.brazier(x, y + 1, z, false);
            }
        }
        p.box(-2, 0, 21, 2, 0, 37, Plan.plain("polished_marble"));
        p.box(-3, 0, 30, -3, 1, 34, Plan.plain("marble_brick_wall"));
        p.box(3, 0, 30, 3, 1, 38, Plan.plain("marble_brick_wall"));
        // here the stairs arrive
        p.box(-6, 1, 35, -1, 3, 39, (_, _, _) -> Plan.AIR);
        for (int x : new int[]{-4, 4}) {
            p.box(x, -1, 25, x, 0, 25, Plan.plain("polished_marble"));
            p.column(x, 1, 25, 7, MARBLE);
        }
        p.box(-5, 8, 25, 5, 8, 25, Plan.plain("painted_frieze"));
        p.set(0, 9, 25, Plan.of("celestial_bronze_block"));
        for (int i = 0; i < 4; i++) p.guard(Guardian.Kind.HARPY, i * 6 - 9, 6, 22);
        p.guard(Guardian.Kind.AUTOMATON, -3, 1, 27);
        p.guard(Guardian.Kind.AUTOMATON, 3, 1, 27);
    }

    private static void tartarus(Plan p) {
        Plan.Paint tiles = Plan.plain("stygian_marble_tiles"), gold = Plan.plain("celestial_bronze_block");
        p.clear(30, 1, 23);
        for (int x = -32; x <= 32; x++) for (int z = -32; z <= 32; z++) {
            double r = Math.hypot(x, z) + (p.rough(x * 0.16, 0, z * 0.16) - 0.5) * 5;
            if (r > 30) continue;
            double deep = 13 * (1 - Math.pow(r / 30, 2)) + p.noise(x * 0.3, 0, z * 0.3) * 3;
            for (int y = 0; y >= -Math.min(14, deep); y--) p.set(x, y, z, (y < -1 && p.noise(x * 0.3, y * 0.3, z * 0.3) > 0.5 ? Blocks.OBSIDIAN : Blocks.END_STONE).defaultBlockState());
        }
        // the floor is a clock that stopped
        p.drum(0, 0, 0, 25, 0, 0, tiles);
        p.drum(0, 0, 23.4, 24.6, 0, 0, gold);
        p.drum(0, 0, 16.4, 17.2, 0, 0, Plan.plain("bronze_plates"));
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI / 30, from = i % 15 == 0 ? 18 : i % 5 == 0 ? 20 : 22;
            p.line(Math.cos(a) * from, 0, Math.sin(a) * from, Math.cos(a) * 23, 0, Math.sin(a) * 23, i % 5 == 0 ? 0.4 : 0, gold);
        }
        p.line(0, 0, 0, 9, 0, -7, 0.6, Plan.plain("polished_marble"));
        p.line(0, 0, 0, -4, 0, -15, 0.4, Plan.plain("polished_marble"));
        p.drum(0, 0, 0, 3, 0, 0, gold);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            int x = (int) Math.round(Math.cos(a) * 27), z = (int) Math.round(Math.sin(a) * 27), h = i % 3 == 0 ? 15 : 7 + p.dice.nextInt(6);
            if (i == 3 || i == 9) continue;
            p.box(x - 1, 0, z - 1, x + 1, 0, z + 1, Plan.plain("polished_stygian_marble"));
            p.pillar(x, 1, z, h, STYGIAN);
            p.brazier(x, h + 1, z, true);
        }
        for (int side = -1; side <= 1; side += 2) {   // gears that no longer turn
            int cx = side * 25, cy = 9, cz = -13;
            for (int a = -8; a <= 8; a++) for (int b = -8; b <= 8; b++) {
                double r = Math.hypot(a, b), t = Math.atan2(b, a) * 10 / Math.PI / 2;
                boolean tooth = r <= 8 && Math.abs(t - Math.floor(t) - 0.5) < 0.27;
                if (r > 6.6 && !tooth || r > 2 && r < 4.6 && Math.abs(a) > 0 && Math.abs(b) > 0 || r < 1) continue;
                p.set(cx + (int) (b * 0.55), cy + a, cz + side * b, Plan.of(r > 6.6 ? "celestial_bronze_block" : "bronze_plates"));
            }
        }
        // the hourglass, where he sits
        p.box(-5, 0, -30, 5, 1, -20, Plan.plain("polished_stygian_marble"));
        p.steps(-5, -30, 5, -20, 1, "polished_stygian_marble");
        for (int y = 2; y <= 20; y++) {
            double t = (y - 11) / 9.0, r = 0.9 + 4 * Math.pow(Math.abs(t), 1.3);
            p.drum(0, -25, 0, r, y, y, y < 6 || y > 11 && y < 14 ? Plan.plain(Blocks.SAND) : y == 11 || y == 10 ? Plan.plain(Blocks.SAND) : (_, _, _) -> Plan.AIR);
            p.drum(0, -25, r, r + 1, y, y, Plan.plain(Blocks.STAINED_GLASS.pick(DyeColor.YELLOW)));
        }
        p.drum(0, -25, 0, 6, 1, 1, gold);
        p.drum(0, -25, 0, 6, 21, 21, gold);
        p.drum(0, -25, 0, 4, 22, 22, Plan.plain("bronze_plates"));
        for (int i = 0; i < 4; i++) p.column((int) Math.round(Math.cos(i * Math.PI / 2 + 0.785) * 7), 2, -25 + (int) Math.round(Math.sin(i * Math.PI / 2 + 0.785) * 7), 19, STYGIAN);
        p.chest(-3, 2, -20, S);
        p.chest(3, 2, -20, S);
        p.chest(19, 1, 8, W);
        p.store(-18, 1, 8, 5);
        p.store(15, 1, -14, 4);
        p.box(-3, 0, 24, 3, 0, 31, Plan.plain("polished_stygian_marble"));
        for (int i = 0; i < 6; i++) p.guard(Guardian.Kind.SHADE, i * 3 - 8, 3, 20 + i % 2 * 2);
    }

    private static void etna(Plan p) {
        for (int x = -44; x <= 44; x++) for (int z = -44; z <= 44; z++) {
            double r = Math.hypot(x, z) + (p.rough(x * 0.1, 0, z * 0.1) - 0.5) * 7, stream = Math.abs(p.rough(x * 0.09, 8, z * 0.09) - 0.5);
            double top = r < 21.5 ? 0 : r < 25 ? (r - 21.5) / 3.5 * 30 : 33 * Math.pow(Math.max(0, 1 - (r - 25) / 18.5), 1.25);
            top += r < 21.5 ? 0 : (p.rough(x * 0.2, 2, z * 0.2) - 0.5) * 6 * Math.min(1, top / 6);
            if (Math.hypot(x, z) > 44) continue;
            for (int y = 1; y <= 36; y++) if (y <= top) p.set(x, y, z, r > 25 && stream < 0.018 && top - y < 1 ? Blocks.MAGMA_BLOCK.defaultBlockState() : burnt(p, x, y, z));
                else if (r < 26) p.set(x, y, z, Plan.AIR);
            if (r < 22) p.set(x, 0, z, cracked(p, x, z, 1.4));
            else if (top > 1) p.set(x, 0, z, burnt(p, x, 0, z));
        }
        // the way of those who climb down to him
        for (int z = 14; z <= 44; z++) {
            double bend = Math.sin(z * 0.2) * 2, wide = 4 + p.noise(z * 0.3, 0, 0);
            for (int x = -8; x <= 8; x++) for (int y = 1; y <= 9; y++) if (Math.abs(x - bend) + Math.max(0, y - 6) < wide) p.set(x, y, z, Plan.AIR);
            for (int x = -7; x <= 7; x++) if (Math.abs(x - bend) < wide + 1) p.set(x, 0, z, Math.abs(x - bend) < 1.6 ? p.bricks(STYGIAN, 0.8).at(x, 0, z) : cracked(p, x, z, 1));
            if (z % 7 == 0 && z > 21) p.set((int) (bend + wide), 1, z, Plan.of("greek_brazier"));
        }
        for (int i = 0; i < 5; i++) {   // fire that falls from the rim
            double a = -2.75 + i * 0.62;
            int x = (int) (Math.cos(a) * 21), z = (int) (Math.sin(a) * 21);
            p.drum(x, z, 0, 2.6, 0, 0, Plan.plain(Blocks.BLACKSTONE));
            p.drum(x, z, 0, 2.6, -1, -1, Plan.plain(Blocks.BLACKSTONE));
            p.drum(x, z, 0, 1.6, 0, 0, Plan.plain(Blocks.LAVA));
            for (int y = 1; y < 30; y++) {
                double out = 21 + y / 30.0 * 3.3;
                int lx = (int) Math.round(Math.cos(a) * out), lz = (int) Math.round(Math.sin(a) * out);
                p.set(lx, y, lz, Blocks.LAVA);
                if (!p.solid(lx, y - 1, lz)) p.set(lx, y - 1, lz, Blocks.LAVA);
            }
        }
        for (int i = 0; i < 6; i++) {   // rocks to hide behind, and the chains that Zeus put on him
            double a = 0.5 + i * Math.PI / 3;
            int x = (int) Math.round(Math.cos(a) * 13), z = (int) Math.round(Math.sin(a) * 13);
            p.ball(x, 1, z, 2.1, 4.5 + i % 3, 0, 1, (q, y, w) -> burnt(p, q, y, w));
            p.set(x, 1, z, Plan.of("celestial_bronze_block"));
            p.line(Math.cos(a) * 23, 17, Math.sin(a) * 23, Math.cos(a) * 17, 9, Math.sin(a) * 17, 0.2, Plan.plain("bronze_plates"));
        }
        p.box(-4, 1, -20, 4, 2, -17, p.bricks(STYGIAN, 0.8));
        p.chest(-2, 3, -18, S);
        p.chest(0, 3, -18, S);
        p.chest(2, 3, -18, S);
        p.brazier(-4, 3, -18, false);
        p.brazier(4, 3, -18, false);
        p.store(10, 1, -14, 5);
        p.store(-15, 1, 4, 4);
        for (int side = -1; side <= 1; side += 2) {
            p.box(side * 7, 0, 41, side * 8, 0, 42, Plan.plain("polished_stygian_marble"));
            p.pillar(side * 8, 1, 41, 10, STYGIAN);
            p.brazier(side * 8, 11, 41, false);
        }
        for (int i = 0; i < 5; i++) p.guard(Guardian.Kind.EMPUSA, i % 2 * 3 - 1, 1, 24 + i * 3);
        p.guard(Guardian.Kind.AUTOMATON, 0, 1, 39);
    }
}
