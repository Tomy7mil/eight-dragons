package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

import java.util.List;

/**
 * The capital of a kingdom. Like a city it is thought from the main square towards the main gate in the south: the castle stands on
 * its rise in the north, the great temple in the north west, the university in the north east, and there are gates to three sides.
 * Behind the walls lie the fields that feed it.
 */
final class Capital {
    static final int WALL = CityShape.wall(dragonrealms.realm.Kind.KINGDOM);
    private final Site site;
    private final Land land;
    private final Brush g;
    private final Ramparts ramparts;
    private final Grand grand;
    private final boolean dark;

    private Capital(Site site) {
        this.site = site;
        this.land = site.land;
        this.dark = site.faith == Faith.SATANIC;
        this.g = new Brush(site.plan, 0, 0, 0, switch (CityShape.gate(site.plan.seed)) {
            case SOUTH -> Rotation.NONE;
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            default -> Rotation.COUNTERCLOCKWISE_90;
        });
        this.ramparts = new Ramparts(site, this.g);
        this.grand = new Grand(site, this.g);
    }

    static void draw(Site site) {
        new Capital(site).all();
    }

    private double[] turn(double x, double z) {
        return switch (this.g.turn) {
            case NONE -> new double[]{x, z};
            case CLOCKWISE_90 -> new double[]{-z, x};
            case CLOCKWISE_180 -> new double[]{-x, -z};
            case COUNTERCLOCKWISE_90 -> new double[]{z, -x};
        };
    }

    private void street(double x0, double z0, double x1, double z1, double half) {
        double[] a = this.turn(x0, z0), b = this.turn(x1, z1);
        this.site.street(a[0], a[1], b[0], b[1], half);
    }

    /** a line of streets, point after point */
    private void streets(double half, double... points) {
        for (int i = 0; i + 3 < points.length; i += 2) this.street(points[i], points[i + 1], points[i + 2], points[i + 3], half);
    }

    /** within the walls, and close to a point */
    private Taste around(double x, double z, double weight) {
        double[] c = this.turn(x, z);
        return (px, pz, _, _) -> Math.hypot(px - c[0], pz - c[1]) * weight + (CityShape.far(px, pz) < WALL - 10 ? 0 : 1e19);
    }

    /** out in the fields */
    private Taste fields(double x, double z) {
        double[] c = this.turn(x, z);
        return (px, pz, _, _) -> Math.hypot(px - c[0], pz - c[1]) * 0.2 + (CityShape.far(px, pz) > WALL + 13 && Math.max(Math.abs(px), Math.abs(pz)) < 200 ? 0 : 1e19);
    }

    private void plaza(double x, double z, double r) {
        double[] c = this.turn(x, z);
        int height = Math.round(this.land.soft((int) c[0], (int) c[1]));
        this.site.plaza(c[0], c[1], r, 0.1, height);
    }

