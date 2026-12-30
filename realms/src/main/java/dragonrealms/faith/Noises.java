package dragonrealms.faith;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Sounds of the game that have no name of their own in its code. */
public final class Noises {
    public static final SoundEvent CHAIN_THROW = of("block.chain.place"), CHAIN_SNAP = of("block.chain.break"), CHAIN_STEP = of("block.chain.step"), WOOD_STEP = of("block.wood.step"), HEAVY_STEP = of("block.netherite_block.step");

    private Noises() {
    }

    private static SoundEvent of(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name));
    }
}
