package com.iafenvoy.iceandfire.entity.util.dragon;

import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import com.iafenvoy.iceandfire.registry.IafBlocks;
import net.minecraft.world.level.ItemLike;

import java.util.HashMap;
import java.util.Map;

/** What the breath of a dragon type does. The three original types are built in; add-on mods register theirs here. */
public interface DragonBreath {
    Map<DragonType, DragonBreath> CUSTOM = new HashMap<>();

    static void register(DragonType type, DragonBreath breath) {
        CUSTOM.put(type, breath);
    }

    @Nullable
    static DragonBreath of(DragonType type) {
        return CUSTOM.get(type);
    }

    /** Duration given to {@link #affect} by the continuous breath. */
    int streamDuration(DragonBaseEntity dragon);

    /** Duration given to {@link #affect} by a charge. */
    int chargeDuration();

    /** Damage of the breath per dragon stage. */
    float damageScale();

    /** The same for one dragon, if it depends on whoever rides it. */
    default float damageScale(DragonBaseEntity dragon) {
        return this.damageScale();
    }

    DamageSource damageSource(DragonBaseEntity dragon, @Nullable Player rider);

    /** The block that is left where the breath hits, or the same state for no change. */
    BlockState transformBlock(BlockState state);

    void affect(LivingEntity target, DragonBaseEntity dragon, int duration);

    /** Called for every block hit, after it was transformed. */
    default void afterBlock(Level level, DragonBaseEntity dragon, BlockPos pos, BlockState state) {
    }

    /** What a forge heated by this dragon leaves when the recipe is wrong. */
    default ItemLike forgeResidue() {
        return IafBlocks.ASH.get();
    }

    /** What happens to whoever eats the raw flesh of this dragon. */
    default void onEatFlesh(LivingEntity eater) {
    }
}
