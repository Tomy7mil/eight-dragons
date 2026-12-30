package dragonrealms.people;

import dragonheroes.Race;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * People in the water: the head stays over it, long strokes take them to where they go, and they heave themselves out at the bank. The game would let them sink.
 * Costs nothing for whoever is dry.
 */
public final class Swim {
    /** Blocks in a tick, for those who have time and for those who have none. */
    public static final double EASY = 0.125, FAST = 0.2;
    /** how much of the body is under water */
    private static final double SUNK = 0.74;

    private Swim() {
    }

    /** Whose blood is at home in the sea: half of it is enough. */
    public static boolean gills(Guise guise) {
        return guise.race() == Race.TRITON || guise.other() == Race.TRITON;
    }

    /** Whether the water carries somebody. */
    public static boolean deep(LivingEntity who) {
        return who.isInWater() && !who.isPassenger() && who.getFluidHeight(FluidTags.WATER) > who.getBbHeight() * (who.onGround() ? 0.84 : 0.5);
    }

    /** The next step of the way, or null when there is none. */
    @Nullable
    public static Vec3 next(Mob who) {
        Path path = who.getNavigation().getPath();
        return path == null || path.isDone() ? null : Vec3.atBottomCenterOf(path.getNextNode().asBlockPos());
    }

    /** For everybody who only follows the way: once in every tick. */
    public static void tick(ServerLevel level, Mob who, boolean gills, boolean hurries) {
        if (!who.isInWater()) return;
        Vec3 to = next(who);
        if (to == null && who.getTarget() != null && who.getTarget().distanceToSqr(who) < 400 && who.isAggressive()) to = who.getTarget().position();
        move(who, to, (hurries ? FAST : EASY) * (gills ? 1.7 : 1));
        if (!gills) breathe(level, who);
    }

    /** One tick in the water, deep or not. */
    public static void move(Mob who, @Nullable Vec3 to, double pace) {
        if (!who.isInWater() || who.isPassenger() || who.noPhysics || who.isSleeping()) return;
        double depth = who.getFluidHeight(FluidTags.WATER), tall = who.getBbHeight();
        boolean deep = deep(who);
        Vec3 now = who.getDeltaMovement(), way = to == null ? Vec3.ZERO : to.subtract(who.position());
        double far = way.horizontalDistance();
        // the water takes a fifth of it away in every tick
        Vec3 want = far < 0.3 ? Vec3.ZERO : way.horizontal().scale(Math.min(pace * (deep ? 1 : 0.9), far * 0.5) / far * 1.6);
        double x = now.x + (want.x - now.x) * 0.25, z = now.z + (want.z - now.z) * 0.25, y = now.y;
        if (deep) {
            boolean bank = who.horizontalCollision && to != null && to.y > who.getY() + 0.3;
            // a high bank wants more of a pull
            if (bank) y = to.y > who.getY() + 1.7 ? 0.62 : 0.36;
            else if (who.isUnderWater() || depth > tall * 0.97) y = Math.min(0.17, Math.max(now.y, 0) + 0.05);
            else y = Math.clamp((depth - tall * SUNK) * 0.22, -0.05, 0.09) + 0.005;
            who.resetFallDistance();
            if (far > 0.6 && who.tickCount % 17 == 0) who.playSound(SoundEvents.PLAYER_SWIM, 0.18F, 0.9F + who.getRandom().nextFloat() * 0.3F);
        } else if (to == null) return;
        who.setDeltaMovement(x, y, z);
    }

    /** Under a roof or under the ice, with no air left: out of there, before it is too late. */
    public static void breathe(ServerLevel level, Mob who) {
        if (who.getAirSupply() > 70 || who.tickCount % 20 != 0 || !who.isUnderWater()) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int up = 1; up < 14; up++) {
            p.set(who.getX(), who.getEyeY() + up, who.getZ());
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) break;
            // straight up there is some: they are on their way
            if (level.getFluidState(p).isEmpty()) return;
        }
        for (BlockPos at : BlockPos.withinManhattan(who.blockPosition(), 9)) {
            if (!Folks.stands(level, at)) continue;
            who.getNavigation().stop();
            who.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, who.getYRot(), 0);
            who.setDeltaMovement(Vec3.ZERO);
            who.setAirSupply(who.getMaxAirSupply());
            return;
        }
        who.setAirSupply(who.getMaxAirSupply() / 2);
    }

    /** Whether that is in the water, or in a boat on it. */
    public static boolean wet(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at.x, at.y + 0.2, at.z);
        return level.getFluidState(p).is(FluidTags.WATER) || level.getBlockState(p).isAir() && level.getFluidState(p.below()).is(FluidTags.WATER);
    }

    /** Whether there is only water between the two, so that nobody has to look for a way. */
    public static boolean open(ServerLevel level, LivingEntity who, Vec3 to) {
        Vec3 from = who.position(), way = to.subtract(from);
        double far = way.horizontalDistance();
        if (far > 40) return false;
        int y = (int) Math.floor(from.y + who.getFluidHeight(FluidTags.WATER) - 0.2);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (double d = 1; d < far; d++) {
            p.set(from.x + way.x * d / far, y, from.z + way.z * d / far);
            if (!level.isLoaded(p) || !level.getFluidState(p).is(FluidTags.WATER) || !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return false;
            p.move(0, 1, 0);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return false;
        }
        return true;
    }
}
