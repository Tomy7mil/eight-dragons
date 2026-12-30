package dragonelements.water;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonBreath;
import com.iafenvoy.iceandfire.item.block.ReturningStateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.jetbrains.annotations.Nullable;

/** A jet of water under pressure: pushes away, soaks, puts fires out and turns lava into rock. */
public final class WaterBreath implements DragonBreath {
    @Override
    public int streamDuration(DragonBaseEntity dragon) {
        return 40 * dragon.getDragonStage();
    }

    @Override
    public int chargeDuration() {
        return 200;
    }

    @Override
    public float damageScale() {
        return IafCommonConfig.INSTANCE.dragon.attackDamageIce.getValue().floatValue();
    }

    @Override
    public DamageSource damageSource(DragonBaseEntity dragon, @Nullable Player rider) {
        return WaterElement.damage(rider != null ? rider : dragon);
    }

    @Override
    public BlockState transformBlock(BlockState state) {
        if (state.is(BlockTags.FIRE)) return Blocks.AIR.defaultBlockState();
        if (state.getFluidState().is(FluidTags.LAVA)) return (state.getFluidState().isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState();
        Block original = state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL) ? Blocks.DIRT : state.is(BlockTags.BASE_STONE_OVERWORLD) ? Blocks.STONE : state.getBlock();
        DeferredBlock<Block> soaked = WaterElement.SET.covered.get(original);
        if (soaked == null) return state;
        BlockState result = soaked.get().defaultBlockState();
        return result.hasProperty(ReturningStateBlock.REVERTS) ? result.setValue(ReturningStateBlock.REVERTS, true) : result;
    }

    @Override
    public void affect(LivingEntity target, DragonBaseEntity dragon, int duration) {
        target.addEffect(new MobEffectInstance(WaterElement.SOAKED, duration), dragon);
        Vec3 away = target.position().subtract(dragon.position()).multiply(1, 0, 1).normalize();
        target.push(away.x * 0.35, 0.12, away.z * 0.35);
        target.syncVelocity = true;
    }

    @Override
    public void afterBlock(Level level, DragonBaseEntity dragon, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos.above()).is(BlockTags.FIRE)) level.removeBlock(pos.above(), false);
    }

    @Override
    public ItemLike forgeResidue() {
        return Blocks.CLAY;
    }

    @Override
    public void onEatFlesh(LivingEntity eater) {
        eater.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600));
        eater.addEffect(new MobEffectInstance(WaterElement.SOAKED, 100));
    }
}
