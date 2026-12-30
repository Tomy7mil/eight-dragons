package dragonrealms.faith.block;

import com.google.common.collect.ImmutableMap;
import dragonrealms.faith.Clergy;
import dragonrealms.faith.Devotions;
import dragonrealms.faith.FaithContent;
import dragonrealms.realm.Faith;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** A piece of a temple or of a shrine, that looks to one of the four sides. */
public class Fitting extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    /** For what belongs to the old gods: the number of the lineage whose god it is. */
    public static final IntegerProperty GOD = IntegerProperty.create("god", 0, 11);

    /** The pieces of the old faith also say of which god they are. */
    public static final class Old extends Fitting {
        public Old(Properties properties, Role role) {
            super(properties, Faith.OLD, role);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GOD);
        }
    }

    public final Faith faith;
    public final Role role;
    private final ImmutableMap<BlockState, VoxelShape> shapes;

    public Fitting(Properties properties, Faith faith, Role role) {
        super(properties);
        this.faith = faith;
        this.role = role;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
        this.shapes = ImmutableMap.copyOf(this.stateDefinition.getPossibleStates().stream().collect(java.util.stream.Collectors.toMap(s -> s, s -> shape(role, s.getValue(FACING).getAxis() == Direction.Axis.X))));
    }

    /** the front of all of them is to the north, so this is for north and south */
    private static VoxelShape shape(Role role, boolean turned) {
        double[] b = switch (role) {
            case ALTAR -> new double[]{0, 2, 16, 14};
            case FONT -> new double[]{3, 3, 13, 13};
            case CONFESSIONAL -> new double[]{0, 1, 16, 15};
            case BELL -> new double[]{1, 5, 15, 11};
            case PENTAGRAM -> new double[]{0, 0, 16, 16};
            case PULPIT -> new double[]{1, 2, 15, 14};
            case BRAZIER -> new double[]{3, 3, 13, 13};
            case STATUE -> new double[]{2, 2, 14, 14};
            case CANDELABRA -> new double[]{5, 5, 11, 11};
            case CRUCIFIX -> new double[]{5, 6, 11, 10};
            case GLASS -> new double[]{0, 7, 16, 9};
        };
        double high = role == Role.PENTAGRAM ? 0.5 : role.high;
        return turned ? Block.box(b[1], 0, b[0], b[3], high, b[2]) : Block.box(b[0], 0, b[1], b[2], high, b[3]);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        return state.hasProperty(GOD) && context.getPlayer() != null ? state.setValue(GOD, dragonheroes.Hero.of(context.getPlayer()).look().race().ordinal()) : state;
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.get(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.role == Role.PENTAGRAM ? Shapes.empty() : super.getCollisionShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    private boolean lives() {
        return this.role == Role.ALTAR || this.role == Role.BELL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.lives() ? new ShrineEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return this.lives() ? createTickerHelper(type, FaithContent.SHRINE.get(), (_, _, _, shrine) -> shrine.tick()) : null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // who puts the symbol of the faith on its altar asks to be taken in
        if (this.role == Role.ALTAR && stack.is(FaithContent.symbol(this.faith))) {
            if (player instanceof ServerPlayer one) Devotions.join(one, this.faith);
            return InteractionResult.SUCCESS;
        }
        if (this.role == Role.FONT && this.faith == Faith.CATHOLIC && stack.is(Items.GLASS_BOTTLE)) {
            if (!level.isClientSide()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(FaithContent.HOLY_WATER.get())));
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (this.role != Role.ALTAR && this.role != Role.FONT && this.role != Role.CONFESSIONAL && this.role != Role.BELL) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer one)) return InteractionResult.SUCCESS;
        switch (this.role) {
            case ALTAR -> Devotions.pray(one, this.faith, pos);
            case CONFESSIONAL -> Clergy.booth(one, this.faith);
            case BELL -> {
                if (level.getBlockEntity(pos) instanceof ShrineEntity bell) bell.ring(1);
            }
            case FONT -> this.sip(one, pos);
            default -> {
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** What the basin does to who touches it. */
    private void sip(ServerPlayer player, BlockPos pos) {
        ItemStack mark = FaithContent.symbol(this.faith).getDefaultInstance();
        if (player.getCooldowns().isOnCooldown(mark)) return;
        player.getCooldowns().addCooldown(mark, 200);
        switch (this.faith) {
            case CATHOLIC -> {
                List.copyOf(player.getActiveEffects()).stream().map(MobEffectInstance::getEffect).filter(e -> e.value().getCategory() == MobEffectCategory.HARMFUL && !e.is(FaithContent.OUTCAST)).forEach(player::removeEffect);
                player.clearFire();
                player.level().sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 12, 0.15, 0.05, 0.15, 0.1);
                player.level().playSound(null, pos, SoundEvents.PLAYER_SPLASH, SoundSource.BLOCKS, 0.4F, 1.5F);
            }
            case SATANIC -> {
                player.hurtServer(player.level(), dragonrealms.faith.Grace.source(Faith.SATANIC, player, null), 3);
                player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1200));
                player.level().sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 12, 0.15, 0.05, 0.15, 0.02);
                player.level().playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6F, 0.6F);
            }
            case OLD -> {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160));
                player.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0);
                player.level().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.8F);
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Vec3 c = Vec3.atBottomCenterOf(pos);
        switch (this.role) {
            case BRAZIER -> {
                if (random.nextInt(18) == 0) level.playLocalSound(c.x, c.y + 1, c.z, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.6F, 0.6F + random.nextFloat() * 0.4F, false);
                for (int i = 0; i < 2; i++) level.addParticle(this.faith == Faith.SATANIC ? random.nextInt(3) == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE : ParticleTypes.FLAME, c.x + (random.nextDouble() - 0.5) * 0.4, c.y + 1 + random.nextDouble() * 0.3, c.z + (random.nextDouble() - 0.5) * 0.4, 0, 0.02, 0);
            }
            case PENTAGRAM -> {
                if (this.faith == Faith.SATANIC && random.nextInt(2) == 0) level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.FLAME : ParticleTypes.CRIMSON_SPORE, c.x + (random.nextDouble() - 0.5) * 2.6, c.y + 0.1, c.z + (random.nextDouble() - 0.5) * 2.6, 0, 0.03, 0);
            }
            case STATUE -> {
                if (this.faith == Faith.OLD && random.nextInt(4) == 0) level.addParticle(ParticleTypes.HAPPY_VILLAGER, c.x + (random.nextDouble() - 0.5) * 1.2, c.y + random.nextDouble() * 1.6, c.z + (random.nextDouble() - 0.5) * 1.2, 0, 0, 0);
            }
            default -> {
            }
        }
    }
}
