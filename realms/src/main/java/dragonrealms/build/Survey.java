package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;

import java.util.Arrays;

/** Looks for a good piece of ground around a point. */
final class Survey {
    private Survey() {
    }

    /** how rough the ground may be: heights that nearly all of it stays within, and how much of it may be under water */
    private static double range(Kind kind, Race race) {
        return switch (kind) {
            case HAMLET -> race == Race.DWARF ? 44 : 24;
            case TOWN -> 32;
            case CITY -> 34;
            case KINGDOM -> 44;
            case BIG_HAMLET -> race == Race.DWARF ? 46 : 30;
            case INN -> 20;
        };
    }

    private static boolean hope(int[] guess, int sea, double range) {
        int[] all = guess.clone();
        int wet = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i] < sea - 5) wet++;
            all[i] = Math.max(all[i], sea);
        }
        Arrays.sort(all);
        return wet < all.length * 0.5 && all[all.length * 3 / 4] - all[all.length / 4] < range;
    }

    /** @return the middle of the main square, on the ground, or null if nobody would build here */
    static BlockPos seat(Kind kind, Race race, Land.Ground ground, int sea, int x, int z) {
        if (race == Race.TRITON && kind == Kind.HAMLET) return deep(ground, sea, x, z);
        int step = switch (kind) {
            case HAMLET -> 14;
            case BIG_HAMLET -> 17;
            case INN -> 13;
            case KINGDOM -> 28;
            default -> 24;
        }, reach = switch (kind) {
            case HAMLET -> 3;
            case TOWN -> 4;
            case CITY -> 4;
            case KINGDOM -> 7;
            case BIG_HAMLET -> 4;
            case INN -> 2;
        }, play = switch (kind) {
            case HAMLET -> 3;
            case BIG_HAMLET, KINGDOM -> 2;
            case INN -> 4;
            default -> 0;
        }, n = reach + play, side = n * 2 + 1;
        // a first look: most places are sea or mountain
        int[] h = ground.guess(x - n * step, z - n * step, side, step);
        if (h != null && !hope(h, sea, range(kind, race))) return null;
        h = ground.grid(x - n * step, z - n * step, side, step);
        double best = 1e9;
        BlockPos seat = null;
        for (int a = -play; a <= play; a++) for (int b = -play; b <= play; b++) {
            int[] all = new int[(reach * 2 + 1) * (reach * 2 + 1)];
            int count = 0, under = 0;
            double steep = 0;
            for (int i = -reach; i <= reach; i++) for (int j = -reach; j <= reach; j++) {
                if (i * i + j * j > reach * reach + 2) continue;
                int at = (n + a + i) * side + n + b + j, y = h[at];
                if (y < sea) under++;
                all[count++] = Math.max(y, sea);
                if (i < reach && j < reach) steep += Math.max(0, Math.abs(y - h[at + 1]) - step * 0.35) + Math.max(0, Math.abs(y - h[at + side]) - step * 0.35);
            }
            Arrays.sort(all, 0, count);
            int low = all[count / 14], high = all[count - 1 - count / 14], middle = h[(n + a) * side + n + b];
            if (high - low > range(kind, race) || under > count * (kind == Kind.TOWN ? 0.3 : kind.walled() ? 0.25 : 0.2) || middle < sea || steep > count * (kind == Kind.HAMLET ? 1 : kind == Kind.BIG_HAMLET ? 1.4 : 2.2)) continue;
            double score = high - low + under * 2 + steep + Math.hypot(a, b) * 0.7 + Math.abs(middle - all[count / 2]);
            if (score >= best) continue;
            best = score;
            seat = new BlockPos(x + a * step, Math.max(sea + 1, middle), z + b * step);
        }
        if (seat == null) return null;
        int sum = 0;
        for (int y : ground.grid(seat.getX() - 10, seat.getZ() - 10, 3, 10)) sum += Math.max(sea + 1, y);
        return seat.atY(Math.round(sum / 9F));
    }

    /** a floor of sand that is neither too deep nor too close to the air. @return its middle, at the height of the sea */
    private static BlockPos deep(Land.Ground ground, int sea, int x, int z) {
        int[] h = ground.guess(x - 42, z - 42, 7, 14);
        if (h != null) for (int i = 0; i < h.length; i += 8) if (h[i] > sea - 3) return null;
        h = ground.grid(x - 42, z - 42, 7, 14);
        int sum = 0, shallow = 0;
        for (int y : h) {
            sum += y;
            if (y > sea - 8) shallow++;
        }
        int mean = sum / h.length;
        return mean < sea - 11 && mean > sea - 27 && shallow < 5 ? new BlockPos(x, sea, z) : null;
    }
}
