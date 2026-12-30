package dragonarsenal;

import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

/** The clothes of an archer: the string comes back faster, and what leaves it hits harder. */
public class ArcherItem extends Item implements Worn {
    private final Suit suit;
    private final ArmorType type;

    public ArcherItem(Properties properties, ArmorMaterial material, Suit suit, ArmorType type) {
        super(properties.humanoidArmor(material, type).delayedComponent(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, _ -> attributes(material, suit, type)));
        this.suit = suit;
        this.type = type;
    }

    private static ItemAttributeModifiers attributes(ArmorMaterial material, Suit suit, ArmorType type) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        material.createAttributes(type).modifiers().forEach(e -> builder.add(e.attribute(), e.modifier(), e.slot()));
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        var id = DragonArsenal.id("archer." + type.getName());
        builder.add(Bows.POWER, new AttributeModifier(id, suit.strong(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
        builder.add(Bows.DRAW, new AttributeModifier(id, suit.quick(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
        return builder.build();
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
