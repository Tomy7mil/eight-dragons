package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** What one remembers of a place: something old, great or strange that no other place around has. */
final class Landmarks {
    enum Mark {
        /** an old tree with a bench around it */
        OAK(4),
        /** the ribs and the skull of a dragon */
        RIBS(7),
        OBELISK(2),
        /** a sword as high as a house, in its stone */
        SWORD(3),
        /** the head of somebody of stone who has sunk in */
        HEAD(4),
        /** a fire on a pillar */
        BEACON(3),
        BELL(3),
        SUNDIAL(4),
        /** an arch that leads nowhere */
        ARCH(5),
        CRYSTAL(4),
        TOTEM(2),
        /** a ship far from any water */
        SHIP(6),
        STATUE(3),
        STONES(5),
        WELL(3),
        CROSS(2);

        final int half;

        Mark(int half) {
            this.half = half;
        }
    }

    private final Site site;
    private final RandomSource dice;
    private final Style s;
    private final Folk folk;
    private final List<Mark> left = new ArrayList<>();

    Landmarks(Site site) {
        this.site = site;
        this.dice = site.dice;
        this.s = site.style;
        this.folk = new Folk(site);
        this.left.addAll(List.of(Mark.values()));
        if (!this.s.turf.equals("grass_block")) this.left.remove(Mark.OAK);
        switch (site.race) {
            case ORC -> this.left.removeAll(List.of(Mark.SUNDIAL, Mark.OBELISK, Mark.ARCH, Mark.CROSS));
            case ELF, FAE -> this.left.removeAll(List.of(Mark.TOTEM, Mark.SWORD, Mark.BEACON, Mark.CROSS));
            case DWARF -> this.left.removeAll(List.of(Mark.TOTEM, Mark.SHIP, Mark.CRYSTAL));
            default -> this.left.remove(Mark.TOTEM);
        }
        Collections.shuffle(this.left, new java.util.Random(this.dice.nextLong()));
    }

    /** something that fits within so many blocks around a point, or null if there is nothing left */
    private Mark take(int half, int least) {
        for (Mark m : this.left) if (m.half <= half && m.half >= least) {
            this.left.remove(m);
            return m;
        }
        return null;
    }

    /** in the middle of the main square; whoever comes in has to be able to go around it */
    void heart(double r) {
        Brush b = new Brush(this.site.plan, 0, 0, 0, Rotation.NONE);
        Works works = new Works(this.site);
        int n = this.dice.nextInt(10);
        if (n < 3) new Villages(this.site).middle(this.site.race);
        else if (n < 5) this.fountain(b, r > 11 ? 3 : 2);
        else {
            Mark m = this.take(Math.max(2, (int) (r * 0.36)), 0);
            if (m == null) works.fountain(2);
            else this.draw(m, b);
        }
    }

    /** on a free piece of ground somewhere, or nothing */
    void somewhere(Green green, double from, double to, int half) {
        Mark m = this.take(half, 2);
        if (m == null) return;
        int n = m.half * 2 + 1;
        Brush b = green.nook(n, n, from, to);
        if (b == null) {
            this.left.add(m);
            return;
        }
        this.draw(m, b.at(m.half, 0, m.half));
    }

    /** on the top of a knoll */
    void on(BlockPos at, int half) {
        Mark m = this.take(half, 2);
        this.draw(m == null ? Mark.BEACON : m, new Brush(this.site.plan, at.getX(), at.getY(), at.getZ(), Rotation.NONE));
    }

    private Paint mix(String of) {
        return this.site.mix(of);
    }

    private void bench(Brush b, int x, int z, Direction back) {
        b.stairs(x, 1, z, this.s.wood + "_planks", back, false);
    }

