package dragongrimoires.item;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.School;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

/**
 * Mage clothing: light armour that adds mana, regeneration and, for elemental robes, spell power.
 * There are four grades of it: the apprentice, the sorcerer (of no element either), the robes of an element and those of an archmage.
 */
public class RobeItem extends Item {
    public final School school;
    public final ArmorType type;
    public final int grade;

    public RobeItem(Properties properties, ArmorMaterial material, ArmorType type, School school, int mana, float power) {
        this(properties, material, type, school, mana, power, 0.08, school == null ? 1 : 3);
    }

    public RobeItem(Properties properties, ArmorMaterial material, ArmorType type, School school, int mana, float power, double regeneration, int grade) {
        super(properties.humanoidArmor(material, type).attributes(attributes(material, type, school, mana, power, regeneration)));
        this.grade = grade;
        this.school = school;
        this.type = type;
    }

    private static ItemAttributeModifiers attributes(ArmorMaterial material, ArmorType type, School school, int mana, float power, double regeneration) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        material.createAttributes(type).modifiers().forEach(e -> builder.add(e.attribute(), e.modifier(), e.slot()));
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        var id = DragonGrimoires.id("robe." + type.getName());
        builder.add(ModContent.MAX_MANA, new AttributeModifier(id, mana, AttributeModifier.Operation.ADD_VALUE), slot);
        builder.add(ModContent.MANA_REGEN, new AttributeModifier(id, regeneration, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
        if (school != null) builder.add(school.power(), new AttributeModifier(id, power, AttributeModifier.Operation.ADD_VALUE), slot);
        return builder.build();
    }
}
