package dragonrealms.bond;

import dragonheroes.Chimes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** The fire of a home: where it stands is where a family lives. Every player has one. */
public class HearthBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public HearthBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (by instanceof ServerPlayer player) settle(player, pos);
    }

    static void settle(ServerPlayer player, BlockPos pos) {
        Bonds.of(player).settle(player.getUUID(), GlobalPos.of(player.level().dimension(), pos.immutable()));
        Band.tell(player, Words.text("news.home"));
        Chimes.tell(player, Chimes.ROOM);
        dragonheroes.Chronicle.learn(player, "home");
        // the family moves with the fire
        for (Soul soul : Bonds.of(player).household(player.getUUID())) if (soul.body != null) soul.body.entity().discard();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        GlobalPos now = Bonds.of(p).hearth(p.getUUID());
        if (now != null && now.pos().equals(pos) && now.dimension().equals(level.dimension())) House.tell(p);
        else settle(p, pos);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource dice) {
        Direction d = state.getValue(FACING);
        double x = pos.getX() + 0.5 + d.getStepX() * 0.2, y = pos.getY() + 0.35, z = pos.getZ() + 0.5 + d.getStepZ() * 0.2;
        if (dice.nextInt(12) == 0) level.playLocalSound(x, y, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.7F, 0.9F + dice.nextFloat() * 0.3F, false);
        level.addParticle(ParticleTypes.SMALL_FLAME, x + (dice.nextDouble() - 0.5) * 0.4, y + dice.nextDouble() * 0.1, z + (dice.nextDouble() - 0.5) * 0.4, 0, 0.01, 0);
        if (dice.nextInt(3) == 0) level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.02, z, 0, 0.02, 0);
    }
}
