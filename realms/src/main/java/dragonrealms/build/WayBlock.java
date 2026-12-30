package dragonrealms.build;

import dragonrealms.crime.Boards;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Everything that shows the way in a village or a city. What is written on it is in its {@link WayEntity}. */
public abstract class WayBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    protected WayBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return Shapes.empty();
    }

    /** where the block is that knows what is written */
    public BlockPos main(BlockState state, BlockPos pos) {
        return pos;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.main(state, pos).equals(pos) ? new WayEntity(pos, state) : null;
    }

    /** the other blocks of the same thing go with it */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) for (BlockPos p : this.all(state, pos)) if (!p.equals(pos) && level.getBlockState(p).is(this)) level.setBlock(p, level.getFluidState(p).createLegacyBlock(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        return super.playerWillDestroy(level, pos, state, player);
    }

    Iterable<BlockPos> all(BlockState state, BlockPos pos) {
        return java.util.List.of(pos);
    }

    /** A board under a small roof on two posts, three blocks broad and two high. The model hangs on the middle one below. */
    public static final class Stand extends WayBlock {
        /** 0 is at the left of who reads it */
        public static final IntegerProperty SIDE = IntegerProperty.create("side", 0, 2);
        public static final BooleanProperty UPPER = BooleanProperty.create("upper");
        private static final VoxelShape Z = Block.box(0, 0, 5, 16, 16, 11), X = Block.box(5, 0, 0, 11, 16, 16);
        /** news hang here; the other one only bids welcome, but whoever is not let in can read at it how to make up for what they did */
        final boolean news;

        public Stand(Properties properties, boolean news) {
            super(properties);
            this.news = news;
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(SIDE, 1).setValue(UPPER, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(SIDE, UPPER);
        }

        /** the way to the right of who reads it */
        static Direction right(Direction facing) {
            return facing.getCounterClockWise();
        }

        @Override
        public BlockPos main(BlockState state, BlockPos pos) {
            return pos.relative(right(state.getValue(FACING)), 1 - state.getValue(SIDE)).below(state.getValue(UPPER) ? 1 : 0);
        }

        @Override
        Iterable<BlockPos> all(BlockState state, BlockPos pos) {
            BlockPos main = this.main(state, pos);
            Direction right = right(state.getValue(FACING));
            return BlockPos.betweenClosed(main.relative(right, -1), main.relative(right, 1).above());
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return state.getValue(SIDE) == 1 && !state.getValue(UPPER) ? RenderShape.MODEL : RenderShape.INVISIBLE;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? Z : X;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(player instanceof ServerPlayer reader)) return InteractionResult.SUCCESS;
            BlockPos main = this.main(state, pos);
            Realm realm = level.getBlockEntity(main) instanceof WayEntity board ? board.realm() : null;
            // one that somebody has put up tells about the place where it stands
            if (realm == null) realm = Realms.of(reader.level()).at(Vec3.atCenterOf(pos));
            if (realm != null) Boards.open(reader, realm, main);
            return InteractionResult.SUCCESS;
        }
    }

    /** A post with arms, three blocks high; the highest one knows them. */
    public static final class Post extends WayBlock {
        public static final IntegerProperty PIECE = IntegerProperty.create("piece", 0, 2);
        private static final VoxelShape FOOT = Shapes.or(Block.box(3, 0, 3, 13, 5, 13), Block.box(6, 5, 6, 10, 16, 10)), SHAFT = Block.box(6, 0, 6, 10, 16, 10);

        public Post(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(PIECE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(PIECE);
        }

        @Override
        public BlockPos main(BlockState state, BlockPos pos) {
            return pos.above(2 - state.getValue(PIECE));
        }

        @Override
        Iterable<BlockPos> all(BlockState state, BlockPos pos) {
            BlockPos top = this.main(state, pos);
            return BlockPos.betweenClosed(top.below(2), top);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(PIECE) == 0 ? FOOT : SHAFT;
        }
    }

    /** Sticks out of a wall over the heads of the people; it faces away from the wall. */
    public static final class Hanging extends WayBlock {
        private static final VoxelShape Z = Block.box(6.5, 0, 0, 9.5, 16, 16), X = Block.box(0, 0, 6.5, 16, 16, 9.5);

        public Hanging(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? Z : X;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }
    }

    /** Flat on a wall. */
    public static final class Plate extends WayBlock {
        public Plate(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(FACING)) {
                case NORTH -> Block.box(0, 3, 14, 16, 13, 16);
                case SOUTH -> Block.box(0, 3, 0, 16, 13, 2);
                case WEST -> Block.box(14, 3, 0, 16, 13, 16);
                default -> Block.box(0, 3, 0, 2, 13, 16);
            };
        }

        /** the one at a house that is for sale */
        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof WayEntity way) || way.realm() == null || Dwelling.index(way.text()) < 0) return InteractionResult.PASS;
            if (player instanceof ServerPlayer reader) dragonrealms.bond.Deeds.offer(reader, way.realm(), Dwelling.index(way.text()));
            return InteractionResult.SUCCESS;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }
    }
}
