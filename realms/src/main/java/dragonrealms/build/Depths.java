package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** The village of the tritons: domes with air in them on the floor of the sea, joined by tunnels of glass, and a tower that comes out of the water with a pier. */
final class Depths {
    private final Site site;
    private final Plan plan;
    private final Land land;
    private int floor, surface;

    private Depths(Site site) {
        this.site = site;
        this.plan = site.plan;
        this.land = site.land;
    }

    static void draw(Site site) {
        new Depths(site).all();
    }

    private void all() {
        this.site.drowned = true;
        this.surface = this.land.sea;
        // under the lowest of the ground, so that nothing has to hang in the water
        double sum = 0;
        int n = 0;
        for (int x = -36; x <= 36; x += 6) for (int z = -36; z <= 36; z += 6) if (Math.hypot(x, z) < 38) {
            sum += this.land.raw(x, z);
            n++;
        }
        this.floor = Math.min((int) Math.round(sum / n) + 1, this.surface - 10);
        List<double[]> domes = new ArrayList<>();
        domes.add(new double[]{0, 0, 11});
        int count = 7;
        double turn = this.site.dice.nextDouble() * 6.28;
        for (int i = 0; i < count; i++) {
            double a = turn + i * Math.PI * 2 / count, r = 27 + (i % 2) * 5;
            domes.add(new double[]{Math.round(Math.cos(a) * r), Math.round(Math.sin(a) * r), i % 3 == 0 ? 7.4 : 6.2});
        }
        List<int[]> ways = new ArrayList<>();
        if (this.site.design != null) this.reef(domes, ways);
        for (double[] d : domes) this.dome(d[0], d[1], d[2]);
        for (int[] w : ways) this.tunnel(domes.get(w[0]), domes.get(w[1]));
        if (this.site.design == null) for (int i = 1; i < domes.size(); i++) {
            this.tunnel(domes.get(0), domes.get(i));
            if (i % 2 == 1 && i + 1 < domes.size()) this.tunnel(domes.get(i), domes.get(i + 1));
        }
        this.square();
        for (int i = 1; i < domes.size(); i++) this.home(domes.get(i), i);
        this.tower(domes.get(1));
        this.garden();
        this.site.doors.add(new BlockPos(0, this.floor + 1, 5));
        for (int x = -this.land.radius; x <= this.land.radius; x++) for (int z = -this.land.radius; z <= this.land.radius; z++) if (Math.hypot(x, z) < (this.site.design == null ? 44 : 48)) this.land.use(x, z, Land.KEEP);
        this.land.settle();
        int[] more = {0};
        // the others stroll about under the big dome
        this.site.settle(16, () -> {
            for (int i = more[0]++; i < 16; i = more[0]++) {
                double a = i * 2.4;
                BlockPos at = new BlockPos((int) Math.round(Math.cos(a) * 6), this.floor + 1, (int) Math.round(Math.sin(a) * 6));
                BlockState feet = this.plan.get(at.getX(), at.getY(), at.getZ()), head = this.plan.get(at.getX(), at.getY() + 1, at.getZ());
                if (feet == null || !feet.isAir() || head == null || !head.isAir()) continue;
                return new Site.Post(at, i % 2 == 0 ? Job.HUNTER : Job.MERCHANT, 90, -1);
            }
            return null;
        });
    }

