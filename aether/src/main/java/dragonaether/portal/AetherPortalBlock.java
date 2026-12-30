package dragonaether.portal;

import dragonaether.Config;
import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.block.Works;
import dragonaether.mob.Creatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** The pale whirl in a frame of ice. */
public class AetherPortalBlock extends Block implements Portal {
    /** along which axis the frame is wide */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape WIDE_X = Block.box(0, 0, 6, 16, 16, 10), WIDE_Z = Block.box(6, 0, 0, 10, 16, 16);

    public AetherPortalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    static BlockState of(Direction.Axis wide) {
        return Works.PORTAL.get().defaultBlockState().setValue(AXIS, wide);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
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

    /** It goes out with its frame. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
        Direction.Axis wide = state.getValue(AXIS);
        if (direction.getAxis().isHorizontal() && direction.getAxis() != wide || neighbourState.is(this)) return state;
        SnowFrame frame = SnowFrame.in(level, pos, wide, SnowFrame.KEEPS);
        return frame != null && frame.lit(level) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (!entity.canUsePortal(false)) return;
        entity.setAsInsidePortal(this, pos);
        if (level instanceof ServerLevel here && rider(entity) instanceof ServerPlayer player) Ahead.tick(here, player, pos);
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        if (!(rider(entity) instanceof Player player)) return 0;
        // the other side has to be ready
        if (player instanceof ServerPlayer p && Ahead.waits(p)) return Integer.MAX_VALUE;
        return Math.max(0, level.getGameRules().get(player.getAbilities().invulnerable ? GameRules.PLAYERS_NETHER_PORTAL_CREATIVE_DELAY : GameRules.PLAYERS_NETHER_PORTAL_DEFAULT_DELAY));
    }

    private static Entity rider(Entity entity) {
        return entity.getFirstPassenger() instanceof Player rider ? rider : entity;
    }

    @Override
    public Transition getLocalTransition() {
        return Transition.CONFUSION;
    }

    @Override
    public @Nullable TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        return Crossing.of(level, entity, pos);
    }

    /** As those of the Nether do, it lets somebody out into the Overworld now and then. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (DragonAether.here(level) || !Config.STRAYS.get() || !level.isSpawningMonsters() || level.getDifficulty() == Difficulty.PEACEFUL || random.nextInt(2600) >= level.getDifficulty().getId() || !level.anyPlayerCloseEnoughForSpawning(pos)) return;
        BlockPos low = pos;
        while (level.getBlockState(low).is(this)) low = low.below();
        if (!level.getBlockState(low).isValidSpawn(level, low, Creatures.ZOMBIFIED_COWLING.get())) return;
        Entity stray = Creatures.ZOMBIFIED_COWLING.get().spawn(level, low.above(), EntitySpawnReason.STRUCTURE);
        if (stray != null) stray.setPortalCooldown();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(140) == 0) level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, Content.PORTAL_HUM.get(), SoundSource.BLOCKS, 0.5F, random.nextFloat() * 0.3F + 0.85F, false);
        if (random.nextInt(2) != 0) return;
        boolean x = state.getValue(AXIS) == Direction.Axis.X;
        double side = random.nextBoolean() ? 1 : -1, a = random.nextDouble(), b = 0.5 + side * (0.9 + random.nextDouble() * 0.7);
        // flakes that are drawn in
        level.addParticle(Content.WHIRL.get(), pos.getX() + (x ? a : b), pos.getY() + random.nextDouble(), pos.getZ() + (x ? b : a), x ? 0 : -side * 0.05, 0.005, x ? -side * 0.05 : 0);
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
