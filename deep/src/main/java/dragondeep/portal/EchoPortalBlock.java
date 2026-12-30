package dragondeep.portal;

import dragondeep.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** The dark light that fills a frame. Its picture goes on over four blocks in each direction, so that it does not look like tiles. */
public class EchoPortalBlock extends Block implements Portal {
    /** along which axis the frame is wide */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final IntegerProperty U = IntegerProperty.create("u", 0, 3), V = IntegerProperty.create("v", 0, 3);
    private static final VoxelShape WIDE_X = Block.box(0, 0, 6, 16, 16, 10), WIDE_Z = Block.box(6, 0, 0, 10, 16, 16);

    public EchoPortalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(U, 0).setValue(V, 0));
    }

    public static BlockState at(BlockPos pos, Direction.Axis wide) {
        int along = wide == Direction.Axis.X ? pos.getX() : pos.getZ();
        return Content.PORTAL.get().defaultBlockState().setValue(AXIS, wide).setValue(U, Math.floorMod(along, 4)).setValue(V, 3 - Math.floorMod(pos.getY(), 4));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, U, V);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? WIDE_X : WIDE_Z;
    }

    @Override
    protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return state.getShape(level, pos);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (entity.canUsePortal(false)) entity.setAsInsidePortal(this, pos);
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        Entity who = entity.getFirstPassenger() instanceof Player rider ? rider : entity;
        return who instanceof Player player ? player.isCreative() ? 1 : 50 : 20;
    }

    @Override
    public Transition getLocalTransition() {
        return Transition.CONFUSION;
    }

    @Override
    public @Nullable TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        return Crossing.of(level, entity, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(260) == 0) level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, Content.PORTAL_HUM.get(), SoundSource.BLOCKS, 0.6F, random.nextFloat() * 0.3F + 0.85F, false);
        if (random.nextInt(3) != 0) return;
        boolean x = state.getValue(AXIS) == Direction.Axis.X;
        double side = random.nextBoolean() ? 1 : -1, a = random.nextDouble(), b = 0.5 + side * (0.15 + random.nextDouble() * 0.5);
        level.addParticle(random.nextInt(9) == 0 ? ParticleTypes.SCULK_SOUL : Content.MOTE.get(), pos.getX() + (x ? a : b), pos.getY() + random.nextDouble(), pos.getZ() + (x ? b : a), x ? 0 : side * 0.02, 0.01, x ? side * 0.02 : 0);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return ItemStack.EMPTY;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) {
        return false;
    }
}