    void draw(Mark m, Brush b) {
        Paint stone = this.site.foot(), wall = this.mix(this.s.wall);
        String trim = this.s.trim;
        switch (m) {
            case OAK -> {
                String log = this.s.trunk.endsWith("_log") ? this.s.trunk : "oak_log";
                int tall = 9 + this.dice.nextInt(3);
                for (int x = 0; x <= 1; x++) for (int z = 0; z <= 1; z++) for (int y = 1; y <= tall; y++) b.set(x, y, z, log);
                for (int i = 0; i < 6; i++) {
                    double a = i * 1.05 + this.dice.nextDouble() * 0.5, far = i == 0 ? 0 : 3.2 + this.dice.nextDouble() * 1.4, up = tall - 1 + this.dice.nextInt(3), ex = 0.5 + Math.cos(a) * far, ez = 0.5 + Math.sin(a) * far;
                    b.line(0.5, tall - 4, 0.5, ex, up, ez, 0, (_, _, _) -> Kit.of(log));
                    for (int x = -3; x <= 3; x++) for (int y = -2; y <= 2; y++) for (int z = -3; z <= 3; z++) {
                        int px = (int) Math.round(ex) + x, py = (int) Math.round(up) + y + 1, pz = (int) Math.round(ez) + z;
                        if (Math.sqrt(x * x + y * y * 2 + z * z) < 2.9 && py > 5 && b.free(px, py, pz)) b.set(px, py, pz, Kit.with(Kit.of(this.s.leaf), "persistent", "true"));
                    }
                }
                for (int k = 0; k <= 1; k++) {
                    this.bench(b, k, -1, Kit.S);
                    this.bench(b, k, 2, Kit.N);
                    this.bench(b, -1, k, Kit.E);
                    this.bench(b, 2, k, Kit.W);
                }
                b.lamp(3, 6, 0, this.s.lamp, 1);
                b.lamp(-2, 6, 1, this.s.lamp, 1);
            }
            case RIBS -> {
                for (int i = 0; i < 5; i++) {
                    int z = -5 + i * 2 + (i > 2 ? 1 : 0), tall = i == 0 || i == 4 ? 4 : 6;
                    for (int side = -1; side <= 1; side += 2) {
                        for (int y = 1; y <= tall; y++) b.set(side * (y < 3 ? 3 : y < tall ? 3 : 2), y, z, "bone_block");
                        b.set(side, tall + (i % 2), z, "bone_block[axis=x]");
                    }
                }
                for (int z = -6; z <= 5; z++) b.set(0, z < -4 || z > 4 ? 4 : 6, z, "bone_block[axis=z]");
                b.box(-1, 1, 6, 1, 3, 7, "bone_block");
                b.set(-1, 3, 7, "air");
                b.set(1, 3, 7, "air");
                b.set(-1, 4, 6, "bone_block");
                b.set(1, 4, 6, "bone_block");
                for (int x = -1; x <= 1; x += 2) b.set(x, 2, 7, "ochre_froglight");
            }
            case OBELISK -> {
                b.box(-2, 1, -2, 2, 1, 2, wall);
                for (int y = 2; y <= 9; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                    boolean core = x == 0 && z == 0;
                    if (y <= 3 || core || y < 8 && (x == 0 || z == 0)) b.set(x, y, z, core && y == 9 ? Kit.of("gold_block") : (y == 5 || y == 3) ? Kit.of(trim) : wall.at(b.px(x, z), y, b.pz(x, z)));
                }
                b.set(0, 10, 0, "lightning_rod");
                for (Direction f : Kit.SIDES) b.set(f.getStepX() * 2, 2, f.getStepZ() * 2, "candle[candles=3,lit=true]");
            }
            case SWORD -> {
                b.ball(0, 0, 0, 3, 2.4, 3, 0, 0, this.mix("stone*3,cobblestone,mossy_cobblestone,andesite"));
                for (int y = 2; y <= 11; y++) for (int x = -1; x <= 0; x++) b.set(x, y, 0, y < 9 ? "iron_block" : "stripped_dark_oak_log");
                for (int x = -4; x <= 3; x++) b.set(x, 9, 0, x == -4 || x == 3 ? "gold_block" : "waxed_cut_copper");
                b.set(-1, 12, 0, "gold_block");
                b.set(0, 12, 0, "gold_block");
            }
            case HEAD -> {
                Paint rock = this.mix("stone_bricks*2,cracked_stone_bricks,mossy_stone_bricks*2,andesite");
                b.ball(0, 2, 0, 3.4, 5, 3.4, 0, 0, rock);
                for (int side = -1; side <= 1; side += 2) {
                    b.set(side * 2, 4, 2, "air");
                    b.set(side * 1, 4, 3, "air");
                    b.set(side * 1, 4, 2, "deepslate");
                    b.set(side * 4, 4, 0, "stone_bricks");
                    b.set(side * 4, 3, 0, "stone_brick_wall");
                }
                for (int y = 2; y <= 4; y++) b.set(0, y, 4, "stone_bricks");
                for (int x = -1; x <= 1; x++) b.set(x, 1, 3, "deepslate");
                for (int x = -2; x <= 2; x++) b.set(x, 5, 3, "chiseled_stone_bricks");
                b.set(-2, 7, 0, "moss_block");
                b.set(0, 7, -1, "moss_block");
                b.set(1, 6, 2, "moss_carpet");
            }
            case BEACON -> {
                b.drum(0, 0, -1, 2.6, 1, 1, stone);
                b.drum(0, 0, -1, 1.5, 2, 7, wall);
                b.drum(0, 0, -1, 2.5, 8, 8, trim);
                b.drum(0, 0, 1.5, 2.5, 9, 9, this.s.rail);
                b.drum(0, 0, -1, 1.3, 9, 9, "netherrack");
                b.set(0, 10, 0, "campfire[lit=true,signal_fire=true]");
                for (Direction f : Kit.SIDES) b.set(f.getStepX(), 10, f.getStepZ(), "fire");
            }
            case BELL -> {
                String post = this.s.frame == null ? trim : this.s.frame;
                for (int x : new int[]{-2, 2}) for (int z : new int[]{-1, 1}) for (int y = 1; y <= 5; y++) b.set(x, y, z, post);
                for (int x = -3; x <= 3; x++) for (int z = -2; z <= 2; z++) b.slab(x, 7 - Math.abs(z) / 2, z, Math.abs(z) == 2 || Math.abs(x) == 3 ? this.s.rake : this.s.roof, Math.abs(z) == 1);
                for (int x = -2; x <= 2; x++) b.set(x, 6, 0, Kit.with(Kit.of(post), "axis", "x"));
                b.set(0, 5, 0, "bell[attachment=ceiling]");
                b.set(-1, 5, 0, "iron_chain");
                b.set(1, 5, 0, "iron_chain");
                b.box(-1, 0, -1, 1, 0, 1, trim);
            }
            case SUNDIAL -> {
                b.drum(0, 0, -1, 4.2, 0, 0, trim);
                b.drum(0, 0, -1, 3.2, 0, 0, wall);
                for (int i = 0; i < 12; i++) {
                    int x = (int) Math.round(Math.cos(i * Math.PI / 6) * 3.7), z = (int) Math.round(Math.sin(i * Math.PI / 6) * 3.7);
                    b.set(x, 0, z, i % 3 == 0 ? "gold_block" : "polished_deepslate");
                }
                for (int k = 0; k <= 3; k++) for (int y = 1; y <= 4 - k; y++) b.set(0, y, k - 1, y == 4 - k ? Kit.facing(Kit.of(Kit.kin(this.s.step.endsWith("brick") ? this.s.step + "s" : this.s.step, "stairs")), Kit.N) : wall.at(0, y, k));
            }
            case ARCH -> {
                Paint old = this.mix("mossy_stone_bricks*2,stone_bricks*2,cracked_stone_bricks,mossy_cobblestone");
                for (int x = -4; x <= 4; x++) for (int y = 1; y <= 9; y++) for (int z = -1; z <= 0; z++) {
                    boolean way = Math.abs(x) <= 2 && y <= (Math.abs(x) == 2 ? 5 : 6);
                    // time has bitten into one side of it
                    if (way || y > 7 && x > 1 - this.dice.nextInt(2)) continue;
                    b.set(x, y, z, Math.abs(x) <= 2 && y == 7 ? Kit.of("chiseled_stone_bricks") : old.at(b.px(x, z), y, b.pz(x, z)));
                }
                b.set(3, 1, 2, "cracked_stone_bricks");
                b.set(4, 1, 1, "mossy_stone_brick_slab");
                b.set(-3, 5, 1, Kit.with(Kit.of("vine"), "north", "true"));
                b.set(-3, 4, 1, Kit.with(Kit.of("vine"), "north", "true"));
            }
            case CRYSTAL -> {
                b.drum(0, 0, -1, 3.4, 0, 0, "calcite*2,smooth_basalt");
                this.folk.crystal(b, 0, 1, 0, 6);
                for (int i = 0; i < 6; i++) this.folk.crystal(b, (int) Math.round(Math.cos(i * 1.05) * 2.4), 1, (int) Math.round(Math.sin(i * 1.05) * 2.4), 1 + this.dice.nextInt(3));
            }
            case TOTEM -> {
                String[] parts = {"stripped_spruce_log", "bone_block", "red_wool", "carved_pumpkin[facing=south]", "stripped_spruce_log", "brown_wool", "carved_pumpkin[facing=south]", "bone_block", "stripped_spruce_log"};
                for (int y = 0; y < parts.length; y++) b.set(0, y + 1, 0, parts[y]);
                for (int side = -1; side <= 1; side += 2) {
                    b.set(side, 7, 0, "bone_block[axis=x]");
                    b.set(side * 2, 8, 0, "bone_block");
                    b.set(side, 5, 0, "spruce_trapdoor[open=true,facing=" + (side < 0 ? "west" : "east") + "]");
                }
                b.set(0, 10, 0, "skeleton_skull");
                for (Direction f : Kit.SIDES) b.set(f.getStepX() * 2, 1, f.getStepZ() * 2, "bone_block");
            }
            case SHIP -> {
                Paint hull = this.mix("dark_oak_planks*2,spruce_planks,stripped_dark_oak_wood");
                for (int x = -6; x <= 6; x++) {
                    double wide = 2.7 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(x) / 6.6, 2.6)));
                    int low = Math.abs(x) > 4 ? 2 : 1, top = 3 + (x < -3 ? 2 : Math.abs(x) > 5 ? 1 : 0);
                    for (int z = -3; z <= 3; z++) for (int y = low; y <= top; y++) {
                        double w = wide * (y == low ? 0.6 : 1);
                        if (Math.abs(z) > w + 0.3) continue;
                        boolean shell = Math.abs(z) > w - 0.7 || y == low;
                        if (shell) b.set(x, y, z, hull.at(b.px(x, z), y, b.pz(x, z)));
                    }
                }
                for (int y = 2; y <= 9; y++) b.set(1, y, 0, "stripped_spruce_log");
                for (int z = -3; z <= 3; z++) b.set(1, 8, z, "stripped_spruce_log[axis=z]");
                for (int z = -2; z <= 2; z++) for (int y = 5; y <= 7; y++) if (this.dice.nextInt(5) > 0) b.set(1, y, z, z == 0 && y != 6 ? "stripped_spruce_log" : "white_wool");
                b.set(-5, 6, 0, this.s.lamp);
                b.set(3, 0, 3, "grass_block".equals(this.s.turf) ? "moss_block" : this.s.turf);
            }
            case STATUE -> new Grand(this.site, new Brush(this.site.plan, 0, 0, 0, Rotation.NONE)).figure(b.at(0, 1, 0), 1);
            case STONES -> this.folk.henge(b.px(0, 0), b.pz(0, 0), b.oy, 4.3, 7, "stone*2,mossy_cobblestone,andesite,mossy_stone_bricks", this.dice.nextBoolean() ? this.s.lamp : null);
            case WELL -> {
                b.drum(0, 0, 0.9, 1.9, 1, 1, stone);
                for (int y = -5; y <= 0; y++) b.drum(0, 0, -1, 1.9, y, y, (x, _, z) -> Math.abs(x) <= 1 && Math.abs(z) <= 1 && Math.abs(x) + Math.abs(z) < 2 ? Kit.of("water") : stone.at(x, 0, z));
                b.drum(0, 0, -1, 1.9, -6, -6, stone);
                for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 4; y++) b.set(side * 2, y, 0, y == 1 ? stone.at(side, y, 0) : Kit.of(this.s.dark + "_fence"));
                for (int x = -3; x <= 3; x++) for (int z = -2; z <= 2; z++) {
                    if (z == 0) b.slab(x, 7, z, Math.abs(x) == 3 ? this.s.rake : this.s.roof, false);
                    else b.stairs(x, 7 - Math.abs(z), z, Math.abs(x) == 3 || Math.abs(z) == 2 ? this.s.rake : this.s.roof, z < 0 ? Kit.S : Kit.N, false);
                }
                for (int x = -2; x <= 2; x++) b.set(x, 5, 0, "stripped_" + this.s.dark + (this.s.dark.equals("crimson") || this.s.dark.equals("warped") ? "_stem" : "_log") + "[axis=x]");
                for (int y = 3; y <= 4; y++) b.set(0, y, 0, "iron_chain");
                b.set(0, 2, 0, "water_cauldron[level=2]");
            }
            default -> {
                // where the news are read out: steps and a column with something on it
                for (int k = 0; k <= 2; k++) for (int x = k - 2; x <= 2 - k; x++) for (int z = k - 2; z <= 2 - k; z++) b.set(x, 1 + k, z, k == 0 && Math.max(Math.abs(x), Math.abs(z)) == 2 ? Kit.of(Kit.kin(this.s.step.endsWith("brick") ? this.s.step + "s" : this.s.step, "slab")) : wall.at(b.px(x, z), k, b.pz(x, z)));
                for (int y = 3; y <= 6; y++) b.set(0, y, 0, this.s.rail);
                b.set(0, 7, 0, trim);
                for (Direction f : Kit.SIDES) b.set(f.getStepX(), 7, f.getStepZ(), Kit.with(Kit.facing(Kit.of(this.s.step + "_stairs"), f.getOpposite()), "half", "top"));
                b.set(0, 8, 0, this.s.lamp);
            }
        }
    }

    /** bowls one over another */
    private void fountain(Brush b, int r) {
        String rim = this.s.trim, rail = this.s.rail;
        switch (this.dice.nextInt(3)) {
            case 0 -> new Works(this.site).fountain(r);
            case 1 -> {   // four sides, with a column on each corner
                for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                    boolean edge = Math.max(Math.abs(x), Math.abs(z)) == r;
                    b.set(x, 0, z, rim);
                    b.set(x, 1, z, edge ? rim : "water");
                }
                for (int x : new int[]{-r, r}) for (int z : new int[]{-r, r}) {
                    b.set(x, 2, z, rail);
                    b.set(x, 3, z, this.s.lamp);
                }
                for (int y = 1; y <= 3; y++) b.set(0, y, 0, y == 3 ? this.s.trim : rail);
                b.set(0, 4, 0, "water");
            }
            default -> {   // two bowls
                b.drum(0, 0, -1, r + 0.4, 0, 0, rim);
                b.drum(0, 0, r - 0.6, r + 0.4, 1, 1, rim);
                b.drum(0, 0, -1, r - 0.6, 1, 1, "water");
                b.set(0, 1, 0, rim);
                b.set(0, 2, 0, rim);
                for (Direction f : Kit.SIDES) {
                    b.set(f.getStepX(), 3, f.getStepZ(), Kit.with(Kit.facing(Kit.of(this.s.step + "_stairs"), f.getOpposite()), "half", "top"));
                }
                b.set(0, 3, 0, rim);
                b.set(0, 4, 0, rail);
                b.set(0, 5, 0, this.s.lamp);
            }
        }
    }
}
