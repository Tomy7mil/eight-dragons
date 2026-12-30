package dragonarsenal;

import dragongrimoires.School;
import dragongrimoires.item.RobeItem;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import org.jspecify.annotations.Nullable;

/** The robes of a sorcerer and of an archmage: they count as those of the grimoires. */
public class MageItem extends RobeItem implements Worn {
    private final Suit suit;

    public MageItem(Properties properties, ArmorMaterial material, Suit suit, ArmorType type) {
        super(properties, material, type, school(suit), suit.steel() ? 55 : 25, suit.steel() ? 0.15F : 0, suit.steel() ? 0.12 : 0.10, suit.steel() ? 4 : 2);
        this.suit = suit;
    }

    @Nullable
    private static School school(Suit suit) {
        if (suit.element() != null) for (School school : School.values()) if (school.id.equals(suit.element().id())) return school;
        return null;
    }

    @Override
    public Suit suit() {
        return this.suit;
    }

    @Override
    public ArmorType type() {
        return this.type;
    }
}
