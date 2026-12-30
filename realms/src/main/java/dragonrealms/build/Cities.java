package dragonrealms.build;

import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

import java.util.List;

/**
 * Walled cities. All of it is thought from the main square towards the main gate, which lies to the south: the temple is in the
 * north, the palace in the east, the poor in the north west, and the barracks beside the gate.
 */
final class Cities {
    private final Site site;
    private final Land land;
    private final Brush g;
    private final Ramparts ramparts;

    private Cities(Site site) {
        this.site = site;
        this.land = site.land;
        this.g = new Brush(site.plan, 0, 0, 0, switch (CityShape.gate(site.plan.seed)) {
            case SOUTH -> Rotation.NONE;
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            default -> Rotation.COUNTERCLOCKWISE_90;
        });
        this.ramparts = new Ramparts(site, this.g);
    }

    static void draw(Site site) {
        new Cities(site).all();
    }

    private void street(double x0, double z0, double x1, double z1, double half) {
        double[] a = this.turn(x0, z0), b = this.turn(x1, z1);
        this.site.street(a[0], a[1], b[0], b[1], half);
    }

    private double[] turn(double x, double z) {
        return switch (this.g.turn) {
            case NONE -> new double[]{x, z};
            case CLOCKWISE_90 -> new double[]{-z, x};
            case CLOCKWISE_180 -> new double[]{-x, -z};
            case COUNTERCLOCKWISE_90 -> new double[]{z, -x};
        };
    }

    /** a plot that is always at the same place. @param x of its left back corner */
    private Lot fixed(int x, int z, int w, int d, int door, int walk, Rotation more, Integer height) {
        Rotation turn = this.g.turn.getRotated(more);
        Brush b = new Brush(this.site.plan, this.g.px(x, z), 0, this.g.pz(x, z), turn);
        double sum = 0;
        for (int i = 0; i < w; i++) for (int j = 0; j < d; j++) sum += this.land.soft(b.px(i, j), b.pz(i, j));
        int pad = height != null ? height : (int) Math.round(sum / (w * d));
        double cx = b.px(w / 2, d / 2), cz = b.pz(w / 2, d / 2);
        this.land.flatten(cx, cz, Math.min(w, d) / 2.0, pad, 12);
        return this.site.take(b.ox, b.oz, turn, w, d, door, pad, walk);
    }

    private Taste around(double x, double z, double weight) {
        double[] c = this.turn(x, z);
        return (px, pz, _, _) -> Math.hypot(px - c[0], pz - c[1]) * weight + (this.inside(px, pz) ? 0 : 1e19);
    }

    private boolean inside(int x, int z) {
        return CityShape.far(x, z) < 82;
    }

    private void all() {
        Site site = this.site;
        Land land = this.land;
        boolean dark = site.faith == Faith.SATANIC;
        // nearly flat inside; outside it goes back to the hills
        land.smooth(12, 3);
        land.squeeze(4.5, 0);
        land.homing(98, 98 + land.blend, CityShape::far);
        this.ramparts.claim();
        this.ramparts.shore();
        site.plaza(0, 0, 18, 0.25, 0);
        Lot temple = this.fixed(dark ? -BlackTemple.HALF : -Cathedral.HALF, -84, (dark ? BlackTemple.HALF : Cathedral.HALF) * 2 + 1, 62, dark ? BlackTemple.HALF : Cathedral.HALF, 5, Rotation.NONE, null);
        // the palace looks to the west, the barracks to the east
        Lot palace = this.fixed(80, -Palace.WIDE / 2, Palace.WIDE, Palace.DEEP, Palace.WIDE / 2, 6, Rotation.CLOCKWISE_90, null);
        Lot barracks = this.fixed(-34, 81, 21, 20, 10, 5, Rotation.COUNTERCLOCKWISE_90, 0);
        Lot cloister = this.fixed(22, -80, 23, 25, 11, 4, Rotation.NONE, null);
        Lot den = this.fixed(-78, 19, 10, 10, 4, 4, Rotation.COUNTERCLOCKWISE_90, null);
        this.street(0, 84, 0, 14, 3);
        this.road();
        this.street(17, 0, 34, 0, 2.6);
        this.street(-17, 0, -80, 0, 2.2);
        for (int side = -1; side <= 1; side += 2) {
            this.street(side * 10, 12, side * 56, 56, 1.7);
            this.street(side * 14, -14, side * 20, -20, 1.8);
            this.street(side * 20, -20, side * 20, -80, 1.7);
            this.street(side * 20, -20, side * 60, -54, 1.6);
        }
        // the street behind the walls, all around
        int r = 81, k = 32;
        int[][] ring = {{r, -k}, {r, k}, {k, r}, {-k, r}, {-r, k}, {-r, -k}, {-k, -r}, {k, -r}};
        for (int i = 0; i < 8; i++) this.street(ring[i][0], ring[i][1], ring[(i + 1) % 8][0], ring[(i + 1) % 8][1], 1.4);
        // two half rings between the great streets
        this.street(0, 42, 38, 38, 1.4);
        this.street(0, 42, -40, 40, 1.4);
        this.street(-40, 40, -50, 0, 1.4);
        this.street(-50, 0, -42, -40, 1.4);
        this.street(0, 64, 48, 48, 1.3);
        this.street(38, 38, 50, 24, 1.3);
        this.street(-64, 0, -60, -54, 1.2);
        this.street(-66, 0, -56, 56, 1.2);
        land.grade();
        if (dark) BlackTemple.draw(site, temple);
        else Cathedral.draw(site, temple);
        Palace.draw(site, palace);
        Palace.barracks(site, barracks, this.g);
        Palace.cloister(site, cloister);
        this.ramparts.towers();
        this.ramparts.den(den);
        this.houses();
        site.pave();
        this.ramparts.curtain();
        this.ramparts.gate();
        this.ramparts.ivy();
        this.ramparts.docks();
        this.ramparts.sewer();
        this.ramparts.guild();
        this.ramparts.smugglers();
        Green green = this.green;
        green.lamps(12);
        green.trees(0.35, 84, Green.Tree.ROUND);
        green.weeds(0.10, 0.03);
        site.patrol(4, 5, 18, 8);
        site.patrol(8, 24, 80, 12);
        for (int i = 0; i < 4; i++) {
            BlockPos at = site.corner(50, 82);
            if (at != null) site.post(at, Job.BEGGAR, 14 + i, -1);
        }
        site.settle(100, () -> site.idle(70));
    }

