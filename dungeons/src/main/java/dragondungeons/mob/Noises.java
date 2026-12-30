package dragondungeons.mob;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Sounds of blocks, that the game keeps with the blocks and not with the other sounds. */
final class Noises {
    static final SoundEvent GLASS = of("glass.break"), ICE = of("glass.place"), SNOW = of("powder_snow.break"), WOOD = of("wood.break"), MOSS = of("moss.place"), DIRT = of("rooted_dirt.break"), ROOTS = of("roots.break"), SAND = of("sand.break"), STONE = of("deepslate.break"),
            BUSH = of("sweet_berry_bush.break");

    private Noises() {
    }

    private static SoundEvent of(String block) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block." + block));
    }
}
