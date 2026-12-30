package dragonaether.block;

import dragonaether.mob.Silver;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The silver of the cowlings, as they see it. */
public class SilverOreBlock extends DropExperienceBlock {
    public SilverOreBlock(Properties properties) {
        super(UniformInt.of(0, 1), properties);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server) Silver.taken(server, player, pos);
        return super.playerWillDestroy(level, pos, state, player);
    }
}
