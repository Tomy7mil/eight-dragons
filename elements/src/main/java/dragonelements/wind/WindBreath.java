package dragonelements.wind;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonBreath;
import com.iafenvoy.iceandfire.item.block.ReturningStateBlock;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.jetbrains.annotations.Nullable;

/** A gale that nobody can walk against: it drags its enemies away, takes their footing and combs the ground. */
public final class WindBreath implements DragonBreath {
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
        return WindElement.damage(rider != null ? rider : dragon);
    }

    @Override
    public BlockState transformBlock(BlockState state) {
        Block original = state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL) ? Blocks.DIRT : state.is(BlockTags.BASE_STONE_OVERWORLD) ? Blocks.STONE : state.getBlock();
        DeferredBlock<Block> turned = WindElement.SET.covered.get(original);
        if (turned == null) return state;
        BlockState result = turned.get().defaultBlockState();
        return result.hasProperty(ReturningStateBlock.REVERTS) ? result.setValue(ReturningStateBlock.REVERTS, true) : result;
    }

    @Override
    public void affect(LivingEntity target, DragonBaseEntity dragon, int duration) {
        target.addEffect(new MobEffectInstance(WindElement.ADRIFT, duration + 40), dragon);
        Vec3 away = target.position().subtract(dragon.position()).multiply(1, 0, 1).normalize();
        WindElement.blow(target, away.scale(0.75).add(0, 0.28, 0));
    }

    @Override
    public ItemLike forgeResidue() {
        return Blocks.CALCITE;
    }

    @Override
    public void onEatFlesh(LivingEntity eater) {
        eater.addEffect(new MobEffectInstance(MobEffects.SPEED, 400));
        eater.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
    }
}
