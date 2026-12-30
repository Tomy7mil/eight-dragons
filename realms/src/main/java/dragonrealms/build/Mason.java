package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Puts a place into the world, one column at a time. It looks at nothing but that column, so that chunks can come in any order. */
final class Mason {
    /** where it builds: the world, or a test */
    interface Canvas {
        BlockState get(int x, int y, int z);

        void set(int x, int y, int z, BlockState state);

        /** height of the highest block that is not air */
        int top(int x, int z);

        int floor();
    }

    private Mason() {
    }

    /** made by the world itself, and hard enough to build on */
    static boolean ground(BlockState s) {
        return s.isSolidRender() && !PLANTS.computeIfAbsent(s.getBlock(), b -> {
            String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
            return id.endsWith("_log") || id.endsWith("_wood") || id.endsWith("_leaves") || id.contains("mushroom") || id.endsWith("pumpkin") || id.equals("melon") || id.endsWith("_nest") || id.contains("resin");
        });
    }

    private static final Map<Block, Boolean> PLANTS = new ConcurrentHashMap<>();

    /** @param wx in the world @param centre of the place, where the height of its plan is 0 */
    static void column(Canvas c, Site site, BlockPos centre, int wx, int wz) {
        Plan plan = site.plan;
        Land land = site.land;
        int x = wx - centre.getX(), z = wz - centre.getZ(), near = land.near(x, z), cy = centre.getY();
        boolean ours = !site.drowned && land.ours(x, z);
        if (ours) {
            int high = c.top(wx, wz), a = high;
            while (a > c.floor() && !ground(c.get(wx, a, wz))) a--;
            int want = cy + land.level(x, z);
            // the small bumps of the world come back with the distance
            int t = near <= 2 ? want : (int) Math.round(cy + land.ground(x, z) + (a - cy - land.raw(x, z)) * land.wild(x, z)), sea = cy + land.sea;
            BlockState skin = c.get(wx, a, wz), under = a > c.floor() ? c.get(wx, a - 1, wz) : skin;
            boolean drowned = a < sea || !c.get(wx, a + 1, wz).getFluidState().isEmpty();
            if (a < want - 6 && !(skin.is(Blocks.GRASS_BLOCK) || skin.is(Blocks.SAND))) drowned = true;
            BlockState turf = drowned && t >= sea ? Kit.of(site.style.turf) : skin, soil = drowned && t >= sea ? Kit.of(site.style.soil) : under.is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState() : under;
            if (!ground(soil)) soil = Kit.of(site.style.soil);
            if (soil.is(Blocks.SAND)) soil = Blocks.SANDSTONE.defaultBlockState();
            if (soil.is(Blocks.RED_SAND)) soil = Blocks.RED_SANDSTONE.defaultBlockState();
            if (turf.hasProperty(BlockStateProperties.SNOWY)) turf = turf.setValue(BlockStateProperties.SNOWY, false);
            if (near > 2 && t == a) turf = skin;
            BlockState rock = Kit.of(site.style.rock);
            if (near <= 2) for (int y = t + 1; y <= high; y++) c.set(wx, y, wz, Kit.AIR);
            else for (int y = t + 1; y <= (t < a ? high : a); y++) c.set(wx, y, wz, Kit.AIR);
            // a wall holds the earth where the next column is much lower
            int low = want;
            if (near <= 2) for (Direction d : Kit.SIDES) if (land.near(x + d.getStepX(), z + d.getStepZ()) <= 2) low = Math.min(low, cy + land.level(x + d.getStepX(), z + d.getStepZ()));
            Paint wall = site.foot();
            int solid = 0;
            for (int y = t; y > c.floor() && y > t - 60; y--) {
                BlockState there = c.get(wx, y, wz);
                boolean firm = ground(there);
                solid = firm && y <= a ? solid + 1 : 0;
                if (y == t) {
                    if (t != a || !firm) c.set(wx, y, wz, turf);
                } else if (low < want - 1 && y > low) c.set(wx, y, wz, wall.at(x, y - cy, z));
                else if (y > a || !firm || there.is(Blocks.GRASS_BLOCK)) c.set(wx, y, wz, y > t - 4 ? soil : rock);
                if (solid >= 3 && y < a - 1) break;
            }
        }
        int lowest = Integer.MIN_VALUE;
        for (int y = -plan.down; y <= plan.up; y++) {
            BlockState state = plan.get(x, y, z);
            if (state == null || cy + y <= c.floor() || c.get(wx, cy + y, wz).is(Blocks.BEDROCK)) continue;
            c.set(wx, cy + y, wz, state);
            if (site.drowned && lowest == Integer.MIN_VALUE && !state.isAir()) lowest = y;
        }
        // what stands on the floor of the sea gets feet
        if (lowest != Integer.MIN_VALUE && plan.solid(x, lowest, z)) for (int y = cy + lowest - 1; y > c.floor() && y > cy + lowest - 30 && !ground(c.get(wx, y, wz)); y--) c.set(wx, y, wz, site.foot().at(x, y - cy, z));
    }
}
