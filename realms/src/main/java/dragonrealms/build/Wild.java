package dragonrealms.build;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.feature.BambooFeature;
import net.minecraft.world.level.levelgen.feature.BlockBlobFeature;
import net.minecraft.world.level.levelgen.feature.FallenTreeFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.TemplateFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.VinesFeature;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** What the wild may not put into a village: trees, boulders and springs. */
public final class Wild {
    private static final Map<Class<?>, Boolean> KINDS = new ConcurrentHashMap<>();
    private static final Map<Feature, Boolean> MIXED = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private Wild() {
    }

    public static boolean forbids(WorldGenLevel level, Feature feature, BlockPos at) {
        return big(feature) && (Sites.forbids(level.getLevel(), at) || Road.forbids(level.getLevel().dimension(), at.getX(), at.getZ()));
    }

    private static boolean big(Feature feature) {
        if (KINDS.computeIfAbsent(feature.getClass(), _ -> feature instanceof TreeFeature || feature instanceof AbstractHugeMushroomFeature || feature instanceof FallenTreeFeature || feature instanceof BambooFeature || feature instanceof BlockBlobFeature || feature instanceof SpringFeature || feature instanceof TemplateFeature || feature instanceof VinesFeature)) return true;
        return MIXED.computeIfAbsent(feature, f -> f.getSubFeatures().map(Holder::value).anyMatch(Wild::big));
    }
}
