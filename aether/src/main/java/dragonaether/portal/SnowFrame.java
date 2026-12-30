package dragonaether.portal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonaether.DragonAether;
import dragonaether.block.Works;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * An upright frame with the measures of a portal of the Nether: from 2 by 3 to 21 by 21 blocks of light. It is built of eternal ice.
 * Up to version 26 snow was enough (hence the name): those doors go on burning, but nobody can light one of snow any more.
 *
 * @param corner the lowest block of light, at the end with the smaller coordinate
 * @param wide   the axis along which it is wide
 */
public record SnowFrame(BlockPos corner, Direction.Axis wide, int width, int height) {
    /** what a door can be lit in, and what keeps one alight */
    public static final TagKey<Block> FRAME = TagKey.create(Registries.BLOCK, DragonAether.id("portal_frame")), KEEPS = TagKey.create(Registries.BLOCK, DragonAether.id("keeps_portals"));
    private static final int MOST = 21;
    static final Codec<SnowFrame> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("corner").forGetter(SnowFrame::corner), Direction.Axis.CODEC.fieldOf("wide").forGetter(SnowFrame::wide), Codec.INT.fieldOf("width").forGetter(SnowFrame::width), Codec.INT.fieldOf("height").forGetter(SnowFrame::height)).apply(i, SnowFrame::new));

    /** @return the frame around a block of air or light that can be lit, or null */
    public static @Nullable SnowFrame around(BlockGetter level, BlockPos pos, Direction.Axis first) {
        SnowFrame one = in(level, pos, first, FRAME);
        return one != null ? one : in(level, pos, first == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X, FRAME);
    }

    static @Nullable SnowFrame in(BlockGetter level, BlockPos pos, Direction.Axis wide, TagKey<Block> of) {
        Direction on = Direction.fromAxisAndDirection(wide, Direction.AxisDirection.POSITIVE);
        BlockPos at = pos;
        // down to the lower border, and then along it to its end
        for (int i = 0; i < MOST && open(level.getBlockState(at.below())); i++) at = at.below();
        for (int i = 0; i < MOST && open(level.getBlockState(at.relative(on, -1))) && is(level, at.relative(on, -1).below(), of); i++) at = at.relative(on, -1);
        if (!open(level.getBlockState(at)) || !is(level, at.below(), of) || !is(level, at.relative(on, -1), of)) return null;
        int width = 0;
        while (width < MOST && open(level.getBlockState(at.relative(on, width))) && is(level, at.relative(on, width).below(), of)) width++;
        if (width < 2 || !is(level, at.relative(on, width), of)) return null;
        for (int height = 1; height <= MOST; height++) {
            BlockPos row = at.above(height);
            int lid = 0, free = 0;
            for (int i = 0; i < width; i++) {
                BlockState s = level.getBlockState(row.relative(on, i));
                if (s.is(of)) lid++;
                else if (open(s)) free++;
            }
            if (lid == width) return height < 3 ? null : new SnowFrame(at.immutable(), wide, width, height);
            if (free < width || height == MOST || !is(level, row.relative(on, -1), of) || !is(level, row.relative(on, width), of)) return null;
        }
        return null;
    }

    private static boolean is(BlockGetter level, BlockPos pos, TagKey<Block> of) {
        return level.getBlockState(pos).is(of);
    }

    private static boolean open(BlockState state) {
        return state.isAir() || state.is(BlockTags.FIRE) || state.is(Works.WHITE_FIRE.get()) || state.is(Works.PORTAL.get());
    }

    public BlockPos at(int along, int up) {
        return this.corner.relative(Direction.fromAxisAndDirection(this.wide, Direction.AxisDirection.POSITIVE), along).above(up);
    }

    public Direction.Axis thin() {
        return this.wide == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    public BlockPos middle() {
        return this.at(this.width / 2, this.height / 2);
    }

    public List<BlockPos> inside() {
        List<BlockPos> all = new ArrayList<>();
        for (int a = 0; a < this.width; a++) for (int y = 0; y < this.height; y++) all.add(this.at(a, y));
        return all;
    }

    /** The four sides; the corners do not matter. */
    public List<BlockPos> border(boolean corners) {
        List<BlockPos> all = new ArrayList<>();
        for (int a = -1; a <= this.width; a++) for (int y = -1; y <= this.height; y++) {
            boolean side = a < 0 || a == this.width, end = y < 0 || y == this.height;
            if (side != end || corners && side) all.add(this.at(a, y));
        }
        return all;
    }

    /** Whether its border stands and all of it is light. */
    public boolean lit(BlockGetter level) {
        for (BlockPos p : this.inside()) if (!level.getBlockState(p).is(Works.PORTAL.get())) return false;
        for (BlockPos p : this.border(false)) if (!is(level, p, KEEPS)) return false;
        return true;
    }

    public void light(LevelAccessor level) {
        for (BlockPos p : this.inside()) level.setBlock(p, AetherPortalBlock.of(this.wide), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Puts back what is missing and lights it. What somebody has put in the way stays there. @return whether it is open now */
    boolean mend(LevelAccessor level) {
        List<BlockPos> border = this.border(false);
        for (BlockPos p : border) if (!is(level, p, KEEPS) && !gives(level.getBlockState(p))) return false;
        for (BlockPos p : this.inside()) if (!gives(level.getBlockState(p))) return false;
        for (BlockPos p : border) if (!is(level, p, KEEPS)) level.setBlock(p, Works.ETERNAL_ICE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        this.light(level);
        return true;
    }

    private static boolean gives(BlockState state) {
        return open(state) || state.canBeReplaced();
    }

    public boolean has(BlockPos pos) {
        int a = pos.get(this.wide) - this.corner.get(this.wide), y = pos.getY() - this.corner.getY();
        return pos.get(this.thin()) == this.corner.get(this.thin()) && a >= -1 && y >= -1 && a <= this.width && y <= this.height;
    }
}
