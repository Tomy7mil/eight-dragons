package dragonelements.earth;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonBreath;
import com.iafenvoy.iceandfire.item.block.ReturningStateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.jetbrains.annotations.Nullable;

/** A storm of sand and sharp stones: it cracks armours, weighs on the feet, and turns the ground into rock. */
public final class EarthBreath implements DragonBreath {
    @Override
    public int streamDuration(DragonBaseEntity dragon) {
        return 15 * dragon.getDragonStage();
    }

    @Override
    public int chargeDuration() {
        return 100;
    }

    @Override
    public float damageScale() {
        return IafCommonConfig.INSTANCE.dragon.attackDamageIce.getValue().floatValue();
    }

    @Override
    public DamageSource damageSource(DragonBaseEntity dragon, @Nullable Player rider) {
        return EarthElement.damage(rider != null ? rider : dragon);
    }

    @Override
    public BlockState transformBlock(BlockState state) {
        Block original = state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL) ? Blocks.DIRT : state.is(BlockTags.BASE_STONE_OVERWORLD) ? Blocks.STONE : state.getBlock();
        DeferredBlock<Block> turned = EarthElement.SET.covered.get(original);
        if (turned == null) return state;
        BlockState result = turned.get().defaultBlockState();
        return result.hasProperty(ReturningStateBlock.REVERTS) ? result.setValue(ReturningStateBlock.REVERTS, true) : result;
    }

    @Override
    public void affect(LivingEntity target, DragonBaseEntity dragon, int duration) {
        target.addEffect(new MobEffectInstance(EarthElement.FRACTURED, duration + 40), dragon);
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 1), dragon);
    }

    /** Now and then a small crystal comes out of the new rock. */
    @Override
    public void afterBlock(Level level, DragonBaseEntity dragon, BlockPos pos, BlockState state) {
        BlockPos above = pos.above();
        if (level.getRandom().nextInt(28) != 0 || !state.is(EarthElement.SET.covered.get(Blocks.STONE).get()) || !level.getBlockState(above).isAir()) return;
        BlockState bud = Blocks.SMALL_AMETHYST_BUD.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP);
        if (bud.canSurvive(level, above)) level.setBlockAndUpdate(above, bud);
    }

    @Override
    public ItemLike forgeResidue() {
        return Blocks.TUFF;
    }

    @Override
    public void onEatFlesh(LivingEntity eater) {
        eater.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 400));
        eater.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200));
    }
}
