package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Livelihood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * What a place made since version 20 is like: how it has grown, on what land, what it lives from, how rich and how old it is. The
 * land is looked at once, when the place is thought of; the answer is written in its seed, so that everybody knows it afterwards.
 *
 * @param wealth 0 poor, 1 as most, 2 rich
 * @param age    0 founded not long ago, 1 as most, 2 old
 */
record Design(Family family, Soil soil, Livelihood living, int wealth, int age) {
    /** How a place has grown. New ones only at the end: the seeds count them. */
    enum Family {
        /** around a crossing of old roads that meet askew */
        CROSS,
        /** along one road, house by house */
        ROAD,
        /** around a green with its pond */
        GREEN,
        /** on terraces up a slope, with stairs between them */
        TERRACE,
        /** along the water, with jetties */
        SHORE,
        /** founded by somebody with a rope and stakes: straight streets around a square */
        GRID,
        /** two hearts that have grown together */
        TWIN,
        /** at the foot of a small fort */
        FORT,
        /** before the gate of a holy place */
        HOLY,
        /** clearings in a wood, joined by paths */
        CLEARINGS,
        /** in a hollow with a rim of rock around it */
        HOLLOW,
        /** around a knoll with something on its top */
        KNOLL,
        /** along a canal with its bridges */
        CANAL
    }

    /** what the land is like where it stands */
    enum Soil {MILD, COLD, SNOW, DRY, WARM, WET, HIGH, RED}

    private static final int FAMILY = 39, SOIL = 36, LIVING = 32;

    /** what the seed of a place says, or null if it was made before there was anything to say */
    @Nullable
    static Design of(long seed) {
        if (!Places.fresh(seed)) return null;
        Family[] all = Family.values();
        return new Design(all[(int) (seed >>> FAMILY & 31) % all.length], Soil.values()[(int) (seed >>> SOIL & 7)], Livelihood.values()[(int) (seed >>> LIVING & 15) % Livelihood.values().length], share(seed, 0x51F3), share(seed, 0x7A21));
    }

    /** one time in four 0 or 2, or else 1 */
    private static int share(long seed, long salt) {
        long h = (seed & 0xffffffffL) * 0x9E3779B97F4A7C15L + salt * 0xD6E8FEB86659FD93L;
        int n = (int) ((h ^ h >>> 31) >>> 20 & 255);
        return n < 64 ? 0 : n < 190 ? 1 : 2;
    }

    /** @param front where the place looks: the side of its main gate, downhill, or the water */
    static long seed(Family family, Soil soil, Livelihood living, Direction front, long random) {
        return Places.FRESH | (long) family.ordinal() << FAMILY | (long) soil.ordinal() << SOIL | (long) living.ordinal() << LIVING | random & 0xffffff9fL | (long) front.get2DDataValue() << 5;
    }

    /** the side where the water is of a walled place that lies by it */
    static Direction water(long seed) {
        return Direction.from2DDataValue((int) (seed >>> 7 & 3));
    }

    /** what the land of a biome is like */
    static Soil soil(Holder<Biome> biome) {
        String id = biome.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        float warm = biome.value().getBaseTemperature();
        if (tag(biome, "is_badlands")) return Soil.RED;
        if (id.contains("swamp") || id.contains("mangrove") || id.contains("bog") || id.contains("marsh")) return Soil.WET;
        if (id.contains("desert")) return Soil.DRY;
        if (warm < 0.15F) return Soil.SNOW;
        if (tag(biome, "is_mountain") || tag(biome, "is_hill") || id.contains("windswept") || id.contains("meadow")) return Soil.HIGH;
        if (tag(biome, "is_taiga") || warm < 0.4F) return Soil.COLD;
        if (tag(biome, "is_savanna") || tag(biome, "is_jungle") || warm > 0.95F) return Soil.WARM;
        return Soil.MILD;
    }

    static boolean woods(Holder<Biome> biome) {
        return tag(biome, "is_forest") || tag(biome, "is_taiga") || tag(biome, "is_jungle");
    }

