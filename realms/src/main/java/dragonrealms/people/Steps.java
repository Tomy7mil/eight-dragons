package dragonrealms.people;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the feet of people can go: gates are doors, who swims can pull themselves up at a bank that is one block high, and a post, a board or a statue is something to walk
 * around, not to walk through. For the game everything is air that does not fill its block.
 */
public class Steps extends WalkNodeEvaluator {
    /** where the body of somebody is who stands in the middle of a block, above what the feet step over */
    private static final VoxelShape MIDDLE = Shapes.box(0.22, 0.27, 0.22, 0.78, 1, 0.78);
    private static final Map<BlockState, Boolean> POSTS = new ConcurrentHashMap<>();

    /** what has been worked out for this way already: every block is asked for as a floor, as a place for the feet and as one for the head */
    private final Long2ObjectOpenHashMap<PathType> known = new Long2ObjectOpenHashMap<>();

    @Override
    public void done() {
        this.known.clear();
        super.done();
    }

    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        if (context != this.currentContext) return this.look(context, x, y, z);
        long at = BlockPos.asLong(x, y, z);
        PathType type = this.known.get(at);
        if (type == null) this.known.put(at, type = this.look(context, x, y, z));
        return type;
    }

    private PathType look(PathfindingContext context, int x, int y, int z) {
        PathType here = context.getPathTypeFromState(x, y, z);
        if (here == PathType.FENCE) return context.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof FenceGateBlock ? PathType.DOOR_WOOD_CLOSED : here;
        if (here != PathType.OPEN) return here;
        if (post(context, new BlockPos(x, y, z))) return PathType.BLOCKED;
        // nobody walks along the top of a fence
        if (context.getPathTypeFromState(x, y - 1, z) == PathType.FENCE && !(context.getBlockState(new BlockPos(x, y - 1, z)).getBlock() instanceof FenceGateBlock)) return PathType.BLOCKED;
        return super.getPathType(context, x, y, z);
    }

    /** Something of which the game thinks that one can walk through it, and that has a body right in the middle. */
    private static boolean post(PathfindingContext context, BlockPos at) {
        BlockState state = context.getBlockState(at);
        if (state.isAir()) return false;
        Boolean known = POSTS.get(state);
        if (known != null) return known;
        boolean post = !state.is(BlockTags.CLIMBABLE) && Shapes.joinIsNotEmpty(state.getCollisionShape(context.level(), at), MIDDLE, BooleanOp.AND);
        POSTS.put(state, post);
        return post;
    }

    /** Whoever has come to stand beside a fence or a board, in the same block as it, begins at the next place where one can stand. */
    @Override
    public Node getStart() {
        Node start = super.getStart();
        if (start.type != PathType.BLOCKED && start.type != PathType.FENCE) return start;
        BlockPos best = null;
        double close = 4;
        for (Direction d : Direction.Plane.HORIZONTAL) for (int dy : new int[]{0, -1, 1}) {
            BlockPos at = new BlockPos(start.x + d.getStepX(), start.y + dy, start.z + d.getStepZ());
            if (this.getCachedPathType(at.getX(), at.getY(), at.getZ()) != PathType.WALKABLE || Math.abs(this.getFloorLevel(at) - this.mob.getY()) > 1.2) continue;
            double x = at.getX() + 0.5 - this.mob.getX(), z = at.getZ() + 0.5 - this.mob.getZ(), far = x * x + z * z + Math.abs(dy) * 0.3;
            if (far < close) {
                close = far;
                best = at;
            }
        }
        return best == null ? start : this.getStartNode(best);
    }

    /** Whether the hands help where the feet do not get up: those who go with a player have ways of their own. */
    protected boolean climbs() {
        return true;
    }

    /** Up a wall of two blocks, where there is no stair: see {@link Climb}. Only if every other way is a good deal longer. */
    private int ledges(Node[] out, int n, Node pos) {
        if (pos.type != PathType.WALKABLE && pos.type != PathType.WALKABLE_DOOR) return n;
        // room to stand up over one's own head
        if (this.getCachedPathType(pos.x, pos.y + 1, pos.z) == PathType.BLOCKED || this.getCachedPathType(pos.x, pos.y + 2, pos.z) == PathType.BLOCKED) return n;
        double floor = this.getFloorLevel(new BlockPos(pos.x, pos.y, pos.z));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = pos.x + d.getStepX(), z = pos.z + d.getStepZ();
            if (n >= out.length || this.getCachedPathType(x, pos.y + 2, z) != PathType.WALKABLE || this.getCachedPathType(x, pos.y + 1, z) != PathType.BLOCKED || this.getCachedPathType(x, pos.y, z) != PathType.BLOCKED) continue;
            if (this.getFloorLevel(new BlockPos(x, pos.y + 2, z)) - floor > 2.1) continue;
            Node node = this.getNode(x, pos.y + 2, z);
            if (node.closed) continue;
            node.type = PathType.WALKABLE;
            node.costMalus = Math.max(node.costMalus, 7);
            out[n++] = node;
        }
        return n;
    }

    @Override
    public int getNeighbors(Node[] out, Node pos) {
        int n = super.getNeighbors(out, pos);
        if (this.climbs()) n = this.ledges(out, n, pos);
        if (pos.type != PathType.WATER || this.getCachedPathType(pos.x, pos.y + 1, pos.z) == PathType.WATER || this.getCachedPathType(pos.x, pos.y + 1, pos.z) == PathType.BLOCKED) return n;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = pos.x + d.getStepX(), z = pos.z + d.getStepZ();
            if (n >= out.length || this.getCachedPathType(x, pos.y + 1, z) != PathType.BLOCKED || this.getCachedPathType(x, pos.y + 2, z) != PathType.WALKABLE || this.getCachedPathType(pos.x, pos.y + 2, pos.z) == PathType.BLOCKED) continue;
            Node node = this.getNode(x, pos.y + 2, z);
            if (node.closed) continue;
            node.type = PathType.WALKABLE;
            node.costMalus = Math.max(node.costMalus, 3);
            out[n++] = node;
        }
        return n;
    }
}