    private void all() {
        Site site = this.site;
        Land land = this.land;
        Race race = site.race;
        site.strangers = 4;
        land.smooth(14, 3);
        land.squeeze(6.5, 0);
        land.homing(WALL + 6, WALL + 6 + 34, CityShape::far);
        this.grand.rise();
        this.ramparts.claim();
        this.ramparts.shore();
        site.plaza(0, 0, 23, 0.12, 0);
        // the great houses at places of their own
        int half = site.faith == Faith.OLD ? Grand.ROUND / 2 : this.dark ? BlackTemple.HALF : Cathedral.HALF, deep = site.faith == Faith.OLD ? Grand.ROUND : Cathedral.DEEP;
        Lot temple = this.grand.fixed(this.g, -29 - deep, -28 + half, half * 2 + 1, deep, half, 5, Rotation.COUNTERCLOCKWISE_90, null);
        Lot university = this.grand.fixed(this.g, 29 + 35, -48, 41, 36, 20, 5, Rotation.CLOCKWISE_90, null);
        this.plaza(-78, 78, 27);
        this.plaza(74, 74, 19);
        this.plaza(100, 0, 17);
        this.plaza(-104, 0, 12);
        double[] at = this.turn(-78, 78);
        int level = land.pad((int) at[0], (int) at[1]);
        for (int x = -23; x <= 23; x++) for (int z = -23; z <= 23; z++) if (Math.hypot(x, z) <= 22.6) land.use((int) at[0] + x, (int) at[1] + z, Land.FREE);
        Lot arena = this.grand.fixed(this.g, -100, 56, 45, 45, 22, 1, Rotation.NONE, level);
        at = this.turn(74, 74);
        level = land.pad((int) at[0], (int) at[1]);
        Lot theatre = this.grand.fixed(this.g, 74 + 14, 74 - 15, 31, 28, 15, 1, Rotation.CLOCKWISE_90, level);
        Brush gate = this.g.at(0, 0, WALL - CityShape.WALL), west = this.g.at(CityShape.WALL - WALL, 0, 28);
        Lot barracks = this.grand.fixed(gate, -34, 81, 21, 20, 10, 5, Rotation.COUNTERCLOCKWISE_90, 0);
        Lot den = this.grand.fixed(west, -78, 19, 10, 10, 4, 4, Rotation.COUNTERCLOCKWISE_90, null);
        // the great streets
        this.street(0, WALL - 8, 0, 20, 3);
        this.street(20, 0, WALL - 8, 0, 2.6);
        this.street(-20, 0, -WALL + 8, 0, 2.6);
        this.roads();
        for (int s = -1; s <= 1; s += 2) {
            this.streets(2, s * 16, 16, s * 106, 106);
            this.streets(1.8, s * 25, -8, s * 25, -54);
            this.streets(1.6, s * 62, -4, s * 62, -148);
            this.streets(1.5, s * 48, 20, s * 144, 58);
            this.streets(1.5, s * 20, 48, s * 58, 144);
            this.streets(1.5, s * 62, -60, s * 148, -60);
            this.streets(1.5, s * 62, -104, s * 122, -84);
            this.streets(1.4, s * 88, -4, s * 88, -122);
            this.streets(1.4, s * 118, 0, s * 118, -84);
            this.streets(1.3, s * 74, 30, s * 74, 0);
            this.streets(1.3, s * 128, 0, s * 128, 52);
            this.streets(1.3, s * 30, 74, s * 34, 148);
        }
        // rings between them
        this.streets(1.6, 0, 46, 32, 44, 44, 32, 46, 0);
        this.streets(1.6, 0, 46, -32, 44, -44, 32, -46, 0);
        this.streets(1.5, 0, 80, 34, 80);
        this.streets(1.5, 0, 80, -34, 80);
        this.streets(1.5, 0, 112, 46, 112, 74, 104, 104, 74, 112, 44, 114, 0);
        this.streets(1.5, 0, 112, -46, 112, -74, 110, -110, 74, -112, 44, -114, 0);
        // behind the walls, all around
        int r = WALL - 11, k = 57;
        this.streets(1.4, 0, r, k, r, r, k, r, -k, k + 5, -r + 2);
        this.streets(1.4, 0, r, -k, r, -r, k, -r, -k, -k - 5, -r + 2);
        land.grade();
        if (site.faith == Faith.OLD) this.grand.shrine(temple);
        else if (this.dark) BlackTemple.draw(site, temple);
        else Cathedral.draw(site, temple);
        this.grand.university(university);
        this.grand.arena(arena);
        this.grand.theatre(theatre);
        Palace.barracks(site, barracks, gate);
        Lot cloister = site.lot(23, 25, 11, 1, 5, this.around(-104, -34, 0.4));
        if (cloister != null) Palace.cloister(site, cloister);
        this.ramparts.towers();
        this.ramparts.den(den);
        this.houses();
        this.grand.slopes();
        this.outside();
        site.pave();
        this.grand.castle();
        this.ramparts.curtain();
        this.ramparts.gate();
        this.ramparts.ivy();
        this.ramparts.docks();
        this.ramparts.sewer();
        this.ramparts.guild();
        this.ramparts.smugglers();
        this.grand.founder();
        Green green = this.green;
        green.lamps(13);
        boolean dry = race == Race.FELINE || race == Race.ORC;
        green.trees(race == Race.ELF ? 0.8 : dry ? 0.2 : 0.4, 204, switch (race) {
            case ELF -> new Green.Tree[]{Green.Tree.GREAT, Green.Tree.ROUND, Green.Tree.ROUND};
            case DWARF -> new Green.Tree[]{Green.Tree.CONE, Green.Tree.CONE, Green.Tree.GREAT};
            case FELINE, ORC -> new Green.Tree[]{Green.Tree.WIDE};
            default -> new Green.Tree[]{Green.Tree.ROUND, Green.Tree.ROUND, Green.Tree.GREAT};
        });
        green.weeds(dry ? 0.05 : 0.12, 0.04);
        site.patrol(6, 9, 23, 8);
        site.patrol(12, 24, 95, 12);
        site.patrol(10, 95, 148, 16);
        for (int i = 0; i < 7; i++) {
            BlockPos corner = site.corner(60, 146);
            if (corner != null) site.post(corner, Job.BEGGAR, 14 + i * 3, -1);
        }
        site.settle(180, () -> site.idle(130));
    }

    /** From each gate a road looks for the easiest way to the ground of the world. */
    private void roads() {
        for (Rotation turn : CityShape.gates(this.site.kind)) {
            Brush q = this.g.turned(turn);
            int s = WALL - CityShape.WALL;
            for (int x = -5; x <= 5; x++) for (int z = 100 + s; z <= 104 + s; z++) this.land.pad(q.px(x, z), q.pz(x, z), 0, Math.abs(x) <= 2 ? Land.STREET : Land.YARD);
            int x = q.px(0, 105 + s), z = q.pz(0, 105 + s), fx = q.px(0, 1), fz = q.pz(0, 1);
            int[] exit = Road.exit(this.site.plan.seed, turn);
            this.site.road(x, z, 0, 2.4, (px, pz) -> Math.abs(px - exit[0]) <= 1 && Math.abs(pz - exit[1]) <= 1, (px, pz) -> CityShape.far(px, pz) < 104 + s || px * fx + pz * fz < Math.abs(px * fz - pz * fx));
        }
    }

