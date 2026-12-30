package dragonrealms.people;

import dragonrealms.realm.Job;
import dragonrealms.realm.Livelihood;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Who has come from another place and stays for a while: seen in the square by whoever is there on that day. */
public final class Arrivals {
    enum Sort {CARAVAN, ENVOY, REFUGEES}

    private record Show(Sort sort, Realm from, Realm to, long until) {
    }

    /** ticks that they stay, and that nobody waits for them any more */
    private static final int STAYS = 9000, DAY = 24000;
    private static final List<Show> WAITING = new ArrayList<>();
    /** the last ones of each sort who really walked in, so that nobody comes twice */
    private static final Map<String, Long> WALKED = new HashMap<>();

    private Arrivals() {
    }

    public static void clear() {
        WAITING.clear();
        WALKED.clear();
    }

    private static void show(ServerLevel level, Sort sort, Realm from, Realm to) {
        Long walked = WALKED.remove(sort + from.centre().toShortString() + to.centre().toShortString());
        if (walked != null && level.getGameTime() - walked < 1200) return;
        WAITING.removeIf(s -> s.sort == sort && s.to.centre().equals(to.centre()));
        WAITING.add(new Show(sort, from, to, level.getGameTime() + DAY));
    }

    public static void caravan(ServerLevel level, Realm from, Realm to) {
        show(level, Sort.CARAVAN, from, to);
    }

    public static void envoy(ServerLevel level, Realm from, Realm to, boolean aid) {
        show(level, aid ? Sort.CARAVAN : Sort.ENVOY, from, to);
    }

    public static void refugees(ServerLevel level, Realm from, Realm to) {
        show(level, Sort.REFUGEES, from, to);
    }

    /** Tonight there is music there. */
    public static void feast(ServerLevel level, Realm realm) {
        Town town = Town.of(level, realm);
        if (!town.people().isEmpty()) town.celebrate(1);
    }

    /** Once a second. */
    public static void tick(ServerLevel level) {
        if (WAITING.isEmpty() || level.getGameTime() % 100 > 20) return;
        for (Show s : List.copyOf(WAITING)) {
            if (level.getGameTime() > s.until) {
                WAITING.remove(s);
                continue;
            }
            Town town = Town.of(level, s.to);
            if (town.people().size() < 4 || level.isDarkOutside() || level.players().stream().noneMatch(p -> s.to.contains(p.position()))) continue;
            WAITING.remove(s);
            BlockPos at = square(level, town);
            if (at == null) continue;
            switch (s.sort) {
                case CARAVAN -> trader(level, s.from, Vec3.atBottomCenterOf(at), guise(level, s.from, Job.MERCHANT));
                case ENVOY -> visitor(level, s.from, "envoy", Vec3.atBottomCenterOf(at), guise(level, s.from, s.from.kind().small() ? Job.HUNTER : Job.LORD));
                case REFUGEES -> {
                    for (int i = 0; i < 2 + level.getRandom().nextInt(2); i++) visitor(level, s.from, "refugee", Vec3.atBottomCenterOf(at), guise(level, s.from, new Job[]{Job.FARMER, Job.MINER, Job.COOK, Job.HUNTER}[level.getRandom().nextInt(4)]));
                }
            }
        }
    }

    private static Guise guise(ServerLevel level, Realm from, Job job) {
        return Guise.born(job, from.race(), from.faith(), from.kind(), from.seed(), level.getRandom().nextLong() | 1);
    }

    @Nullable
    static BlockPos square(ServerLevel level, Town town) {
        Room square = town.square();
        return square.floor.isEmpty() ? null : square.floor.get(level.getRandom().nextInt(square.floor.size()));
    }

    @Nullable
    private static Citizen visitor(ServerLevel level, Realm from, String role, Vec3 near, Guise guise) {
        Citizen who = Roads.guest(level, near, role, guise, 0, 4);
        if (who == null) return null;
        who.from = from;
        who.leaves = level.getGameTime() + STAYS;
        return who;
    }

    /** With a mule and a guard, and with things of the place where they come from. */
    @Nullable
    private static Citizen trader(ServerLevel level, Realm from, Vec3 near, Guise guise) {
        Citizen who = visitor(level, from, "trader", near, guise.job() == Job.MERCHANT ? guise : guise.dressed(Job.MERCHANT));
        if (who == null) return null;
        who.cargo = Livelihood.of(from);
        Citizen guard = visitor(level, from, "guard", who.position(), guise(level, from, Job.GUARD));
        if (guard != null) guard.accompany(who, level.getGameTime() + STAYS);
        var mule = EntityTypes.MULE.create(level, EntitySpawnReason.EVENT);
        if (mule != null) {
            mule.snapTo(who.getX() + 1, who.getY(), who.getZ(), who.getYRot(), 0);
            mule.setTamed(true);
            mule.setChest(true);
            mule.addTag(Happenings.BEAST);
            level.addFreshEntity(mule);
            mule.setLeashedTo(who, true);
            who.beast = mule;
        }
        return who;
    }

    /** They have come on their own feet, and stay some hours in the same faces. */
    public static boolean walked(ServerLevel level, Realm from, Realm to, boolean envoy, List<Citizen> band) {
        Town town = Town.of(level, to);
        BlockPos at = town.people().size() < 4 ? null : square(level, town);
        Citizen first = band.getFirst();
        Vec3 where = first.position();
        Citizen who = envoy ? visitor(level, from, "envoy", where, first.guise()) : trader(level, from, where, first.guise());
        if (who == null) return false;
        if (at != null) who.home = at;
        for (Citizen c : band) c.discard();
        WALKED.put((envoy ? Sort.ENVOY : Sort.CARAVAN) + from.centre().toShortString() + to.centre().toShortString(), level.getGameTime());
        return true;
    }

    /** The place where somebody comes from who is only here for a visit. */
    @Nullable
    public static Realm from(Citizen who) {
        return who.from;
    }
}
