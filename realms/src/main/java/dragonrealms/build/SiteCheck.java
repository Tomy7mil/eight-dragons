package dragonrealms.build;

import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Walks through a place that is already built, to make sure that everybody can get everywhere. For tests and for {@code /reino check}. */
final class SiteCheck {
    @FunctionalInterface
    interface View {
        BlockState get(int x, int y, int z);
    }

    /** from where to where a block is in the way of somebody who goes through its middle; low is over high if it is not */
    private record Solid(double low, double high, boolean climb, boolean opens) {
    }

    private static final double TALL = 1.79;
    private final View view;
    private final Map<BlockState, Solid> known = new IdentityHashMap<>();
    /** how high the feet are at every block that can be reached, by position of the feet */
    final Map<BlockPos, Double> reached = new HashMap<>();
    private final Map<BlockPos, BlockPos> before = new HashMap<>();
    private final BlockPos centre;
    private final int radius;

    SiteCheck(View view, BlockPos centre, int radius) {
        this.view = view;
        this.centre = centre;
        this.radius = radius;
    }

    private Solid solid(int x, int y, int z) {
        BlockState s = this.view.get(x, y, z);
        return this.known.computeIfAbsent(s, k -> {
            boolean opens = k.getBlock() instanceof DoorBlock && !k.is(Blocks.IRON_DOOR) || k.getBlock() instanceof FenceGateBlock || k.getBlock() instanceof TrapDoorBlock && !k.is(Blocks.IRON_TRAPDOOR);
            boolean climb = k.getBlock() instanceof LadderBlock || k.getBlock() instanceof VineBlock;
            if (opens && !(k.getBlock() instanceof TrapDoorBlock) || climb) return new Solid(2, -1, climb, true);
            double low = 2, high = -1;
            for (AABB box : k.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) if (box.maxX > 0.25 && box.minX < 0.75 && box.maxZ > 0.25 && box.minZ < 0.75) {
                low = Math.min(low, box.minY);
                high = Math.max(high, box.maxY);
            }
            if (k.getBlock() instanceof BaseFireBlock || k.is(Blocks.LAVA)) return new Solid(0, 1.5, false, false);
            return new Solid(low, high, false, opens);
        });
    }

    /** nothing in the way between two heights */
    private boolean clear(int x, int z, double from, double to) {
        for (int y = (int) Math.floor(from) - 1; y <= Math.floor(to); y++) {
            Solid s = this.solid(x, y, z);
            if (s.high > s.low && !s.opens && y + s.low < to - 0.001 && y + s.high > from + 0.001) return false;
        }
        return true;
    }

    /** the height of the feet of somebody whose feet are in this block, or NaN */
    double stand(int x, int y, int z) {
        Solid here = this.solid(x, y, z);
        if (here.climb) return this.clear(x, z, y, y + TALL) ? y : Double.NaN;
        double h;
        if (here.high > here.low && !here.opens) {
            if (here.high > 0.9) return Double.NaN;
            h = y + here.high;
        } else {
            Solid under = this.solid(x, y - 1, z);
            if (under.climb) h = y;
            else if (under.high <= under.low || under.high > 1.01 || under.high < 0.55) return Double.NaN;
            else h = y - 1 + under.high;
        }
        return this.clear(x, z, h, h + TALL) ? h : Double.NaN;
    }

