package dragonrealms.build;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * How the streets and squares of a place of version 20 are paved: streets are worn in patches and crumble at their edges, and squares
 * have a pattern of their own in every place: rings around the middle, bands, a net, big slabs like a chessboard, or nothing but trodden ground.
 */
final class Paving {
    private final Site site;
    private final Plan plan;
    private final Land land;
    /** from the stuff that there is most of to the rarest */
    private final List<BlockState> path, square;
    /** 1 for the columns at the edge of a street or square, 2 beside them */
    private final byte[] edge;
    private final int form, step, turn;

    Paving(Site site) {
        this.site = site;
        this.plan = site.plan;
        this.land = site.land;
        this.path = ranked(site.style.path);
        this.square = ranked(site.style.square);
        LegacyRandomSource dice = new LegacyRandomSource(this.plan.seed + 77);
        String first = site.style.square.split("[*,\\[]")[0];
        boolean cut = first.contains("brick") || first.contains("tiles") || first.contains("polished") || first.contains("smooth") || first.contains("cut") || first.contains("cobble");
        this.form = !cut || this.square.size() < 2 ? 4 : dice.nextInt(4);
        this.step = 4 + dice.nextInt(3);
        this.turn = dice.nextInt(2);
        int n = this.land.side;
        this.edge = new byte[n * n];
        for (int pass = 1; pass <= 2; pass++) for (int i = n; i < n * n - n; i++) {
            if (!this.way(i) || this.edge[i] != 0) continue;
            for (int d : new int[]{1, -1, n, -n}) if (pass == 1 ? !this.way(i + d) && this.land.use[i + d] != Land.HOUSE : this.edge[i + d] == 1) this.edge[i] = (byte) pass;
        }
    }

    private boolean way(int i) {
        return this.land.use[i] == Land.STREET || this.land.use[i] == Land.PLAZA;
    }

    /** each only once, the most frequent first */
    private static List<BlockState> ranked(String text) {
        List<BlockState> all = Kit.list(text), one = new ArrayList<>();
        all.forEach(s -> {
            if (!one.contains(s)) one.add(s);
        });
        one.sort(java.util.Comparator.comparingInt((BlockState s) -> -java.util.Collections.frequency(all, s)));
        return one;
    }

    private double chance(int x, int z, int salt) {
        return this.plan.chance(x, salt, z, 1000) / 1000.0;
    }

    /** one of them in great patches, the first ones more often */
    private BlockState patch(List<BlockState> of, int x, int z, double wide) {
        double n = this.plan.noise(x * wide, 40, z * wide) * 0.86 + this.chance(x, z, 41) * 0.14;
        // the noise is thick in the middle: the most frequent stuff belongs there
        double away = Math.abs(n - 0.5) * 2;
        return of.get(Math.min(of.size() - 1, (int) (away * away * 1.5 * of.size() + (away > 0.42 ? 0.5 : 0))));
    }

    BlockState street(int x, int z) {
        int e = this.edge[this.land.index(x, z)];
        double c = this.chance(x, z, 43);
        // the edge crumbles
        if (e == 1 && c < 0.42 || e == 2 && c < 0.1) return this.path.get(this.path.size() - 1 - (c * 50 % 1 < 0.3 && this.path.size() > 2 ? 1 : 0));
        return this.patch(this.path, x, z, 0.17);
    }

    BlockState square(int x, int z) {
        int i = this.land.index(x, z), e = this.edge[i];
        double c = this.chance(x, z, 47);
        if (this.form == 4) return e == 1 && c < 0.4 ? this.path.getFirst() : this.patch(this.square, x, z, 0.21);
        BlockState main = this.square.get(this.turn), trim = this.square.get(1 - this.turn);
        if (e == 1) return c < 0.12 ? this.path.getLast() : trim;
        // what is worn or was mended
        if (c < 0.07 && this.square.size() > 2) return this.square.get(2 + (int) (c * 1000) % (this.square.size() - 2));
        BlockPos heart = BlockPos.ZERO;
        for (BlockPos p : this.site.squares) if (Math.hypot(p.getX() - x, p.getZ() - z) < Math.hypot(heart.getX() - x, heart.getZ() - z)) heart = p;
        int dx = x - heart.getX(), dz = z - heart.getZ();
        boolean line = switch (this.form) {
            case 0 -> (int) Math.round(Math.hypot(dx, dz)) % this.step == 0 || Math.hypot(dx, dz) > 6 && (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz));
            case 1 -> Math.floorMod(dx, this.step + 1) == 0 || Math.floorMod(dz, this.step + 1) == 0;
            case 2 -> Math.floorMod(dx + dz, this.step + 2) == 0 || Math.floorMod(dx - dz, this.step + 2) == 0;
            default -> Math.floorMod(Math.floorDiv(dx + 1, 3) + Math.floorDiv(dz + 1, 3), 2) == 0;
        };
        return line ? trim : main;
    }
}
