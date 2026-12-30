package olympus.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import olympus.Olympus;

import java.util.List;
import java.util.function.Consumer;

/** The two sets: the bronze of the heroes and the gold of Olympus. */
@EventBusSubscriber(modid = Olympus.ID)
public class ArmorItem extends Item {
    public final ArmorType type;
    public final boolean divine;

    public ArmorItem(Properties properties, ArmorMaterial material, ArmorType type, boolean divine) {
        super(properties.humanoidArmor(material, type).attributes(attributes(material, type, divine)));
        this.type = type;
        this.divine = divine;
    }

    private static ItemAttributeModifiers attributes(ArmorMaterial material, ArmorType type, boolean divine) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        material.createAttributes(type).modifiers().forEach(e -> builder.add(e.attribute(), e.modifier(), e.slot()));
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        Identifier id = Olympus.id("armor." + type.getName());
        builder.add(Attributes.MAX_HEALTH, new AttributeModifier(id, divine ? 3 : 1, AttributeModifier.Operation.ADD_VALUE), slot);
        if (divine) builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(id, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
        return builder.build();
    }

    /** the gold also feeds the magic of the grimoires, if they are there */
    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!(event.getItemStack().getItem() instanceof ArmorItem armor) || !armor.divine) return;
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(armor.type.getSlot());
        Identifier id = Olympus.id("mana." + armor.type.getName());
        BuiltInRegistries.ATTRIBUTE.get(Identifier.fromNamespaceAndPath("dragon_grimoires", "max_mana")).ifPresent(a -> event.addModifier(a, new AttributeModifier(id, 50, AttributeModifier.Operation.ADD_VALUE), slot));
        BuiltInRegistries.ATTRIBUTE.get(Identifier.fromNamespaceAndPath("dragon_grimoires", "mana_regen")).ifPresent(a -> event.addModifier(a, new AttributeModifier(id, 1.5, AttributeModifier.Operation.ADD_VALUE), slot));
    }

    public static int worn(LivingEntity entity, boolean divine) {
        int n = 0;
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) if (entity.getItemBySlot(slot).getItem() instanceof ArmorItem armor && armor.divine == divine) n++;
        return n;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        String set = this.divine ? "olympian_gold" : "celestial_bronze";
        LivingEntity reader = context.level() != null && context.level().isClientSide() ? olympus.client.ClientAccess.player() : null;
        int worn = reader == null ? 0 : worn(reader, this.divine);
        tooltip.accept(Component.translatable("set.olympus_wrath." + set, worn, 4).withStyle(this.divine ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD));
        for (int i = 2; i <= 4; i += 2) tooltip.accept(Component.translatable("set.olympus_wrath." + set + "." + i).withStyle(worn >= i ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.translatable("set.olympus_wrath." + set + ".lore").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
