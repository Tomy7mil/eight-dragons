package dragonaether.compat;

import com.iafenvoy.iceandfire.registry.IafBlocks;
import dragonaether.Content;
import dragonaether.effect.Colds;
import dragonaether.effect.Frost;
import dragonaether.mob.Creatures;
import dragonaether.mob.Kin;
import dragonbeasts.Kit;
import dragonbeasts.Kits;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import olympus.Theme;

import java.util.List;

/** What the mod of the beasts teaches the creatures of the Nether, those of the Aether know too, move by move; with frost, silver and torpor for fire, gold and withering. */
public final class Tricks {
    private Tricks() {
    }

    public static void load() {
        Kit.Other frost = new Kit.Other(Theme.FROST, Frost::ignite, Tricks::air, Tricks::wound, Kin::voice);
        for (var type : List.of(Creatures.COWLING, Creatures.COWLING_BRUTE, Creatures.ZOMBIFIED_COWLING, Creatures.AUROCHS, Creatures.ZOMBIFIED_AUROCHS, Creatures.ICE_BLAZE, Creatures.SKYRAY, Creatures.HOAR_SKELETON, Creatures.ICE_SLIME, Creatures.SNOWSTRIDER)) Kits.twin(type.get(), Kin.twin(type.get()), frost);
    }

    private static ParticleOptions air(ParticleOptions was) {
        ParticleType<?> type = was.getType();
        if (type == ParticleTypes.FLAME) return Content.WHITE_FLAME.get();
        if (type == ParticleTypes.LAVA || type == ParticleTypes.SMOKE || type == ParticleTypes.LARGE_SMOKE) return ParticleTypes.SNOWFLAKE;
        return type == ParticleTypes.FALLING_DUST ? new BlockParticleOption(ParticleTypes.FALLING_DUST, IafBlocks.SILVER_BLOCK.get().defaultBlockState()) : was;
    }

    private static Holder<MobEffect> wound(Holder<MobEffect> was) {
        return was.is(MobEffects.WITHER) ? Colds.TORPOR : was;
    }
}
