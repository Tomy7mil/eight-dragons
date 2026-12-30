package com.iafenvoy.iceandfire.item.block;

import java.util.Optional;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class DreadLeavesBlock extends LeavesBlock {

    public DreadLeavesBlock(BlockBehaviour.Properties properties) {
        super(Optional.empty(), properties);
    }
}
