package dragonaether.portal;

import dragonrealms.map.Survey;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/** Where the doors to the Aether are, for the map of the world. */
public final class MapDoors implements Survey.Doors {
    private MapDoors() {
    }

    public static void register() {
        Survey.DOORS.add(new MapDoors());
        dragonrealms.tale.Cast.ELSEWHERE.put(dragonaether.DragonAether.AETHER.identifier().toString(), MapDoors::inside);
    }

    @Override
    public String kind() {
        return "aether";
    }

    @Override
    public List<BlockPos> near(ServerLevel level, BlockPos at, int far) {
        return Doors.of(level.getServer()).all().stream().filter(d -> d.in(level)).map(d -> d.frame().at(d.frame().width() / 2, 0)).filter(p -> p.closerThan(at, far)).toList();
    }

    /** Where somebody of the story waits: in front of the door through which this player came, or of the closest one. */
    private static BlockPos inside(net.minecraft.server.level.ServerPlayer player) {
        ServerLevel level = player.level();
        Doors doors = Doors.of(level.getServer());
        BlockPos home = dragonaether.Traveller.of(player).home().orElse(player.blockPosition());
        Doors.Door door = doors.closest(level, home, 200);
        if (door == null) door = doors.closest(level, player.blockPosition(), 4000);
        return door == null ? null : Crossing.before(level, door.frame());
    }
}
