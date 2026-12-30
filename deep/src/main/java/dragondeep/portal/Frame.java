package dragondeep.portal;

import dragondeep.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkBehaviour;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A frame of reinforced deepslate that stands upright: its lowest corner with its border, and how big it is with its border.
 *
 * @param wide the axis along which it is wide
 */
public record Frame(BlockPos corner, Direction.Axis wide, int width, int height) {
    /** the smallest hole, and how much of a border has to be left: the rest mends itself */
    private static final int LEAST = 4, MOST = 40;
    private static final double LEFT = 0.55;

    /** @return the frame to which a block belongs, or null */
    public static @Nullable Frame around(Level level, BlockPos start) {
        if (!stone(level.getBlockState(start))) return null;
        // all that hangs together, also over a gap of two blocks
        Set<BlockPos> all = new HashSet<>(Set.of(start));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(all);
        while (!next.isEmpty() && all.size() < 400) {
            BlockPos at = next.poll();
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-3, -3, -3), at.offset(3, 3, 3))) if (!all.contains(p) && level.isLoaded(p) && stone(level.getBlockState(p))) {
                BlockPos found = p.immutable();
                all.add(found);
                next.add(found);
            }
        }
        Frame x = in(all, start, Direction.Axis.X), z = in(all, start, Direction.Axis.Z);
        return x == null ? z : z == null || x.width * x.height >= z.width * z.height ? x : z;
    }

    private static @Nullable Frame in(Set<BlockPos> all, BlockPos start, Direction.Axis wide) {
        Direction.Axis thin = wide == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        List<BlockPos> plane = all.stream().filter(p -> p.get(thin) == start.get(thin)).toList();
        int a0 = plane.stream().mapToInt(p -> p.get(wide)).min().orElse(0), a1 = plane.stream().mapToInt(p -> p.get(wide)).max().orElse(0), y0 = plane.stream().mapToInt(BlockPos::getY).min().orElse(0), y1 = plane.stream().mapToInt(BlockPos::getY).max().orElse(0);
        int w = a1 - a0 + 1, h = y1 - y0 + 1;
        if (w < LEAST + 2 || h < LEAST + 2 || w > MOST || h > MOST) return null;
        Frame frame = new Frame(wide == Direction.Axis.X ? new BlockPos(a0, y0, start.getZ()) : new BlockPos(start.getX(), y0, a0), wide, w, h);
        long there = frame.border().stream().filter(plane::contains).count();
        // a wall of this stone is no frame
        return there < frame.border().size() * LEFT || plane.size() - there > (w - 2) * (h - 2) / 3 ? null : frame;
    }

    public static boolean stone(BlockState state) {
        return state.is(Blocks.REINFORCED_DEEPSLATE);
    }

    /** Whether enough of its stone is left. */
    boolean stands(Level level) {
        List<BlockPos> border = this.border();
        return border.stream().filter(p -> stone(level.getBlockState(p))).count() > border.size() * LEFT;
    }

    public BlockPos at(int along, int up) {
        return this.wide == Direction.Axis.X ? this.corner.offset(along, up, 0) : this.corner.offset(0, up, along);
    }

    public Direction.Axis thin() {
        return this.wide == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    public List<BlockPos> border() {
        List<BlockPos> all = new ArrayList<>();
        for (int a = 0; a < this.width; a++) for (int y = 0; y < this.height; y++) if (a == 0 || y == 0 || a == this.width - 1 || y == this.height - 1) all.add(this.at(a, y));
        return all;
    }

    public List<BlockPos> inside() {
        List<BlockPos> all = new ArrayList<>();
        for (int a = 1; a < this.width - 1; a++) for (int y = 1; y < this.height - 1; y++) all.add(this.at(a, y));
        return all;
    }

    public boolean has(BlockPos pos) {
        int a = pos.get(this.wide) - this.corner.get(this.wide), y = pos.getY() - this.corner.getY();
        return pos.get(this.thin()) == this.corner.get(this.thin()) && a >= 0 && y >= 0 && a < this.width && y < this.height;
    }

    public BlockPos middle() {
        return this.at(this.width / 2, this.height / 2);
    }

    /** What the city itself has put there or let grow: that may go. What somebody has built stays. */
    static boolean yields(BlockState state) {
        return state.isAir() || state.canBeReplaced() || state.is(Content.PORTAL.get()) || state.getBlock() instanceof SculkBehaviour || state.getBlock() instanceof SculkSensorBlock || state.getBlock() instanceof SculkShriekerBlock || state.is(Blocks.SCULK_CATALYST)
                || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.COBBLED_DEEPSLATE) || state.is(Blocks.SOUL_FIRE);
    }

    /** @return the first block that is in the way, or null */
    public @Nullable BlockPos blocked(Level level) {
        for (BlockPos p : this.inside()) if (!yields(level.getBlockState(p))) return p;
        for (BlockPos p : this.border()) if (!stone(level.getBlockState(p)) && !yields(level.getBlockState(p))) return p;
        return null;
    }

    public boolean open(Level level) {
        return level.getBlockState(this.middle()).is(Content.PORTAL.get());
    }

    /** Mends what is missing and fills it with light at once. */
    public void fill(Level level) {
        for (BlockPos p : this.border()) if (!stone(level.getBlockState(p))) level.setBlock(p, Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (BlockPos p : this.inside()) level.setBlock(p, EchoPortalBlock.at(p, this.wide), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
