package dragonelements.arcane;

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
import net.neoforged.neoforge.registries.DeferredBlock;
import org.jetbrains.annotations.Nullable;

/** A beam of pure light, thin and straight: it breaks the wards of whoever it touches and leaves stars in the ground. */
public final class ArcaneBreath implements DragonBreath {
    @Override
    public int streamDuration(DragonBaseEntity dragon) {
        return 40 + 20 * dragon.getDragonStage();
    }

    @Override
    public int chargeDuration() {
        return 160;
    }

    @Override
    public float damageScale() {
        return IafCommonConfig.INSTANCE.dragon.attackDamageIce.getValue().floatValue();
    }

    @Override
    public float damageScale(DragonBaseEntity dragon) {
        return this.damageScale() * Mana.bond(dragon.getRidingPlayer());
    }

    @Override
    public DamageSource damageSource(DragonBaseEntity dragon, @Nullable Player rider) {
        return ArcaneElement.damage(rider != null ? rider : dragon);
    }

    @Override
    public BlockState transformBlock(BlockState state) {
        Block original = state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL) ? Blocks.DIRT : state.is(BlockTags.BASE_STONE_OVERWORLD) ? Blocks.STONE : state.getBlock();
        DeferredBlock<Block> turned = ArcaneElement.SET.covered.get(original);
        if (turned == null) return state;
        BlockState result = turned.get().defaultBlockState();
        return result.hasProperty(ReturningStateBlock.REVERTS) ? result.setValue(ReturningStateBlock.REVERTS, true) : result;
    }

    @Override
    public void affect(LivingEntity target, DragonBaseEntity dragon, int duration) {
        target.addEffect(new MobEffectInstance(ArcaneElement.UNWARDED, duration), dragon);
    }

    @Override
    public ItemLike forgeResidue() {
        return Blocks.AMETHYST_BLOCK;
    }

    @Override
    public void onEatFlesh(LivingEntity eater) {
        Mana.gain(eater, 60);
        eater.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200));
        eater.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40));
    }
}
