package dragonrealms.build;

import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.List;

/**
 * Those parts of a walled city that are always at the same place, so that they are known without looking at the world: the walls
 * are an octagon around the main square, and at one of its four long sides is the main gate, at the height of the square.
 */
final class CityShape {
    /** from the centre to the middle of the walls, straight */
    static final int WALL = 92;
    /** halves of the breadth and height of the opening of the main gate */
    static final int GATE = 2, GATE_HIGH = 6;
    /** nothing that is lower belongs to the city: there the sewer runs */
    static final int DEEP = -11;
    /** the floor of the first cell under the barracks, from the gate: to its side, down and outwards */
    static final int CELL_SIDE = 22, CELL_DOWN = -5, CELL_OUT = 72;

    /** the same for each kind of walled place */
    static int wall(Kind kind) {
        return kind == Kind.KINGDOM ? 160 : WALL;
    }

    /** how much farther out the walls are than those of a city */
    static int shift(Kind kind) {
        return wall(kind) - WALL;
    }

    /** the ways in, turned from the main gate: a capital has three */
    static Rotation[] gates(Kind kind) {
        return kind == Kind.KINGDOM ? new Rotation[]{Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.COUNTERCLOCKWISE_90} : new Rotation[]{Rotation.NONE};
    }

    private CityShape() {
    }

    /** as far as the walls if this is {@link #WALL} */
    static double far(double x, double z) {
        double a = Math.abs(x), b = Math.abs(z);
        return Math.max(Math.max(a, b), (a + b) * 0.72);
    }

    /** where the main gate looks */
    static Direction gate(long seed) {
        return Direction.from2DDataValue((int) Math.floorMod(seed >> 5, 4L));
    }

    /** Blocks beyond the middle of the walls of a place, less than 0 inside; in the coordinates of its plan. */
    static double past(Kind kind, long seed, double x, double z) {
        Outline o = Outline.of(kind, seed);
        return o == null ? far(x, z) - wall(kind) : o.pastPlan(x, z);
    }

    /** the gates of a place: where each of them is on its side */
    static List<Outline.Gate> openings(Kind kind, long seed) {
        Outline o = Outline.of(kind, seed);
        if (o != null) return o.gates;
        return java.util.Arrays.stream(gates(kind)).map(t -> new Outline.Gate(t, 0, wall(kind))).toList();
    }

    /** from the plan to a gate: to its side, and outwards, where the wall is 92 as in a city of old */
    static int[] before(Outline.Gate gate, long seed, int x, int z) {
        Direction f = gate.turn().rotate(gate(seed)), r = f.getCounterClockWise();
        return new int[]{x * r.getStepX() + z * r.getStepZ() - gate.side(), x * f.getStepX() + z * f.getStepZ() - gate.out() + WALL};
    }

    /** @param side to the right of somebody who looks out @param out from the centre, as if the wall were where it was in the old places */
    static BlockPos at(Realm realm, int side, int up, int out) {
        Outline o = Outline.of(realm.kind(), realm.seed());
        if (o != null) return realm.centre().offset(o.plan(o.gates.getFirst().side() - side, up, out - wall(realm.kind()) + o.gates.getFirst().out()));
        Direction f = gate(realm.seed()), r = f.getClockWise();
        return realm.centre().offset(f.getStepX() * out + r.getStepX() * side, up, f.getStepZ() * out + r.getStepZ() * side);
    }

    /** the middles of the thresholds of all gates; the first one is the main gate */
    static List<BlockPos> gates(Realm realm) {
        List<BlockPos> all = new ArrayList<>();
        Outline o = Outline.of(realm.kind(), realm.seed());
        if (o != null) {
            for (Outline.Gate g : o.gates) {
                int[] p = Outline.local(g.turn(), g.side(), g.out());
                all.add(realm.centre().offset(o.plan(p[0], 1, p[1])));
            }
            return all;
        }
        BlockPos main = at(realm, 0, 1, wall(realm.kind())).subtract(realm.centre());
        for (Rotation turn : gates(realm.kind())) all.add(realm.centre().offset(main.rotate(turn)));
        return all;
    }
}
