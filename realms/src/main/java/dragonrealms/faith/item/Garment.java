package dragonrealms.faith.item;

import dragonrealms.DragonRealms;
import dragonrealms.faith.FaithContent;
import dragonrealms.faith.Grace;
import dragonrealms.faith.mob.Sign;
import dragonrealms.realm.Faith;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** What is worn in the name of a faith. It is drawn with a model of its own, see dragonrealms.faith.client.Suits. */
@EventBusSubscriber(modid = DragonRealms.ID)
public class Garment extends Lored {
    public enum Suit {
        /** plate of the crusaders and of the hell knights, four pieces */
        TEMPLAR(Faith.CATHOLIC, true), INFERNAL(Faith.SATANIC, true),
        /** what the clergy wears: something on the head and a robe */
        PRIEST(Faith.CATHOLIC, false), CULTIST(Faith.SATANIC, false), DRUID(Faith.OLD, false);

        public final Faith faith;
        public final boolean plate;

        Suit(Faith faith, boolean plate) {
            this.faith = faith;
            this.plate = plate;
        }

        public String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public final Suit suit;
    public final ArmorType type;

    public Garment(Properties properties, ArmorMaterial material, ArmorType type, Suit suit) {
        super(properties.humanoidArmor(material, type).attributes(attributes(material, type, suit)));
        this.suit = suit;
        this.type = type;
    }

    private static ItemAttributeModifiers attributes(ArmorMaterial material, ArmorType type, Suit suit) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        material.createAttributes(type).modifiers().forEach(e -> builder.add(e.attribute(), e.modifier(), e.slot()));
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        Identifier id = DragonRealms.id("garment." + type.getName());
        if (suit == Suit.TEMPLAR) builder.add(Attributes.MAX_HEALTH, new AttributeModifier(id, 1.5, AttributeModifier.Operation.ADD_VALUE), slot);
        if (suit == Suit.INFERNAL) builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(id, 0.04, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
        return builder.build();
    }

    public static int worn(LivingEntity entity, Suit suit) {
        int n = 0;
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) if (entity.getItemBySlot(slot).getItem() instanceof Garment g && g.suit == suit) n++;
        return n;
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float factor = 1;
        if (event.getSource().getEntity() instanceof Player player && player != target) {
            if (event.getSource().getDirectEntity() == player && player.getMainHandItem().getItem() instanceof Arm arm && !event.getSource().is(Grace.damage(arm.kind.faith))) factor *= arm.weigh(target);
            if (Grace.unholy(target) && worn(player, Suit.TEMPLAR) >= 2) factor *= 1.15F;
            if (worn(player, Suit.INFERNAL) >= 4 && event.getSource().getDirectEntity() == player) player.heal(Math.min(2, event.getAmount() * 0.08F));
        }
        if (target instanceof Player player) {
            if (event.getSource().is(DamageTypeTags.IS_FIRE) && worn(player, Suit.INFERNAL) >= 2) factor *= 0.5F;
            if (worn(player, Suit.INFERNAL) >= 4 && event.getSource().getDirectEntity() instanceof LivingEntity e) e.igniteForSeconds(4);
            if (worn(player, Suit.TEMPLAR) >= 4 && player.getHealth() - event.getAmount() < player.getMaxHealth() * 0.35F) {
                ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                if (!player.getCooldowns().isOnCooldown(chest)) {
                    player.getCooldowns().addCooldown(chest, 1200);
                    Sign.put(level, Sign.Kind.VOW, Faith.CATHOLIC, player, player.position(), 3.5, 0, 0, 160).on(player);
                    player.heal(6);
                    factor *= 0.6F;
                }
            }
        }
        if (factor != 1) event.setAmount(event.getAmount() * factor);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (this.suit.plate) {
            Player reader = context.level() != null && context.level().isClientSide() ? FaithContent.reader.get() : null;
            int worn = reader == null ? 0 : worn(reader, this.suit);
            String key = "set." + DragonRealms.ID + "." + this.suit.id();
            tooltip.accept(Component.translatable(key, worn, 4).withColor(this.suit.faith.color));
            for (int i = 2; i <= 4; i += 2) tooltip.accept(Component.translatable(key + "." + i).withStyle(worn >= i ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