    private static boolean tag(Holder<Biome> biome, String id) {
        return biome.is(TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace(id)));
    }

    // ---- looking at the land

    /** What the ground around a point is like. */
    private static final class Lie {
        /** how much of it is water, and how far the closest is, in parts of the breadth of the place */
        double wet, shore = 9;
        /** where the water is, and what goes downhill */
        double wx, wz, gx, gz;
        /** how much it rises from one end to the other, and how far the hills are from such a slope */
        double rise, rough;
        /** the driest and flattest side */
        Direction open = Direction.SOUTH;

        Lie(Kind kind, Land.Ground ground, BlockPos c, int sea) {
            int n = 13, m = n / 2, r = kind.radius, step = Math.max(4, r / m);
            int[] h = look(ground, c.getX() - m * step, c.getZ() - m * step, n, step);
            double sum = 0, sxx = 0, sxy = 0, szy = 0, count = 0, near = 0;
            double[] sides = new double[4];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                double x = i - m, z = j - m, far = Math.hypot(x, z);
                if (far > m + 0.5) continue;
                double y = Math.max(h[i * n + j], sea + 1) - c.getY();
                boolean water = h[i * n + j] < sea - 1;
                count++;
                sum += y;
                sxx += x * x;
                sxy += x * y;
                szy += z * y;
                if (water) {
                    this.wet++;
                    this.shore = Math.min(this.shore, far / m);
                    double w = 1 / (far + 0.5);
                    this.wx += x / (far + 0.01) * w;
                    this.wz += z / (far + 0.01) * w;
                    near += w;
                }
                if (far < 2) continue;
                Direction d = Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.EAST : Direction.WEST : z > 0 ? Direction.SOUTH : Direction.NORTH;
                sides[d.get2DDataValue()] += (water ? 9 : 0) + Math.abs(y);
            }
            double ax = sxy / sxx, az = szy / sxx, mean = sum / count, off = 0;
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                double x = i - m, z = j - m;
                if (Math.hypot(x, z) <= m + 0.5) off += Math.abs(Math.max(h[i * n + j], sea + 1) - c.getY() - mean - ax * x - az * z);
            }
            this.wet /= count;
            this.gx = -ax;
            this.gz = -az;
            this.rise = Math.hypot(ax, az) * m * 2;
            this.rough = off / count;
            int best = 0;
            for (int i = 1; i < 4; i++) if (sides[i] < sides[best]) best = i;
            this.open = Direction.from2DDataValue(best);
        }
    }

    /** roughly how high the ground is: quick, and good enough to know what the land is like */
    private static int[] look(Land.Ground ground, int x0, int z0, int n, int step) {
        int[] h = ground.guess(x0, z0, n, step);
        return h != null ? h : ground.grid(x0, z0, n, step);
    }

    /**
     * People like to live by the water: where there is some close to a seat, the place moves to it, though not always. The same answer
     * for the same ground, however often it is asked.
     */
    static BlockPos lean(Kind kind, Race race, Land.Ground ground, BlockPos seat, int sea) {
        if (kind.walled() || race == Race.TRITON || Math.floorMod(seat.getX() * 31 + seat.getZ() * 17, 4) == 0) return seat;
        int r = kind.radius, n = 17, m = n / 2, step = Math.max(4, (int) (r * 1.3 / m));
        int[] h = look(ground, seat.getX() - m * step, seat.getZ() - m * step, n, step);
        double wx = 0, wz = 0, close = 99;
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            double far = Math.hypot(i - m, j - m);
            // a pond is not enough
            boolean broad = i > 0 && j > 0 && i < n - 1 && j < n - 1 ? h[(i - 1) * n + j] < sea - 1 || h[(i + 1) * n + j] < sea - 1 : true;
            if (h[i * n + j] >= sea - 1 || far > m || !broad) continue;
            close = Math.min(close, far);
            double w = 1 / (far * far + 0.5);
            wx += (i - m) * w;
            wz += (j - m) * w;
        }
        double want = r * 0.42, go = close * step - want;
        if (close > 98 || go < 3 || go > r * 0.95) return seat;
        double far = Math.max(0.01, Math.hypot(wx, wz));
        for (double part : new double[]{1, 0.75, 0.5}) {
            int x = seat.getX() + (int) Math.round(wx / far * go * part), z = seat.getZ() + (int) Math.round(wz / far * go * part), sum = 0, low = 999, high = -999;
            for (int y : ground.grid(x - 10, z - 10, 3, 10)) {
                sum += Math.max(sea + 1, y);
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
            if (low < sea || high - low > 7) continue;
            int wet = 0, all = 0;
            for (int y : look(ground, x - r, z - r, 9, r / 4)) {
                all++;
                if (y < sea - 1) wet++;
            }
            if (wet > all * 0.42) continue;
            return new BlockPos(x, Math.round(sum / 9F), z);
        }
        return seat;
    }

    private static Direction towards(double x, double z) {
        return Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.EAST : Direction.WEST : z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** Thinks of a place on its land. @param wanted how it has to be, or null */
    static long choose(Kind kind, Race race, Land.Ground ground, BlockPos centre, int sea, Soil soil, boolean woods, long random, @Nullable Family wanted) {
        RandomSource dice = new LegacyRandomSource(random);
        Lie lie = new Lie(kind, ground, centre, sea);
        // what it lives from
        Livelihood[] fit = Livelihood.fit(race);
        double[] want = new double[fit.length];
        for (int i = 0; i < fit.length; i++) want[i] = switch (fit[i]) {
            case MINING -> 0.7 + Math.min(2, (lie.rise + lie.rough * 3) / 14) + (soil == Soil.HIGH ? 1 : 0);
            case FARMING -> 2.2 - Math.min(1.7, (lie.rise + lie.rough * 3) / 14) - (soil == Soil.SNOW || soil == Soil.DRY ? 0.4 : 0);
            case LUMBER -> woods ? 2.2 : 0.4;
            case HUNTING -> woods || soil == Soil.SNOW || soil == Soil.WET ? 1.6 : 0.8;
            case HERDING -> woods ? 0.6 : 1.5;
            case TRADE -> lie.shore < 0.9 ? 1.8 : 1;
            default -> 1;
        };
        Livelihood living = fit[pick(dice, want)];
        // and how it has grown
        Map<Family, Double> all = new EnumMap<>(Family.class);
        for (Family f : Family.values()) all.put(f, weight(f, kind, race, living, lie, woods));
        Family family = wanted != null ? wanted : Family.values()[pick(dice, all.values().stream().mapToDouble(Double::doubleValue).toArray())];
        Direction front = kind.walled() ? lie.open : switch (family) {
            case TERRACE -> towards(lie.gx, lie.gz);
            case SHORE, CANAL -> lie.wet > 0 ? towards(lie.wx, lie.wz) : lie.open;
            default -> Direction.from2DDataValue(dice.nextInt(4));
        };
        long rest = dice.nextLong();
        if (kind.walled()) {
            Direction water = towards(lie.wx, lie.wz);
            // the main gate does not lead into the water
            if (family == Family.SHORE && front == water) front = water.getClockWise();
            rest = rest & ~(3L << 7) | (long) water.get2DDataValue() << 7;
        }
        return seed(family, soil, living, front, rest);
    }

    private static int pick(RandomSource dice, double[] weights) {
        double sum = 0;
        for (double w : weights) sum += w;
        double t = dice.nextDouble() * sum;
        for (int i = 0; i < weights.length; i++) if ((t -= weights[i]) < 0) return i;
        return 0;
    }

    private static boolean one(Race race, Race... of) {
        for (Race r : of) if (r == race) return true;
        return false;
    }

    /** how well a way to grow fits; 0 for never */
    private static double weight(Family f, Kind kind, Race race, Livelihood living, Lie lie, boolean woods) {
        boolean small = kind == Kind.HAMLET || kind == Kind.INN, inn = kind == Kind.INN, wild = one(race, Race.ELF, Race.FAE, Race.LYCAN, Race.STONEKIN), flat = lie.rise + lie.rough * 3 < 13;
        boolean slope = lie.rise > 9 && lie.rise < 34 && lie.rough < 3.2, shore = lie.shore < 0.85 && lie.wet > 0.035 && lie.wet < 0.4;
        if (kind.walled()) return switch (f) {
            case CROSS, KNOLL -> 1;
            case GRID -> flat ? 1.1 : 0.4;
            case TWIN, HOLY -> 0.9;
            case CANAL -> flat ? 0.9 : 0.5;
            case SHORE -> shore ? 3 : 0;
            case FORT -> 1;
            default -> 0;
        };
        // the halls of the dwarves need room beside the square
        double hall = race == Race.DWARF && !inn && kind != Kind.TOWN ? 2.6 : 1;
        return switch (f) {
            case CROSS -> (inn ? 1.2 : 0.9) * hall;
            case ROAD -> (small ? 1.3 : 1) * hall;
            case GREEN -> flat ? 1.2 : 0.5;
            case TERRACE -> inn ? 0 : slope ? 4 : 0;
            case SHORE -> !shore ? 0 : lie.shore > 0.2 && lie.shore < 0.66 ? 8 : 2;
            case GRID -> small || wild || race == Race.ORC || race == Race.REVENANT ? 0 : flat ? 1.4 : 0.3;
            case TWIN -> inn ? 0 : kind == Kind.HAMLET ? 0.5 : 0.9;
            case FORT -> (living == Livelihood.ARMS ? 2.4 : 0.8) * (one(race, Race.ELF, Race.FAE) ? 0.3 : one(race, Race.ORC, Race.HUMAN, Race.DRAGONBORN) ? 1.2 : 0.9);
            case HOLY -> living == Livelihood.HOLY ? 3 : 0.6;
            case CLEARINGS -> inn ? 0 : (wild ? 2.2 : 0.25) * (woods ? 1.6 : 0.8);
            case HOLLOW -> (inn ? 0.4 : 0.6) * (one(race, Race.STONEKIN, Race.DRAGONBORN, Race.ORC, Race.REVENANT) ? 2 : 0.8) * (living == Livelihood.MINING ? 1.8 : 1) * (lie.wet > 0.05 ? 0.2 : 1);
            case KNOLL -> inn ? 0.4 : 0.9;
            case CANAL -> small || one(race, Race.ORC, Race.LYCAN, Race.STONEKIN) ? 0 : flat ? lie.shore < 1.2 ? 1.6 : 0.6 : 0.1;
        };
    }
}
