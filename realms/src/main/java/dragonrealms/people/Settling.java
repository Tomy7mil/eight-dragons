package dragonrealms.people;

import dragonrealms.faith.Knights;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

/** Brings to life who belongs to a spot. */
public final class Settling {
    /** blocks from the closest player: they come at the first one, and go away past the second one */
    private static final int COME = 80, GO = 136;
    /** ticks until somebody else moves into the house of a dead one */
    public static final int MOURNING = 3 * 24000;
    private static long tick;
    private static int born;

    private Settling() {
    }

    /** Once a second for every loaded spot. */
    public static void tick(ServerLevel level, SpotBlockEntity spot) {
        Realm realm = spot.realm();
        if (realm == null) return;
        if (spot.job() == Job.KNIGHT) {      // the faith has its own
            Knights.tend(level, spot);
            return;
        }
        Town town = Town.of(level, realm);
        town.meet(spot);
        BlockPos at = spot.getBlockPos();
        Citizen citizen = town.at(at);
        if (dragonrealms.bond.Bonds.away(level, spot, realm)) {       // travels with a player, or has a home with one
            if (citizen != null) citizen.discard();
            return;
        }
        if (dragonrealms.roam.Parties.away(level, spot, realm)) {       // out in the world with others
            if (citizen != null) citizen.discard();
            return;
        }
        double near = near(level, at);
        if (citizen == null && (Thieves.away(level, guise(level, spot, realm).seed()) || Fates.away(level, guise(level, spot, realm).seed()))) return;       // behind bars, or on a journey
        if (citizen != null) {
            // on the way out into the world: gone as soon as nobody can see them any more, also where the world stands still
            if (citizen.guest && Fates.away(level, citizen.soul()) && Routine.near(level, citizen) > (level.getGameTime() > citizen.leaves ? 48 : 90)) {
                citizen.discard();
                return;
            }
            if (near > GO && Routine.near(level, citizen) > GO) citizen.discard();
            return;
        }
        if (near > COME) return;
        Lives.Life life = Lives.of(level).at(at);
        if (life.died != 0) {
            if (level.getGameTime() - life.died < MOURNING) {
                spot.person = null;
                spot.emptySince = life.died;
                return;
            }
            // nobody appears before one's eyes
            if (near < 24) return;
            life.next();
            Lives.of(level).setDirty();
        }
        // a whole city does not come at once
        if (level.getGameTime() != tick) {
            tick = level.getGameTime();
            born = 0;
        }
        if (born++ >= 2) return;
        citizen = People.CITIZEN.get().create(level, EntitySpawnReason.STRUCTURE);
        if (citizen == null) return;
        citizen.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        citizen.become(guise(level, spot, realm));
        citizen.settle(town, at, spot.home());
        town.put(at, citizen);
        citizen.routine.begin(level);
        if (!level.addFreshEntity(citizen)) {
            town.forget(at, citizen);
            return;
        }
        spot.person = citizen.getUUID();
        spot.emptySince = 0;
        spot.setChanged();
    }

    /** Back from somewhere: not at the spot, but where they stand. */
    static boolean back(ServerLevel level, dragonrealms.bond.Soul soul, net.minecraft.world.phys.Vec3 at, float yaw) {
        if (soul.spot == null || !soul.spot.dimension().equals(level.dimension()) || !level.isLoaded(soul.spot.pos()) || soul.spot.pos().distToCenterSqr(at) > COME * COME || !(level.getBlockEntity(soul.spot.pos()) instanceof SpotBlockEntity spot) || spot.realm() == null) return false;
        Town town = Town.of(level, spot.realm());
        BlockPos p = spot.getBlockPos();
        if (town.at(p) != null || Lives.of(level).at(p).died != 0) return false;
        Citizen citizen = People.CITIZEN.get().create(level, EntitySpawnReason.EVENT);
        if (citizen == null) return false;
        citizen.snapTo(at.x, at.y, at.z, yaw, 0);
        citizen.setYBodyRot(yaw);
        citizen.setYHeadRot(yaw);
        citizen.become(guise(level, spot, spot.realm()));
        citizen.settle(town, p, spot.home());
        town.put(p, citizen);
        if (!level.addFreshEntity(citizen)) {
            town.forget(p, citizen);
            return false;
        }
        spot.person = citizen.getUUID();
        spot.emptySince = 0;
        spot.setChanged();
        return true;
    }

    /** Who lives at a spot now. */
    public static Guise guise(ServerLevel level, SpotBlockEntity spot, Realm realm) {
        long seed = (spot.getBlockPos().asLong() * 0x9E3779B97F4A7C15L ^ realm.seed() + Lives.of(level).at(spot.getBlockPos()).number * 0xBF58476D1CE4E5B9L) | 1;
        return Fates.dress(level, Guise.born(spot.job(), spot.race(), realm.faith(), realm.kind(), realm.seed(), seed));
    }

    static void died(ServerLevel level, Citizen citizen) {
        dragonrealms.crime.Quests.gone(level, citizen.soul());
        Lives lives = Lives.of(level);
        lives.at(citizen.spot).died = Math.max(1, level.getGameTime());
        lives.setDirty();
        if (level.isLoaded(citizen.spot) && level.getBlockEntity(citizen.spot) instanceof SpotBlockEntity spot) {
            spot.person = null;
            spot.emptySince = level.getGameTime();
            spot.setChanged();
        }
    }

    private static double near(ServerLevel level, BlockPos at) {
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            double x = player.getX() - at.getX(), z = player.getZ() - at.getZ();
            best = Math.min(best, x * x + z * z);
        }
        return Math.sqrt(best);
    }
}
