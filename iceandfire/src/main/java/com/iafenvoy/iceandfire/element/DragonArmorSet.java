package com.iafenvoy.iceandfire.element;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.item.armor.DragonScaleArmorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What wearing the four pieces of dragon armour of one element gives: scales of any of its colours and its dragonsteel can
 * be mixed. More damage with its weapons and spells, less damage from it, and a gift of each element. The armours other than
 * the scales belong to an element through the tags <code>iceandfire:armor/&lt;name&gt;</code>, and the effects that cannot
 * touch the wearer are in <code>iceandfire:armor_immune/&lt;name&gt;</code>.
 */
@EventBusSubscriber(modid = IceAndFire.MOD_ID)
public final class DragonArmorSet {
    public static final float DAMAGE = 1.25F, RESISTANCE = 0.5F;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<DragonElement, TagKey<Item>> ARMOR = new EnumMap<>(DragonElement.class);
    private static final Map<DragonElement, TagKey<MobEffect>> IMMUNE = new EnumMap<>(DragonElement.class);

    private record Gift(DragonElement element, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
    }

    private static final List<Gift> GIFTS = List.of(
            new Gift(DragonElement.LIGHTNING, Attributes.MOVEMENT_SPEED, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Gift(DragonElement.WATER, Attributes.WATER_MOVEMENT_EFFICIENCY, 0.66, AttributeModifier.Operation.ADD_VALUE),
            new Gift(DragonElement.EARTH, Attributes.BLOCK_BREAK_SPEED, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Gift(DragonElement.WIND, Attributes.JUMP_STRENGTH, 0.35, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    static {
        for (DragonElement element : DragonElement.values()) {
            ARMOR.put(element, TagKey.create(Registries.ITEM, IceAndFire.id("armor/" + element.id())));
            IMMUNE.put(element, TagKey.create(Registries.MOB_EFFECT, IceAndFire.id("armor_immune/" + element.id())));
        }
    }

    private DragonArmorSet() {
    }

    /** @return the element of a piece of dragon armour, or null if it is something else */
    @Nullable
    public static DragonElement of(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() instanceof DragonScaleArmorItem scales) return DragonElement.of(scales.getColor().getType());
        for (Map.Entry<DragonElement, TagKey<Item>> entry : ARMOR.entrySet()) if (stack.is(entry.getValue())) return entry.getKey();
        return null;
    }

    /** @return how many pieces of that element somebody wears */
    public static int count(LivingEntity entity, DragonElement element) {
        int n = 0;
        for (EquipmentSlot slot : SLOTS) if (of(entity.getItemBySlot(slot)) == element) n++;
        return n;
    }

    /** @return the element of the full set that somebody wears, or null */
    @Nullable
    public static DragonElement worn(LivingEntity entity) {
        DragonElement element = of(entity.getItemBySlot(EquipmentSlot.HEAD));
        return element != null && count(entity, element) == SLOTS.length ? element : null;
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        DragonElement attack = DragonElement.of(source);
        if (attack != null && source.getEntity() instanceof LivingEntity attacker && worn(attacker) == attack) event.setAmount(event.getAmount() * DAMAGE);
        DragonElement armor = worn(event.getEntity());
        if (armor == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (attack != null) {
            if (attack == armor) event.setAmount(event.getAmount() * RESISTANCE);
            return;
        }
        switch (armor) {
            case FIRE -> {
                if (source.is(net.minecraft.world.damagesource.DamageTypes.LAVA)) event.setAmount(event.getAmount() * RESISTANCE);
                else if (source.is(DamageTypeTags.IS_FIRE)) event.setCanceled(true);
            }
            case ICE -> {
                if (source.is(DamageTypeTags.IS_FREEZING)) event.setCanceled(true);
            }
            case LIGHTNING -> {
                if (source.is(DamageTypeTags.IS_LIGHTNING)) event.setCanceled(true);
            }
            case EARTH -> {
                if (source.is(DamageTypeTags.IS_FALL)) event.setAmount(event.getAmount() * RESISTANCE);
            }
            case WIND -> {
                if (source.is(DamageTypeTags.IS_FALL)) event.setCanceled(true);
            }
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance() == null) return;
        DragonElement armor = worn(event.getEntity());
        if (armor != null && event.getEffectInstance().getEffect().is(IMMUNE.get(armor))) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !player.isAlive()) return;
        if (player.isOnFire() && worn(player) == DragonElement.FIRE) player.clearFire();
        if (player.tickCount % 10 != 0) return;
        DragonElement armor = worn(player);
        for (Gift gift : GIFTS) {
            AttributeInstance attribute = player.getAttribute(gift.attribute);
            if (attribute == null) continue;
            if (gift.element != armor) attribute.removeModifier(IceAndFire.id("armor_set"));
            else if (!attribute.hasModifier(IceAndFire.id("armor_set"))) attribute.addTransientModifier(new AttributeModifier(IceAndFire.id("armor_set"), gift.amount, gift.operation));
        }
        if (armor == null) return;
        if (armor == DragonElement.ICE) player.setTicksFrozen(0);
        if (armor == DragonElement.WATER) player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 30, 0, true, false, false));
        if (armor == DragonElement.PLANT && player.tickCount % 80 == 0) player.heal(1);
        // what was already on them when they put on the last piece
        List<Holder<MobEffect>> gone = new ArrayList<>();
        for (MobEffectInstance effect : player.getActiveEffects()) if (effect.getEffect().is(IMMUNE.get(armor))) gone.add(effect.getEffect());
        gone.forEach(player::removeEffect);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        DragonElement element = of(event.getItemStack());
        if (element == null) return;
        int pieces = event.getEntity() == null ? 0 : count(event.getEntity(), element);
        boolean full = pieces == SLOTS.length;
        ChatFormatting color = full ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY;
        List<Component> lines = List.of(
                Component.translatable("element.iceandfire.set", element.displayName(), pieces, SLOTS.length).withStyle(full ? ChatFormatting.WHITE : ChatFormatting.GRAY),
                Component.literal(" ").append(Component.translatable("element.iceandfire.set.damage", Math.round((DAMAGE - 1) * 100), Component.translatable("element.iceandfire." + element.id()))).withStyle(color),
                Component.literal(" ").append(Component.translatable("element.iceandfire.set.resistance", Math.round((1 - RESISTANCE) * 100), Component.translatable("element.iceandfire." + element.id()))).withStyle(color),
                Component.literal(" ").append(Component.translatable("element.iceandfire.set." + element.id())).withStyle(color));
        // after the name and the description of the armour
        int at = Math.min(event.getItemStack().getItem() instanceof DragonScaleArmorItem ? 3 : 2, event.getToolTip().size());
        event.getToolTip().addAll(at, lines);
    }
}