    private Green green;

    private void stalls(double x, double z, double r, int n) {
        Works w = new Works(this.site);
        List<String> colors = List.of("red", "blue", "yellow", "green", "orange", "purple", "light_blue", "white");
        List<String> goods = List.of("shop_food", "shop_cloth", "shop_smith", "shop_food", "shop_hunt", "shop_mage", "shop_food", "shop_cloth");
        double[] c = this.turn(x, z);
        for (int i = 0; i < n; i++) {
            double a = (i + 0.5) * Math.PI * 2 / n;
            int dx = (int) Math.round(Math.cos(a) * r), dz = (int) Math.round(Math.sin(a) * r), px = (int) c[0] + dx, pz = (int) c[1] + dz, y = this.land.pad(px, pz);
            if (this.land.use(px, pz) != Land.PLAZA || y == Short.MIN_VALUE) continue;
            Rotation turn = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90 : dz > 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
            w.stall(new Brush(this.site.plan, px, y, pz, turn).at(-1, 0, -1), this.dark ? i % 2 == 0 ? "red" : "black" : colors.get(i % 8), goods.get(i % 8), i == 4 ? Job.HUNTER : i % 8 == 0 ? Job.COOK : Job.MERCHANT);
        }
    }

    private void houses() {
        Works w = new Works(this.site);
        Folk folk = new Folk(this.site);
        Race race = this.site.race;
        w.gap = 0;
        this.green = new Green(this.site);
        this.stalls(0, 0, 15, 8);
        this.stalls(100, 0, 11, 10);
        Taste square = this.around(0, 10, 0.4), market = this.around(100, 6, 0.4), nobles = this.around(108, -60, 0.3), old = this.around(-100, -50, 0.3), crafts = this.around(-104, 14, 0.35), poor = this.around(-122, 60, 0.3),
                any = this.around(0, 40, 0.12), south = this.around(20, 130, 0.35), arena = this.around(-50, 50, 0.4);
        w.tavern(square);
        w.tavern(market);
        w.tavern(south);
        w.tavern(arena);
        w.hall(this.around(-20, 20, 0.4));
        this.grand.baths(this.around(80, -40, 0.35));
        for (String shop : new String[]{"shop_food", "shop_cloth", "shop_mage", "shop_hunt"}) {
            Job job = shop.equals("shop_food") ? Job.COOK : shop.equals("shop_mage") ? Job.MAGE : shop.equals("shop_hunt") ? Job.HUNTER : Job.MERCHANT;
            w.shop(shop, job, square);
            w.shop(shop, job, market);
        }
        for (int i = 0; i < 3; i++) w.smithy(crafts);
        w.shop("shop_food", Job.COOK, crafts);
        w.shop("shop_mage", Job.MAGE, this.around(50, -30, 0.4));
        w.shop("shop_cloth", Job.MERCHANT, nobles);
        w.stables(south);
        w.stables(market);
        w.mageTower(this.around(60, -52, 0.4));
        w.mageTower(old);
        w.guardhouse(8, market);
        w.guardhouse(8, crafts);
        w.guardhouse(8, nobles);
        for (int i = 0; i < 12; i++) w.manor(i % 3 == 2 ? old : nobles);
        folk.graveyard(old);
        folk.graveyard(old);
        for (int i = 0; i < 16; i++) Palace.hut(this.site, poor);
        // some of them in the oldest way of their lineage
        for (int i = 0; i < 26; i++) switch (race) {
            case ELF -> folk.bower(any);
            case FELINE -> folk.adobe(any, i % 3 == 0 ? 2 : 1);
            case ORC -> {
                if (i < 6) folk.longhouse(any);
                else if (i < 16) folk.tent(any);
            }
            default -> {
            }
        }
        for (int i = 0; i < 90; i++) if (!w.house(any)) break;
        for (int i = 0; i < 40; i++) if (!w.cottage(any)) break;
        this.green.things(46, 146);
    }

    /** farms, mills and pens along the roads before the walls */
    private void outside() {
        Works w = new Works(this.site);
        Folk folk = new Folk(this.site);
        int[][] sides = {{0, 188}, {188, 0}, {-188, 0}};
        for (int i = 0; i < 3; i++) {
            Taste near = this.fields(sides[i][0], sides[i][1]);
            if (i < 2) w.mill(near);
            else w.lumber(near);
            w.cottage(near);
            w.cottage(near);
            this.green.pen(near);
            for (int f = 0; f < 5; f++) this.green.field(near);
            w.cottage(near);
        }
        folk.lookout(this.fields(20, 196), 9);
    }
}
