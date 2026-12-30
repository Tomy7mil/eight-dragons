package dragonrealms.accord;

import dragonrealms.people.Arrivals;
import dragonrealms.people.Citizen;
import dragonrealms.people.Fray;
import dragonrealms.realm.Realm;
import dragonrealms.roam.Purpose;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Where a war or a visit gets bodies, because somebody is there to see it. */
public final class Skirmishes {
    /** the two of a band that has been taken over a moment ago: what is told of its arrival changes nothing any more */
    @Nullable
    private static BlockPos from, to;

    private Skirmishes() {
    }

    static void clear() {
        from = to = null;
        Fray.clear();
        Arrivals.clear();
    }

    static void tick(ServerLevel level) {
        Fray.tick(level);
        Arrivals.tick(level);
    }

    /** Whether a player is close enough to a place to see who comes. */
    static boolean near(ServerLevel level, Realm realm) {
        return level.isLoaded(realm.centre()) && level.players().stream().anyMatch(p -> !p.isSpectator() && p.isAlive() && p.position().subtract(Vec3.atCenterOf(realm.centre())).horizontalDistance() < realm.kind().radius + 60);
    }

    /**
     * A party that a place has sent has got there with its bodies. Called just before its outcome.
     *
     * @return whether they are taken over from here; then whoever brought them forgets them
     */
    public static boolean arrive(ServerLevel level, Realm by, Realm on, Purpose purpose, List<? extends Citizen> band) {
        if (band.isEmpty()) return false;
        if (purpose != Purpose.WAR) return Arrivals.walked(level, by, on, purpose == Purpose.ENVOY, List.copyOf(band));
        if (!Accords.hostile(level, by, on) || !Fray.begin(level, by, on, List.copyOf(band), band.size())) return false;
        from = by.centre();
        to = on.centre();
        return true;
    }

    static boolean begin(ServerLevel level, Realm by, Realm on, @Nullable List<Citizen> bodies, int many) {
        return Fray.begin(level, by, on, bodies, many);
    }

    /** Whether the band that is said to have arrived is fighting already. */
    static boolean taken(Realm by, Realm on) {
        if (!by.centre().equals(from) || !on.centre().equals(to)) return false;
        from = to = null;
        return true;
    }

    static void over(Realm a, Realm b) {
        Fray.over(a, b);
    }
}
