package dragonrealms.people;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The floor that one can walk on from a place without going through a door, and the seats on it: stairs with nothing above. */
final class Room {
    /** @param at the block of the stairs; yaw: where who sits looks */
    record Seat(BlockPos at, float yaw) {
    }

    private static final int LASTS = 20 * 60 * 5;

    final List<BlockPos> floor = new ArrayList<>();
    final List<Seat> seats = new ArrayList<>();
    final Set<BlockPos> taken = new HashSet<>();
    long old;

    private Room() {
    }

    static Room look(ServerLevel level, BlockPos from, int radius) {
        return look(level, from, from, radius);
    }

    /** What one walks on from there, as far as the radius around the first place reaches. */
    static Room look(ServerLevel level, BlockPos from, BlockPos there, int radius) {
        Room room = new Room();
        room.old = level.getGameTime() + LASTS + level.getRandom().nextInt(LASTS / 4);
        BlockPos start = start(level, there);
        if (start == null) {
            room.old = level.getGameTime() + 200;
            return room;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(start);
        seen.add(start);
        while (!next.isEmpty() && room.floor.size() < 400) {
            BlockPos at = next.poll();
            room.floor.add(at);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = at.relative(d);
                if (Math.abs(side.getX() - from.getX()) > radius || Math.abs(side.getZ() - from.getZ()) > radius) continue;
                if (seen.contains(side) || !level.isLoaded(side)) continue;
                BlockState state = level.getBlockState(side);
                if (state.getBlock() instanceof StairBlock && state.getValue(StairBlock.HALF) == Half.BOTTOM && free(level, side.above())) {
                    // seats look away from their back; steps that lead somewhere have floor behind and above
                    Direction back = state.getValue(StairBlock.FACING);
                    if (back != d.getOpposite() && !stands(level, side.relative(back).above()) || back == d && !stands(level, side.relative(back).above())) {
                        seen.add(side);
                        room.seats.add(new Seat(side, back.getOpposite().toYRot()));
                        continue;
                    }
                }
                for (int dy : new int[]{0, 1, -1}) {
                    BlockPos to = side.above(dy);
                    if (!stands(level, to) || dy == 1 && !free(level, at.above(2)) || dy == -1 && !free(level, side.above())) continue;
                    if (seen.add(to)) next.add(to);
                    break;
                }
            }
        }
        return room;
    }

    /** The place itself or the closest one to stand on. */
    @Nullable
    static BlockPos start(ServerLevel level, BlockPos at) {
        for (int r = 0; r <= 6; r++)
            for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3})
                for (int x = -r; x <= r; x++)
                    for (int z = -r; z <= r; z++) {
                        if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
                        BlockPos p = at.offset(x, dy, z);
                        if (level.isLoaded(p) && stands(level, p)) return p;
                    }
        return null;
    }

    static boolean free(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return state.isAir() || state.getFluidState().isEmpty() && !(state.getBlock() instanceof DoorBlock) && state.getCollisionShape(level, at).isEmpty();
    }

    /** Room for a body on something solid. */
    static boolean stands(ServerLevel level, BlockPos at) {
        if (!free(level, at) || !free(level, at.above())) return false;
        BlockState below = level.getBlockState(at.below());
        if (below.getBlock() instanceof FarmlandBlock || below.getBlock() instanceof BedBlock) return false;
        VoxelShape shape = below.getCollisionShape(level, at.below());
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) > 0.4 && shape.max(Direction.Axis.Y) <= 1 && below.getFluidState().isEmpty();
    }

    /** The same, and one also gets away from there on one's own feet: not on top of a counter with a roof over it. */
    static boolean open(ServerLevel level, BlockPos at) {
        if (!stands(level, at)) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = at.relative(d);
            if (stands(level, side)) return true;
            if (stands(level, side.above()) && free(level, at.above(2))) return true;
            if (stands(level, side.below()) && free(level, side.above())) return true;
        }
        return false;
    }
}