    /** Since version 20 the domes grow like coral: around the great one, in a chain, like a tree, or as two bunches. */
    private void reef(List<double[]> domes, List<int[]> ways) {
        var dice = this.site.dice;
        int form = this.site.design.family().ordinal() % 5, count = 6 + dice.nextInt(4);
        double turn = dice.nextDouble() * 6.28;
        domes.clear();
        domes.add(new double[]{0, 0, 10 + dice.nextInt(3)});
        for (int t = 0; t < 900 && domes.size() <= count; t++) {
            int n = domes.size(), from = switch (form) {
                case 0 -> 0;
                case 1 -> n <= 2 ? 0 : n - 2;   // two arms
                case 2 -> n <= 3 ? 0 : 1 + dice.nextInt(n - 1);
                case 3 -> n == 1 ? 0 : dice.nextInt(3) == 0 ? 0 : 1;   // the second one is nearly as great as the first
                default -> n == 1 ? 0 : dice.nextInt(4) == 0 ? 0 : n - 1;
            };
            double[] p = domes.get(from);
            double r = form == 3 && n == 1 ? 9 : 5.8 + dice.nextInt(4) * 0.7, far = p[2] + r + 5 + dice.nextInt(7);
            double a = form == 1 && t < 400 ? turn + n % 2 * Math.PI + (dice.nextDouble() - 0.5) * 1.7 : dice.nextDouble() * 6.28;
            double x = Math.round(p[0] + Math.cos(a) * far), z = Math.round(p[1] + Math.sin(a) * far);
            boolean fits = Math.hypot(x, z) + r < (n == 1 ? 38 : 45);
            for (double[] o : domes) if (o != p && Math.hypot(o[0] - x, o[1] - z) < o[2] + r + 4) fits = false;
            for (int i = 0; i < domes.size() && fits; i++) if (i != from && this.crosses(p[0], p[1], x, z, domes.get(i))) fits = false;
            for (int[] w : ways) if (fits && this.crosses(domes.get(w[0])[0], domes.get(w[0])[1], domes.get(w[1])[0], domes.get(w[1])[1], new double[]{x, z, r})) fits = false;
            if (!fits) continue;
            domes.add(new double[]{x, z, r});
            ways.add(new int[]{from, n});
        }
        // some neighbours have dug a way of their own
        for (int i = 1; i < domes.size(); i++) for (int j = i + 1; j < domes.size(); j++) {
            double[] p = domes.get(i), q = domes.get(j);
            int a = i, b = j;
            if (Math.hypot(p[0] - q[0], p[1] - q[1]) > p[2] + q[2] + 12 || ways.stream().anyMatch(w -> w[0] == a && w[1] == b) || dice.nextInt(3) == 0) continue;
            boolean clear = true;
            for (int k = 0; k < domes.size(); k++) if (k != i && k != j && this.crosses(p[0], p[1], q[0], q[1], domes.get(k))) clear = false;
            if (clear) ways.add(new int[]{i, j});
        }
    }

    /** a tunnel between two points would touch a dome */
    private boolean crosses(double ax, double az, double bx, double bz, double[] dome) {
        double dx = bx - ax, dz = bz - az, t = Math.clamp(((dome[0] - ax) * dx + (dome[1] - az) * dz) / (dx * dx + dz * dz), 0, 1);
        return Math.hypot(ax + dx * t - dome[0], az + dz * t - dome[1]) < dome[2] + 4;
    }

    private int lift(double r, double far) {
        return (int) Math.round(Math.sqrt(Math.max(0, r * r - far * far)) * 0.86);
    }

    /** glass between ribs of stone; its floor is of planks and stone */
    private void dome(double cx, double cz, double r) {
        Paint floor = this.site.mix("prismarine_bricks*2,dark_prismarine"), wall = this.site.mix("prismarine_bricks*3,prismarine");
        for (int x = Mth.floor(cx - r - 1); x <= cx + r + 1; x++) for (int z = Mth.floor(cz - r - 1); z <= cz + r + 1; z++) {
            double far = Math.hypot(x - cx, z - cz);
            if (far > r + 0.3) continue;
            int top = this.floor + 1 + this.lift(r, far), next = far + 1 > r + 0.3 ? this.floor : this.floor + 1 + this.lift(r, far + 1);
            boolean rim = far > r - 0.7;
            int spoke = Math.floorMod((int) Math.round(Math.atan2(z - cz, x - cx) / (Math.PI / 4) * 100), 100);
            boolean rib = (spoke < 12 || spoke > 88) && far > 1.5 || far < 1.6;
            for (int y = this.floor - 2; y <= top; y++) {
                BlockState s;
                if (y < this.floor) s = wall.at(x, y, z);
                else if (y == this.floor) s = rim ? wall.at(x, y, z) : floor.at(x, y, z);
                else if (rim && y <= this.floor + 2) s = rib ? Kit.of("dark_prismarine") : wall.at(x, y, z);
                else if (y > next || rim) s = rib ? Kit.of(y == top && far < 1.6 ? "sea_lantern" : "dark_prismarine") : Kit.of("light_blue_stained_glass");
                else s = Kit.AIR;
                BlockState old = this.plan.get(x, y, z);
                if (old != null && old.isAir()) continue;
                this.plan.set(x, y, z, s);
            }
        }
    }

