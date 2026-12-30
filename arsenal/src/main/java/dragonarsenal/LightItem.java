package dragonarsenal;

import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

/** Light clothes: what they lack in protection they give back in speed. */
public class LightItem extends Item implements Worn {
    private final Suit suit;
    private final ArmorType type;

    public LightItem(Properties properties, ArmorMaterial material, Suit suit, ArmorType type) {
        super(properties.humanoidArmor(material, type).attributes(attributes(material, suit, type)));
        this.suit = suit;
        this.type = type;
    }

    private static ItemAttributeModifiers attributes(ArmorMaterial material, Suit suit, ArmorType type) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        material.createAttributes(type).modifiers().forEach(e -> builder.add(e.attribute(), e.modifier(), e.slot()));
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        var id = DragonArsenal.id("light." + type.getName());
        builder.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, suit.quick(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
        builder.add(Attributes.ATTACK_SPEED, new AttributeModifier(id, suit.strong(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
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
