package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The walls of a city, its towers and gates, and the ways that nobody should know of. Coordinates look from the main square
 * to the main gate, which lies to the south.
 */
final class Ramparts {
    static final int HIGH = 12;
    /** where the towers stand: in the corners of the octagon and in the middle of its sides */
    private static final int[][] TOWERS = {{92, 36}, {92, -36}, {-92, 36}, {-92, -36}, {36, 92}, {-36, 92}, {36, -92}, {-36, -92}, {92, 0}, {-92, 0}, {64, 64}, {-64, 64}, {64, -64}, {-64, -64}};
    /** the same for a capital */
    private static final int[][] GREAT = {{160, 62}, {160, -62}, {-160, 62}, {-160, -62}, {62, 160}, {-62, 160}, {62, -160}, {-62, -160}, {0, -160}, {128, 94}, {-128, 94}, {128, -94}, {-128, -94}, {94, 128}, {-94, 128}, {94, -128}, {-94, -128}, {160, 34}, {160, -34}, {-160, 34}, {34, 160}, {-34, 160}, {32, -160}, {-32, -160}};
    /** the sewer runs along this line, from under the prison to the fields behind the city */
    static final int SEWER = -26, SEWER_FLOOR = -17;
    static final int OUTFALL = -108, THICKET = -109;

    private final int[] covers;

    private final Site site;
    private final Land land;
    private final Brush g;
    private final Style s;
    private final boolean dark;
    private final Paint wall, foot;
    /** how much farther out all this is than in a city; what lies at the west side has a brush of its own */
    private final int shift, wide;
    private final Brush west, ivy;
    /** the walls of our days, each place with its own; null for those of old */
    private final Outline o;
    /** where the sewer runs, how far it goes to the north and to the south */
    private final int sewer, outfall, inward;
    private final int[][] towers;
    private final String step, walk, band, pane, top, masonry, rim;

    Ramparts(Site site, Brush g) {
        this.site = site;
        this.land = site.land;
        this.g = g;
        this.s = site.style;
        this.dark = site.style.grim;
        this.shift = CityShape.shift(site.kind);
        this.o = Outline.of(site.kind, site.plan.seed);
        this.wide = this.o != null ? site.land.radius - 4 : 99 + this.shift;
        boolean great = site.kind == Kind.KINGDOM;
        this.west = this.o != null ? g.at(CityShape.WALL - this.o.out[1], 0, this.o.den) : g.at(-this.shift, 0, great ? 28 : 0);
        this.ivy = this.o != null ? g.at(CityShape.WALL - this.o.out[1], 0, this.o.ivy) : g.at(-this.shift, 0, great ? -14 : 0);
        this.sewer = this.o != null ? this.o.sewer : SEWER;
        this.outfall = this.o != null ? this.o.outfall : OUTFALL - this.shift;
        this.inward = this.o != null ? this.o.out[0] - 16 : 76 + this.shift;
        this.towers = this.o != null ? this.o.towers.toArray(new int[0][]) : great ? GREAT : TOWERS;
        this.covers = this.o != null ? new int[]{this.outfall + 46 + (great ? 40 : 0), this.inward - 46} : great ? new int[]{40, 116} : new int[]{-62, 30};
        Race race = great ? site.race : Race.HUMAN;
        this.wall = site.mix(switch (race) {
            case ELF -> "polished_calcite*3,calcite*2,smooth_quartz,polished_diorite";
            case DWARF -> "deepslate_bricks*3,cracked_deepslate_bricks,polished_deepslate*2,tuff_bricks";
            case ORC -> "stripped_dark_oak_wood*2,dark_oak_wood*2,mud_bricks,cobbled_deepslate";
            case FELINE -> "smooth_red_sandstone*2,red_sandstone*2,cut_red_sandstone,terracotta";
            default -> this.dark ? "polished_blackstone_bricks*3,cracked_polished_blackstone_bricks,blackstone,deepslate_bricks" : "sandstone*2,smooth_sandstone*3,cut_sandstone,polished_calcite_bricks";
        });
        this.foot = site.mix(switch (race) {
            case ELF -> "mossy_stone_bricks*2,stone_bricks,mossy_cobblestone,moss_block";
            case DWARF -> "cobbled_deepslate*2,tuff,polished_tuff";
            case ORC -> "cobblestone*2,cobbled_deepslate,packed_mud,blackstone";
            case FELINE -> "sandstone*2,cut_sandstone,brown_terracotta";
            default -> this.dark ? "blackstone*2,basalt,cobbled_deepslate" : "sandstone*2,cobblestone,andesite,cut_sandstone";
        });
        this.step = switch (race) {
            case ELF -> "smooth_quartz";
            case DWARF -> "deepslate_brick";
            case ORC -> "dark_oak";
            case FELINE -> "smooth_red_sandstone";
            default -> this.dark ? "polished_blackstone_bricks" : "sandstone";
        };
        this.walk = switch (race) {
            case ELF -> "smooth_quartz";
            case DWARF -> "deepslate_tiles";
            case ORC -> "dark_oak_planks";
            case FELINE -> "smooth_red_sandstone";
            default -> this.dark ? "deepslate_tiles" : "smooth_sandstone";
        };
        this.band = switch (race) {
            case ELF -> "waxed_oxidized_cut_copper";
            case DWARF -> "waxed_cut_copper";
            case ORC -> "bone_block";
            case FELINE -> "cyan_terracotta";
            default -> this.dark ? "red_nether_bricks" : "cut_sandstone";
        };
        this.pane = switch (race) {
            case ELF -> "green_stained_glass_pane";
            case FELINE -> "orange_stained_glass_pane";
            default -> this.dark ? "red_stained_glass_pane" : "iron_bars";
        };
        this.top = switch (race) {
            case DWARF -> "deepslate_tiles";
            case ORC -> "dark_oak_planks";
            case FELINE -> "waxed_oxidized_cut_copper";
            default -> this.dark ? "red_nether_bricks" : "waxed_oxidized_cut_copper";
        };
        this.masonry = switch (race) {
            case ELF -> "calcite*2,polished_calcite*2,smooth_quartz";
            case DWARF -> "polished_deepslate*2,deepslate_bricks*3,deepslate_tiles";
            case ORC -> "dark_oak_wood*2,stripped_dark_oak_wood,mud_bricks";
            case FELINE -> "smooth_red_sandstone*2,cut_red_sandstone,red_sandstone";
            default -> this.dark ? "polished_blackstone_bricks*3,cracked_polished_blackstone_bricks,blackstone" : "smooth_sandstone*3,sandstone,cut_sandstone";
        };
        this.rim = switch (race) {
            case ELF -> "smooth_quartz";
            case DWARF -> "polished_deepslate";
            case ORC -> "spruce_planks";
            case FELINE -> "smooth_red_sandstone";
            default -> this.dark ? "polished_blackstone" : "smooth_sandstone";
        };
    }