    private void tunnel(double[] a, double[] b) {
        double length = Math.hypot(b[0] - a[0], b[1] - a[1]), dx = (b[0] - a[0]) / length, dz = (b[1] - a[1]) / length;
        int far = Mth.ceil(Math.max(Math.max(Math.abs(a[0]), Math.abs(a[1])), Math.max(Math.abs(b[0]), Math.abs(b[1])))) + 4;
        for (int pass = 0; pass < 2; pass++) for (int x = -far; x <= far; x++) for (int z = -far; z <= far; z++) {
            double t = (x - a[0]) * dx + (z - a[1]) * dz, off = Math.abs((x - a[0]) * dz - (z - a[1]) * dx);
            if (t < a[2] - 1.4 || t > length - b[2] + 1.4 || off > 2.6) continue;
            for (int y = this.floor - 1; y <= this.floor + 4; y++) {
                boolean in = off <= 1.5 && y > this.floor && y < this.floor + 4;
                if (pass == 0 && !in) {
                    BlockState old = this.plan.get(x, y, z);
                    if (old != null) continue;
                    boolean ring = Math.floorMod((int) Math.floor(t), 5) == 0;
                    this.plan.set(x, y, z, Kit.of(y <= this.floor ? "prismarine_bricks" : ring ? "dark_prismarine" : "light_blue_stained_glass"));
                } else if (pass == 1 && in) this.plan.set(x, y, z, Kit.AIR);
            }
        }
    }

