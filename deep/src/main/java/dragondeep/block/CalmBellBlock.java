package dragondeep.block;

import dragondeep.Content;
import dragondeep.noise.Noise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** As far as its note carries, no noise counts: nothing hears what is done there. */
public class CalmBellBlock extends Block {
    public static final int REACH = 24;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 0, 3, 13, 2, 13), Block.box(4, 2, 4, 12, 15, 12));

    public CalmBellBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server) Noise.calm(server, pos, true);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        Noise.calm(level, pos, false);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        Noise.calm(server, pos, true);
        server.playSound(null, pos, Content.CALM_BELL_RING.get(), SoundSource.BLOCKS, 1.5F, 1);
        for (int i = 0; i < 48; i++) server.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5 + Math.cos(i * Math.PI / 24) * REACH, pos.getY() + 1, pos.getZ() + 0.5 + Math.sin(i * Math.PI / 24) * REACH, 1, 0.1, 0.4, 0.1, 0);
        p.sendOverlayMessage(Component.translatable("message.dragon_deep.calm_bell", REACH));
        return InteractionResult.SUCCESS;
    }
}
