package olympus.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A column that grows its base and its capital by itself, from what is over and under it. */
public class ColumnBlock extends Block {
    public enum Part implements StringRepresentable {
        SHAFT, BASE, CAPITAL, WHOLE;

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    private static final VoxelShape SHAFT = Block.box(2, 0, 2, 14, 16, 14), FOOT = Block.box(0, 0, 0, 16, 5, 16), HEAD = Block.box(0, 11, 0, 16, 16, 16);
    private static final VoxelShape[] SHAPES = {SHAFT, Shapes.or(SHAFT, FOOT), Shapes.or(SHAFT, HEAD), Shapes.or(SHAFT, FOOT, HEAD)};

    public ColumnBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PART, Part.WHOLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    public BlockState with(boolean below, boolean above) {
        return this.defaultBlockState().setValue(PART, below ? above ? Part.SHAFT : Part.CAPITAL : above ? Part.BASE : Part.WHOLE);
    }

    private BlockState fit(LevelReader level, BlockPos pos) {
        return this.with(level.getBlockState(pos.below()).is(this), level.getBlockState(pos.above()).is(this));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.fit(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos other, BlockState neighbour, RandomSource random) {
        return side.getAxis() == Direction.Axis.Y ? this.fit(level, pos) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(PART).ordinal()];
    }
}
