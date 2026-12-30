package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.List;

/** Great villages: a market square, streets that follow the hills, and everything that people need. */
final class Towns {
    private final Site site;
    private final Works works;
    private final Folk folk;

    private Towns(Site site) {
        this.site = site;
        this.works = new Works(site);
        this.folk = new Folk(site);
    }

    static void draw(Site site) {
        new Towns(site).all();
    }

    private void all() {
        Land land = this.site.land;
        land.smooth(9, 3);
        land.homing(62, 92, Math::hypot);
        this.site.plaza(0, 0, 15, 0.5, 0);
        int n = 4 + this.site.dice.nextInt(2);
        double turn = this.site.dice.nextDouble() * Math.PI * 2;
        List<List<double[]>> roads = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = turn + (i + (this.site.dice.nextDouble() - 0.5) * 0.35) * Math.PI * 2 / n;
            List<double[]> way = this.site.way(Math.cos(a) * 12, Math.sin(a) * 12, Math.cos(a) * 90, Math.sin(a) * 90, 1, 1.2, false);
            this.site.lane(way, 2.1);
            roads.add(way);
        }
        for (int i = 0; i < n; i++) for (double r : new double[]{40, 70}) {
            double[] a = at(roads.get(i), r), b = at(roads.get((i + 1) % n), r + this.site.dice.nextInt(9) - 4);
            this.site.street(this.site.way(a[0], a[1], b[0], b[1], 1, 1.6, true), 1.2);
        }
        land.grade();
        this.market();
        Works w = this.works;
        Site.Taste near = (x, z, _, _) -> Math.hypot(x, z) * 0.35, mid = (x, z, _, _) -> Math.abs(Math.hypot(x, z) - 42) * 0.3, far = (x, z, _, _) -> -Math.hypot(x, z) * 0.3;
        w.hall(near);
        new Temples(this.site).temple(true, near);
        w.tavern(near);
        w.smithy(near);
        w.shop("shop_food", Job.COOK, near);
        w.shop("shop_mage", Job.MAGE, near);
        w.shop("shop_cloth", Job.MERCHANT, near);
        w.shop("shop_hunt", Job.HUNTER, near);
        w.mageTower(mid);
        w.guardhouse(8, mid);
        w.stables(mid);
        w.mill(far);
        w.mine(far);
        w.lumber(far);
        for (int i = 0; i < 3; i++) w.manor(near);
        Green g = new Green(this.site);
        for (int i = 0; i < 18; i++) this.dwelling(near, i);
        for (int i = 0; i < 4; i++) g.field(far);
        for (int i = 0; i < 2; i++) g.pen(far);
        for (int i = 0; i < 8; i++) w.cottage(near);
        for (int i = 0; i < 2; i++) g.field(mid);
        g.things(26, 84);
        this.site.pave();
        g.lamps(11);
        g.trees(this.site.race == Race.FELINE || this.site.race == Race.DRAGONBORN ? 0.2 : this.site.race == Race.ELF ? 1 : 0.5, 100, switch (this.site.race) {
            // the elves live in their wood
            case ELF -> new Green.Tree[]{Green.Tree.GREAT, Green.Tree.GREAT, Green.Tree.ROUND};
            case DWARF, LYCAN -> new Green.Tree[]{Green.Tree.CONE, Green.Tree.CONE, Green.Tree.ROUND};
            case FELINE, DRAGONBORN, TIEFLING -> new Green.Tree[]{Green.Tree.WIDE};
            default -> new Green.Tree[]{Green.Tree.ROUND, Green.Tree.ROUND, Green.Tree.GREAT};
        });
        g.weeds(0.16, 0.04);
        this.site.patrol(3, 5, 16, 10);
        this.site.patrol(6, 40, 88, 20);
        BlockPos beggar = this.site.corner(12, 40);
        if (beggar != null) this.site.post(beggar, Job.BEGGAR, 40, -1);
        this.site.settle(74, () -> this.site.idle(60));
    }

    /** a family house, half of the time in the way that only its lineage builds */
    private void dwelling(Site.Taste taste, int i) {
        boolean own = i % 2 == 0 && switch (this.site.race) {
            case FELINE -> this.folk.adobe(taste, 1 + i % 4 / 2);
            case ELF -> this.folk.bower(taste);
            case TIEFLING -> this.folk.crooked(taste, 2 + i % 4 / 2);
            case LYCAN -> this.folk.lodge(taste, 1 + i % 4 / 2);
            case DRAGONBORN -> this.folk.pagoda(taste, i == 0 ? 2 : 1);
            case REVENANT -> this.folk.gaunt(taste);
            case STONEKIN -> this.folk.barrow(taste, 1);
            case FAE -> this.folk.mushroom(taste, 1 + i % 4 / 2);
            default -> false;
        };
        if (!own) this.works.house(taste);
    }

    /** the fountain and the stalls around it */
    private void market() {
        this.works.fountain(3);
        int n = 7;
        double turn = this.site.dice.nextDouble();
        List<String> colors = List.of("red", "blue", "yellow", "green", "orange", "purple", "light_blue");
        for (int i = 0; i < n; i++) {
            double a = (i + turn) * Math.PI * 2 / n;
            int x = (int) Math.round(Math.cos(a) * 9), z = (int) Math.round(Math.sin(a) * 9);
            Rotation r = Math.abs(x) > Math.abs(z) ? x > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90 : z > 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
            this.works.stall(new Brush(this.site.plan, x, 0, z, r).at(-1, 0, -1), colors.get(i), List.of("shop_food", "shop_cloth", "shop_smith", "shop_food", "shop_hunt", "shop_mage", "shop_food").get(i), i == 0 ? Job.COOK : i == 4 ? Job.HUNTER : Job.MERCHANT);
        }
    }

    private static double[] at(List<double[]> way, double r) {
        double[] best = way.getLast();
        for (double[] p : way) if (Math.abs(Math.hypot(p[0], p[1]) - r) < Math.abs(Math.hypot(best[0], best[1]) - r)) best = p;
        return best;
    }
}
