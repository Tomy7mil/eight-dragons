package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.List;

/** Hamlets that have grown: twenty or thirty houses in the way of their lineage around a green, with a tavern, a smithy and guards. */
final class Villages {
    private final Site site;
    private final Works works;
    private final Folk folk;
    private final Green green;
    private final Hamlets old;
    private final Taste near, mid, far = (x, z, _, _) -> -Math.hypot(x, z) * 0.3;

    Villages(Site site) {
        this.site = site;
        this.works = new Works(site);
        this.folk = new Folk(site);
        this.green = new Green(site);
        this.old = new Hamlets(site);
        double rim = site.race == Race.ORC ? 53 : 999;
        this.near = (x, z, _, _) -> Math.hypot(x, z) * 0.35 + (Math.hypot(x, z) > rim ? 1e19 : 0);
        this.mid = (x, z, _, _) -> Math.abs(Math.hypot(x, z) - 34) * 0.3 + (Math.hypot(x, z) > rim ? 1e19 : 0);
    }

    static void draw(Site site) {
        if (site.race == Race.TRITON) Depths.draw(site);
        else new Villages(site).all();
    }

    private void times(int n, Runnable what) {
        for (int i = 0; i < n; i++) what.run();
    }

    private void all() {
        Site site = this.site;
        Land land = site.land;
        Race race = site.race;
        land.smooth(6, 2);
        land.homing(50, 72, Math::hypot);
        site.plaza(0, 0, 13, 0.45, 0);
        double turn = site.dice.nextDouble() * Math.PI * 2;
        if (race == Race.ELF) {
            // a ring of great trees with their houses, and bridges all around
            List<BlockPos> decks = new ArrayList<>();
            int count = 8;
            float high = 0;
            for (int i = 0; i < count; i++) {
                double a = turn + (i + 0.5) * Math.PI * 2 / count, r = 36 + site.dice.nextInt(5);
                decks.add(new BlockPos((int) (Math.cos(a) * r), 0, (int) (Math.sin(a) * r)));
                high = Math.max(high, land.soft(decks.getLast().getX(), decks.getLast().getZ()));
            }
            int up = Math.clamp(Math.round(high) + 8, 10, 22);
            // a stair cannot wind more than once around its tree, and nobody lives in a hill
            decks.removeIf(t -> up - land.soft(t.getX(), t.getZ()) > 25 || up - land.soft(t.getX(), t.getZ()) < 6);
            this.folk.roomy = true;
            this.folk.trees(decks, up);
        }
        BlockPos hall = race == Race.DWARF ? Halls.place(site) : null;
        int n = race == Race.ELF ? 4 : 4 + site.dice.nextInt(2);
        List<List<double[]>> roads = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = turn + i * Math.PI * 2 / n;
            List<double[]> way = site.way(Math.cos(a) * 10, Math.sin(a) * 10, Math.cos(a) * 70, Math.sin(a) * 70, 1, 1.3, false);
            site.lane(way, 1.7);
            roads.add(way);
        }
        // the way around
        for (int i = 0; i < n; i++) {
            double[] a = at(roads.get(i), 40), b = at(roads.get((i + 1) % n), 40 + site.dice.nextInt(7) - 3);
            site.street(site.way(a[0], a[1], b[0], b[1], 1, 1.6, true), 1.2);
        }
        if (hall != null) site.street(site.way(0, 0, hall.getX(), hall.getZ(), 1, 0.3, false), 2);
        land.grade();
        if (hall != null) Halls.draw(site);
        // the orcs live within their stakes
        if (race == Race.ORC) this.folk.palisade(60, false);
        this.middle(race);
        this.stalls(race == Race.FELINE ? 5 : 3);
        this.works.tavern(this.near);
        new Temples(site).temple(true, this.near);
        if (race != Race.DWARF) this.works.smithy(this.near);
        if (race == Race.ORC) this.folk.longhouse(this.near);
        else if (race != Race.DWARF) this.works.hall(this.near);
        this.works.shop("shop_food", Job.COOK, this.near);
        this.works.shop(race == Race.TIEFLING || race == Race.ELF || race == Race.FAE ? "shop_mage" : race == Race.FELINE || race == Race.HUMAN ? "shop_cloth" : "shop_hunt", race == Race.TIEFLING || race == Race.ELF || race == Race.FAE ? Job.MAGE : race == Race.FELINE || race == Race.HUMAN ? Job.MERCHANT : Job.HUNTER, this.near);
        this.works.guardhouse(6, this.mid);
        this.works.stables(this.mid);
        if (race == Race.DWARF || race == Race.STONEKIN || race == Race.HUMAN) this.works.mine(this.far);
        if (race == Race.HUMAN || race == Race.LYCAN || race == Race.ORC) this.works.lumber(this.far);
        if (race == Race.HUMAN || race == Race.FAE || race == Race.FELINE) this.works.mill(this.far);
        if (race == Race.REVENANT || race == Race.LYCAN) this.folk.graveyard(this.mid);
        if (race == Race.ORC || race == Race.LYCAN) this.times(2, () -> this.folk.lookout(this.far, 8));
        for (int i = 0; i < 19; i++) this.dwelling(i);
        this.times(race == Race.FELINE || race == Race.DRAGONBORN ? 2 : 4, () -> this.green.field(this.far));
        this.times(2, () -> this.green.pen(this.far));
        for (int i = 0; i < 5; i++) if (!this.works.cottage(this.near)) break;
        if (race == Race.FELINE) this.times(3, () -> this.folk.perch(this.green.nook(7, 7, 15, 55)));
        if (race == Race.LYCAN) this.times(3, () -> this.folk.rack(this.green.nook(5, 1, 15, 55)));
        this.green.things(22, 64);
        site.pave();
        if (race == Race.DRAGONBORN) this.old.scars();
        this.green.lamps(10);
        this.wild(race);
        this.green.trees(switch (race) {
            case ELF, LYCAN -> 0.9;
            case FELINE, DRAGONBORN -> 0.2;
            case ORC -> 0.25;
            default -> 0.45;
        }, 78, switch (race) {
            case ELF -> new Green.Tree[]{Green.Tree.GREAT, Green.Tree.GREAT, Green.Tree.ROUND};
            case DWARF, LYCAN -> new Green.Tree[]{Green.Tree.CONE, Green.Tree.CONE, Green.Tree.GREAT};
            case FELINE, DRAGONBORN, ORC, TIEFLING -> new Green.Tree[]{Green.Tree.WIDE};
            case FAE -> new Green.Tree[]{Green.Tree.ROUND, Green.Tree.WIDE};
            case REVENANT -> new Green.Tree[]{Green.Tree.GREAT, Green.Tree.WIDE};
            default -> new Green.Tree[]{Green.Tree.ROUND, Green.Tree.ROUND, Green.Tree.GREAT};
        });
        boolean dry = race == Race.FELINE || race == Race.DRAGONBORN;
        this.green.weeds(dry ? 0.04 : 0.17, race == Race.FAE ? 0.2 : 0.05);
        if (race == Race.ORC) this.folk.palisade(60, true);
        site.patrol(3, 5, 15, 6);
        site.patrol(3, 30, 64, 20);
        BlockPos beggar = site.corner(12, 34);
        if (beggar != null) site.post(beggar, Job.BEGGAR, 34, -1);
        site.settle(46, () -> site.idle(46));
    }

    /** what the people meet around */
    void middle(Race race) {
        Brush b = new Brush(this.site.plan, 0, 0, 0, Rotation.NONE);
        switch (race) {
            case ELF -> this.old.pond(4.6, "moss_block*2,polished_calcite,calcite", true);
            case FAE -> this.old.pond(5, "moss_block*3,rooted_dirt", true);
            case FELINE -> {
                this.old.pond(5, "smooth_sandstone*2,cut_sandstone", false);
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 0.4 + 0.6;
                    this.old.palm((int) Math.round(Math.cos(a) * 7), 0, (int) Math.round(Math.sin(a) * 7));
                }
            }
            case DRAGONBORN -> this.folk.dragon(0, 1, 0, "cinnabar_bricks*2,polished_cinnabar,red_terracotta", "bone_block");
            case ORC -> {
                b.drum(0, 0, 2.6, 3.6, 0, 0, "cobblestone,blackstone");
                b.drum(0, 0, -1, 2.6, 0, 0, "netherrack,magma_block,coal_block");
                b.drum(0, 0, -1, 1.5, 1, 1, "campfire[lit=true,signal_fire=true]");
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4, x = Math.cos(a), z = Math.sin(a);
                    b.line(x * 5.4, 1, z * 5.4, x * 4, 5, z * 4, 0, (_, _, _) -> Kit.of("bone_block"));
                    if (i % 2 == 0) b.set((int) Math.round(Math.cos(a + 0.4) * 7), 1, (int) Math.round(Math.sin(a + 0.4) * 7), "stripped_spruce_log[axis=x]");
                }
            }
            case LYCAN -> {
                b.drum(0, 0, -1, 4.2, 0, 0, "polished_andesite,smooth_stone");
                b.drum(0, 0, -1, 3, 0, 0, "quartz_block,smooth_quartz");
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (Math.hypot(x, z) <= 3 && Math.hypot(x - 1.5, z) > 2.6) b.set(x, 0, z, "sea_lantern");
                this.folk.henge(0, 0, 0, 7.6, 8, "stone*2,mossy_cobblestone,andesite,mossy_stone_bricks", "soul_lantern");
            }
            case STONEKIN -> {
                this.folk.henge(0, 0, 0, 7.8, 9, "stone*2,andesite,tuff,mossy_cobblestone", null);
                b.drum(0, 0, -1, 3.2, 0, 0, "smooth_basalt,calcite");
                this.folk.crystal(b, 0, 1, 0, 6);
                for (Direction f : Kit.SIDES) this.folk.crystal(b, f.getStepX() * 2 + f.getStepZ(), 1, f.getStepZ() * 2 - f.getStepX(), 1 + this.site.dice.nextInt(3));
            }
            case REVENANT -> {
                b.drum(0, 0, -1, 3.4, 0, 0, "cobbled_deepslate,soul_soil");
                b.drum(0, 0, -1, 1.4, 1, 1, "polished_andesite");
                for (int y = 1; y <= 9; y++) b.set(0, y, 0, y == 1 ? "soul_soil" : "pale_oak_log");
                for (int i = 0; i < 6; i++) {
                    double a = i * 1.05;
                    int ex = (int) Math.round(Math.cos(a) * 3.8), ez = (int) Math.round(Math.sin(a) * 3.8), ey = 9 + i % 3;
                    b.line(0, 6 + i % 3, 0, ex, ey, ez, 0, (_, _, _) -> Kit.of("pale_oak_wood"));
                    b.set(ex, ey - 1, ez, "iron_chain");
                    b.set(ex, ey - 2, ez, "soul_lantern[hanging=true]");
                }
            }
            default -> this.works.fountain(3);
        }
    }

    private void stalls(int n) {
        double turn = this.site.dice.nextDouble() * 6.28;
        List<String> colors = List.of("red", "blue", "yellow", "green", "orange");
        List<String> goods = List.of("shop_food", "shop_cloth", "shop_hunt", "shop_food", "shop_mage");
        for (int i = 0; i < n; i++) {
            double a = turn + i * Math.PI * 2 / n;
            int x = (int) Math.round(Math.cos(a) * 10), z = (int) Math.round(Math.sin(a) * 10);
            boolean clear = true;
            for (int px = -3; px <= 3; px++) for (int pz = -3; pz <= 3; pz++) for (int y = 1; y <= 4; y++) clear &= this.site.plan.free(x + px, y, z + pz) && this.site.land.use(x + px, z + pz) != Land.HOUSE;
            if (!clear) continue;
            Rotation r = Math.abs(x) > Math.abs(z) ? x > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90 : z > 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
            Brush b = new Brush(this.site.plan, x, 0, z, r).at(-1, 0, -1);
            for (int px = -1; px <= 4; px++) for (int pz = -1; pz <= 3; pz++) this.site.land.pad(b.px(px, pz), b.pz(px, pz), 0, Land.PLAZA);
            this.works.stall(b, colors.get(i), goods.get(i), i == 0 ? Job.COOK : i == 2 ? Job.HUNTER : Job.MERCHANT);
        }
    }

    private void dwelling(int i) {
        Taste taste = i < 12 ? this.near : this.mid;
        boolean built = switch (this.site.race) {
            case FELINE -> this.folk.adobe(taste, i % 3 == 0 ? 2 : 1);
            case ELF -> i % 4 != 3 && this.folk.bower(taste);
            case TIEFLING -> this.folk.crooked(taste, i % 3 == 0 ? 3 : 2);
            case LYCAN -> this.folk.lodge(taste, i % 4 == 0 ? 2 : 1);
            case DRAGONBORN -> this.folk.pagoda(taste, i % 5 == 0 ? 2 : 1);
            case REVENANT -> this.folk.gaunt(taste);
            case STONEKIN -> this.folk.barrow(taste, i % 3 == 0 ? 2 : 1);
            case FAE -> this.folk.mushroom(taste, i % 2 == 0 ? 2 : 1);
            case ORC -> i % 3 != 2 && this.folk.tent(taste);
            default -> i % 5 == 0 && this.works.manor(taste);
        };
        if (!built) this.works.house(taste);
    }

    /** what grows between the houses of this lineage only */
    private void wild(Race race) {
        if (race != Race.FELINE && race != Race.FAE && race != Race.STONEKIN) return;
        for (int i = 0; i < 46; i++) {
            double a = this.site.dice.nextDouble() * 6.28, r = 15 + this.site.dice.nextInt(54);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r), y = this.site.land.level(x, z);
            if (!this.green.clear(x, z, 3) || this.site.land.near(x, z) > 5) continue;
            switch (race) {
                case FELINE -> {
                    if (i % 2 == 0) this.old.palm(x, y, z);
                }
                case FAE -> this.folk.flower(x, y, z);
                default -> {
                    Brush at = new Brush(this.site.plan, x, y, z, Rotation.NONE);
                    if (i % 2 == 0) this.folk.crystal(at, 0, 1, 0, 1 + this.site.dice.nextInt(3));
                    else for (int q = 0; q <= 3 + i % 3; q++) at.set(0, q, 0, q % 2 == 0 ? "stone" : "andesite");
                    this.site.land.use(x, z, Land.PROP);
                }
            }
        }
    }

    private static double[] at(List<double[]> way, double r) {
        double[] best = way.getLast();
        for (double[] p : way) if (Math.abs(Math.hypot(p[0], p[1]) - r) < Math.abs(Math.hypot(best[0], best[1]) - r)) best = p;
        return best;
    }
}
