package dragonelements.arcane;

import com.iafenvoy.iceandfire.item.block.ElementalFlowerBlock;
import dragonelements.DragonElements;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Grows in the islands of the End, and gives a bit of light. */
public class StarLilyBlock extends ElementalFlowerBlock {
    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, DragonElements.id("star_lily_ground"));

    @Override
    public boolean mayPlaceOn(BlockState state, BlockGetter world, BlockPos pos) {
        return state.is(GROUND) || super.mayPlaceOn(state, world, pos);
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return 7;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) == 0) level.addParticle(new StarParticleType(0.35F), pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.6 + random.nextDouble() * 0.4, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.01, 0);
    }
}
