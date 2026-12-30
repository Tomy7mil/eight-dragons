package dragonelements.plant;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonBreath;
import com.iafenvoy.iceandfire.item.block.ReturningStateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.jetbrains.annotations.Nullable;

/** A gale of leaves and pollen: cuts, poisons and holds with roots, and life grows where it falls. */
public final class PlantBreath implements DragonBreath {
    private static final Block[] FLOWERS = {Blocks.POPPY, Blocks.DANDELION, Blocks.ALLIUM, Blocks.OXEYE_DAISY, Blocks.BLUE_ORCHID, Blocks.PINK_TULIP};

    @Override
    public int streamDuration(DragonBaseEntity dragon) {
        return 15 * dragon.getDragonStage();
    }

    @Override
    public int chargeDuration() {
        return 80;
    }

    @Override
    public float damageScale() {
        return IafCommonConfig.INSTANCE.dragon.attackDamageIce.getValue().floatValue();
    }

    @Override
    public DamageSource damageSource(DragonBaseEntity dragon, @Nullable Player rider) {
        return PlantElement.damage(rider != null ? rider : dragon);
    }

    @Override
    public BlockState transformBlock(BlockState state) {
        Block original = state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL) ? Blocks.DIRT : state.is(BlockTags.BASE_STONE_OVERWORLD) ? Blocks.STONE : state.getBlock();
        DeferredBlock<Block> grown = PlantElement.SET.covered.get(original);
        if (grown == null) return state;
        BlockState result = grown.get().defaultBlockState();
        return result.hasProperty(ReturningStateBlock.REVERTS) ? result.setValue(ReturningStateBlock.REVERTS, true) : result;
    }

    @Override
    public void affect(LivingEntity target, DragonBaseEntity dragon, int duration) {
        target.addEffect(new MobEffectInstance(PlantElement.ROOTED, duration), dragon);
        target.addEffect(new MobEffectInstance(MobEffects.POISON, duration + 20), dragon);
    }

    @Override
    public void afterBlock(Level level, DragonBaseEntity dragon, BlockPos pos, BlockState state) {
        BlockPos above = pos.above();
        if (level.getRandom().nextInt(12) != 0 || !state.is(PlantElement.SET.covered.get(Blocks.GRASS_BLOCK).get()) || !level.getBlockState(above).isAir()) return;
        BlockState plant = (level.getRandom().nextInt(3) > 0 ? Blocks.SHORT_GRASS : FLOWERS[level.getRandom().nextInt(FLOWERS.length)]).defaultBlockState();
        if (plant.canSurvive(level, above)) level.setBlockAndUpdate(above, plant);
    }

    @Override
    public ItemLike forgeResidue() {
        return Blocks.MOSS_BLOCK;
    }

    @Override
    public void onEatFlesh(LivingEntity eater) {
        eater.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200));
        eater.addEffect(new MobEffectInstance(PlantElement.ROOTED, 60));
    }
}