    /** Walks on from a block; may be called several times. @return whether one can stand there at all */
    boolean walk(BlockPos from) {
        double h = this.stand(from.getX(), from.getY(), from.getZ());
        if (Double.isNaN(h)) return false;
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        if (this.reached.putIfAbsent(from.immutable(), h) == null) open.add(from.immutable());
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            double a = this.reached.get(p);
            for (Direction f : Kit.SIDES) {
                int x = p.getX() + f.getStepX(), z = p.getZ() + f.getStepZ();
                if (Math.abs(x - this.centre.getX()) > this.radius || Math.abs(z - this.centre.getZ()) > this.radius) continue;
                for (int y = p.getY() + 2; y >= p.getY() - 3; y--) {
                    double b = this.stand(x, y, z);
                    if (Double.isNaN(b) || b - a > 1.26 || a - b > 3.1) continue;
                    if (b > a ? !this.clear(p.getX(), p.getZ(), a, b + TALL) : !this.clear(x, z, b, a + TALL)) continue;
                    BlockPos next = new BlockPos(x, y, z);
                    if (this.reached.putIfAbsent(next, b) == null) {
                        open.add(next);
                        this.before.put(next, p);
                    }
                }
            }
            for (int up = -1; up <= 1; up += 2) if (this.solid(p.getX(), p.getY(), p.getZ()).climb || up < 0 && this.solid(p.getX(), p.getY() - 1, p.getZ()).climb || up < 0 && this.solid(p.getX(), p.getY() - 1, p.getZ()).opens && this.solid(p.getX(), p.getY() - 2, p.getZ()).climb || up > 0 && this.solid(p.getX(), p.getY() + 1, p.getZ()).climb) {
                BlockPos next = p.above(up);
                double b = this.stand(next.getX(), next.getY(), next.getZ());
                if (Double.isNaN(b) && this.solid(next.getX(), next.getY(), next.getZ()).opens) b = next.getY();
                if (!Double.isNaN(b) && this.reached.putIfAbsent(next, b) == null) {
                    open.add(next);
                    this.before.put(next, p);
                }
            }
        }
        return true;
    }

    /** some of the steps that led somewhere */
    private String way(BlockPos to) {
        StringBuilder text = new StringBuilder();
        int i = 0;
        for (BlockPos p = to; p != null; p = this.before.get(p)) if (i++ % 6 == 0) text.append(" (").append(p.subtract(this.centre).toShortString()).append(')');
        return text.toString();
    }

    private boolean close(BlockPos at, int far, int up) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-far, -up, -far), at.offset(far, up, far))) if (this.reached.containsKey(p)) return true;
        return false;
    }

    /** What is wrong with a place, as people would say it. */
    static List<String> examine(View view, Site site, BlockPos centre) {
        List<String> wrong = new ArrayList<>();
        SiteCheck check = new SiteCheck(view, centre, site.land.radius + 4);
        BlockPos start = null;
        if (site.entry != null) start = centre.offset(site.entry);
        else for (int r = 4; r < 14 && start == null; r++) for (Direction f : Kit.SIDES) {
            BlockPos p = centre.above().relative(f, r);
            if (start == null && !Double.isNaN(check.stand(p.getX(), p.getY(), p.getZ()))) start = p;
        }
        if (start == null || !check.walk(start)) {
            wrong.add("nowhere to start from " + start);
            return wrong;
        }
        for (BlockPos door : site.doors) if (!check.close(door.offset(centre), 0, 1)) wrong.add("door " + door.toShortString());
        Set<BlockPos> homes = new HashSet<>();
        for (Plan.Spot spot : site.plan.spots) {
            BlockPos at = spot.at().offset(centre);
            if (Double.isNaN(check.stand(at.getX(), at.getY(), at.getZ()))) wrong.add("spot in the air or in a block: " + spot.job().id() + " " + spot.at().toShortString() + " " + view.get(at.getX(), at.getY(), at.getZ()).getBlock() + " on " + view.get(at.getX(), at.getY() - 1, at.getZ()).getBlock());
            else if (!check.reached.containsKey(at)) wrong.add("spot not reached: " + spot.job().id() + " " + spot.at().toShortString());
            if (!check.close(spot.home().offset(centre), 1, 1)) wrong.add("bed not reached: " + spot.home().toShortString());
            if (!(view.get(spot.home().getX() + centre.getX(), spot.home().getY() + centre.getY(), spot.home().getZ() + centre.getZ()).getBlock() instanceof net.minecraft.world.level.block.AbstractBedBlock)) wrong.add("no bed at " + spot.home().toShortString());
            if (!homes.add(spot.home())) wrong.add("bed of two: " + spot.home().toShortString());
        }
        for (Map.Entry<BlockPos, String> box : site.plan.loot.entrySet()) if (!check.close(box.getKey().offset(centre), 1, 2)) wrong.add("container not reached: " + box.getValue() + " " + box.getKey().toShortString());
        int out = 0, r = site.land.radius;
        if (site.entry == null) {
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16;
                int x = (int) Math.round(Math.cos(a) * (r - 3)), z = (int) Math.round(Math.sin(a) * (r - 3));
                for (int y = -30; y <= 50; y++) if (check.reached.containsKey(centre.offset(x, y, z))) {
                    out++;
                    break;
                }
            }
            if (out < 6) wrong.add("only " + out + " of 32 ways lead out");
        }
        if (site.kind.walled()) {
            // by night, with the gate down
            Realm realm = new Realm(site.kind, site.race, site.faith, centre, site.plan.seed);
            BlockPos gate = CityShape.at(realm, 0, 1, CityShape.wall(site.kind)), before = CityShape.at(realm, 0, 1, CityShape.wall(site.kind) + 13), square = start;
            BlockState bars = Kit.of("iron_bars[north=true,south=true,east=true,west=true]");
            List<BlockPos> gates = CityShape.gates(realm);
            View shut = (x, y, z) -> gates.stream().anyMatch(o -> Math.max(Math.abs(x - o.getX()), Math.abs(z - o.getZ())) <= CityShape.GATE && (Math.abs(o.getX() - centre.getX()) > Math.abs(o.getZ() - centre.getZ()) ? x == o.getX() : z == o.getZ())) && y >= gate.getY() && y < gate.getY() + CityShape.GATE_HIGH ? bars : view.get(x, y, z);
            BlockState stone = Kit.of("stone");
            // on foot, over the ivy, through the sewer, through the tunnel of the smugglers
            for (int way = 0; way < 4; way++) {
                int w = way;
                View only = (x, y, z) -> {
                    BlockState s = shut.get(x, y, z);
                    if (s.getBlock() instanceof VineBlock && w != 1) return Kit.AIR;
                    // whoever leaves by one tunnel must not have come through the other
                    boolean near = site.burrow != null && Math.hypot(x - centre.getX() - site.burrow.getX(), z - centre.getZ() - site.burrow.getZ()) < 2, near2 = site.burrow2 != null && Math.hypot(x - centre.getX() - site.burrow2.getX(), z - centre.getZ() - site.burrow2.getZ()) < 2;
                    return near && w != 2 && y < centre.getY() + site.burrow.getY() + 2 || near2 && w != 3 && y < centre.getY() + site.burrow2.getY() + 2 ? stone : s;
                };
                SiteCheck thief = new SiteCheck(only, centre, site.land.radius + 4);
                if (!thief.walk(before) && !thief.walk(before.above()) && !thief.walk(before.below())) wrong.add("nobody can stand before the gate");
                boolean in = thief.reached.containsKey(square);
                if (in != way > 0) wrong.add(way == 0 ? "the walls have a hole:" + thief.way(square) : "thieves cannot use way " + way + (way > 1 ? ", its end " + (way == 2 ? site.burrow : site.burrow2).toShortString() + (thief.close((way == 2 ? site.burrow : site.burrow2).offset(centre), 1, 1) ? " can" : " cannot") + " be reached" : ""));
            }
            if (!check.close(before, 0, 1)) wrong.add("the road to the gate is broken");
            BlockPos cell = CityShape.at(realm, CityShape.CELL_SIDE, CityShape.CELL_DOWN, CityShape.CELL_OUT + CityShape.shift(site.kind));
            if (Double.isNaN(check.stand(cell.getX(), cell.getY(), cell.getZ()))) wrong.add("no cell at " + cell.toShortString());
        }
        return wrong;
    }
}
