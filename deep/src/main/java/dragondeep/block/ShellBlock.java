package dragondeep.block;

import dragondeep.Content;
import dragondeep.Learnt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A shell in which something has been caught that somebody said once. Whoever holds an ear to it hears it, and it stays there for the next one. */
public class ShellBlock extends Block {
    /** 0 is the one that stands in every Umbral; the others are found */
    public static final int VOICES = 10;
    /** the one that lies where Hondura slept */
    public static final int KEPT = 11;
    public static final IntegerProperty VOICE = IntegerProperty.create("voice", 0, KEPT);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 9, 13);

    public ShellBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(VOICE, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VOICE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** The one of the cradle stays where it is. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(VOICE) == KEPT ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    /** A heart that is laid down beside it calls her back. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(VOICE) != KEPT || !stack.is(Content.HEART.get())) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer p && dragondeep.world.Cradle.call(server, pos, p)) stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer listener)) return InteractionResult.SUCCESS;
        if (state.getValue(VOICE) == KEPT) {
            dragondeep.world.Cradle.listen(server, pos);
            return InteractionResult.SUCCESS;
        }
        server.playSound(null, pos, Content.WHISPER.get(), SoundSource.BLOCKS, 1, 0.9F + state.getValue(VOICE) * 0.03F);
        server.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 0, state.getValue(VOICE) / 12.0, 0, 0, 1);
        Learnt.listen(listener, state.getValue(VOICE));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) level.addParticle(Content.MOTE.get(), pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.6, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.02, 0);
    }
}
