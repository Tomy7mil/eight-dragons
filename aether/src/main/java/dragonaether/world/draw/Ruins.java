package dragonaether.world.draw;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * What is left of doors to the Aether, in as many shapes as the Nether has: twelve small ones and three giants. Each is drawn whole and then broken, from one side more than from the other; what nothing holds any more comes down.
 * The frame looks to the south (positive z), and height 0 is the first air over the ground. It can be mended nearly always: what is missing has to be put back with eternal ice.
 */
public enum Ruins {
    /** Nothing but the frame, and what fell from it. */
    LONE(7, 7) {
        @Override
        void draw(Work w) {
            w.frame(0, -1, 0, 4, 5, 0.36);
            for (int z = 2; z <= 5; z++) if (!w.s.dice.one(3)) w.s.set(w.s.dice.between(-1, 0), 0, z, SLAB);
            w.scatter(3, 5);
            w.chest(3, 0, 2);
        }
    },
    /** On three steps, as if it were a stage. */
    STEPS(8, 9) {
        @Override
        void draw(Work w) {
            for (int t = 0; t < 3; t++) w.tier(7 - t * 2, 5 - t * 2 + (t == 2 ? 1 : 0), t);
            for (int x : new int[]{-6, 6}) for (int z : new int[]{-4, 4}) w.pillar(x, 1, z, 4, true);
            w.crumble(0.62, 1);
            w.frame(0, 2, 0, 4, 5, 0.34);
            w.silver(-6, 1, 0);
            w.chest(5, 1, 3);
        }
    },
    /** Between two columns that carried a beam. One of them lies in the grass. */
    COLUMNS(8, 10) {
        @Override
        void draw(Work w) {
            w.s.box(-5, -1, -2, 5, -1, 3, BRICK);
            for (int y = 0; y < 8; y++) for (int x = -5; x <= -4; x++) for (int z = -1; z <= 0; z++) w.s.set(x, y, z, y == 0 || y == 7 ? "chiseled_aether_bricks" : w.brick());
            for (int x = -5; x <= -1; x++) for (int z = -1; z <= 0; z++) w.s.set(x, 8, z, x > -3 && w.s.dice.one(2) ? null : w.brick());
            // the stump, and in front of it what stood on it
            for (int y = 0; y < 2; y++) w.s.box(4, y, -1, 5, y, 0, w.bricks());
            for (int z = 2; z <= 7; z++) for (int x = 4; x <= 5; x++) for (int y = 0; y <= 1; y++) if (z != 5) w.s.set(x + (z > 5 ? 1 : 0), y, z, z == 7 ? "chiseled_aether_bricks" : w.brick());
            w.frame(0, -1, 0, 4, 5, 0.34);
            w.silver(-5, 9, 0);
            w.chest(-3, 0, 3);
        }
    },
    /** It has come down as a whole, and lies on its back. */
    FALLEN(8, 5) {
        @Override
        void draw(Work w) {
            // the feet that it broke off from
            w.s.box(-3, -1, -5, 3, -1, -4, BRICK);
            w.ice(-2, 0, -5);
            w.ice(1, 0, -5);
            if (w.s.dice.one(2)) w.ice(1, 1, -5);
            for (int x = -3; x <= 1; x++) for (int z = -3; z <= 2; z++) {
                boolean border = x == -3 || x == 1 || z == -3 || z == 2;
                // it sank in at one corner
                int y = x + z > 1 ? -1 : 0;
                if (border && !w.s.dice.one(3)) w.ice(x, y, z);
                else if (!border) w.s.set(x, -1, z, w.s.dice.of("minecraft:packed_ice", "aetherrack", "minecraft:packed_ice", "rime_block"));
            }
            for (int i = 0; i < 9; i++) w.s.put(w.s.dice.between(-6, 6), 0, w.s.dice.between(-4, 6), w.s.dice.one(2) ? SLAB : w.brick());
            w.pillar(-5, 0, -5, 3, true);
            w.pillar(5, 0, -5, 1, false);
            w.chest(4, 0, 2);
        }
    },
    /** Under a round arch, of which a good half still stands. */
    ARCH(8, 9) {
        @Override
        void draw(Work w) {
            w.s.box(-6, -1, -1, 6, -1, 1, BRICK);
            for (int x = -6; x <= 6; x++) for (int y = 0; y <= 8; y++) {
                double r = y < 2 ? Math.abs(x) : Math.hypot(x, (y - 2) * 1.02);
                if (r <= 4.55 || r > 6.4) continue;
                for (int z = -1; z <= 1; z++) if (z == 0 || r > 5.2) w.s.set(x, y, z, y > 1 && Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(y - 2, x)) / 15), 4) == 0 && z != 0 ? "azure_aether_bricks" : w.brick());
            }
            w.crumble(0.66, 1.6);
            w.frame(0, -1, 0, 4, 5, 0.34);
            // the keystone
            w.s.put(3, 0, 3, "chiseled_aether_bricks");
            w.scatter(2, 6);
            w.chest(-3, 0, 3);
        }
    },
    /** At the bottom of a round pit with a wall about it; steps lead down. */
    PIT(8, 5) {
        @Override
        void draw(Work w) {
            w.s.drum(0, 0, 0, 5.4, -3, 3, Sketch.plain(Sketch.AIR));
            w.s.drum(0, 0, 0, 5.4, -4, -4, (x, _, z) -> Math.hypot(x, z) > 3.6 ? "polished_whitestone_bricks" : w.s.dice.one(5) ? "cracked_aether_bricks" : "aether_bricks");
            w.s.drum(0, 0, 5.4, 6.6, -4, -1, w.bricks());
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                if (i % 2 == 0 && !w.s.dice.one(3) && Math.abs(i - 6) > 1) w.s.set((int) Math.round(Math.cos(a) * 6), 0, (int) Math.round(Math.sin(a) * 6), i % 4 == 0 ? w.brick() : "aether_brick_wall");
            }
            for (int i = 0; i < 4; i++) for (int x = -1; x <= 1; x++) {
                w.s.set(x, -1 - i, 7 - i, Places.stairs("aether_brick", "south", false));
                for (int y = -i; y < 3; y++) w.s.set(x, y, 7 - i, Sketch.AIR);
                for (int y = -2 - i; y >= -4; y--) w.s.set(x, y, 7 - i, w.brick());
            }
            for (int i = 0; i < 6; i++) w.s.set(w.s.dice.between(-4, -2), -4, w.s.dice.between(-3, -2), "liquid_aether");
            w.frame(0, -4, 0, 4, 6, 0.32);
            w.chest(3, -3, -2);
        }
    },
    /** The gate of a long wall that keeps nothing out any more. */
    WALL(9, 9) {
        @Override
        void draw(Work w) {
            for (int x = -9; x <= 9; x++) {
                boolean buttress = Math.abs(x) == 8 || Math.abs(x) == 4;
                for (int y = -1; y <= 6; y++) for (int z = -1; z <= 0; z++) {
                    if (Math.abs(x) == 6 && (y == 2 || y == 3)) continue;
                    w.s.set(x, y, z, y == 6 ? "chiseled_aether_bricks" : w.brick());
                }
                if (buttress) for (int y = -1; y <= 4; y++) w.s.set(x, y, 1, y == 4 ? Places.stairs("aether_brick", "north", false) : w.brick());
                if (x % 2 == 0) w.s.set(x, 7, 0, "aether_brick_wall");
            }
            w.s.box(-2, 0, -1, 1, 7, 0, Sketch.plain(Sketch.AIR));
            w.crumble(0.5, 2.2);
            w.frame(0, -1, 0, 4, 5, 0.34);
            w.scatter(2, 6);
            w.chest(6, 0, -3);
        }
    },
    /** The door of a round tower, of which the lowest floor is left. */
    TOWER(8, 11) {
        @Override
        void draw(Work w) {
            w.s.drum(0, -2, 0, 5.4, -1, -1, w.bricks());
            w.s.drum(0, -2, 4.2, 5.4, 0, 9, (x, y, z) -> y == 5 ? "azure_aether_bricks" : Math.floorMod(x * 3 + z * 5, 11) == 0 && y > 2 ? Sketch.AIR : w.brick());
            w.s.drum(0, -2, 0, 4.2, 0, 9, Sketch.plain(Sketch.AIR));
            // a stair that went up along the wall
            for (int i = 0; i < 11; i++) {
                double a = 2.4 + i * 0.42;
                w.s.set((int) Math.round(Math.cos(a) * 3.6), i / 2, -2 + (int) Math.round(Math.sin(a) * 3.6), i % 2 == 0 ? SLAB : "aether_brick_slab[type=top]");
            }
            w.s.box(-2, 0, 2, 1, 4, 4, Sketch.plain(Sketch.AIR));
            w.crumble(0.52, 1.6);
            w.frame(0, -1, 3, 4, 5, 0.3);
            w.s.set(1, 0, -5, "aether_lantern");
            w.chest(-1, 0, -5);
        }
    },
    /** In a small house without walls; half of its roof has come in. */
    CHAPEL(7, 10) {
        @Override
        void draw(Work w) {
            w.s.box(-5, -1, -4, 5, -1, 4, (x, _, z) -> (x + z & 1) == 0 ? "azure_aether_bricks" : "polished_whitestone_bricks");
            for (int x : new int[]{-5, 5}) for (int z : new int[]{-4, 0, 4}) for (int y = 0; y < 5; y++) w.s.set(x, y, z, y == 4 ? "chiseled_aether_bricks" : "aether_brick_wall");
            for (int x : new int[]{-5, 5}) w.s.box(x, 5, -4, x, 5, 4, w.bricks());
            for (int k = 0; k <= 5; k++) for (int z = -5; z <= 5; z++) for (int side = -1; side <= 1; side += 2)
                w.s.set(side * (6 - k), 5 + (k + 1) / 2 + (k > 3 ? 1 : 0), z, k == 5 ? SLAB : Places.stairs("polished_whitestone_brick", side < 0 ? "east" : "west", false));
            w.crumble(0.6, 1.8);
            w.frame(0, -1, 0, 4, 5, 0.34);
            w.silver(0, 0, -3);
            w.chest(3, 0, 3);
        }
    },
    /** The ground broke under it, and its halves went different ways. */
    SPLIT(8, 7) {
        @Override
        void draw(Work w) {
            for (int z = -7; z <= 7; z++) {
                int x = (int) Math.round(Math.sin(z * 0.55) * 1.4);
                for (int a = -1; a <= 1; a++) for (int y = -1; y >= -4 + Math.abs(a) * 2; y--) w.s.set(x + a, y, z, y == -4 ? "minecraft:blue_ice" : a == 0 && y > -3 ? Sketch.AIR : "minecraft:packed_ice");
            }
            w.s.box(-5, -1, -2, -2, -1, 1, BRICK);
            w.s.box(2, -2, 0, 5, -2, 3, BRICK);
            // the left half, higher and further back
            for (int y = -1; y <= 4; y++) w.ice(-3, y, -1);
            w.ice(-2, 4, -1);
            for (int y = -2, n = w.s.dice.between(0, 2); y <= n; y++) w.ice(3, y, 2);
            w.ice(2, 0, 4);
            for (int x : new int[]{-5, 5}) w.pillar(x, x < 0 ? 0 : -1, x < 0 ? -2 : 3, 3, x < 0);
            w.scatter(3, 5);
            w.chest(5, -1, 1);
        }
    },
    /** At the end of a bridge that goes nowhere. */
    BRIDGE(9, 11) {
        @Override
        void draw(Work w) {
            for (int z = -3; z <= 9; z++) for (int x = -2; x <= 1; x++) {
                // two arches below, and a road above
                int under = z < -1 ? -1 : (int) Math.round(3.4 * Math.sqrt(Math.max(0, 1 - Math.pow((Math.floorMod(z + 1, 6) - 2.5) / 2.6, 2))));
                for (int y = -1; y <= 3; y++) if (y >= under || Math.floorMod(z + 1, 6) == 5) w.s.set(x, y, z, y == 3 ? "polished_whitestone_bricks" : w.brick());
                if ((x == -2 || x == 1) && z > 0) w.s.set(x, 4, z, "aether_brick_wall");
            }
            for (int x = -3; x <= 2; x++) for (int z = -3; z <= -1; z++) for (int y = -1; y <= 3; y++) w.s.set(x, y, z, w.brick());
            w.crumble(0.66, 0.8);
            w.frame(0, 3, -2, 4, 5, 0.34);
            w.scatter(2, 7);
            w.chest(3, 0, 3);
        }
    },
    /** In a ring of stones, all of them looking at it. */
    RING(8, 8) {
        @Override
        void draw(Work w) {
            w.s.drum(0, 0, 0, 3.4, -1, -1, (x, _, z) -> w.s.dice.one(4) ? "cracked_aether_bricks" : "aether_bricks");
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI * 2 / 9 + 0.35;
                int x = (int) Math.round(Math.cos(a) * 7), z = (int) Math.round(Math.sin(a) * 7), n = w.s.dice.between(1, 5);
                for (int y = -1; y < n; y++) w.s.set(x, y, z, y == n - 1 && n > 3 ? "chiseled_polished_whitestone" : "polished_whitestone");
                if (n < 3) w.s.put(x + (x > 0 ? 1 : -1), 0, z, "polished_whitestone_slab[type=bottom]");
            }
            w.frame(0, -1, 0, 4, 5, 0.36);
            w.silver(3, 0, 1);
            w.chest(-3, 0, -2);
        }
    },

    /** The gate of a city: between two towers, over a flight of steps. */
    GREAT_GATE(14, 18) {
        @Override
        void draw(Work w) {
            for (int side = -1; side <= 1; side += 2) {
                int cx = side * 9, high = side < 0 ? 16 : 13;
                w.s.box(cx - 3, -1, -4, cx + 3, high, 3, (x, y, z) -> {
                    boolean shell = Math.abs(x - cx) == 3 || z == -4 || z == 3;
                    if (y >= 0 && !shell && y % 6 != 5) return Sketch.AIR;
                    if (shell && y % 6 == 3 && (x == cx || z == 0) && y < high - 2) return Sketch.AIR;
                    return y % 6 == 5 ? "azure_aether_bricks" : (Math.abs(x - cx) == 3 && (z == -4 || z == 3)) ? "polished_whitestone_bricks" : w.brick();
                });
                for (int x = cx - 3; x <= cx + 3; x += 2) for (int z : new int[]{-4, 3}) w.s.set(x, high + 1, z, w.brick());
            }
            for (int t = 0; t < 4; t++) for (int x = -5; x <= 5; x++) {
                w.s.set(x, t - 1, 8 - t, t == 0 ? w.brick() : Places.stairs("aether_brick", "north", false));
                for (int y = -1; y < t - 1; y++) w.s.set(x, y, 8 - t, w.brick());
            }
            w.s.box(-5, -1, -3, 5, 2, 4, w.bricks());
            w.s.box(-5, 13, -1, 5, 14, 0, w.bricks());
            w.crumble(0.55, 2.4);
            w.frame(0, 2, 0, 8, 11, 0.36);
            w.silver(-4, 3, -2);
            w.silver(-3, 3, -2);
            for (int i = 0; i < 9; i++) w.s.put(w.s.dice.between(-4, 4), 3, w.s.dice.between(1, 3), w.s.dice.one(3) ? SLAB : w.brick());
            w.scatter(5, 12);
            w.chest(9, 0, 0);
            w.chest(3, 3, -2);
        }
    },
    /** The end of a hall with two rows of columns. */
    GREAT_HALL(14, 16) {
        @Override
        void draw(Work w) {
            w.s.box(-9, -1, -9, 9, -1, 13, (x, _, z) -> Math.abs(x) < 2 ? "azure_aether_bricks" : (x + z & 3) == 0 ? "polished_whitestone_bricks" : w.brick());
            for (int x : new int[]{-7, 7}) for (int z = -4; z <= 11; z += 5) {
                w.s.box(x - 1, 0, z - 1, x + 1, 0, z + 1, Sketch.plain("chiseled_polished_whitestone"));
                w.s.box(x, 1, z, x, 9, z, Sketch.plain("polished_whitestone"));
                for (int y = 1; y < 10; y++) for (int k = 0; k < 4; k++) w.s.set(x + (k == 0 ? 1 : k == 1 ? -1 : 0), y, z + (k == 2 ? 1 : k == 3 ? -1 : 0), "polished_whitestone_brick_wall");
                w.s.box(x - 1, 10, z - 1, x + 1, 10, z + 1, Sketch.plain("chiseled_aether_bricks"));
            }
            for (int x : new int[]{-7, 7}) w.s.box(x - 1, 11, -5, x + 1, 12, 12, w.bricks());
            // the round wall behind the frame
            for (int x = -8; x <= 8; x++) for (int z = -9; z <= -3; z++) {
                double r = Math.hypot(x, z + 3);
                if (r < 6.4 || r > 8.2) continue;
                for (int y = 0; y <= 11; y++) w.s.set(x, y, z, y == 8 ? "azure_aether_bricks" : (y == 4 || y == 5) && Math.floorMod(x, 4) == 0 ? Sketch.AIR : w.brick());
            }
            w.s.box(-5, 0, -5, 5, 0, -1, BRICK);
            w.crumble(0.52, 2.2);
            w.frame(0, 0, -3, 7, 10, 0.34);
            // one of the columns lies across the hall
            for (int x = -5; x <= 4; x++) if (x != 1) w.s.set(x, 0, 7, "polished_whitestone");
            w.scatter(5, 12);
            w.silver(-4, 1, -4);
            w.silver(4, 1, -4);
            w.chest(-3, 1, -4);
            w.chest(8, 0, 8);
        }
    },
    /** On top of a mountain of steps, down which the white liquid runs. */
    GREAT_STAIR(14, 18) {
        @Override
        void draw(Work w) {
            for (int t = 0; t < 5; t++) {
                int r = 12 - t * 2;
                w.s.box(-r, t * 2 - 1, -r, r, t * 2, r, (x, y, z) -> (y & 1) == 0 && Math.max(Math.abs(x), Math.abs(z)) == r ? "polished_whitestone_bricks" : w.brick());
            }
            for (int i = 0; i < 10; i++) for (int x = -2; x <= 2; x++) {
                w.s.set(x, i, 13 - i, Math.abs(x) == 2 ? w.brick() : Places.stairs("aether_brick", "north", false));
                for (int y = -1; y < i; y++) w.s.set(x, y, 13 - i, w.brick());
                if (Math.abs(x) == 2 && i % 3 == 0) w.s.set(x, i + 1, 13 - i, "aether_brick_wall");
            }
            for (int x : new int[]{-10, 10}) for (int z : new int[]{-10, 10}) w.pillar(x, 1, z, 6, true);
            w.crumble(0.42, 3);
            // what carries the frame has held
            w.s.box(-5, -1, -3, 4, 8, 2, w.bricks());
            // where the platform broke, it runs over the edge
            w.s.box(-4, 8, -3, -3, 8, -2, Sketch.plain("liquid_aether"));
            for (int t = 0; t < 4; t++) w.s.set(-5 - t * 2, 7 - t * 2, -3, "liquid_aether");
            w.frame(0, 8, 0, 6, 9, 0.36);
            w.scatter(4, 12);
            w.silver(3, 9, 2);
            w.silver(-3, 9, 2);
            w.chest(3, 9, -2);
            w.chest(0, 0, -13);
        }
    };

    private static final String SLAB = "aether_brick_slab[type=bottom]";
    private static final Sketch.Paint BRICK = Sketch.plain("aether_bricks");
    private static final List<Ruins> SMALL = List.of(LONE, STEPS, COLUMNS, FALLEN, ARCH, PIT, WALL, TOWER, CHAPEL, SPLIT, BRIDGE, RING), GIANT = List.of(GREAT_GATE, GREAT_HALL, GREAT_STAIR);

    /** half of its side, and how high it goes */
    public final int radius, up;

    Ruins(int radius, int up) {
        this.radius = radius;
        this.up = up;
    }

    abstract void draw(Work w);

    /** One in twenty is a giant, as with those of the Nether. */
    public static Ruins any(Dice dice) {
        return dice.one(20) ? dice.of(GIANT.toArray(Ruins[]::new)) : dice.of(SMALL.toArray(Ruins[]::new));
    }

    public Sketch sketch(long seed) {
        Sketch s = new Sketch(this.radius, 6, this.up, seed);
        Work w = new Work(s);
        this.draw(w);
        w.settle();
        return s;
    }

    /** Somebody who builds, and then somebody who breaks it. */
    static final class Work {
        final Sketch s;

        Work(Sketch s) {
            this.s = s;
        }

        String brick() {
            return this.s.dice.one(4) ? "cracked_aether_bricks" : "aether_bricks";
        }

        Sketch.Paint bricks() {
            return (_, _, _) -> this.brick();
        }

        void ice(int x, int y, int z) {
            this.s.set(x, y, z, this.s.dice.one(7) ? "weeping_snow" : "eternal_ice");
        }

        /** wide and high are measured outside. It breaks from the top: some way down on one side, further on the other. @param lost how much of it is gone, about */
        void frame(int middle, int low, int z, int wide, int high, double lost) {
            int left = middle - wide / 2, right = left + wide - 1, top = low + high - 1;
            List<int[]> round = new ArrayList<>();
            for (int y = low; y <= top; y++) round.add(new int[]{left, y});
            for (int x = left + 1; x < right; x++) round.add(new int[]{x, top});
            for (int y = top; y >= low; y--) round.add(new int[]{right, y});
            int n = round.size(), gone = (int) Math.round(n * (lost + this.s.dice.roll(-0.08, 0.08))), less = this.s.dice.between(1, Math.max(1, high / 2)), from = this.s.dice.one(2) ? less : n - gone - less;
            for (int x = left; x <= right; x++) this.ice(x, low, z);
            for (int i = 0; i < n; i++) if (i < from || i >= from + gone) this.ice(round.get(i)[0], round.get(i)[1], z);
            // nothing stands in the light, or where the rest of the frame belongs
            for (int x = left; x <= right; x++) for (int y = low + 1; y <= top; y++) if (this.s.get(x, y, z) != null && !solid(this.s.get(x, y, z))) this.s.set(x, y, z, Sketch.AIR);
        }

        void pillar(int x, int y, int z, int high, boolean light) {
            for (int i = 0; i < high; i++) this.s.set(x, y + i, z, i == 0 ? this.brick() : "aether_brick_wall");
            this.s.set(x, y + high, z, light && !this.s.dice.one(3) ? "aether_lantern" : SLAB);
        }

        /** one step of a stage */
        void tier(int rx, int rz, int y) {
            for (int x = -rx; x <= rx; x++) for (int z = -rz; z <= rz; z++) {
                boolean ex = Math.abs(x) == rx, ez = Math.abs(z) == rz;
                this.s.set(x, y, z, ez ? Places.stairs("aether_brick", z > 0 ? "north" : "south", false) : ex ? Places.stairs("aether_brick", x > 0 ? "west" : "east", false) : y == 2 ? "polished_whitestone_bricks" : this.brick());
            }
        }

        /** pieces of the frame and of the walls that lie about */
        void scatter(int pieces, int far) {
            for (int i = 0; i < pieces; i++) this.ground(this.s.dice.between(-far, far), this.s.dice.between(1, far), this.s.dice.one(6) ? "weeping_snow" : "eternal_ice");
            for (int i = 0; i < pieces * 3; i++) this.ground(this.s.dice.between(-far, far), this.s.dice.between(-far, far), this.s.dice.one(2) ? SLAB : this.brick());
        }

        private void ground(int x, int z, String what) {
            int y = this.s.up;
            while (y > 0 && this.s.open(x, y - 1, z)) y--;
            if (y < 3) this.s.put(x, y, z, what);
        }

        void silver(int x, int y, int z) {
            if (!this.s.dice.one(3)) this.s.set(x, y, z, "iceandfire:silver_block");
        }

        void chest(int x, int y, int z) {
            this.s.set(x, y, z, Sketch.AIR);
            this.s.set(x, y + 1, z, Sketch.AIR);
            if (this.s.open(x, y - 1, z)) this.s.set(x, y - 1, z, this.brick());
            this.s.mark(x, y, z, "chest:ruined_portal");
        }

        private static boolean solid(String block) {
            return block != null && !block.equals(Sketch.AIR);
        }

        /** @param firm how much of it would stay if it were level, from 0 to 1 @param lean how much more is gone on one side than on the other */
        void crumble(double firm, double lean) {
            double way = this.s.dice.roll(0, Math.PI * 2), dx = Math.cos(way), dz = Math.sin(way);
            int r = this.s.radius;
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = 1; y <= this.s.up; y++) {
                if (!solid(this.s.get(x, y, z))) continue;
                double hurt = this.s.noise(x * 0.42, y * 0.36, z * 0.42) * 0.7 + (double) y / this.s.up * 0.45 + (x * dx + z * dz) / r * 0.16 * lean;
                if (hurt > firm) this.s.set(x, y, z, Sketch.AIR);
            }
        }

        /** What hangs in the air falls: ice stays below as a block, of the rest only a little. */
        void settle() {
            int r = this.s.radius, up = this.s.up, side = r * 2 + 1;
            boolean[] held = new boolean[side * side * (up + 1)];
            ArrayDeque<int[]> todo = new ArrayDeque<>();
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (solid(this.s.get(x, 0, z))) todo.add(new int[]{x, 0, z});
            while (!todo.isEmpty()) {
                int[] p = todo.poll();
                if (Math.abs(p[0]) > r || Math.abs(p[2]) > r || p[1] < 0 || p[1] > up) continue;
                int i = ((p[0] + r) * side + p[2] + r) * (up + 1) + p[1];
                if (held[i] || !solid(this.s.get(p[0], p[1], p[2]))) continue;
                held[i] = true;
                for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) todo.add(new int[]{p[0] + d[0], p[1] + d[1], p[2] + d[2]});
            }
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = 1; y <= up; y++) {
                String block = this.s.get(x, y, z);
                if (!solid(block) || held[((x + r) * side + z + r) * (up + 1) + y]) continue;
                this.s.set(x, y, z, Sketch.AIR);
                if (block.endsWith("_ice") || block.equals("weeping_snow") || !block.contains("[") && !block.endsWith("_wall") && this.s.dice.one(4)) this.ground(x, z, block);
            }
        }
    }
}
