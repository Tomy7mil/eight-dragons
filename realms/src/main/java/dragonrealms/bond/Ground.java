package dragonrealms.bond;

import dragonrealms.people.Folks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Where one can put the feet. */
public final class Ground {
    private Ground() {
    }

    /** What a trunk stands on: earth of any kind, with grass on it or without. The tag of dirt alone does not know grass any more, nor podzol, moss and mud. */
    public static boolean earth(BlockState state) {
        return state.is(BlockTags.SUBSTRATE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(BlockTags.GRASS_BLOCKS) || state.is(Blocks.CRIMSON_NYLIUM) || state.is(Blocks.WARPED_NYLIUM);
    }

    /** Standing in it, or on it, hurts. */
    public static boolean hurts(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.getFluidState().is(FluidTags.LAVA) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.POWDER_SNOW);
    }

    public static boolean stands(ServerLevel level, BlockPos at) {
        return Folks.stands(level, at) && !hurts(level.getBlockState(at)) && !hurts(level.getBlockState(at.below())) && !(level.getBlockState(at.below()).getBlock() instanceof net.minecraft.world.level.block.HorizontalDirectionalBlock furniture && (furniture instanceof HearthBlock || furniture instanceof CradleBlock));
    }

    /** The floor under or over a point, at most so many blocks away, or null if there is none or it is dangerous. */
    @Nullable
    public static Vec3 floor(ServerLevel level, Vec3 at, int most) {
        BlockPos p = BlockPos.containing(at.x, at.y + 0.4, at.z);
        for (int d = 0; d <= most; d++) {
            if (stands(level, p.below(d))) return new Vec3(at.x, height(level, p.below(d)), at.z);
            if (d > 0 && stands(level, p.above(d))) return new Vec3(at.x, height(level, p.above(d)), at.z);
        }
        return null;
    }

    private static double height(ServerLevel level, BlockPos at) {
        var shape = level.getBlockState(at.below()).getCollisionShape(level, at.below());
        return shape.isEmpty() ? at.getY() : at.getY() - 1 + shape.max(Direction.Axis.Y);
    }

    /** Whether one could walk straight from here to there: no wall at the height of the knees nor of the chest, and floor all the way. */
    public static boolean clear(ServerLevel level, Entity who, Vec3 to) {
        Vec3 from = who.position();
        for (double h : new double[]{0.7, 1.5}) if (level.clip(new ClipContext(from.add(0, h, 0), to.add(0, h, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getType() != HitResult.Type.MISS) return false;
        Vec3 way = to.subtract(from);
        double long_ = way.horizontalDistance();
        for (double d = 1; d < long_; d++) if (floor(level, from.add(way.scale(d / long_)), 1) == null) return false;
        return true;
    }

    /** The floor that is reached from a place on foot without opening doors, the closest first. */
    public static List<BlockPos> around(ServerLevel level, BlockPos from, int radius, int most) {
        List<BlockPos> all = new ArrayList<>();
        BlockPos start = null;
        for (int d = 0; d <= 3 && start == null; d++) {
            if (stands(level, from.below(d))) start = from.below(d);
            else if (d < 2 && stands(level, from.above(d))) start = from.above(d);
        }
        if (start == null) return all;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(start);
        seen.add(start);
        while (!next.isEmpty() && all.size() < most) {
            BlockPos at = next.poll();
            all.add(at);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = at.relative(d);
                if (Math.abs(side.getX() - from.getX()) > radius || Math.abs(side.getZ() - from.getZ()) > radius || !seen.add(side) || level.getBlockState(side).getBlock() instanceof DoorBlock) continue;
                for (int dy : new int[]{0, 1, -1, -2}) {
                    BlockPos to = side.above(dy);
                    if (!stands(level, to)) continue;
                    next.add(to);
                    break;
                }
            }
        }
        return all;
    }

    /**
     * A place to appear next to somebody: in the same room, never in a wall, better behind their back and not on top of others.
     *
     * @param slot 0, 1, 2...: every one of the band has another one
     */
    @Nullable
    static Vec3 beside(ServerLevel level, LivingEntity who, int slot) {
        return beside(level, who, who.position(), slot);
    }

    /** The same next to a place where they have been. */
    @Nullable
    static Vec3 beside(ServerLevel level, LivingEntity who, Vec3 there, int slot) {
        Vec3 look = Vec3.directionFromRotation(0, who.getYRot());
        BlockPos best = null;
        double most = -1.0E9;
        for (BlockPos p : around(level, BlockPos.containing(there.x, there.y + 0.2, there.z), 6, 90)) {
            Vec3 to = Vec3.atBottomCenterOf(p).subtract(there);
            double far = to.horizontalDistance();
            if (far < 1.2) continue;
            double score = -Math.abs(far - 2.6) * 2 - to.normalize().dot(look) * 4 - Math.abs(to.y) + ((p.getX() * 7 + p.getZ() * 13 + slot * 5) % 4) * 0.4;
            if (!level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(p).inflate(0.2), e -> e != who && e.isAlive()).isEmpty()) score -= 6;
            if (score > most) {
                most = score;
                best = p;
            }
        }
        return best == null ? null : new Vec3(best.getX() + 0.5, height(level, best), best.getZ() + 0.5);
    }
}
