package com.iafenvoy.iceandfire.item.block;

import com.iafenvoy.iceandfire.registry.IafFeatures;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;

public class DreadwoodSaplingBlock extends SaplingBlock {
    public DreadwoodSaplingBlock() {
        // 26.4 TreeGrower: (trees, megaTrees, flowerTrees, shortestTreeType) with ResourceKey<Feature>;
        // the old 0.1 secondary-tree chance becomes 9:1 weights (same as vanilla OAK/FANCY_OAK).
        super(new TreeGrower(
                WeightedList.of(new Weighted<>(IafFeatures.DREADWOOD, 9), new Weighted<>(IafFeatures.DREADWOOD_LARGE, 1)),
                WeightedList.of(), WeightedList.of(), IafFeatures.DREADWOOD), Properties.ofFullCopy(Blocks.OAK_SAPLING));
    }
}
