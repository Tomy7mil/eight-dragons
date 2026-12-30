package dragonarsenal;

import net.minecraft.world.item.equipment.ArmorType;

/** Something with one of the shapes of the arsenal. */
public interface Worn {
    Suit suit();

    ArmorType type();
}
