package dragonrealms.people;

import dragonheroes.Race;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** People without a place: those who travel, those who are waited for somewhere, and those who wait for them behind a bend. Never saved. */
public final class Roads {
    private Roads() {
    }

    /** Somebody who comes from elsewhere. @param role what others ask of them, see {@link Citizen#role}; one: the same number gives the same person */
    @Nullable
    public static Citizen guest(ServerLevel level, Vec3 near, String role, int one, int least, int most) {
        Job job = switch (role) {
            case "ward" -> new Job[]{Job.FARMER, Job.MAGE, Job.MERCHANT, Job.COOK}[Math.floorMod(one, 4)];
            case "captive" -> new Job[]{Job.FARMER, Job.MERCHANT, Job.MINER}[Math.floorMod(one, 3)];
            case "pilgrim", "priest" -> role.equals("priest") ? Job.PRIEST : Job.FARMER;
            case "guard" -> Job.GUARD;
            case "bard" -> Job.COOK;
            case "wounded" -> new Job[]{Job.HUNTER, Job.MINER, Job.MERCHANT}[Math.floorMod(one, 3)];
            default -> Job.MERCHANT;
        };
        return guest(level, near, role, Guise.born(job, one % 4 == 0 ? Race.values()[Math.floorMod(one / 4, Race.values().length)] : Race.HUMAN, Faith.OLD, Kind.TOWN, 9, one * 7919L + 104729), least, most);
    }

    @Nullable
    static Citizen guest(ServerLevel level, Vec3 near, String role, Guise guise, int least, int most) {
        BlockPos at = place(level, near, least, most);
        Citizen who = at == null ? null : People.CITIZEN.get().create(level, EntitySpawnReason.EVENT);
        if (who == null) return null;
        who.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        who.become(guise);
        who.role(role);
        who.guest = true;
        if (role.equals("ward") || role.equals("captive")) {
            who.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(40);
            who.setHealth(40);
        }
        who.leaves = level.getGameTime() + 24000;
        who.home = at;
        level.addFreshEntity(who);
        return who;
    }

    /** Where somebody can stand, so far from there; out of sight if it can be. */
    @Nullable
    static BlockPos place(ServerLevel level, Vec3 near, int least, int most) {
        var dice = level.getRandom();
        BlockPos best = null;
        boolean open = level.canSeeSky(BlockPos.containing(near).above()) && dragonrealms.realm.Realms.of(level).at(near) == null;
        for (int i = 0; i < 24; i++) {
            double turn = dice.nextDouble() * Math.PI * 2, far = least + dice.nextDouble() * Math.max(0, most - least);
            double x = near.x + Math.cos(turn) * far, z = near.z + Math.sin(turn) * far;
            // out in the open nobody comes out of a cave
            BlockPos at = open ? surface(level, x, z) : Room.start(level, BlockPos.containing(x, near.y + 0.1, z));
            if (at == null && !open) at = surface(level, x, z);
            if (at != null && open && Math.abs(at.getY() - near.y) > 16) continue;
            if (at == null || !level.getFluidState(at.below()).isEmpty()) continue;
            boolean unseen = Routine.unseen(level, Vec3.atBottomCenterOf(at));
            if (best == null || unseen) best = at;
            if (unseen) break;
        }
        return best;
    }

    @Nullable
    static BlockPos surface(ServerLevel level, double x, double z) {
        BlockPos at = BlockPos.containing(x, 0, z);
        if (!level.isLoaded(at)) return null;
        at = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
        return Room.stands(level, at) ? at : null;
    }

    public static List<Citizen> bandits(ServerLevel level, Vec3 near, int many, int least, int most) {
        List<Citizen> band = new ArrayList<>();
        for (int i = 0; i < many; i++) {
            Citizen one = Bandit.come(level, null, near, least, most);
            if (one != null) band.add(one);
        }
        return band;
    }
}
