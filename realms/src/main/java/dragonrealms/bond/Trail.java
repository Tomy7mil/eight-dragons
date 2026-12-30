package dragonrealms.bond;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;

/** The ways of those who go with a player: through doors and gates, up and down ladders, and with a jump over holes of up to three blocks. {@link Stride} does the climbing and the jumping. */
final class Trail extends GroundPathNavigation {
    /** blocks from the middle of one block to that of another one behind a hole */
    static final int LEAP = 4;

    Trail(Mob mob, Level level) {
        super(mob, level);
        this.setCanPathToTargetsBelowSurface(true);
    }

    /** Whether a hand opens it. */
    static boolean hatch(net.minecraft.world.level.block.state.BlockState state) {
        return state.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock && state.is(net.minecraft.tags.BlockTags.WOODEN_TRAPDOORS);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new Leaps();
        this.nodeEvaluator.setCanPassDoors(true);
        this.nodeEvaluator.setCanOpenDoors(true);
        this.nodeEvaluator.setCanFloat(true);
        return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }

    @Override
    protected boolean canUpdatePath() {
        return super.canUpdatePath() || this.mob.onClimbable();
    }

    private static final class Leaps extends dragonrealms.people.Steps {
        /** Halfway up a ladder one starts from there, not from its foot. */
        @Override
        public Node getStart() {
            BlockPos at = this.mob.blockPosition();
            return !this.mob.onGround() && this.climbs(at.getX(), at.getY(), at.getZ()) ? this.getStartNode(at) : super.getStart();
        }

        /** {@link Scramble} has other means for a wall. */
        @Override
        protected boolean climbs() {
            return false;
        }

        private boolean climbs(int x, int y, int z) {
            BlockPos at = new BlockPos(x, y, z);
            return this.currentContext.getBlockState(at).isLadder(this.mob.level(), at, this.mob);
        }

        /** A wooden hatch at the end of a ladder: it opens. */
        private boolean lid(int x, int y, int z) {
            return hatch(this.currentContext.getBlockState(new BlockPos(x, y, z))) && (this.climbs(x, y - 1, z) || this.climbs(x, y + 1, z));
        }

        private boolean free(int x, int y, int z) {
            PathType type = this.getCachedPathType(x, y, z);
            return this.mob.getPathfindingMalus(type) >= 0 && type != PathType.WATER;
        }

        private int add(Node[] out, int n, int x, int y, int z, float cost) {
            Node node = this.getNode(x, y, z);
            if (node.closed || n >= out.length) return n;
            node.type = this.getCachedPathType(x, y, z);
            node.costMalus = Math.max(node.costMalus, cost);
            out[n] = node;
            return n + 1;
        }

        @Override
        public int getNeighbors(Node[] out, Node pos) {
            int n = super.getNeighbors(out, pos);
            int x = pos.x, y = pos.y, z = pos.z;
            boolean lid = this.lid(x, y, z);
            if ((this.climbs(x, y, z) || lid) && (this.free(x, y + 1, z) || this.lid(x, y + 1, z))) n = this.add(out, n, x, y + 1, z, 0.5F);
            if (this.climbs(x, y - 1, z) || lid || this.lid(x, y - 1, z)) n = this.add(out, n, x, y - 1, z, 0.5F);
            // from the edge onto a ladder that goes down
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int sx = x + d.getStepX(), sz = z + d.getStepZ();
                if (this.climbs(sx, y - 1, sz) && this.free(sx, y, sz)) n = this.add(out, n, sx, y, sz, 0.5F);
                if (this.getCachedPathType(x, y, z) != PathType.WALKABLE || !this.hole(sx, y, sz)) continue;
                for (int k = 2; k <= LEAP; k++) {
                    int to = this.lands(x + d.getStepX() * k, y, z + d.getStepZ() * k, k);
                    if (to > Integer.MIN_VALUE) {
                        n = this.add(out, n, x + d.getStepX() * k, to, z + d.getStepZ() * k, 2 + k);
                        break;
                    }
                    if (!this.hole(x + d.getStepX() * k, y, z + d.getStepZ() * k)) break;
                }
            }
            return n;
        }

        /** Room to fly over it, and nothing good to step on: too deep, water or something that burns. */
        private boolean hole(int x, int y, int z) {
            for (int up = 0; up <= 2; up++) {
                BlockPos at = new BlockPos(x, y + up, z);
                if (!this.currentContext.getBlockState(at).getCollisionShape(this.currentContext.level(), at).isEmpty()) return false;
            }
            for (int down = 1; down <= 2; down++) {
                PathType type = this.getCachedPathType(x, y - down, z);
                if (type != PathType.OPEN) return down == 1 && type == PathType.LAVA || type == PathType.DAMAGING || type == PathType.LAVA;
                if (this.getCachedPathType(x, y - down, z) == PathType.WALKABLE) return false;
            }
            return true;
        }

        private int lands(int x, int y, int z, int far) {
            if (this.getCachedPathType(x, y, z) == PathType.WALKABLE && this.getCachedPathType(x, y + 1, z) != PathType.BLOCKED) return y;
            if (this.getCachedPathType(x, y - 1, z) == PathType.WALKABLE && this.hole2(x, y, z)) return y - 1;
            if (far < LEAP && this.getCachedPathType(x, y + 1, z) == PathType.WALKABLE) return y + 1;
            return Integer.MIN_VALUE;
        }

        private boolean hole2(int x, int y, int z) {
            BlockPos at = new BlockPos(x, y, z);
            return this.currentContext.getBlockState(at).getCollisionShape(this.currentContext.level(), at).isEmpty();
        }
    }
}
