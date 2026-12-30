package dragondeep.world;

import com.mojang.serialization.Codec;
import dragondeep.Content;
import dragondeep.block.OrganCrystalBlock;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Locale;

/** What stands, lies and hangs in the Echo. Height 0 is the first air over the floor, or the first below the vault for what hangs; the front looks to the south. */
public enum Place implements StringRepresentable {
    TITAN_SKULL(24, 8, 28, 9, false) {
        @Override
        void draw(Sketch s) {
            Sketch.Paint bone = s.mix(bl(Content.TITAN_BONE), bl(Content.TITAN_BONE), Blocks.BONE_BLOCK), dust = Sketch.plain(bl(Content.TITAN_DUST));
            // the skull lies on its jaw and looks at whoever comes
            s.ball(0, 11, -3, 14, 12, 16, 2.2, bone);
            s.ball(0, 7, 9, 9, 7.5, 10, 2, bone);
            s.box(-7, 1, 8, 7, 6, 19, (x, y, z) -> Math.abs(x) < 7 && z < 19 ? Sketch.AIR : null == s.get(x, y, z) ? Sketch.AIR : s.get(x, y, z));
            for (int side : new int[]{-1, 1}) {
                s.ball(side * 6.5, 12, 11, 4.4, 4, 5, 0, (_, _, _) -> Sketch.AIR);
                s.line(side * 10, 17, 9, side * 2, 16, 14, 1.3, 1, st(Content.TITAN_BONE));
                // cheek bones, and a horn that goes far back
                s.line(side * 13, 9, 0, side * 8, 4, 13, 1.8, 1.2, st(Content.TITAN_BONE));
                double hx = side * 11, hy = 18, hz = -6;
                for (int i = 0; i < 7; i++) {
                    double nx = hx + side * (2.6 - i * 0.55), ny = hy + 1.9 - i * 0.75, nz = hz - 2.2;
                    s.line(hx, hy, hz, nx, ny, nz, 2.3 - i * 0.3, 2 - i * 0.28, st(Content.TITAN_BONE));
                    hx = nx;
                    hy = ny;
                    hz = nz;
                }
                // teeth above and below, some of them gone
                for (int i = 0; i < 6; i++) {
                    if (s.dice.nextInt(5) == 0) continue;
                    double z = 9 + i * 1.9, x = side * (7.2 - Math.max(0, i - 3) * 1.5);
                    s.line(x, 6, z, x, 3.4 - (i == 4 ? 1.6 : 0), z, 0.8, 0.2, st(Content.TITAN_BONE));
                    if (i % 2 == 0) s.line(x * 0.94, 0, z, x * 0.94, 2, z, 0.7, 0.2, st(Content.TITAN_BONE));
                }
                s.line(side * 9.5, 0, -2, side * 7.4, 0, 18, 1.4, 1.2, st(Content.TITAN_BONE));
            }
            s.line(-4, 0, 20, 4, 0, 20, 1.3, 1.3, st(Content.TITAN_BONE));
            s.ball(0, 9.5, 18, 1.8, 2.4, 2.4, 0, (_, _, _) -> Sketch.AIR);
            // dust has blown in, and something has made its nest there
            for (int x = -13; x <= 13; x++) for (int z = -18; z <= 18; z++) {
                double r = Math.hypot(x / 12.6, (z + 2) / 15.0);
                if (r > 1) continue;
                int h = (int) Math.round(2.4 * s.noise(x * 0.16, 1, z * 0.16) - 0.4 + (z < -6 ? 1.6 : 0));
                for (int y = -3; y < h; y++) s.put(x, y, z, dust.at(x, y, z));
                if (h > 0 && s.dice.nextInt(16) == 0) s.put(x, h, z, st(Content.LAMP_SPROUT));
            }
            s.box(-2, 1, -12, 2, 4, -10, dust);
            s.mark(0, 5, -11, "chest:titan_skull");
            s.mark(s.dice.nextInt(9) - 4, 6, -4, "shell");
            s.mark(4, 5, -3, "mob:bone_gnawer");
            s.mark(-4, 5, 0, "mob:bone_gnawer");
            for (int i = 0; i < 9; i++) s.mark((int) s.roll(-9, 9), 19, (int) s.roll(-12, 4), "vine");
        }
    },
    HANGING_HOUSE(13, 44, 12, 0, true) {
        @Override
        void draw(Sketch s) {
            Sketch.Paint wall = s.mix(bl(Content.ECHO_BRICKS), bl(Content.ECHO_BRICKS), bl(Content.POLISHED_ECHO_STONE), bl(Content.ECHO_STONE)), floor = s.mix(bl(Content.ECHO_TILES), bl(Content.ECHO_TILES), bl(Content.LAMP_PLANKS)), rock = s.mix(bl(Content.ECHO_STONE), bl(Content.ECHO_STONE), Blocks.SCULK);
            // the tooth of stone from which it hangs
            int stem = 8 + s.dice.nextInt(7);
            for (int y = 10; y >= -stem; y--) {
                double r = 5.6 + (y > -4 ? (y + 4) * 0.42 : 0) + s.noise(y * 0.3, 2, 5) * 1.6;
                s.drum(0, 0, 0, r, y, y, rock);
            }
            int rooms = 2 + s.dice.nextInt(3), y = -stem;
            int half = 6;
            for (int i = 0; i < rooms; i++) {
                int h = 6, top = y, low = y - h;
                boolean last = i == rooms - 1;
                s.box(-half, low, -half, half, top, half, (_, _, _) -> Sketch.AIR);
                s.walls(-half, low, -half, half, top - 1, half, wall);
                s.box(-half, top, -half, half, top, half, i == 0 ? wall : floor);
                s.box(-half, low, -half, half, low, half, floor);
                for (int side : new int[]{-1, 1}) for (int o : new int[]{-1, 1}) s.box(side * half, low - 1, o * half, side * half, top + (i == 0 ? 2 : 0), o * half, Sketch.plain(bl(Content.ECHO_PILLAR)));
                // windows with round heads
                Block glass = Blocks.STAINED_GLASS_PANE.pick(DyeColor.CYAN);
                for (int o : new int[]{-3, 0, 3}) for (int side : new int[]{-1, 1}) for (int q = 2; q <= 3 + (o == 0 ? 1 : 0); q++) {
                    if (o == 0 && q == 2) s.set(side * half, low + q, o, st(Content.EMBER_STAR));
                    else if (s.dice.nextInt(7) > 0) s.set(side * half, low + q, o, glass);
                    else s.set(side * half, low + q, o, Sketch.AIR);
                    s.set(o, low + q, -half, o != 0 && q == 3 ? st(Content.EMBER_STAR) : glass.defaultBlockState());
                }
                this.room(s, low + 1, half, i, last);
                // ladder of vines between the rooms: a hole in the corner
                if (!last) {
                    s.set(half - 1, low, -half + 1, Sketch.AIR);
                    for (int q = low + 5; q > low - 6; q--) s.set(half - 1, q, -half + 1, Content.LIGHT_VINE.get().defaultBlockState().setValue(dragondeep.block.VineBlock.TIP, q == low - 5));
                }
                y = low;
                half = Math.max(4, half - 1);
                if (!last) for (int a = -half - 1; a <= half + 1; a++) for (int side : new int[]{-1, 1}) {
                    s.put(side * (half + 1), y - 1, a, stair(side > 0 ? Direction.WEST : Direction.EAST, true));
                    s.put(a, y - 1, side * (half + 1), stair(side > 0 ? Direction.NORTH : Direction.SOUTH, true));
                }
                half = Math.max(5, half);
            }
            // a terrace round the lowest room, with its door, lanterns below it and a vine down to the ground
            int t = half + 3;
            for (int x = -t; x <= t; x++) for (int z = -t; z <= t; z++) {
                boolean rim = Math.abs(x) == t || Math.abs(z) == t;
                if (Math.abs(x) <= half - 1 && Math.abs(z) <= half - 1 || s.noise(x * 0.4, 9, z * 0.4) > 0.74) continue;
                s.set(x, y, z, rim ? st(Content.POLISHED_ECHO_STONE) : floor.at(x, y, z));
                if (rim && s.dice.nextInt(6) > 0) s.put(x, y + 1, z, st(Content.ECHO_WALL));
                if (!rim && Math.abs(x) > half && s.dice.nextInt(14) == 0) s.put(x, y + 1, z, Blocks.DECORATED_POT.defaultBlockState());
            }
            int door = half - 1 == 4 ? 5 : half;
            s.set(0, y + 1, door, Content.LAMP_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH));
            s.set(0, y + 2, door, Content.LAMP_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            for (int side : new int[]{-1, 1}) for (int o : new int[]{-1, 1}) {
                s.mark(side * t, y - 1, o * t, "lantern:" + (1 + s.dice.nextInt(5)));
                for (int q = y + 1; q <= -stem + 2; q++) s.put(side * t, q, o * t, Blocks.IRON_CHAIN.defaultBlockState());
            }
            s.set(0, y, t, st(Content.ECHO_PILLAR));
            s.set(0, y + 1, t, Sketch.AIR);
            s.mark(1, y - 1, t, "ladder");
            s.set(1, y, t, st(Content.LAMP_TRAPDOOR));
            s.set(1, y + 1, t, Sketch.AIR);
        }

        private void room(Sketch s, int y, int half, int i, boolean last) {
            int in = half - 1;
            s.set(0, y + 4, 0, st(Content.PALE_LANTERN).setValue(LanternBlock.HANGING, true));
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (s.dice.nextInt(5) > 0) s.put(x, y, z, st(Content.FELT_CARPET));
            if (i == 0) {
                // where somebody wrote
                s.set(-in, y, -in + 1, Blocks.LECTERN);
                for (int q = 0; q < 3; q++) s.box(-in + 2 + q, y, -in, -in + 2 + q, y + 1 + s.dice.nextInt(3), -in, Sketch.plain(Blocks.BOOKSHELF));
                s.mark(in - 1, y, in - 1, "chest:hanging_house");
                s.mark(-in, y, in, "shell");
            } else if (last) {
                s.set(-in, y, -in, Blocks.BARREL);
                s.set(-in + 1, y, -in, Blocks.CRAFTING_TABLE);
                s.set(-in, y, -in + 1, Blocks.CAULDRON);
                if (s.dice.nextInt(3) > 0) s.mark(0, y, -2, s.dice.nextInt(3) == 0 ? "mob:bell_golem" : "mob:chorister");
            } else {
                s.set(in, y, in, Blocks.BELL);
                s.set(-in, y, in, Blocks.DECORATED_POT);
                s.mark(-in, y, 0, "chest:hanging_house");
            }
        }
    },
    CRYSTAL_ORGAN(18, 8, 22, 8, false) {
        @Override
        void draw(Sketch s) {
            Sketch.Paint tiles = s.mix(bl(Content.ECHO_TILES), bl(Content.ECHO_TILES), bl(Content.POLISHED_ECHO_STONE)), sand = Sketch.plain(bl(Content.SINGING_SAND));
            s.drum(0, 0, 0, 16, 1, 14, (_, _, _) -> Sketch.AIR);
            s.drum(0, 0, 0, 16, -7, -1, s.mix(bl(Content.SINGING_SAND), bl(Content.ECHO_STONE)));
            // steps in rings around a stage
            for (int ring = 0; ring < 3; ring++) s.drum(0, 0, 10 + ring * 2, 12 + ring * 2, 0, ring, (x, y, z) -> z > 6 && Math.abs(x) < 3 ? (y == 0 ? tiles.at(x, y, z) : Sketch.AIR) : tiles.at(x, y, z));
            s.drum(0, 0, 0, 10, 0, 0, (x, y, z) -> Math.abs(Math.hypot(x, z) - 6) < 0.6 ? st(Content.CHISELED_ECHO) : tiles.at(x, y, z));
            s.set(0, 1, 2, st(Content.ORGAN_CORE));
            // five keys in a half circle, from the lowest note to the highest
            for (int i = 0; i < 5; i++) {
                double a = Math.toRadians(-90 + (i - 2) * 33);
                int x = (int) Math.round(Math.cos(a) * 6), z = (int) Math.round(Math.sin(a) * 6) + 2;
                s.set(x, 1, z, st(Content.ECHO_PILLAR));
                s.set(x, 2, z, Content.ORGAN_CRYSTAL.get().defaultBlockState().setValue(OrganCrystalBlock.NOTE, i));
                s.set(x, 3, z, st(Content.ECHO_SLAB));
            }
            // the pipes behind it: crystal, higher towards the middle
            for (int i = -6; i <= 6; i++) {
                double a = Math.toRadians(-90 + i * 9.5);
                int x = (int) Math.round(Math.cos(a) * 12), z = (int) Math.round(Math.sin(a) * 12), h = 18 - Math.abs(i) * 2 + (i & 1) * 2;
                for (int y = 1; y <= h; y++) {
                    BlockState c = y == h - 2 || y == 3 ? st(Content.CRYSTAL_LAMP) : st(Content.CRYSTAL);
                    s.set(x, y, z, c);
                    if (Math.abs(i) < 5) s.set(x, y, z - 1, y < h - 1 ? c : Sketch.AIR);
                }
                s.set(x, 1, z, st(Content.ECHO_PILLAR));
            }
            for (int side : new int[]{-1, 1}) {
                s.box(side * 4, 1, 15, side * 4, 5, 15, Sketch.plain(bl(Content.ECHO_PILLAR)));
                s.set(side * 4, 6, 15, st(Content.STAR));
            }
            s.mark(9, 4, 9, "shell");
            for (int x = -2; x <= 2; x++) for (int z = 14; z <= 18; z++) s.put(x, 0, z, sand.at(x, 0, z));
        }
    },
    SILENT_LIGHTHOUSE(10, 30, 40, 0, false) {
        @Override
        void draw(Sketch s) {
            Sketch.Paint wall = s.mix(bl(Content.ECHO_BRICKS), bl(Content.POLISHED_ECHO_STONE), bl(Content.ECHO_BRICKS), Blocks.DARK_PRISMARINE), floor = Sketch.plain(bl(Content.ECHO_TILES));
            // a rock that comes out of the water
            for (int y = -30; y <= 0; y++) s.drum(0, 0, 0, 6.6 + (y < -2 ? Math.min(3, -y * 0.16) : 0) + s.noise(y * 0.4, 3, 3), y, y, s.mix(bl(Content.ECHO_STONE), bl(Content.ECHO_STONE), bl(Content.VEIN)));
            s.drum(0, 0, 0, 6.4, 0, 0, s.mix(bl(Content.MURMUR_MOSS), bl(Content.MURMUR_MOSS), bl(Content.ECHO_STONE)));
            int high = 24;
            for (int y = 1; y <= high; y++) {
                double r = 4.4 - y * 0.04;
                s.drum(0, 0, 0, r, y, y, (_, _, _) -> Sketch.AIR);
                s.drum(0, 0, r - 1, r, y, y, wall);
                // a stair that winds along the wall
                double a = y * 0.62;
                for (double q = 1.4; q < 3.2; q += 0.4) {
                    int x = (int) Math.round(Math.cos(a) * q), z = (int) Math.round(Math.sin(a) * q);
                    if (y < high) s.set(x, y, z, Content.ECHO_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
                if (y % 6 == 4) for (int side : new int[]{-1, 1}) s.set(side * 4, y, 0, Blocks.STAINED_GLASS_PANE.pick(DyeColor.BLUE));
            }
            s.box(-1, 1, 3, 0, 3, 5, (_, _, _) -> Sketch.AIR);
            s.drum(0, 0, 0, 5.4, high + 1, high + 1, floor);
            for (int x = 1; x <= 3; x++) for (int z = -2; z <= 1; z++) s.set(x, high + 1, z, Sketch.AIR);
            s.drum(0, 0, 4.6, 5.4, high + 2, high + 2, Sketch.plain(bl(Content.ECHO_WALL)));
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + 0.3;
                int x = (int) Math.round(Math.cos(a) * 4), z = (int) Math.round(Math.sin(a) * 4);
                s.box(x, high + 2, z, x, high + 6, z, Sketch.plain(bl(Content.ECHO_PILLAR)));
            }
            s.drum(0, 0, 0, 5, high + 7, high + 7, wall);
            s.drum(0, 0, 0, 3.4, high + 8, high + 8, wall);
            s.drum(0, 0, 0, 1.6, high + 9, high + 10, wall);
            // the lamp turns, and nobody turns it
            s.set(0, high + 4, 0, st(Content.ECHO_PILLAR));
            s.set(0, high + 6, 0, st(Content.ECHO_SLAB));
            s.set(0, high + 5, 0, st(Content.LIGHTHOUSE));
            s.mark(-3, high + 2, 0, "chest:lighthouse");
            s.mark(-2, high + 2, -3, "shell");
            s.mark(0, high + 3, 3, "mob:sigh");
        }
    },
    CRADLE(38, 14, 46, 10, false) {
        @Override
        void draw(Sketch s) {
            Sketch.Paint ground = s.mix(bl(Content.ECHO_TILES), bl(Content.ECHO_TILES), bl(Content.ECHO_STONE), Blocks.SCULK, bl(Content.POLISHED_ECHO_STONE)), wall = s.mix(bl(Content.ECHO_BRICKS), bl(Content.ECHO_STONE), bl(Content.ECHO_BRICKS), Blocks.SCULK), rock = Sketch.plain(bl(Content.ECHO_STONE));
            // a hollow as round as a bowl
            for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) {
                double r = Math.hypot(x, z);
                if (r > 34.4) continue;
                int dome = (int) Math.round(30 * Math.sqrt(Math.max(0, 1 - Sketch.sq(r / 35))));
                for (int y = 1; y <= Math.max(5, dome); y++) s.set(x, y, z, Sketch.AIR);
                for (int y = -10; y <= 0; y++) s.set(x, y, z, y == 0 ? ground.at(x, y, z) : rock.at(x, y, z));
                if (r > 30) for (int y = 1; y <= (r - 30) * 2.2; y++) s.set(x, y, z, wall.at(x, y, z));
            }
            // the way in, from the south
            s.box(-3, 1, 28, 3, 7, 38, (_, _, _) -> Sketch.AIR);
            s.box(-3, 0, 28, 3, 0, 38, ground);
            s.box(-3, -6, 34, 3, -1, 38, rock);
            for (int side : new int[]{-1, 1}) {
                s.box(side * 5, 0, 32, side * 5, 9, 33, Sketch.plain(bl(Content.ECHO_PILLAR)));
                s.box(side * 4, 9, 32, 0, 10, 33, wall);
                s.set(side * 5, 10, 32, st(Content.STAR));
            }
            // ribs that stand around, and between them the cradles of her children, all of them empty
            for (int i = 0; i < 12; i++) {
                double a = Math.PI / 2 + (i + 0.5) * Math.PI / 6, cx = Math.cos(a), cz = Math.sin(a);
                if (cz > 0.94) continue;
                double px = cx * 29, py = 0, pz = cz * 29;
                double high = s.dice.nextInt(4) == 0 ? 14 : 21;
                for (int q = 1; q <= 8; q++) {
                    double t = q / 8.0, r = 29 + Math.sin(t * Math.PI) * 2.6 - t * t * 13, y = Math.sin(t * Math.PI / 2) * high;
                    s.line(px, py, pz, cx * r, y, cz * r, 1.7 - t * 0.9, 1.6 - t * 0.9, st(Content.TITAN_BONE));
                    px = cx * r;
                    py = y;
                    pz = cz * r;
                }
                double b = a + Math.PI / 12;
                int x = (int) Math.round(Math.cos(b) * 26), z = (int) Math.round(Math.sin(b) * 26);
                if (z > 20 && Math.abs(x) < 8) continue;
                s.drum(x, z, 0, 2.6, 1, 1, wall);
                s.drum(x, z, 1.7, 2.6, 2, 2, Sketch.plain(bl(Content.TITAN_BONE)));
                s.drum(x, z, 0, 1.5, 2, 2, Sketch.plain(bl(Content.FELT_CARPET)));
                if (i % 4 == 1) s.set(x, 2, z, st(Content.LAMP_SPROUT));
            }
            // her own: a ring of felt and bone
            s.drum(0, -4, 0, 8.4, 0, 0, Sketch.plain(bl(Content.FELT)));
            s.drum(0, -4, 8.4, 9.6, 0, 0, Sketch.plain(bl(Content.TITAN_BONE)));
            // the bell of the city, in chains that go up into the dark
            // so old that hardly any gold is left on it
            Sketch.Paint gold = s.mix(Blocks.GILDED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.BLACKSTONE);
            double[] wide = {8.6, 8, 7.4, 6.9, 6.5, 6.2, 5.9, 5.5, 4.8, 3.4};
            for (int i = 0; i < wide.length; i++) {
                int y = 27 + i;
                boolean lid = i == wide.length - 1;
                s.drum(0, -4, lid ? 0 : wide[i] - 1.2, wide[i], y, y, (x, h, z) -> s.noise(x * 0.35, h * 0.35, z * 0.35) > 0.64 ? st(Content.CHISELED_ECHO) : gold.at(x, h, z));
            }
            s.line(0, 36, -4, 0, 28, -4, 0.4, 0.4, Blocks.IRON_CHAIN.defaultBlockState());
            s.ball(0, 27, -4, 2.2, 2, 2.2, 0, Sketch.plain(Blocks.BLACKSTONE));
            for (int[] c : new int[][]{{0, -4}, {3, -4}, {-3, -4}, {0, -1}, {0, -7}}) s.mark(c[0], 37, c[1], "chain");
            for (int i = 0; i < 22; i++) {
                double a = s.roll(0, Math.PI * 2), r = s.roll(12, 26);
                s.mark((int) (Math.cos(a) * r), 1, (int) (Math.sin(a) * r), s.dice.nextInt(3) == 0 ? "sculk" : "candle");
            }
            s.mark(0, 1, -4, "hondura");
        }
    };

    static final Codec<Place> CODEC = StringRepresentable.fromEnum(Place::values);
    final int radius, down, up, slope;
    /** from the vault and not on the floor */
    final boolean hangs;

    /** @param slope how much the ground below may rise and fall, 0 when it does not matter */
    Place(int radius, int down, int up, int slope, boolean hangs) {
        this.radius = radius;
        this.down = down;
        this.up = up;
        this.slope = slope;
        this.hangs = hangs;
    }

    public int radius() {
        return this.radius;
    }

    abstract void draw(Sketch s);

    static Block bl(net.neoforged.neoforge.registries.DeferredBlock<? extends Block> block) {
        return block.get();
    }

    static BlockState st(net.neoforged.neoforge.registries.DeferredBlock<? extends Block> block) {
        return block.get().defaultBlockState();
    }

    static BlockState stair(Direction up, boolean hanging) {
        return Content.ECHO_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, hanging ? net.minecraft.world.level.block.state.properties.Half.TOP : net.minecraft.world.level.block.state.properties.Half.BOTTOM);
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
