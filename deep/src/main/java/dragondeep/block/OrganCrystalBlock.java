package dragondeep.block;

import dragondeep.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** One of the five keys of a crystal organ. It sounds when somebody touches it, and tells the organ. */
public class OrganCrystalBlock extends Block {
    public static final IntegerProperty NOTE = IntegerProperty.create("note", 0, 4);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** a pentatonic scale: whatever is played sounds like music */
    private static final float[] PITCH = {0.5F, 0.595F, 0.75F, 0.891F, 1};

    public OrganCrystalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(NOTE, 0).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NOTE, LIT);
    }

    /** Lights up for a moment. */
    static void sound(ServerLevel level, BlockPos pos, BlockState state, int ticks) {
        level.playSound(null, pos, Content.CRYSTAL_RING.get(), SoundSource.BLOCKS, 2.4F, PITCH[state.getValue(NOTE)] * 1.2F);
        level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), ticks);
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5, 0, state.getValue(NOTE) / 5.0, 0, 0, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer p) touch(server, pos, state, p);
        return InteractionResult.SUCCESS;
    }

    /** Struck like a bell. */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer p) touch(server, pos, state, p);
    }

    private static void touch(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-9, -3, -9), pos.offset(9, 3, 9)))
            if (level.getBlockEntity(q) instanceof OrganCoreBlockEntity organ) {
                organ.played(level, pos, state, player);
                return;
            }
        sound(level, pos, state, 8);
    }
}
