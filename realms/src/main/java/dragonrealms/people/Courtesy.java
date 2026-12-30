package dragonrealms.people;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Doors and lanes are narrow: two who meet in one do not push each other until one of them wins. Whoever is already in the door goes first, the other one takes a step aside and
 * waits; whoever stands in the way of somebody who wants to pass lets them through. And whoever gets nowhere against a wall finds a way round it.
 */
final class Courtesy {
    private final Citizen who;
    @Nullable
    private Vec3 at;
    /** how many looks in a row it has got nowhere; until when it stands aside; and until when nobody pushes it */
    private int slow, aside, slips;

    Courtesy(Citizen who) {
        this.who = who;
    }

    /** Others go past as if there were room. */
    boolean slips() {
        return this.who.tickCount < this.slips;
    }

    /** Every tick while somebody goes about their day. @return whether they are making room for somebody, and nothing else is to be thought of */
    boolean tick(ServerLevel level) {
        Citizen w = this.who;
        if (w.tickCount < this.aside) return true;
        if (this.aside > 0) {
            this.aside = 0;
            w.getNavigation().stop();
            w.routine.again();
        }
        if ((w.tickCount + w.getId()) % 5 != 0) return false;
        Path path = w.getNavigation().getPath();
        if (path == null || path.isDone() || w.isInWater()) {
            this.slow = 0;
            this.at = null;
            return false;
        }
        Vec3 now = w.position(), then = this.at;
        this.at = now;
        if (then == null || now.distanceToSqr(then) > 0.0225) {
            this.slow = 0;
            return false;
        }
        this.slow++;
        if (this.slow == 2) {
            LivingEntity other = this.inTheWay(level, path);
            if (other instanceof Citizen c) return this.meets(level, c, path);
            if (other != null) return this.round(level, other, path);
        }
        if (this.slow == 5) {
            // against a wall, a post or the leaf of a door: from the middle of the block one gets further
            this.slips = w.tickCount + 40;
            Vec3 middle = Vec3.atBottomCenterOf(w.blockPosition());
            w.getMoveControl().setWantedPosition(middle.x, w.getY(), middle.z, 0.8);
        }
        // it is only one step, and one sees no more of it than somebody who gets over a stone
        if (this.slow == 9 || this.slow == 14 && !path.isDone()) {
            Vec3 next = path.getNextEntityPos(w);
            if (this.slow == 9 ? next.distanceToSqr(now) < 1.6 : next.distanceToSqr(now) < 5) {
                Vec3 over = new Vec3(next.x, Math.max(next.y, floor(level, BlockPos.containing(next))), next.z);
                if (level.noCollision(w, w.getBoundingBox().move(over.subtract(now)))) w.setPos(over);
            }
        }
        if (this.slow > 18) {
            this.slow = 0;
            w.getNavigation().stop();
            w.routine.fails();
        }
        return false;
    }

    private static double floor(ServerLevel level, BlockPos at) {
        var shape = level.getBlockState(at).getCollisionShape(level, at);
        return at.getY() + (shape.isEmpty() ? 0 : Math.min(0.5, shape.max(Direction.Axis.Y)));
    }

    /** Whoever is right there, on the side to which this one wants to go. */
    @Nullable
    private LivingEntity inTheWay(ServerLevel level, Path path) {
        Citizen w = this.who;
        Vec3 way = path.getNextEntityPos(w).subtract(w.position()).horizontal();
        LivingEntity best = null;
        double close = 1.5 * 1.5;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, w.getBoundingBox().inflate(0.9, 0.2, 0.9), e -> e != w && e.isAlive() && !e.isSpectator() && !e.isSleeping())) {
            Vec3 to = e.position().subtract(w.position()).horizontal();
            double far = to.lengthSqr();
            if (far < close && (far < 0.2 || to.dot(way) > -0.1)) {
                close = far;
                best = e;
            }
        }
        return best;
    }

    private boolean meets(ServerLevel level, Citizen other, Path path) {
        Citizen w = this.who;
        Path theirs = other.getNavigation().getPath();
        boolean walks = theirs != null && !theirs.isDone();
        if (!walks) {
            // somebody who only stands there takes a step aside
            if (!other.bonded() && other.routine.courtesy.makesRoom(level, path)) return false;
            this.slips = w.tickCount + 30;
            return false;
        }
        double mine = this.gate(level, path), his = other.routine.courtesy.gate(level, theirs);
        boolean first = Math.abs(mine - his) > 0.15 ? mine < his : w.getId() < other.getId();
        if (first || other.routine.courtesy.aside > other.tickCount || !this.stepsAside(level, theirs, 26)) {
            this.slips = w.tickCount + 20;
            return false;
        }
        w.getLookControl().setLookAt(other, 20, 30);
        return true;
    }

    /** How far it is to the narrow place that lies before them: who is closer goes first. */
    private double gate(ServerLevel level, Path path) {
        for (int i = Math.max(0, path.getNextNodeIndex() - 1); i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + 3); i++)
            if (level.getBlockState(path.getNodePos(i)).getBlock() instanceof DoorBlock) return Vec3.atBottomCenterOf(path.getNodePos(i)).distanceTo(this.who.position());
        return path.getNextEntityPos(this.who).distanceTo(this.who.position()) + 2;
    }

    /** Somebody wants to pass. @return whether this one can go out of the way */
    private boolean makesRoom(ServerLevel level, Path path) {
        Citizen w = this.who;
        Routine.Errand e = w.routine.errand();
        if (this.aside > w.tickCount) return true;
        if (w.visitor != null || w.act().seated() || !w.awake() || w.isCaptive() || w.drive != null || w.call != null || e != null && (e.partner != null || e.worship || e.says != null)) return false;
        return this.stepsAside(level, path, 34);
    }

    /** To the closest place that is not on the way of the other one. */
    private boolean stepsAside(ServerLevel level, Path theirs, int ticks) {
        Citizen w = this.who;
        Set<BlockPos> way = new HashSet<>();
        for (int i = Math.max(0, theirs.getNextNodeIndex() - 1); i < Math.min(theirs.getNodeCount(), theirs.getNextNodeIndex() + 5); i++) way.add(theirs.getNodePos(i));
        BlockPos from = w.blockPosition(), best = null;
        double close = 9;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-2, -1, -2), from.offset(2, 1, 2))) {
            if (way.contains(p) || !Room.stands(level, p) || level.getBlockState(p).getBlock() instanceof DoorBlock) continue;
            boolean door = false;
            for (Direction d : Direction.Plane.HORIZONTAL) door |= level.getBlockState(p.relative(d)).getBlock() instanceof DoorBlock;
            double far = p.distToCenterSqr(w.position()) + (door ? 1.5 : 0) + Math.abs(p.getY() - from.getY());
            if (far < close) {
                close = far;
                best = p.immutable();
            }
        }
        if (best == null || !w.getNavigation().moveTo(best.getX() + 0.5, best.getY(), best.getZ() + 0.5, 0, 0.9)) return false;
        this.aside = w.tickCount + ticks;
        this.slow = 0;
        return true;
    }

    /** A player or a beast does not know what is good for others: around them. */
    private boolean round(ServerLevel level, LivingEntity other, Path path) {
        Citizen w = this.who;
        this.slips = w.tickCount + 20;
        if (other instanceof Player || other.getBbWidth() > 0.5) this.stepsAside(level, path, 12);
        return this.aside > w.tickCount;
    }
}