    /** The road from the gate looks for the easiest way to the ground of the world. */
    private void road() {
        // level before the gate, where the guards stand
        for (int x = -5; x <= 5; x++) for (int z = 100; z <= 104; z++) this.land.pad(this.g.px(x, z), this.g.pz(x, z), 0, Math.abs(x) <= 2 ? Land.STREET : Land.YARD);
        double[] a = this.turn(0, 105);
        this.site.road(a[0], a[1], 0, 2.4, (x, z) -> CityShape.far(x, z) > 121, (x, z) -> CityShape.far(x, z) < 104);
    }

    private Green green;

    private void houses() {
        Works w = new Works(this.site);
        w.gap = 0;
        this.green = new Green(this.site);
        w.fountain(4);
        List<String> colors = List.of("red", "blue", "yellow", "green", "orange", "purple", "light_blue", "white");
        List<String> goods = List.of("shop_food", "shop_cloth", "shop_smith", "shop_food", "shop_hunt", "shop_mage", "shop_food", "shop_cloth");
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 11), z = (int) Math.round(Math.sin(a) * 11);
            Rotation r = Math.abs(x) > Math.abs(z) ? x > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90 : z > 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
            w.stall(new Brush(this.site.plan, x, 0, z, r).at(-1, 0, -1), this.site.faith == Faith.SATANIC ? i % 2 == 0 ? "red" : "black" : colors.get(i), goods.get(i), i == 4 ? Job.HUNTER : Job.MERCHANT);
        }
        Taste market = this.around(0, 6, 0.4), nobles = this.around(56, 30, 0.35), nobles2 = this.around(56, -40, 0.35), crafts = this.around(-34, 34, 0.35), poor = this.around(-52, -48, 0.35), any = this.around(0, 0, 0.2), gate = this.around(28, 66, 0.35);
        w.tavern(market);
        w.hall(this.around(-24, 8, 0.4));
        w.shop("shop_food", Job.COOK, market);
        w.shop("shop_cloth", Job.MERCHANT, market);
        w.shop("shop_mage", Job.MAGE, market);
        w.shop("shop_hunt", Job.HUNTER, market);
        w.smithy(crafts);
        w.smithy(crafts);
        w.stables(gate);
        w.tavern(gate);
        w.mageTower(this.around(40, 50, 0.35));
        for (int i = 0; i < 4; i++) w.manor(i % 2 == 0 ? nobles : nobles2);
        for (int i = 0; i < 9; i++) Palace.hut(this.site, poor);
        w.shop("shop_food", Job.COOK, crafts);
        for (int i = 0; i < 34; i++) if (!w.house(any)) break;
        for (int i = 0; i < 20; i++) if (!w.cottage(any)) break;
        this.green.things(24, 78);
    }
}
