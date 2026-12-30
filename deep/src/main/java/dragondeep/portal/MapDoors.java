package dragondeep.portal;

import dragondeep.DragonDeep;
import dragonrealms.map.Survey;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Objects;

/** Where the doors are, for the map of the world, and for those of the story who wait on the other side. */
public final class MapDoors implements Survey.Doors {
    private MapDoors() {
    }

    public static void register() {
        Survey.DOORS.add(new MapDoors());
        dragonrealms.tale.Cast.ELSEWHERE.put(DragonDeep.ECHO.identifier().toString(), MapDoors::umbral);
    }

    @Override
    public String kind() {
        return "echo";
    }

    @Override
    public List<BlockPos> near(ServerLevel level, BlockPos at, int far) {
        boolean below = DragonDeep.here(level);
        String world = level.dimension().identifier().toString();
        return Gates.of(level.getServer()).all().stream().filter(g -> g.open() && (below ? g.below != null : g.world.equals(world))).map(g -> (below ? g.below : g.above)).filter(Objects::nonNull).map(f -> f.at(f.width() / 2, 1)).filter(p -> p.closerThan(at, far)).toList();
    }

    /** A place on the felt, a few steps before the light through which this player came. */
    private static BlockPos umbral(ServerPlayer player) {
        BlockPos light = dragondeep.Visitor.of(player).home().orElse(player.blockPosition());
        Gates.Gate gate = Gates.of(player.level().getServer()).below(light);
        if (gate == null || gate.below == null) return null;
        Frame f = gate.below;
        BlockPos first = null;
        // where nothing stands, whatever the players have put there
        for (int away : new int[]{6, 5, 8, 4, 9, 3}) for (int side : new int[]{-3, 3, -2, 2, -6, 6, 0}) {
            BlockPos at = f.at(f.width() / 2 + side, 1);
            at = f.thin() == net.minecraft.core.Direction.Axis.Z ? at.offset(0, 0, away) : at.offset(away, 0, 0);
            if (first == null) first = at;
            if (!player.level().isLoaded(at)) return first;
            if (free(player.level(), at) && free(player.level(), at.above()) && player.level().getBlockState(at.below()).isSolidRender()) return at;
        }
        return first;
    }

    private static boolean free(ServerLevel level, BlockPos at) {
        return level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getFluidState(at).isEmpty();
    }
}
