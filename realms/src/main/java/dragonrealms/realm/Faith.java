package dragonrealms.realm;

import dragonrealms.DragonRealms;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What the people of a place believe in. The first two do not stand each other. */
public enum Faith {
    /** cathedral, priests, crusaders in white and gold */
    CATHOLIC(0xF2D58A),
    /** black temple, cultists, hell knights in black and red */
    SATANIC(0xC8202C),
    /** the old ways of every lineage: a shrine to trees, forge, sea, moon, ancestors... */
    OLD(0x8AC88A);

    public final int color;

    Faith(int color) {
        this.color = color;
    }

    public String id() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public boolean hates(Faith other) {
        return this == CATHOLIC && other == SATANIC || this == SATANIC && other == CATHOLIC;
    }

    public MutableComponent title() {
        return Component.translatable("faith." + DragonRealms.ID + "." + this.id());
    }
}
