package dragonrealms.faith;

import net.minecraft.core.BlockPos;

/** Somebody who can take part in a service. A person who implements it goes there and kneels on their own; the others are only taken near the altar. */
public interface Worshipper {
    /** Called every two seconds while the service lasts: goes to that place, if not there yet, and kneels looking at the altar, for that many ticks at least. A priest stands. */
    void worship(BlockPos altar, BlockPos place, int ticks);
}
