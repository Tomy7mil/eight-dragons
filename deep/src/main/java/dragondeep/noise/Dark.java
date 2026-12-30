package dragondeep.noise;

import dragondeep.Content;
import dragondeep.block.Shy;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/** Which lights can be blown out, and what they look like then. Only the eyes of the players are deceived: on the server nothing changes, and no light is ever taken away. */
public final class Dark {
    private Dark() {
    }

    public static boolean can(BlockState s) {
        return s.getLightEmission() > 0 && !s.isAir() && out(s) != null;
    }

    public static @Nullable BlockState out(BlockState s) {
        Block b = s.getBlock();
        if (b == Blocks.TORCH || b == Blocks.SOUL_TORCH || b == Blocks.COPPER_TORCH) return Content.DEAD_TORCH.get().defaultBlockState();
        if (b instanceof WallTorchBlock && !(b instanceof net.minecraft.world.level.block.RedstoneWallTorchBlock)) return Content.DEAD_WALL_TORCH.get().defaultBlockState().setValue(WallTorchBlock.FACING, s.getValue(WallTorchBlock.FACING));
        if (b instanceof LanternBlock && !(b instanceof Shy)) return Content.DEAD_LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, s.getValue(LanternBlock.HANGING));
        // candles, camp fires, lamps and what is ours
        return s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT) && s.setValue(BlockStateProperties.LIT, false).getLightEmission() == 0 ? s.setValue(BlockStateProperties.LIT, false) : null;
    }
}