    /** as far as in a city */
    private double far(int x, int z) {
        return this.o != null ? this.o.past(x, z) + CityShape.WALL : CityShape.far(x, z) - this.shift;
    }

    /** the gates, each with a brush for which it is in the south and the wall 92 blocks away */
    private java.util.List<Brush> gates() {
        java.util.List<Brush> all = new java.util.ArrayList<>();
        for (Outline.Gate gate : CityShape.openings(this.site.kind, this.site.plan.seed)) all.add(this.g.turned(gate.turn()).at(gate.side(), 0, gate.out() - CityShape.WALL));
        return all;
    }

    /** a column as somebody sees it who looks from the city to a gate */
    private int[] before(Outline.Gate gate, int x, int z) {
        int a = switch (gate.turn()) {
            case NONE -> x;
            case CLOCKWISE_90 -> z;
            case CLOCKWISE_180 -> -x;
            case COUNTERCLOCKWISE_90 -> -z;
        }, b = switch (gate.turn()) {
            case NONE -> z;
            case CLOCKWISE_90 -> -x;
            case CLOCKWISE_180 -> -z;
            case COUNTERCLOCKWISE_90 -> x;
        };
        return new int[]{a - gate.side(), b - gate.out() + CityShape.WALL};
    }

    /** Takes the ground of walls and towers, and the way through the gate. */
    void claim() {
        if (this.o != null) this.stagger();
        this.exit(this.g, this.sewer, this.outfall, SEWER_FLOOR);
        int den = Math.round(this.land.soft(this.west.px(-73, 15), this.west.pz(-73, 15)));
        this.exit(this.west, THICKET, 15, den - 9);
        this.bank(this.g, this.sewer - 5, this.outfall + 4, this.sewer + 5, this.outfall + 10, SEWER_FLOOR + 7);
        this.bank(this.west, THICKET + 4, 11, -98, 19, den - 3);
        if (this.o == null) for (int[] t : this.towers) {
            int px = this.g.px(t[0], t[1]), pz = this.g.pz(t[0], t[1]);
            this.land.flatten(px, pz, 8, Math.round(this.land.soft(px, pz)), 12);
        }
        for (Brush q : this.gates()) for (int v = 40; v <= 97; v += 6) this.land.flatten(q.px(0, v), q.pz(0, v), v > 84 ? 7 : 12, 0, v > 84 ? 6 : 14);
        for (Brush q : this.gates()) for (int x = -3; x <= 3; x++) for (int z = 84; z <= 100; z++) this.land.pad(q.px(x, z), q.pz(x, z), 0, Land.STREET);
        // the covers of the sewer lie in small alleys of their own
        for (int cover : this.covers) for (int x = this.sewer - 1; x <= this.sewer + 5; x++) for (int z = cover - 1; z <= cover + 1; z++) if (this.land.use(this.g.px(x, z), this.g.pz(x, z)) == Land.FREE) this.land.use(this.g.px(x, z), this.g.pz(x, z), Land.STREET);
        for (int x = -this.wide; x <= this.wide; x++) for (int z = -this.wide; z <= this.wide; z++) {
            double f = this.far(x, z);
            int px = this.g.px(x, z), pz = this.g.pz(x, z);
            if (f >= 88 && f < 95 && this.land.use(px, pz) == Land.FREE) this.land.use(px, pz, Land.WALL);
            if (this.gate(x, z, 18, 85, 99) && this.land.use(px, pz) != Land.STREET) this.land.pad(px, pz, 0, Land.WALL);
        }
        for (int[] t : this.towers) {
            int pad = Math.round(this.land.soft(this.g.px(t[0], t[1]), this.g.pz(t[0], t[1])));
            for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) if (Math.hypot(x, z) < 7.4) this.land.pad(this.g.px(t[0] + x, t[1] + z), this.g.pz(t[0] + x, t[1] + z), pad, Land.WALL);
            if (this.o == null) continue;
            // before its door the street is as high as its floor
            Direction in = this.o.inward(t[0], t[1]);
            for (int k = 8; k <= 11; k++) for (int a = -1; a <= 1; a++) {
                int x = t[0] + in.getStepX() * k + in.getStepZ() * a, z = t[1] + in.getStepZ() * k + in.getStepX() * a;
                if (this.land.use(this.g.px(x, z), this.g.pz(x, z)) == Land.FREE) this.land.pad(this.g.px(x, z), this.g.pz(x, z), pad, Land.STREET);
            }
        }
        if (this.o != null) this.land.ease(0.88F);
    }

    /** The ground of the towers: neighbours never stand so far over each other that the walk between them could not be climbed. */
    private void stagger() {
        int n = this.towers.length;
        float[] high = new float[n];
        for (int i = 0; i < n; i++) high[i] = this.land.soft(this.g.px(this.towers[i][0], this.towers[i][1]), this.g.pz(this.towers[i][0], this.towers[i][1]));
        for (int t = 0; t < 80; t++) {
            for (int i = 0; i < n; i++) {
                int[] a = this.towers[i];
                for (int j = 0; j < n; j++) {
                    double far = Math.hypot(a[0] - this.towers[j][0], a[1] - this.towers[j][1]);
                    if (i == j || far > 44) continue;
                    float most = (float) Math.max(0, (far - 17) * 0.75), gap = high[i] - high[j];
                    if (Math.abs(gap) <= most) continue;
                    float move = (Math.abs(gap) - most) / 2 * Math.signum(gap);
                    high[i] -= move;
                    high[j] += move;
                }
                // the gates are as high as the square
                for (Outline.Gate gate : this.o.gates) {
                    int[] p = Outline.local(gate.turn(), gate.side(), gate.out());
                    double far = Math.hypot(a[0] - p[0], a[1] - p[1]);
                    if (far < 60) high[i] = (float) Math.clamp(high[i], -Math.max(0, (far - 26) * 0.75), Math.max(0, (far - 26) * 0.75));
                }
            }
        }
        for (int i = 0; i < n; i++) this.land.flatten(this.g.px(this.towers[i][0], this.towers[i][1]), this.g.pz(this.towers[i][0], this.towers[i][1]), 8, Math.round(high[i]), 12);
    }

    /** whether a column is before one of the gates, no farther to its side and so far out */
    private boolean gate(int x, int z, int side, int from, int to) {
        for (Outline.Gate gate : CityShape.openings(this.site.kind, this.site.plan.seed)) {
            int[] p = this.before(gate, x, z);
            if (Math.abs(p[0]) <= side && p[1] >= from && p[1] <= to) return true;
        }
        return false;
    }

    /** the ends of the tunnels in the fields have ground of their own */
    private void exit(Brush g, int x, int z, int least) {
        int px = g.px(x, z), pz = g.pz(x, z);
        // out there the ground is nearly as the world made it
        int pad = Math.max(Math.round(this.o == null ? this.land.soft(px, pz) : Math.clamp(this.land.soft(px, pz), this.land.raw(px, pz) - 6, this.land.raw(px, pz) + 4)), Math.max(least, this.land.sea + 1));
        if (this.o != null) {
            // not a hill from which one could step onto the walls
            double far = Math.hypot(px, pz), in = (far - 17) / far;
            pad = Math.min(pad, Math.max(Math.round(this.land.soft((int) (px * in), (int) (pz * in))) + 13, this.land.sea + 1));
        }
        for (int a = -3; a <= 3; a++) for (int c = -3; c <= 3; c++) this.land.pad(g.px(x + a, z + c), g.pz(x + a, z + c), pad, Land.PROP);
    }

    /** earth over a tunnel where the hills are too low to hide it */
    private void bank(Brush g, int x0, int z0, int x1, int z1, int least) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int px = g.px(x, z), pz = g.pz(x, z);
            if (this.land.use(px, pz) == Land.FREE && this.land.raw(px, pz) < least) this.land.pad(px, pz, least, Land.PROP);
        }
    }

    /** the side of a block that looks out of the city */
    private Direction out(int x, int z) {
        if (this.o != null) return this.o.outside(x, z);
        double a = Math.abs(x), b = Math.abs(z);
        return a > b ? x > 0 ? Kit.E : Kit.W : z > 0 ? Kit.S : Kit.N;
    }

    /** how far it is to the middle of the closest tower */
    private double tower(int x, int z) {
        double best = 1e9;
        for (Outline.Gate gate : CityShape.openings(this.site.kind, this.site.plan.seed)) {
            int[] p = this.before(gate, x, z);
            best = Math.min(best, Math.min(Math.hypot(p[0] - 12, p[1] - 93), Math.hypot(p[0] + 12, p[1] - 93)));
        }
        for (int[] t : this.towers) best = Math.min(best, Math.hypot(x - t[0], z - t[1]));
        return best;
    }

    /** The curtain walls. The ground has to be settled. */
    void curtain() {
        String stair = this.step, rail = this.s.rail;
        for (int x = -this.wide; x <= this.wide; x++) for (int z = -this.wide; z <= this.wide; z++) {
            double f = this.far(x, z);
            int px = this.g.px(x, z), pz = this.g.pz(x, z);
            if (f < 88.6 || f >= 95.4 || this.land.use(px, pz) == Land.STREET) continue;
            int y = this.land.level(px, pz), top = y + HIGH;
            // towers and gate are standing already
            double tower = this.tower(x, z);
            if (tower <= 5.9 || this.gate(x, z, 6, 86, 999)) continue;
            Brush b = new Brush(this.site.plan, px, y, pz, this.g.turn);
            Direction out = this.out(x, z);
            int along = out.getAxis() == Direction.Axis.X ? z : x;
            boolean rib = Math.floorMod(along, 12) == 6;
            if (f < 93) {
                for (int q = -2; q <= HIGH; q++) b.set(0, q, 0, q == HIGH ? Kit.of(this.walk) : q <= 2 ? this.foot.at(px, q, pz) : q == 8 ? Kit.of(this.band) : this.wall.at(px, y + q, pz));
                if (tower < 6.6) continue;
                for (int q = 1; q <= 4; q++) b.air(0, HIGH + q, 0);
                if (f < 89.6) b.set(0, HIGH + 1, 0, rail);
                if (f >= 92 && Math.floorMod(along, 6) == 3) for (int q = 4; q <= 5; q++) b.set(0, q, 0, this.pane);
            } else if (f < 94) {
                // the parapet stands out over the wall
                if (rib) for (int q = -2; q < HIGH - 1; q++) b.set(0, q, 0, this.foot.at(px, q, pz));
                b.stairs(0, HIGH - 1, 0, stair, out.getOpposite(), true);
                b.set(0, HIGH, 0, this.wall.at(px, top, pz));
                b.set(0, HIGH + 1, 0, this.wall.at(px, top + 1, pz));
                if (Math.floorMod(along, 4) < 2) {
                    b.set(0, HIGH + 2, 0, this.wall.at(px, top + 2, pz));
                    if (this.dark && Math.floorMod(along, 4) == 0) {
                        b.set(0, HIGH + 3, 0, this.s.rail);
                        b.set(0, HIGH + 4, 0, "iron_chain");
                    }
                }
                if (rib && !this.dark) b.set(0, HIGH + 3, 0, "lantern");
            } else if (rib) for (int q = -2; q <= 4; q++) b.set(0, q, 0, q == 4 ? Kit.facing(Kit.of(Kit.kin(stair, "stairs")), out.getOpposite()) : this.foot.at(px, q, pz));
        }
        if (this.o != null) {
            this.colours();
            return;
        }
        if (this.shift > 0) {
            this.pennants();
            return;
        }
        // cloth on the outside, over every other rib
        for (int[] c : new int[][]{{92, 18}, {92, -18}, {-92, 18}, {18, -92}, {-18, -92}, {18, 92}, {-18, 92}}) {
            Direction out = this.out(c[0], c[1]);
            int x = c[0] + out.getStepX() * 3, z = c[1] + out.getStepZ() * 3, y = this.land.level(this.g.px(c[0], c[1]), this.g.pz(c[0], c[1]));
            Brush b = this.g.at(x, y, z);
            if (b.free(0, 9, 0) || b.get(0, 9, 0) == null) b.set(0, 9, 0, Kit.facing(Kit.of(this.s.banner + "_wall_banner"), out));
        }
        this.guards();
    }

    /** one can walk on from here, and is not between two steps that nobody climbs */
    private boolean leads(BlockPos from) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>(java.util.Set.of(from));
        java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>(seen);
        while (!open.isEmpty() && seen.size() < 40) {
            BlockPos p = open.poll();
            for (Direction f : Kit.SIDES) for (int up = -1; up <= 1; up++) {
                BlockPos q = p.relative(f).above(up);
                if (seen.contains(q) || !this.site.plan.free(q.getX(), q.getY(), q.getZ()) || !this.site.plan.free(q.getX(), q.getY() + 1, q.getZ()) || this.site.plan.free(q.getX(), q.getY() - 1, q.getZ())) continue;
                if (up == 1 && !this.site.plan.free(p.getX(), p.getY() + 2, p.getZ())) continue;
                seen.add(q);
                open.add(q);
            }
        }
        return seen.size() >= 40;
    }

    /** cloth on the outside of every straight piece of the walls, and guards on the walk behind it */
    private void colours() {
        int guards = 0, n = this.o.points.length;
        for (int k = 0; k < n; k++) {
            int[] p = this.o.points[k], q = this.o.points[(k + 1) % n];
            double far = Math.hypot(q[0] - p[0], q[1] - p[1]);
            boolean straight = p[0] == q[0] || p[1] == q[1];
            for (double t = 14; t < far - 8; t += 22) {
                int x = (int) Math.round(p[0] + (q[0] - p[0]) * t / far), z = (int) Math.round(p[1] + (q[1] - p[1]) * t / far);
                if (this.gate(x, z, 20, 80, 110) || this.tower(x, z) < 8) continue;
                Direction out = this.out(x, z);
                int y = this.land.level(this.g.px(x, z), this.g.pz(x, z));
                Brush b = this.g.at(x + out.getStepX() * 3, y, z + out.getStepZ() * 3);
                if (straight && b.free(0, 9, 0) && b.solid(-out.getStepX(), 9, -out.getStepZ())) b.set(0, 9, 0, Kit.facing(Kit.of(this.s.banner + "_wall_banner"), out));
                int gx = this.g.px(x - out.getStepX() * 2, z - out.getStepZ() * 2), gz = this.g.pz(x - out.getStepX() * 2, z - out.getStepZ() * 2);
                y = this.land.level(gx, gz) + HIGH + 1;
                if (guards < (this.shift > 0 ? 9 : 6) && k % 2 == 0 && this.site.plan.free(gx, y, gz) && this.site.plan.solid(gx, y - 1, gz) && this.leads(new BlockPos(gx, y, gz))) {
                    this.site.post(new BlockPos(gx, y, gz), Job.GUARD, 6, -1);
                    guards++;
                }
            }
        }
    }

    /** the same on the longer walls of a capital */
    private void pennants() {
        int w = CityShape.wall(this.site.kind);
        for (Rotation turn : Rotation.values()) {
            Brush q = this.g.turned(turn);
            boolean gate = java.util.Arrays.asList(CityShape.gates(this.site.kind)).contains(turn);
            for (int a : new int[]{-46, -18, 18, 46}) {
                int px = q.px(a, w), pz = q.pz(a, w), y = this.land.level(px, pz);
                Brush b = q.at(a, y, w + 3);
                if (b.free(0, 9, 0)) b.set(0, 9, 0, Kit.facing(Kit.of(this.s.banner + "_wall_banner"), Kit.S));
                px = q.px(a, w - 2);
                pz = q.pz(a, w - 2);
                y = this.land.level(px, pz) + HIGH + 1;
                if ((gate ? Math.abs(a) == 46 : a == 18) && this.site.plan.free(px, y, pz) && this.site.plan.solid(px, y - 1, pz)) this.site.post(new BlockPos(px, y, pz), Job.GUARD, 6, -1);
            }
        }
    }

    private void guards() {
        // on the walk of the walls, between the towers
        for (int[] c : new int[][]{{90, 18}, {-90, -18}, {18, -90}, {-18, 90}, {50, 76}, {-50, 76}}) {
            int x = c[0], z = c[1], px = this.g.px(x, z), pz = this.g.pz(x, z), y = this.land.level(px, pz) + HIGH + 1;
            if (this.site.plan.free(px, y, pz) && this.site.plan.solid(px, y - 1, pz)) this.site.post(new BlockPos(px, y, pz), Job.GUARD, 6, -1);
        }
    }

    /** round towers with a room on every floor; the fourth opens to the walk on the walls */
    void towers() {
        if (this.o != null) {
            // which of them have a roof and which a platform is not the same everywhere
            int flat = 2 + this.site.dice.nextInt(4);
            for (int i = 0; i < this.towers.length; i++) this.tower(this.towers[i][0], this.towers[i][1], i, 4, i % flat == 1 ? 0 : 1.5);
            for (Outline.Gate gate : this.o.gates) for (int side = -1; side <= 1; side += 2) {
                int[] at = Outline.local(gate.turn(), gate.side() + side * 12, gate.out() + 1);
                this.tower(at[0], at[1], 20 + side, 6, 2);
            }
            return;
        }
        for (int i = 0; i < this.towers.length; i++) this.tower(this.towers[i][0], this.towers[i][1], i, 4, i < 8 || i > 9 ? 1.5 : 0);
        for (Rotation turn : CityShape.gates(this.site.kind)) for (int side = -1; side <= 1; side += 2) {
            int z = 93 + this.shift;
            this.tower(turn == Rotation.NONE ? side * 12 : turn == Rotation.CLOCKWISE_90 ? -z : z, turn == Rotation.NONE ? z : side * 12, 20 + side, 6, 2);
        }
    }

    /** its door looks to the city. @param pitch of the roof, or 0 for a platform with merlons */
    private void tower(int cx, int cz, int i, int floors, double pitch) {
        Direction out = this.o != null ? this.o.inward(cx, cz).getOpposite() : Math.abs(cx) > Math.abs(cz) ? cx > 0 ? Kit.E : Kit.W : cz > 0 ? Kit.S : Kit.N;
        Rotation turn = switch (out) {
            case NORTH -> Rotation.NONE;
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            default -> Rotation.COUNTERCLOCKWISE_90;
        };
        int pad = this.land.pad(this.g.px(cx, cz), this.g.pz(cx, cz));
        Brush b = new Brush(this.site.plan, this.g.px(cx, cz), pad, this.g.pz(cx, cz), this.g.turn.getRotated(turn)).at(-8, 0, -8);
        Lot lot = new Lot(b, 17, 17, this.site.houses++, this.site.dice);
        House h = new House(this.site, this.s, lot, 8);
        double r = 5.6;
        double[] radii = new double[floors];
        java.util.Arrays.fill(radii, r);
        if (floors == 4) radii[3] = r + 0.6;
        h.shutters = false;
        h.path = false;
        h.wall = this.masonry;
        h.upper = h.wall;
        h.roof = this.top;
        h.rake = this.rim;
        h.pitch = pitch;
        h.round(8, 8, pitch == 0 ? House.Cover.FLAT : House.Cover.CONE, radii).shell();
        // where the walls come in there are openings on the fourth floor, three blocks broad
        int ox = this.g.px(cx, cz), oz = this.g.pz(cx, cz);
        if (this.o == null) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            double n = Math.hypot(dx, dz), f = n == 0 ? 0 : this.far((int) Math.round(ox + dx * 9 / n), (int) Math.round(oz + dz * 9 / n));
            if (f >= 88 && f <= 93.4) this.opening(h, b, ox, oz, dx, dz, n, 8);
        }
        else {
            // the walls come in from anywhere: where the middle of their walk is
            double[] off = new double[72];
            for (int a = 0; a < 72; a++) off[a] = Math.abs(this.o.pastPlan(Math.round(ox + Math.cos(a * Math.PI / 36) * 9), Math.round(oz + Math.sin(a * Math.PI / 36) * 9)) + CityShape.WALL - 91.2);
            for (int a = 0; a < 72; a++) {
                boolean best = off[a] < 1.6;
                for (int k = 1; k <= 7 && best; k++) best = off[a] < off[(a + k) % 72] || off[a] == off[(a + k) % 72] && off[a] <= off[(a + 72 - k) % 72];
                for (int k = 1; k <= 7 && best; k++) best = off[a] <= off[(a + 72 - k) % 72];
                if (best) this.opening(h, b, ox, oz, Math.cos(a * Math.PI / 36), Math.sin(a * Math.PI / 36), 1, 8.6);
            }
        }
        h.stairs();
        for (int k = 0; k < h.reached; k++) {
            Room room = h.rooms[k];
            if (k == 0) {
                room.barrels("barracks");
                room.chest("barracks");
            } else if (k < 3) {
                room.bed(false, true);
                if (k == 1) room.bed(false, true);
                room.barrels("barracks");
            } else room.thing("target", false);
        }
        h.light();
        if (h.reached >= 4) h.rooms[3].work(Job.GUARD, i % 2 == 0 ? 5 : 14, 8, 8);
        this.site.doors.add(b.pos(8, 1, 15));
        this.site.building(lot).is("tower").door = b.pos(8, 1, 15);
    }

    /** a way out of the fourth floor of a tower, to the walk on the walls */
    private void opening(House h, Brush b, int ox, int oz, double dx, double dz, double n, double end) {
        for (int x = 0; x < 17; x++) for (int z = 0; z < 17; z++) {
            int px = b.px(x, z) - ox, pz = b.pz(x, z) - oz;
            double along = (px * dx + pz * dz) / n, off = Math.abs(px * dz - pz * dx) / n;
            if (along < 2.5 || along > end || off > 1.3) continue;
            h.rooms[3].keep(x, z);
            if (along > 4) for (int q = 1; q <= (off < 0.8 ? 3 : 2); q++) if (b.get(x, HIGH + q, z) != null) b.air(x, HIGH + q, z);
        }
    }

    // ---- the main gate

    void gate() {
        boolean main = true;
        for (Brush q : this.gates()) {
            this.gate(q.at(0, 0, CityShape.WALL), main);
            main = false;
        }
    }

    private void gate(Brush b, boolean main) {
        // a block of stone between the two towers with the way through it
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 5; z++) for (int y = 0; y <= 19; y++) {
            boolean way = Math.abs(x) <= CityShape.GATE && y > 0 && y <= CityShape.GATE_HIGH - (Math.abs(x) == CityShape.GATE && z != 0 ? 1 : 0);
            boolean room = Math.abs(x) <= 5 && z > -5 && z < 4 && y > 8 && y < 13 && y != 8, roof = y >= 14;
            if (way) b.air(x, y, z);
            else if (y == 0) b.set(x, y, z, "polished_andesite");
            else if (room) b.set(x, y, z, y == 9 ? Kit.AIR : Kit.AIR);
            else if (roof) {
                boolean rim = z == -6 || z == 5 || Math.abs(x) == 6;
                if (y == 14) b.set(x, y, z, this.walk);
                else if (y == 15 && rim || y == 16 && rim && Math.floorMod(x + z, 4) < 2) b.set(x, y, z, this.wall.at(x, y, z));
            } else b.set(x, y, z, y <= 2 ? this.foot.at(x, y, z) : this.wall.at(x, y, z));
        }
        // the portcullis hangs in its slot: one row of it can always be seen
        BlockState bars = Kit.with(Kit.gate.get(), "axis", "x");
        for (int x = -CityShape.GATE; x <= CityShape.GATE; x++) {
            b.set(x, CityShape.GATE_HIGH, 0, Kit.with(bars, "bottom", "true"));
            for (int z : new int[]{-5, 4}) if (Math.abs(x) == CityShape.GATE) b.stairs(x, CityShape.GATE_HIGH, z, this.step, x < 0 ? Kit.W : Kit.E, true);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int z : new int[]{-6, 5}) {
                b.set(side * 3, 1, z + (z > 0 ? 1 : -1), this.s.rail);
                b.set(side * 3, 2, z + (z > 0 ? 1 : -1), this.s.lamp);
            }
            for (int q = 7; q <= 11; q += 2) b.set(side * 3, q, 6, q == 11 ? Kit.facing(Kit.of(this.s.banner + "_wall_banner"), Kit.S) : Kit.AIR);
            // the room over the way reaches the towers
            for (int x = 5; x <= 7; x++) for (int q = 9; q <= 10; q++) if (b.get(side * x, q, -1) != null && !b.free(side * x, q, -1)) b.air(side * x, q, -1);
        }
        b.set(0, 11, 6, Kit.facing(Kit.of((this.dark ? "red" : "yellow") + "_wall_banner"), Kit.S));
        for (int x = -5; x <= 5; x++) for (int z = -4; z <= 3; z++) b.set(x, 8, z, "spruce_planks");
        for (int x = -4; x <= 4; x += 4) b.lamp(x, 12, 0, this.s.lamp, 0);
        for (int x = -2; x <= 2; x++) b.set(x, 8, 0, x % 2 == 0 ? "iron_block" : "iron_bars");
        b.set(-4, 9, 2, "target");
        b.set(4, 9, 2, "barrel[facing=up]");
        // four guards, two of them outside
        this.site.post(b.pos(-4, 1, 8), Job.GUARD, 1, -1);
        this.site.post(b.pos(4, 1, 8), Job.GUARD, 1, -1);
        if (!main) return;
        this.site.post(b.pos(-4, 1, -9), Job.GUARD, 2, -1);
        this.site.post(b.pos(4, 1, -9), Job.GUARD, 2, -1);
    }

    // ---- ways for thieves

    /** ivy on a dark stretch of wall, and a ladder on the other side */
    void ivy() {
        for (int z = -21; z <= -17; z++) {
            int x = -95;
            int y = this.land.level(this.ivy.px(-92, z), this.ivy.pz(-92, z));
            Brush b = this.ivy.at(0, y, 0);
            // no ledge here: some stones of the parapet have fallen
            for (int q = HIGH - 1; q <= HIGH + 4; q++) b.air(-94, q, z);
            for (int q = HIGH - 1; q <= HIGH + 4; q++) b.air(-93, q, z);
            for (int q = HIGH + 1; q <= HIGH + 4; q++) b.air(-92, q, z);
            for (int q = -4; q <= HIGH + 1; q++) {
                b.air(x, q, z);
                b.air(-94, q, z);
                b.set(-93, q, z, q <= HIGH ? "vine[west=false,east=true]" : "air");
            }
            for (int q = -5; q <= 1; q++) if (q <= 0) b.set(-94, q, z, Kit.of(this.s.turf));
            for (int q = 1; q <= HIGH + 1; q++) if (z == -19) b.set(-88, q, z, q <= HIGH + 1 ? "ladder[facing=east]" : "air");
            if (z == -19) {
                for (int q = 0; q <= HIGH; q++) b.set(-89, q, z, this.wall.at(-89, q, z));
                b.air(-89, HIGH + 1, z);
                b.air(-89, HIGH + 2, z);
            }
        }
        this.site.ivy = new BlockPos(this.ivy.px(-96, -19), this.land.level(this.ivy.px(-96, -19), this.ivy.pz(-96, -19)) + 1, this.ivy.pz(-96, -19));
    }

    /** From a dry well in the fields, under the walls, to the slums and to the prison. */
    void sewer() {
        Paint brick = this.site.mix("mossy_stone_bricks*2,stone_bricks,cracked_stone_bricks,mossy_cobblestone"), floor = this.site.mix("mud_bricks,packed_mud,mossy_cobblestone,cobblestone");
        int y = SEWER_FLOOR, from = this.outfall, to = this.inward;
        for (int z = from - 2; z <= to + 1; z++) for (int x = -3; x <= 3; x++) for (int q = y - 1; q <= y + 5; q++) {
            boolean end = z == from - 2 || z == to + 1;
            boolean in = !end && Math.abs(x) <= 2 && q > y - 1 && q <= y + (Math.abs(x) == 2 ? 3 : 4);
            if (!in) this.g.set(this.sewer + x, q, z, brick.at(x, q, z));
            else if (q == y) this.g.set(this.sewer + x, q, z, x == 0 ? Kit.of("water") : floor.at(x, q, z));
            else this.g.set(this.sewer + x, q, z, Math.floorMod(z, 9) == 0 && q == y + 3 && Math.abs(x) == 2 ? brick.at(x, q, z) : Kit.AIR);
        }
        for (int z = from + 6; z < to; z += 18) this.g.set(this.sewer + 2, y + 2, z + 4, "soul_wall_torch[facing=west]");
        for (int z = from + 10; z < to; z += 14) this.g.set(this.sewer - 2, y + 1, z, this.site.dice.nextBoolean() ? "brown_mushroom" : "cobweb");
        this.g.store(this.sewer - 2, y + 1, -40, "chest", Kit.E, "smugglers");
        this.g.set(this.sewer - 2, y + 1, -39, "candle[candles=3,lit=true]");
        // the well outside
        this.shaft(this.sewer, from, y, true);
        // two covers in the streets of the slums
        for (int cover : this.covers) this.shaft(this.sewer + 2, this.o == null ? cover : this.outdoors(cover), y, false);
    }

    /** Behind an old copper door of the sewer: the hall of those who live by night. Only in places of our days. */
    void guild() {
        if (!Places.modern(this.site.plan.seed)) return;
        int y = SEWER_FLOOR;
        // its door is in the east wall of the sewer
        Brush b = this.g.at(this.sewer + 4, y, 0);
        Paint brick = this.site.mix("deepslate_bricks*2,cracked_deepslate_bricks,polished_blackstone_bricks,mud_bricks"), floor = this.site.mix("dark_oak_planks*3,spruce_planks,packed_mud");
        for (int x = -1; x <= 18; x++) for (int z = -9; z <= 9; z++) for (int q = -1; q <= 6; q++) {
            boolean hall = x >= 1 && x <= 17 && Math.abs(z) <= 8, in = hall && q >= 1 && q <= 5;
            if (x < 1 && (Math.abs(z) > 1 || q > 3)) continue;
            if (in) b.set(x, q, z, Kit.AIR);
            else b.set(x, q, z, hall && q == 0 ? floor.at(x, q, z) : brick.at(x, q, z));
        }
        for (int x = -1; x <= 0; x++) for (int q = 1; q <= 2; q++) b.air(x, q, 0);
        b.door(0, 1, 0, "waxed_oxidized_copper_door", Kit.W, false);
        b.set(-1, 0, 0, "mud_bricks");
        for (int x : new int[]{5, 13}) for (int z : new int[]{-5, 5}) {
            for (int q = 1; q <= 5; q++) b.set(x, q, z, q == 1 || q == 5 ? "chiseled_deepslate" : "polished_basalt");
            for (Direction f : Kit.SIDES) b.set(x + f.getStepX(), 4, z + f.getStepZ(), Kit.facing(Kit.of("soul_wall_torch"), f));
        }
        // a pit of coals to sit around
        b.box(8, 0, -1, 10, 0, 1, "deepslate_bricks");
        b.set(9, 0, 0, "campfire[lit=true]");
        for (Direction f : Kit.SIDES) b.set(9 + f.getStepX() * 3, 1, f.getStepZ() * 3, Kit.facing(Kit.of("dark_oak_stairs"), f));
        b.lamp(9, 5, -5, "lantern", 1);
        b.lamp(9, 5, 5, "lantern", 1);
        // the counter of the one who buys what nobody has seen
        for (int z = -4; z <= 4; z++) if (z != 0) b.set(15, 1, z, Math.abs(z) == 4 ? "barrel[facing=up]" : "dark_oak_slab[type=top]");
        b.set(15, 2, 2, "candle[lit=true,candles=3]");
        b.set(15, 2, -2, "decorated_pot");
        b.set(15, 2, -3, "gold_block");
        b.store(17, 1, -3, "chest", Kit.W, "thieves");
        b.store(17, 1, 3, "chest", Kit.W, "thieves");
        b.store(17, 1, 2, "barrel", Kit.W, "smugglers");
        for (int q = 1; q <= 3; q++) for (int z = -2; z <= 2; z++) if (z != 2 || q > 1) b.set(17, q, z, q == 3 ? "bookshelf" : (z & 1) == 0 ? "barrel[facing=west]" : "chiseled_bookshelf[facing=west]");
        // beds, and what one needs to learn the trade
        for (int i = 0; i < 4; i++) {
            BlockPos bed = b.bed(3 + i * 3, 1, 7, "gray", Kit.S);
            this.site.beds.add(new Site.Bed(bed, -7, false));
            b.set(4 + i * 3, 1, 8, i % 2 == 0 ? "barrel[facing=up]" : "crafting_table");
        }
        for (int x = 3; x <= 13; x += 4) {
            b.set(x, 1, -8, "dark_oak_fence");
            b.set(x, 2, -8, "target");
        }
        b.set(5, 1, -8, "cartography_table");
        b.set(9, 1, -8, "loom[facing=south]");
        b.set(15, 1, -8, "grindstone[face=floor]");
        b.store(16, 1, 8, "chest", Kit.N, "smugglers");
        for (int x = 2; x <= 16; x++) for (int z = -7; z <= 6; z++) if (b.free(x, 1, z) && Math.hypot(x - 9, z) > 2 && Math.hypot(x - 9, z) < 5 && Math.abs(x - 9) < 4) b.set(x, 1, z, (x + z & 1) == 0 ? "purple_carpet" : "black_carpet");
        this.site.guild = b.pos(5, 1, 0);
        this.site.post(b.pos(16, 1, 0), Job.BEGGAR, 9, -7);
        // a mark on the wall of the sewer, for those who know
        this.g.set(this.sewer + 2, y + 3, 1, "soul_wall_torch[facing=west]");
    }

    /** 1 for the east and -1 for the west if there is water enough before that wall, or 0 */
    private int harbour;

    /** the walls in the east or in the west, as if they were 92 blocks away */
    private Brush side(int side) {
        return this.o != null ? this.g.at(side > 0 ? this.o.out[3] - CityShape.WALL : CityShape.WALL - this.o.out[1], 0, side > 0 ? -this.o.mid[3] : this.o.mid[1]) : this.g.at(side * this.shift, 0, 0);
    }

    /** Looks for a shore, and levels a quay on it. */
    void shore() {
        for (int side : this.o == null && this.shift > 0 ? new int[]{1} : new int[]{1, -1}) {
            Brush g = this.side(side);
            int wet = 0, all = 0;
            for (int x = 98; x <= 120; x += 2) for (int z = -46; z <= -22; z += 2) {
                all++;
                if (this.land.wet(g.px(side * x, z), g.pz(side * x, z))) wet++;
            }
            // no harbour under a cliff
            if (wet < all * 0.6 || this.land.soft(g.px(side * 95, -34), g.pz(side * 95, -34)) > this.land.sea + 7) continue;
            this.harbour = side;
            for (int x = 99; x <= 105; x++) for (int z = -48; z <= -20; z++) this.land.pad(g.px(side * x, z), g.pz(side * x, z), this.land.sea, Land.PROP);
            // the water before the quay stays water
            for (int x = 106; x <= 122; x++) for (int z = -52; z <= -16; z++) {
                int px = g.px(side * x, z), pz = g.pz(side * x, z);
                if (this.land.wet(px, pz)) this.land.pad(px, pz, Math.min(Math.round(this.land.raw(px, pz)), this.land.sea - 2), this.o == null ? Land.KEEP : Land.PROP);
                else if (this.o != null && this.land.use(px, pz) == Land.FREE) this.land.use(px, pz, Land.PROP);
            }
            return;
        }
    }

    /** piers with boats, a crane and a shed before the wall */
    void docks() {
        if (this.harbour == 0) return;
        int side = this.harbour, y = this.land.sea;
        Brush b = this.side(side).at(0, y, 0);
        String wood = this.dark ? "dark_oak" : "spruce";
        Paint quay = this.site.mix(this.dark ? "polished_blackstone_bricks*2,blackstone,cobbled_deepslate" : "stone_bricks*2,cobblestone,andesite,sandstone");
        for (int x = 99; x <= 105; x++) for (int z = -48; z <= -20; z++) {
            for (int q = -4; q <= 0; q++) b.set(side * x, q, z, quay.at(side * x, q, z));
            for (int q = 1; q <= 5; q++) b.air(side * x, q, z);
        }
        for (int i = 0; i < 3; i++) {
            int z = -45 + i * 11;
            for (int x = 106; x <= 120; x++) for (int c = 0; c <= 2; c++) {
                b.set(side * x, 0, z + c, wood + "_planks");
                for (int q = 1; q <= 3; q++) b.air(side * x, q, z + c);
                if (c != 1 && x % 5 == 4) for (int q = -9; q <= 1; q++) b.set(side * x, q, z + c, q < 0 ? wood + "_log" : wood + "_fence");
            }
            b.set(side * 120, 2, z, this.s.lamp);
            b.set(side * 107, 1, z, "barrel[facing=up]");
            for (int k = 0; k < 2; k++) this.site.plan.beasts.add(new Plan.Beast(b.pos(side * (111 + k * 5), 0, z + (k == 0 ? -2 : 4)), wood + "_boat"));
        }
        // the shed
        for (int x = 100; x <= 104; x++) for (int z = -39; z <= -36; z++) {
            boolean post = (x == 100 || x == 104) && (z == -39 || z == -36);
            if (post) for (int q = 1; q <= 3; q++) b.set(side * x, q, z, wood + "_fence");
            b.slab(side * x, 4, z, x == 100 || x == 104 ? wood + "_planks" : this.dark ? "deepslate_tiles" : "bricks", false);
        }
        b.store(side * 101, 1, -39, "barrel", Kit.S, "shop_food");
        b.store(side * 103, 1, -39, "chest", Kit.S, "smugglers");
        b.set(side * 102, 1, -39, "barrel[facing=up]");
        b.set(side * 102, 2, -39, "barrel[facing=south]");
        // the crane
        for (int q = 1; q <= 7; q++) b.set(side * 105, q, -28, "stripped_" + wood + "_log");
        for (int k = 0; k <= 5; k++) b.set(side * (104 + k), 8, -28, "stripped_" + wood + "_log[axis=x]");
        for (int q = 5; q <= 7; q++) b.set(side * 109, q, -28, "iron_chain");
        b.set(side * 109, 4, -28, "barrel[facing=up]");
        for (int z = -46; z <= -22; z += 8) {
            b.set(side * 99, 1, z, this.s.rail);
            b.set(side * 99, 2, z, this.s.lamp);
        }
        this.site.post(b.pos(side * 102, 1, -34), Job.MERCHANT, 6, -1);
        this.site.post(b.pos(side * 112, 1, -33), Job.HUNTER, 6, -1);
        this.site.post(b.pos(side * 102, 1, -26), Job.GUARD, 9, -1);
    }

    private House den;
    private int denPad;

    /** the house of the smugglers, by the west wall. To be called with the other houses, before the streets are paved */
    void den(Lot lot) {
        int w = lot.w(), d = lot.d();
        House h = new House(this.site, this.s.vary(this.site.dice), lot, 4);
        h.wing(1, 1, w - 2, d - 2, 1, false).shell();
        Room r = h.rooms[0];
        Room low = h.cellar();
        r.bed(false, false);
        r.bed(false, false);
        r.table(false);
        r.barrels("house_junk");
        r.shelves(2);
        r.kitchen();
        if (low != null) {
            low.keep(4, 2);
            low.keep(4, 3);
            low.chest("smugglers");
            low.barrels("smugglers");
            low.barrels("tavern");
            low.table(false);
            low.torches(1);
        }
        h.light();
        this.den = h;
        this.denPad = lot.brush().oy;
    }

    /** From its cellar under the wall to a thicket in the fields. The walls have to be standing. */
    void smugglers() {
        if (this.den == null) return;
        Brush b = this.den.b;
        Paint wall = this.site.mix("coarse_dirt,rooted_dirt,cobblestone,stone,packed_mud"), floor = this.site.mix("coarse_dirt,gravel,packed_mud");
        int length = 30, x = 4;
        for (int q = -4; q <= -2; q++) b.air(x, q, 1);
        for (int k = 0; k <= length; k++) {
            int z = -k, y = -4 - Math.min(4, k);
            for (int a = -1; a <= 1; a++) for (int q = y - 1; q <= y + 4; q++) {
                boolean in = a == 0 && q >= y && q < y + (k < 6 ? 4 : 3);
                if (in) b.air(x, q, z);
                else if (q < y + 4 || a == 0) if (b.get(x + a, q, z) == null || q >= y - 1 && b.oy + q < this.denPad - 3) b.set(x + a, q, z, q == y - 1 ? floor.at(x + a, q, z) : wall.at(x + a, q, z));
            }
            if (k % 7 == 5) for (int a = -1; a <= 1; a++) b.set(x + a, y + 3, z, "spruce_planks");
        }
        int end = -length - 1, y = -8, px = b.px(x, end), pz = b.pz(x, end), top = this.land.level(px, pz) - b.oy;
        if (top < y + 3) {
            // it comes out in the slope
            b.door(x, y, end + 1, "spruce_door", Kit.N, false);
            for (int c = 0; c >= -6; c--) {
                int up = Math.clamp(-c, 0, Math.max(0, top + 1 - y));
                for (int q = 0; q <= 2; q++) b.air(x, y + up + q, end + c);
                b.set(x, y + up - 1, end + c, "coarse_dirt");
            }
            this.site.burrow2 = b.pos(x, y, end + 1);
            return;
        }
        for (int q = y - 1; q <= top + 1; q++) {
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if ((a != 0 || c != 0) && q <= top && !(c == 1 && a == 0 && q >= y && q < y + 3)) b.set(x + a, q, end + c, q == top ? Kit.of(this.s.turf.equals("grass_block") ? "podzol" : this.s.turf) : wall.at(a, q, c));
            if (q >= y && q <= top) b.set(x, q, end, "ladder[facing=south]");
        }
        b.set(x, y - 1, end, "cobblestone");
        b.set(x, top + 1, end, "spruce_trapdoor[half=bottom,facing=south]");
        for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) if (Math.abs(a) + Math.abs(c) > 1 && Math.abs(a) + Math.abs(c) < 4 && !(a == 0 && c < 0)) b.set(x + a, top + 1, end + c, "oak_leaves[persistent=true]");
        this.site.burrow2 = b.pos(x, top + 1, end);
    }

    /** the closest point along the sewer where a cover does not come up in somebody's house */
    private int outdoors(int cover) {
        for (int k = 0; k < 120; k++) {
            int z = cover + (k % 2 == 0 ? k / 2 : -(k + 1) / 2);
            if (z < this.outfall + 8 || z > this.inward - 4 || this.far(this.sewer + 2, z) > 76) continue;
            boolean open = true;
            for (int a = -1; a <= 1 && open; a++) for (int c = -1; c <= 1; c++) {
                int px = this.g.px(this.sewer + 2 + a, z + c), pz = this.g.pz(this.sewer + 2 + a, z + c), top = this.land.level(px, pz);
                byte use = this.land.use(px, pz);
                if (use == Land.HOUSE || use == Land.PROP || use == Land.KEEP || top < SEWER_FLOOR + 6 || !this.site.plan.free(px, top + 1, pz) || !this.site.plan.free(px, top + 2, pz)) open = false;
            }
            if (open) return z;
        }
        return cover;
    }

    /** a ladder from the sewer up to the ground, under a cover of old copper */
    private void shaft(int x, int z, int y, boolean well) {
        int px = this.g.px(x, z), pz = this.g.pz(x, z), top = this.land.level(px, pz);
        if (well && top < y + 6) {
            // the hill falls away before: a grate in the slope
            for (int c = 1; c <= (this.o == null ? 9 : 2); c++) {
                int up = Math.clamp(c - 3, 0, Math.max(0, top - y));
                for (int q = 1; q <= 3; q++) this.g.set(x, y + up + q, z - c, c == 2 ? q == 3 ? this.foot.at(x, q, z) : Kit.with(Kit.of("waxed_oxidized_copper_door[facing=south]"), "half", q == 1 ? "lower" : "upper") : Kit.AIR);
                this.g.set(x, y + up, z - c, "mud_bricks");
            }
            // and steps from there to the ground, wherever it is
            if (this.o != null) for (int c = 3, up = 0; c < 26; c++) {
                int px2 = this.g.px(x, z - c), pz2 = this.g.pz(x, z - c), ground = this.land.level(px2, pz2) - y;
                if (c > 4 && ground == up) break;
                if (c > 4 && up - ground > 1) {
                    // too steep for steps
                    for (int q = ground + 1; q <= up; q++) this.g.set(x, y + q, z - c, "ladder[facing=north]");
                    for (int q = ground; q <= up; q++) this.g.set(x, y + q, z - c + 1, "mud_bricks");
                    for (int q = 1; q <= 3; q++) this.g.set(x, y + up + q, z - c, Kit.AIR);
                    break;
                }
                if (c > 3) up += Integer.signum(ground - up);
                for (int q = Math.min(ground, up); q <= up; q++) this.g.set(x, y + q, z - c, "mud_bricks");
                for (int q = 1; q <= 3; q++) this.g.set(x, y + up + q, z - c, Kit.AIR);
            }
            this.site.burrow = this.g.pos(x, y + 1, z - 2);
            return;
        }
        if (!well) {
            this.g.set(x, top, z, "waxed_oxidized_copper_trapdoor[half=top,facing=south]");
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if (a == 0 && c == 0 || Kit.get(this.g.get(x + a, top + 1, z + c) == null ? Kit.AIR : this.g.get(x + a, top + 1, z + c), "type").equals("bottom")) for (int q = 1; q <= 2; q++) this.g.air(x + a, top + q, z + c);
        }
        for (int q = y + 1; q <= top + (well ? 1 : -1); q++) {
            boolean over = q > y + 4;
            if (over) for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if (a != 0 || c != 0) if (q <= top - 1 || well && q <= top + 1) this.g.set(x + a, q, z + c, this.foot.at(a, q, c));
            this.g.set(x, q, z, "ladder[facing=south]");
            if (!over) this.g.set(x, q, z - 1, this.foot.at(x, q, z));
        }
        if (well) {
            this.g.set(x, y, z, "mud_bricks");
            this.g.set(x, top + 2, z, "waxed_oxidized_copper_trapdoor[half=bottom,facing=south]");
            this.g.set(x, top, z + 1, this.foot.at(x, top, z + 1));
            this.g.set(x, top + 1, z + 2, "cobblestone_stairs[facing=north]");
            for (int a = -1; a <= 1; a += 2) this.g.set(x + a, top + 2, z - 1, this.s.fence);
            for (int a = -1; a <= 1; a++) this.g.set(x + a, top + 3, z - 1, "oak_leaves[persistent=true]");
            this.site.burrow = this.g.pos(x, top + 2, z);
        }
    }
}