    /** the big dome: a conduit over a basin, coral, a shrine and stalls */
    private void square() {
        Brush b = new Brush(this.plan, 0, this.floor, 0, Rotation.NONE);
        b.drum(0, 0, 1.6, 2.6, 1, 1, "dark_prismarine");
        b.drum(0, 0, -1, 1.6, 1, 1, "water");
        b.drum(0, 0, -1, 1.6, 0, 0, "sea_lantern");
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.39;
            int x = (int) Math.round(Math.cos(a) * 9), z = (int) Math.round(Math.sin(a) * 9);
            if (!b.free(x, 1, z)) continue;
            b.set(x, 1, z, i % 2 == 0 ? "sea_lantern" : "decorated_pot");
        }
        Works works = new Works(this.site);
        works.stall(b.at(-7, 0, -5), "cyan", "shop_food", Job.MERCHANT);
        works.stall(b.at(4, 0, -5), "pink", "shop_mage", Job.MERCHANT);
        for (int side = -1; side <= 1; side += 2) {
            b.set(side * 4, 1, 5, Holy.block(this.site.faith, "brazier", Kit.N, this.site.race));
            b.set(side * 2, 1, 6, Holy.block(this.site.faith, "candelabra", Kit.N, this.site.race));
        }
        b.set(0, 1, 7, Holy.block(this.site.faith, "statue", Kit.N, this.site.race));
        b.set(0, 1, 5, Holy.block(this.site.faith, "altar", Kit.N, this.site.race));
        b.store(3, 1, 7, "chest", Kit.N, "temple_old");
        this.site.post(new BlockPos(0, this.floor + 1, 4), Job.PRIEST, 0, -1);
        this.site.post(new BlockPos(5, this.floor + 1, 2), Job.GUARD, 6, -1);
        this.site.post(new BlockPos(-5, this.floor + 1, 2), Job.LORD, 2, -1);
    }

    private void home(double[] d, int i) {
        int r = (int) d[2], cx = (int) d[0], cz = (int) d[1], w = r * 2 + 3;
        Lot lot = new Lot(new Brush(this.plan, cx - r - 1, this.floor, cz - r - 1, Rotation.NONE), w, w, this.site.houses++, this.site.dice);
        Room room = new Room(this.site, this.site.style, lot, 1, 5);
        this.site.building(lot).high(8);
        boolean first = i == 1;
        for (int x = 0; x < w; x++) for (int z = 0; z < w; z++) {
            double far = Math.hypot(x - r - 1, z - r - 1);
            // where the tunnels come in stays free
            boolean open = lot.brush().free(x, 1, z) && far <= d[2] - 0.7;
            if (!open) continue;
            room.open(x, z);
            boolean mouth = false;
            for (Direction f : Kit.SIDES) for (int k = 1; k <= 2; k++) {
                int px = x + f.getStepX() * k, pz = z + f.getStepZ() * k;
                if (Math.hypot(px - r - 1, pz - r - 1) > d[2] - 0.7 && lot.brush().free(px, 1, pz)) mouth = true;
            }
            if (mouth || first && far < 4.4) room.keep(x, z);
        }
        if (first) {
            room.chest("house");
            return;
        }
        for (int k = 0; k < (i % 3 == 0 ? 4 : 3); k++) room.bed(false, false);
        room.chest(i % 3 == 0 ? "rich_house" : "house");
        room.barrels("house_food");
        room.kitchen();
        switch (i) {
            case 2 -> room.work(Job.SMITH, 3, room.thing("anvil", false));
            case 3 -> room.work(Job.MAGE, 3, room.thing("brewing_stand", false));
            case 4 -> room.work(Job.FARMER, 4, room.thing("composter[level=5]", false));
            case 5 -> room.work(Job.COOK, 4, room.thing("smoker[lit=true]", false));
            case 6 -> room.work(Job.HUNTER, 4, room.thing("target", false));
            default -> room.work(Job.TAMER, 5, null);
        }
        room.table(false);
        room.shelves(2);
        room.rug(2, 2);
    }

    /** a round tower with stairs up to the air */
    private void tower(double[] d) {
        int cx = (int) d[0], cz = (int) d[1], top = this.surface + 2 - this.floor;
        Brush b = new Brush(this.plan, cx, this.floor, cz, Rotation.NONE);
        Paint wall = this.site.mix("prismarine_bricks*3,prismarine");
        for (int y = 1; y <= top; y++) {
            int at = y;
            b.drum(0, 0, 3, 4, y, y, y < 4 ? (_, _, _) -> Kit.AIR : at % 5 == 0 ? this.site.mix("dark_prismarine") : at > top - 6 || at % 5 == 2 ? wall : (x, q, z) -> (x + z & 3) == 0 ? wall.at(x, q, z) : Kit.of("light_blue_stained_glass"));
            b.drum(0, 0, -1, 3, y, y, (_, _, _) -> Kit.AIR);
        }
        b.drum(0, 0, 0, 0.4, 1, top, "dark_prismarine");
        b.set(0, top + 1, 0, "dark_prismarine");
        b.set(0, top + 2, 0, "sea_lantern");
        // a winding stair three blocks broad around the pillar
        double step = 0.42;
        for (int i = 0; i < top * 6; i++) {
            double t = i / 6.0, a = t * step + 0.3;
            int y = (int) Math.floor(t) + 1;
            for (double r = 0.9; r <= 3.1; r += 0.35) {
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                if (x == 0 && z == 0 || Math.hypot(x, z) > 3.3 || y > top || !b.free(x, y, z) || !b.free(x, y - 1, z) && y > 1 && !b.free(x, y - 1, z)) continue;
                if (b.get(x, y - 1, z) != null && !b.free(x, y - 1, z) && y > 1) continue;
                b.slab(x, y, z, "prismarine_bricks", t % 1 > 0.5);
            }
        }
        // the platform over the waves, a roof and the pier
        b.drum(0, 0, 3, 7, top, top, "warped_planks");
        b.drum(0, 0, 3, 7, top - 1, top - 1, "dark_prismarine");
        b.drum(0, 0, 3, 7.4, top + 1, top + 5, (_, _, _) -> Kit.AIR);
        b.drum(0, 0, 6, 7, top + 1, top + 1, "warped_fence");
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.26;
            int x = (int) Math.round(Math.cos(a) * 5), z = (int) Math.round(Math.sin(a) * 5);
            for (int y = 1; y <= 4; y++) b.set(x, top + y, z, "prismarine_wall");
        }
        for (int r = 6; r >= 0; r--) b.drum(0, 0, r - 1, r, top + 5 + (6 - r) / 2, top + 5 + (6 - r) / 2, (6 - r) % 2 == 0 ? (_, _, _) -> Kit.of("dark_prismarine_slab") : (_, _, _) -> Kit.of("dark_prismarine_slab[type=top]"));
        double away = Math.hypot(cx, cz);
        double dx = cx / away, dz = cz / away;
        Direction out = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Kit.E : Kit.W : dz > 0 ? Kit.S : Kit.N, side = out.getClockWise();
        for (int k = 5; k <= 17; k++) for (int s = -2; s <= 2; s++) {
            int x = out.getStepX() * k + side.getStepX() * s, z = out.getStepZ() * k + side.getStepZ() * s;
            if (Math.abs(s) < 2) {
                if (k > 6) b.set(x, top, z, "warped_planks");
                b.air(x, top + 1, z);
                b.air(x, top + 2, z);
            } else if (k % 4 == 1 && k > 7) {
                for (int y = top - 6; y <= top + 1; y++) b.set(x, y, z, "warped_fence[waterlogged=" + (y + this.floor <= this.surface - 1) + "]");
                b.set(x, top + 2, z, "lantern");
            }
        }
        this.site.post(b.pos(out.getStepX() * 5, top + 1, out.getStepZ() * 5), Job.GUARD, 5, -1);
        this.site.post(b.pos(out.getStepX() * 15, top + 1, out.getStepZ() * 15), Job.HUNTER, 8, -1);
        this.site.entry = b.pos(out.getStepX() * 16, top + 1, out.getStepZ() * 16);
    }

    /** kelp, coral and lights around the domes */
    private void garden() {
        String[] corals = {"tube", "brain", "bubble", "fire", "horn"};
        for (int i = 0; i < 90; i++) {
            double a = this.site.dice.nextDouble() * 6.28, r = 14 + this.site.dice.nextInt(32);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r), y = Math.round(this.land.raw(x, z)) + 1;
            boolean clear = y < this.surface - 3;
            for (int p = -1; p <= 1; p++) for (int q = -1; q <= 1; q++) for (int h = 0; h < 3; h++) clear &= this.plan.get(x + p, y + h, z + q) == null;
            if (!clear) continue;
            String coral = corals[this.site.dice.nextInt(5)];
            if (i % 5 == 0) {
                this.plan.set(x, y - 1, z, Kit.of("prismarine"));
                this.plan.set(x, y, z, Kit.of("prismarine_wall[waterlogged=true]"));
                this.plan.set(x, y + 1, z, Kit.of("sea_lantern"));
            } else {
                this.plan.set(x, y - 1, z, Kit.of(coral + "_coral_block"));
                this.plan.set(x, y, z, Kit.of(coral + "_coral_block"));
                if (this.site.dice.nextBoolean()) this.plan.set(x + 1, y, z, Kit.of(coral + "_coral_block"));
                this.plan.set(x, y + 1, z, Kit.of(coral + "_coral[waterlogged=true]"));
                if (this.site.dice.nextInt(3) == 0) this.plan.set(x - 1, y - 1, z, Kit.of(coral + "_coral_block"));
            }
        }
    }
}
