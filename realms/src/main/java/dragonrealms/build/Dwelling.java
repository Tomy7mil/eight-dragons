package dragonrealms.build;

import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** A house that nobody lives in, in the coordinates of the drawing of its place: see {@link Homes}. */
record Dwelling(int index, BlockPos door, BlockPos inside, List<BlockPos> beds, List<BlockPos> free, BlockPos from, BlockPos to, int price, String size) {
    boolean has(BlockPos p) {
        return p.getX() >= this.from.getX() && p.getX() <= this.to.getX() && p.getY() >= this.from.getY() && p.getY() <= this.to.getY() && p.getZ() >= this.from.getZ() && p.getZ() <= this.to.getZ();
    }

    /** the number of the house on a sign, or -1 if it tells something else */
    static int index(String text) {
        if (!text.startsWith("sale:") && !text.startsWith("home:")) return -1;
        String[] parts = text.split(":", 3);
        try {
            return Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---- which houses

    static int count(Kind kind) {
        return switch (kind) {
            case HAMLET, INN -> 0;
            case BIG_HAMLET -> 1;
            case TOWN -> 2;
            case CITY -> 3;
            case KINGDOM -> 5;
        };
    }

    /** a house with beds for a family that is no hut nor belongs to a trade */
    private static boolean fits(Site site, int house, int beds) {
        Building b = site.buildings.get(house);
        return b != null && b.id.equals("house") && b.door != null && b.cells != null && b.cells.cardinality() >= 45 && beds >= 2;
    }

    /** In places of our days some houses are kept empty before anybody moves in: big and small ones. */
    static Set<Integer> reserve(Site site) {
        Map<Integer, Integer> beds = beds(site, false);
        List<Integer> all = new ArrayList<>(beds.keySet().stream().filter(h -> fits(site, h, beds.get(h))).sorted(Comparator.comparingLong(h -> site.plan.hash(h, 77, 5))).toList());
        Set<Integer> taken = new LinkedHashSet<>();
        int n = count(site.kind);
        for (int h : all) if (taken.size() < n / 3 && beds.get(h) >= 5) taken.add(h);
        for (int h : all) if (taken.size() < n) taken.add(h);
        return taken;
    }

    private static Map<Integer, Integer> beds(Site site, boolean empty) {
        Set<BlockPos> homes = new HashSet<>();
        if (empty) for (Plan.Spot spot : site.plan.spots) homes.add(spot.home());
        Map<Integer, Integer> beds = new TreeMap<>();
        Set<Integer> lived = new HashSet<>();
        for (Site.Bed bed : site.beds) {
            if (homes.contains(bed.at())) lived.add(bed.house());
            beds.merge(bed.house(), 1, Integer::sum);
        }
        beds.keySet().removeAll(lived);
        return beds;
    }

    /** the houses where nobody lives, in the coordinates of the plan */
    static List<Dwelling> list(Site site, List<Guide.Lodge> lodges) {
        List<Dwelling> homes = new ArrayList<>();
        int n = count(site.kind);
        if (n == 0 || site.drowned) return homes;
        Map<Integer, Integer> beds = beds(site, true);
        List<Integer> numbers = new ArrayList<>(site.buildings.keySet());
        for (int house : beds.keySet().stream().filter(h -> fits(site, h, beds.get(h))).sorted(Comparator.comparingLong(h -> site.plan.hash(h, 77, 5))).toList()) {
            if (homes.size() >= n) break;
            Guide.Lodge lodge = lodges.get(numbers.indexOf(house));
            BlockPos inside = Guide.inside(site.plan, lodge);
            if (inside == null) continue;
            int x0 = 999, z0 = 999, x1 = -999, z1 = -999;
            for (int x = -site.land.radius; x <= site.land.radius; x++) for (int z = -site.land.radius; z <= site.land.radius; z++) {
                int a = lodge.side(x, z), b = lodge.deep(x, z);
                if (a < 0 || b < 0 || a >= lodge.w() || b >= lodge.d() || !lodge.cells().get(a * lodge.d() + b)) continue;
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
                z0 = Math.min(z0, z);
                z1 = Math.max(z1, z);
            }
            List<BlockPos> feet = site.beds.stream().filter(b -> b.house() == house).map(Site.Bed::at).toList(), free = new ArrayList<>();
            for (int y : new int[]{lodge.y() + 1, lodge.y() + 1 + lodge.high()}) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                BlockPos p = new BlockPos(x, y, z);
                if (free.size() < 8 && Guide.clear(site.plan, p) && site.plan.solid(x, y - 1, z) && p.distSqr(lodge.door()) > 9 && p.distSqr(inside) > 2 && free.stream().allMatch(o -> o.distSqr(p) >= 4)) free.add(p);
            }
            int area = lodge.cells().cardinality();
            double rate = switch (site.kind) {
                case BIG_HAMLET -> 0.8;
                case CITY -> 1.5;
                case KINGDOM -> 2;
                default -> 1;
            };
            homes.add(new Dwelling(homes.size(), lodge.door(), inside, feet, free, new BlockPos(x0, lodge.y() - 6, z0), new BlockPos(x1, lodge.y() + 18, z1), (int) Math.round((area / 2.0 + feet.size() * 14) * rate / 5) * 5, feet.size() <= 2 ? "cottage" : feet.size() <= 4 ? "house" : "manor"));
        }
        return homes;
    }
}
